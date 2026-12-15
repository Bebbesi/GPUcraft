#!/usr/bin/env python3
"""OalgoCraft access server: launcher accounts, the player whitelist and a small admin panel.

One file, Python 3.9+ standard library only, about 15-20 MB of RAM. It listens on one port (6767) for both:
  * the launcher API  (/api/register, /api/login, /api/me, /api/logout), JSON over HTTPS;
  * the admin panel   (/admin), HTML forms, no JavaScript.

Run:  python3 oalgo_access.py              (first start prints the one-time admin login)
      python3 oalgo_access.py --reset-admin (forgot the admin login: makes a new one-time login)
See README.md in this folder.
"""

import argparse
import base64
import hashlib
import hmac
import html
import json
import os
import re
import secrets
import socket
import ssl
import subprocess
import sys
import threading
import time
from collections import deque
from http.server import BaseHTTPRequestHandler, HTTPServer
from socketserver import ThreadingMixIn
from urllib.parse import parse_qs

VERSION = "1.0"
USERNAME_RE = re.compile(r"^[A-Za-z0-9_]{3,16}$")
PBKDF2_ITERATIONS = 600_000          # OWASP 2023 figure for PBKDF2-HMAC-SHA256. CPU only, no memory spike.
PLAYER_PASSWORD_MIN = 8
ADMIN_PASSWORD_MIN = 12
PASSWORD_MAX = 128
LAUNCHER_SESSION_DAYS = 60
SESSIONS_PER_USER = 5
ADMIN_SESSION_IDLE = 2 * 3600        # seconds
ADMIN_SESSION_MAX = 12 * 3600
MAX_ACCOUNTS = 5000
MAX_WHITELIST = 5000
MAX_BODY = 8 * 1024
MAX_CONCURRENT = 16                  # handler threads at once; extra connections are closed at once
MAX_PER_IP = 4                       # open connections from one address at once
SOCKET_TIMEOUT = 10
LAST_SEEN_STEP = 3600                # write "last seen" to disk at most once an hour per player


def now():
    return int(time.time())


def hash_password(password, salt=None, iterations=PBKDF2_ITERATIONS):
    salt = salt or secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, iterations)
    return {"salt": base64.b64encode(salt).decode(), "hash": base64.b64encode(digest).decode(), "iter": iterations}


def check_password(password, record):
    salt = base64.b64decode(record["salt"])
    expected = base64.b64decode(record["hash"])
    digest = hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, int(record["iter"]))
    return hmac.compare_digest(digest, expected)


# A fixed record to hash against when a name does not exist, so a wrong name takes as long as a wrong password.
_DUMMY = hash_password(secrets.token_urlsafe(16))


def token_key(token):
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def valid_password(password, minimum):
    return isinstance(password, str) and minimum <= len(password) <= PASSWORD_MAX


# --------------------------------------------------------------------------------------------- storage

class Store:
    """All state in one JSON file, written atomically after each change. Launcher tokens are kept as hashes."""

    def __init__(self, path):
        self.path = path
        self.lock = threading.RLock()
        self.data = {"admin": None, "users": {}, "whitelist": {}, "sessions": {}}
        if os.path.exists(path):
            with open(path, "r", encoding="utf-8") as f:
                self.data.update(json.load(f))

    def save(self):
        tmp = self.path + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(self.data, f, separators=(",", ":"))
            f.flush()
            os.fsync(f.fileno())
        os.replace(tmp, self.path)
        try:
            os.chmod(self.path, 0o600)
        except OSError:
            pass

    # -- admin

    def reset_admin(self):
        """Makes a new one-time admin login. The panel asks for a new name and password at once."""
        password = secrets.token_urlsafe(12)
        with self.lock:
            self.data["admin"] = {"name": "admin", "must_change": True, **hash_password(password)}
            self.save()
        return "admin", password

    # -- players

    def prune_sessions(self):
        t = now()
        sessions = self.data["sessions"]
        for key in [k for k, s in sessions.items() if s["exp"] < t or s["user"] not in self.data["users"]]:
            del sessions[key]

    def new_session(self, user_key):
        token = secrets.token_urlsafe(32)
        sessions = self.data["sessions"]
        mine = sorted((s["created"], k) for k, s in sessions.items() if s["user"] == user_key)
        for _, k in mine[: max(0, len(mine) - (SESSIONS_PER_USER - 1))]:
            del sessions[k]
        sessions[token_key(token)] = {"user": user_key, "created": now(), "exp": now() + LAUNCHER_SESSION_DAYS * 86400}
        return token

    def session_user(self, token):
        """The account key a launcher token belongs to, or None."""
        if not token or len(token) > 100:
            return None
        s = self.data["sessions"].get(token_key(token))
        if not s or s["exp"] < now() or s["user"] not in self.data["users"]:
            return None
        return s["user"]

    def drop_sessions(self, user_key):
        for k in [k for k, s in self.data["sessions"].items() if s["user"] == user_key]:
            del self.data["sessions"][k]

    def is_whitelisted(self, user_key):
        return user_key in self.data["whitelist"]


# --------------------------------------------------------------------------------------------- rate limits

class RateLimiter:
    """Counts events per key in a sliding window. Bounded: old keys are dropped once it holds too many."""

    def __init__(self, limit, window, max_keys=20000):
        self.limit, self.window, self.max_keys = limit, window, max_keys
        self.events = {}
        self.lock = threading.Lock()

    def _trim(self, key, t):
        q = self.events.get(key)
        if q is None:
            return None
        while q and q[0] <= t - self.window:
            q.popleft()
        if not q:
            del self.events[key]
            return None
        return q

    def blocked(self, key):
        with self.lock:
            q = self._trim(key, time.monotonic())
            return q is not None and len(q) >= self.limit

    def hit(self, key):
        with self.lock:
            t = time.monotonic()
            if len(self.events) >= self.max_keys:
                for k in list(self.events)[: self.max_keys // 4]:
                    del self.events[k]
            q = self._trim(key, t) or self.events.setdefault(key, deque())
            q.append(t)

    def clear(self, key):
        with self.lock:
            self.events.pop(key, None)


LOGIN_FAIL_IP = RateLimiter(10, 900)      # 10 wrong passwords per address per 15 minutes
LOGIN_FAIL_USER = RateLimiter(10, 900)    # and per account name, against spread-out guessing
REGISTER_IP = RateLimiter(5, 3600)        # 5 new accounts per address per hour
ADMIN_FAIL_IP = RateLimiter(5, 900)       # 5 wrong admin logins per address per 15 minutes
API_IP = RateLimiter(120, 60)             # any request: 120 a minute per address


# --------------------------------------------------------------------------------------------- admin panel pages

CSS = """
:root{color-scheme:dark}
*{box-sizing:border-box}
body{margin:0;background:#120d0b;color:#d9ccb4;font:15px/1.5 "Segoe UI",system-ui,sans-serif}
main{max-width:880px;margin:0 auto;padding:32px 20px 60px}
h1{font:600 28px Georgia,"Palatino Linotype",serif;color:#fff1d2;margin:4px 0 6px}
h2{font:600 19px Georgia,"Palatino Linotype",serif;color:#fff1d2;margin:0 0 12px}
.eyebrow{font:700 11px Consolas,monospace;letter-spacing:.18em;color:#e9c77a}
.card{background:#211913;border:2px solid #c59a47;box-shadow:0 0 0 2px #000;padding:22px;margin:22px 0}
.narrow{max-width:420px;margin:10vh auto}
label{display:block;font-size:13px;color:#9b9288;margin:12px 0 4px}
input[type=text],input[type=password]{width:100%;padding:10px 12px;background:#0b0806;color:#fff1d2;
 border:2px solid #c59a47;outline:2px solid #000;font:16px Consolas,monospace}
input:focus{border-color:#ffd977}
button{cursor:pointer;background:#2b211c;color:#fff1d2;border:2px solid #c59a47;outline:2px solid #000;
 padding:8px 16px;font:600 14px "Segoe UI",sans-serif;margin-top:14px}
button:hover{background:#4d3021;border-color:#ffd977}
button.small{padding:3px 10px;margin:0;font-size:13px}
button.danger{border-color:#a8503e}button.danger:hover{background:#5a2219;border-color:#f0907c}
.row{display:flex;gap:10px;align-items:flex-end}.row>div{flex:1}.row button{margin:0}
table{width:100%;border-collapse:collapse;font-size:14px}
th{text-align:left;color:#9b9288;font-weight:600;font-size:12px;text-transform:uppercase;letter-spacing:.06em}
th,td{padding:8px 6px;border-bottom:1px solid #3b2d22}td form{display:inline}
.name{font-family:Consolas,monospace;color:#fff1d2}
.ok{color:#9bd37f}.no{color:#9b9288}.msg{padding:10px 14px;margin:16px 0;border:2px solid #9bd37f;color:#9bd37f}
.err{border-color:#f0907c;color:#f0907c}
.top{display:flex;justify-content:space-between;align-items:center}
.top form button{margin:0}.muted{color:#9b9288;font-size:13px}
a{color:#e9c77a}
"""


def esc(value):
    return html.escape(str(value), quote=True)


def page(title, body):
    return f"""<!DOCTYPE html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><meta name="referrer" content="same-origin">
<title>{esc(title)} · OalgoCraft</title><link rel="stylesheet" href="/admin.css"></head>
<body><main>{body}</main></body></html>"""


def fmt_time(t):
    return time.strftime("%Y-%m-%d %H:%M", time.localtime(t)) if t else "never"


# --------------------------------------------------------------------------------------------- HTTP

class Handler(BaseHTTPRequestHandler):
    server_version = "OalgoCraftAccess"
    sys_version = ""
    protocol_version = "HTTP/1.0"   # one request per connection, so no idle keep-alive threads

    store: Store = None
    admin_sessions = {}            # token -> {"csrf", "created", "seen"}; in memory only
    admin_lock = threading.Lock()
    secure_cookie = True

    # -- plumbing

    def log_message(self, fmt, *args):
        sys.stderr.write("%s %s %s\n" % (time.strftime("%Y-%m-%d %H:%M:%S"), self.client_address[0], fmt % args))

    def ip(self):
        return self.client_address[0]

    def send(self, status, body, content_type, extra=None):
        data = body.encode("utf-8") if isinstance(body, str) else body
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Referrer-Policy", "same-origin")  # "no-referrer" makes browsers send Origin: null on form posts
        self.send_header("X-Frame-Options", "DENY")
        self.send_header("Content-Security-Policy",
                         "default-src 'none'; style-src 'self'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'")
        if content_type.startswith("text/css"):
            self.send_header("Cache-Control", "public, max-age=86400")
        else:
            self.send_header("Cache-Control", "no-store")
        for k, v in (extra or {}).items():
            self.send_header(k, v)
        self.end_headers()
        if self.command != "HEAD":
            self.wfile.write(data)

    def json(self, status, obj):
        self.send(status, json.dumps(obj), "application/json; charset=utf-8")

    def html(self, body, status=200, extra=None):
        self.send(status, body, "text/html; charset=utf-8", extra)

    def redirect(self, where, extra=None):
        headers = {"Location": where}
        headers.update(extra or {})
        self.send(303, "", "text/plain", headers)

    def read_body(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            return None
        if length < 0 or length > MAX_BODY:
            return None
        return self.rfile.read(length) if length else b""

    def json_body(self):
        raw = self.read_body()
        if raw is None:
            return None
        try:
            obj = json.loads(raw.decode("utf-8") or "{}")
        except (ValueError, UnicodeDecodeError):
            return None
        return obj if isinstance(obj, dict) else None

    def form_body(self):
        raw = self.read_body()
        if raw is None:
            return None
        try:
            parsed = parse_qs(raw.decode("utf-8"), keep_blank_values=True, max_num_fields=20)
        except (ValueError, UnicodeDecodeError):
            return None
        return {k: v[0] for k, v in parsed.items()}

    # -- routing

    def do_GET(self):
        self.route("GET")

    def do_HEAD(self):
        self.route("GET")

    def do_POST(self):
        self.route("POST")

    def route(self, method):
        if API_IP.blocked(self.ip()):
            return self.json(429, {"error": "Too many requests. Wait a minute and try again."})
        API_IP.hit(self.ip())
        path = self.path.split("?", 1)[0]
        routes = {
            ("POST", "/api/register"): self.api_register,
            ("POST", "/api/login"): self.api_login,
            ("GET", "/api/me"): self.api_me,
            ("POST", "/api/logout"): self.api_logout,
            ("GET", "/"): lambda: self.redirect("/admin"),
            ("GET", "/admin.css"): lambda: self.send(200, CSS, "text/css; charset=utf-8"),
            ("GET", "/admin"): self.admin_home,
            ("GET", "/admin/login"): self.admin_login_page,
            ("POST", "/admin/login"): self.admin_login,
            ("POST", "/admin/logout"): self.admin_logout,
            ("GET", "/admin/credentials"): self.admin_credentials_page,
            ("POST", "/admin/credentials"): self.admin_credentials,
            ("POST", "/admin/whitelist/add"): self.admin_whitelist_add,
            ("POST", "/admin/whitelist/remove"): self.admin_whitelist_remove,
            ("POST", "/admin/account/delete"): self.admin_account_delete,
        }
        handler = routes.get((method, path))
        if handler is None:
            if path.startswith("/api/"):
                return self.json(404, {"error": "Not found."})
            return self.html(page("Not found", "<h1>Not found</h1>"), 404)
        try:
            handler()
        except Exception as e:  # never leak details to the client
            self.log_message("error in %s: %r", path, e)
            try:
                self.json(500, {"error": "Server error."}) if path.startswith("/api/") else \
                    self.html(page("Error", "<h1>Something went wrong</h1>"), 500)
            except Exception:
                pass

    # --------------------------------------------------------------------- launcher API

    def bearer(self):
        auth = self.headers.get("Authorization", "")
        return auth[7:].strip() if auth.startswith("Bearer ") else None

    def access_reply(self, user_key, token=None):
        user = self.store.data["users"][user_key]
        reply = {"user": user["name"], "access": self.store.is_whitelisted(user_key)}
        if token:
            reply["token"] = token
        return reply

    def api_register(self):
        body = self.json_body()
        if body is None:
            return self.json(400, {"error": "Bad request."})
        name, password = body.get("username"), body.get("password")
        if not isinstance(name, str) or not USERNAME_RE.match(name):
            return self.json(400, {"error": "Use 3 to 16 letters, numbers or underscores for the username."})
        if not valid_password(password, PLAYER_PASSWORD_MIN):
            return self.json(400, {"error": f"Use a password of {PLAYER_PASSWORD_MIN} to {PASSWORD_MAX} characters."})
        if REGISTER_IP.blocked(self.ip()):
            return self.json(429, {"error": "Too many new accounts from your connection. Try again in an hour."})
        record = hash_password(password)  # slow part outside the lock
        key = name.lower()
        with self.store.lock:
            users = self.store.data["users"]
            if key in users:
                return self.json(409, {"error": "That username is taken. Pick another, or log in."})
            if len(users) >= MAX_ACCOUNTS:
                return self.json(503, {"error": "Registration is closed right now."})
            REGISTER_IP.hit(self.ip())
            users[key] = {"name": name, "created": now(), "seen": now(), **record}
            token = self.store.new_session(key)
            self.store.save()
            reply = self.access_reply(key, token)
        self.log_message("registered %s", name)
        self.json(200, reply)

    def api_login(self):
        body = self.json_body()
        if body is None:
            return self.json(400, {"error": "Bad request."})
        name, password = body.get("username"), body.get("password")
        if not isinstance(name, str) or not isinstance(password, str) or len(password) > PASSWORD_MAX or len(name) > 32:
            return self.json(400, {"error": "Enter your username and password."})
        key = name.lower()
        if LOGIN_FAIL_IP.blocked(self.ip()) or LOGIN_FAIL_USER.blocked(key):
            return self.json(429, {"error": "Too many wrong passwords. Wait 15 minutes and try again."})
        with self.store.lock:
            user = self.store.data["users"].get(key)
            record = dict(user) if user else None
        password_ok = check_password(password, record or _DUMMY)  # same cost whether or not the name exists
        if record is None or not password_ok:
            LOGIN_FAIL_IP.hit(self.ip())
            LOGIN_FAIL_USER.hit(key)
            return self.json(401, {"error": "Wrong username or password."})
        LOGIN_FAIL_USER.clear(key)
        with self.store.lock:
            if key not in self.store.data["users"]:
                return self.json(401, {"error": "Wrong username or password."})
            self.store.prune_sessions()
            token = self.store.new_session(key)
            self.store.data["users"][key]["seen"] = now()
            self.store.save()
            reply = self.access_reply(key, token)
        self.json(200, reply)

    def api_me(self):
        with self.store.lock:
            key = self.store.session_user(self.bearer())
            if key is None:
                return self.json(401, {"error": "Your login has expired. Log in again."})
            user = self.store.data["users"][key]
            if now() - user.get("seen", 0) > LAST_SEEN_STEP:
                user["seen"] = now()
                self.store.save()
            reply = self.access_reply(key)
        self.json(200, reply)

    def api_logout(self):
        token = self.bearer()
        with self.store.lock:
            if token and self.store.data["sessions"].pop(token_key(token), None):
                self.store.save()
        self.json(200, {"ok": True})

    # --------------------------------------------------------------------- admin session

    def cookie(self, name):
        for part in self.headers.get("Cookie", "").split(";"):
            k, _, v = part.strip().partition("=")
            if k == name:
                return v
        return None

    def cookie_header(self, value, max_age):
        flags = "; Secure" if self.secure_cookie else ""
        return f"oa_admin={value}; Path=/; HttpOnly; SameSite=Strict; Max-Age={max_age}{flags}"

    def admin_session(self):
        token = self.cookie("oa_admin")
        if not token:
            return None
        with self.admin_lock:
            s = self.admin_sessions.get(token)
            t = time.monotonic()
            if s and (t - s["seen"] > ADMIN_SESSION_IDLE or t - s["created"] > ADMIN_SESSION_MAX):
                del self.admin_sessions[token]
                s = None
            if s:
                s["seen"] = t
            return s

    def require_admin(self, allow_must_change=False):
        """The admin session, or None after answering (redirect to login, or to the forced credential change)."""
        s = self.admin_session()
        if s is None:
            self.redirect("/admin/login")
            return None
        with self.store.lock:
            must_change = self.store.data["admin"].get("must_change")
        if must_change and not allow_must_change:
            self.redirect("/admin/credentials")
            return None
        return s

    def admin_form(self, s):
        """The posted form, or None after answering when the CSRF token or Origin is wrong."""
        form = self.form_body()
        origin = self.headers.get("Origin")
        host = self.headers.get("Host", "")
        bad_origin = origin is not None and origin.split("://", 1)[-1] != host
        if form is None or bad_origin or not hmac.compare_digest(form.get("csrf", ""), s["csrf"]):
            self.html(page("Expired", "<h1>That form expired</h1><p><a href='/admin'>Back to the panel</a></p>"), 400)
            return None
        return form

    def csrf_field(self, s):
        return f'<input type="hidden" name="csrf" value="{esc(s["csrf"])}">'

    # --------------------------------------------------------------------- admin pages

    def admin_login_page(self, error=None, status=200):
        err = f'<div class="msg err">{esc(error)}</div>' if error else ""
        self.html(page("Admin login", f"""
<div class="card narrow"><div class="eyebrow">OALGOCRAFT · ADMIN</div><h1>Sign in</h1>{err}
<form method="post" action="/admin/login">
<label for="u">Admin username</label><input id="u" type="text" name="username" autocomplete="username" maxlength="32" autofocus required>
<label for="p">Password</label><input id="p" type="password" name="password" autocomplete="current-password" maxlength="128" required>
<button type="submit">Sign in</button></form></div>"""), status)

    def admin_login(self):
        if ADMIN_FAIL_IP.blocked(self.ip()):
            return self.admin_login_page("Too many wrong attempts. Wait 15 minutes.", 429)
        form = self.form_body() or {}
        name, password = form.get("username", ""), form.get("password", "")
        with self.store.lock:
            admin = dict(self.store.data["admin"])
        ok = len(password) <= PASSWORD_MAX and check_password(password, admin)
        ok = ok and hmac.compare_digest(name.encode(), admin["name"].encode())
        if not ok:
            ADMIN_FAIL_IP.hit(self.ip())
            self.log_message("admin login failed")
            return self.admin_login_page("Wrong username or password.", 401)
        ADMIN_FAIL_IP.clear(self.ip())
        token = secrets.token_urlsafe(32)
        with self.admin_lock:
            t = time.monotonic()
            for k in [k for k, s in self.admin_sessions.items() if t - s["seen"] > ADMIN_SESSION_IDLE]:
                del self.admin_sessions[k]
            self.admin_sessions[token] = {"csrf": secrets.token_urlsafe(24), "created": t, "seen": t}
        self.log_message("admin signed in")
        self.redirect("/admin/credentials" if admin.get("must_change") else "/admin",
                      {"Set-Cookie": self.cookie_header(token, ADMIN_SESSION_MAX)})

    def admin_logout(self):
        s = self.admin_session()
        if s and self.admin_form(s) is None:
            return
        token = self.cookie("oa_admin")
        with self.admin_lock:
            self.admin_sessions.pop(token, None)
        self.redirect("/admin/login", {"Set-Cookie": self.cookie_header("", 0)})

    def admin_credentials_page(self, error=None, status=200):
        s = self.require_admin(allow_must_change=True)
        if s is None:
            return
        with self.store.lock:
            admin = self.store.data["admin"]
            forced, current_name = admin.get("must_change"), admin["name"]
        intro = ("<p>This is the first sign-in with the one-time login. Choose your own admin username and password "
                 "now; the one-time login stops working.</p>") if forced else \
                '<p><a href="/admin">← Back to the panel</a></p>'
        err = f'<div class="msg err">{esc(error)}</div>' if error else ""
        self.html(page("Admin login", f"""
<div class="card narrow"><div class="eyebrow">OALGOCRAFT · ADMIN</div><h1>Choose your admin login</h1>{intro}{err}
<form method="post" action="/admin/credentials">{self.csrf_field(s)}
<label for="c">Current password</label><input id="c" type="password" name="current" autocomplete="current-password" maxlength="128" required>
<label for="u">New admin username</label><input id="u" type="text" name="username" value="{esc(current_name if not forced else '')}" autocomplete="username" maxlength="32" required>
<label for="p">New password (at least {ADMIN_PASSWORD_MIN} characters)</label><input id="p" type="password" name="password" autocomplete="new-password" maxlength="128" required>
<label for="p2">New password again</label><input id="p2" type="password" name="password2" autocomplete="new-password" maxlength="128" required>
<button type="submit">Save</button></form></div>"""), status)

    def admin_credentials(self):
        s = self.require_admin(allow_must_change=True)
        if s is None:
            return
        form = self.admin_form(s)
        if form is None:
            return
        with self.store.lock:
            admin = dict(self.store.data["admin"])
        name, password = form.get("username", "").strip(), form.get("password", "")
        if not check_password(form.get("current", "")[:PASSWORD_MAX], admin):
            return self.admin_credentials_page("The current password is wrong.", 400)
        if not USERNAME_RE.match(name):
            return self.admin_credentials_page("Use 3 to 16 letters, numbers or underscores for the username.", 400)
        if admin.get("must_change") and name.lower() == "admin":
            return self.admin_credentials_page("Pick a username other than “admin”.", 400)
        if not valid_password(password, ADMIN_PASSWORD_MIN):
            return self.admin_credentials_page(f"The password needs {ADMIN_PASSWORD_MIN} to {PASSWORD_MAX} characters.", 400)
        if password != form.get("password2"):
            return self.admin_credentials_page("The two new passwords are different.", 400)
        if check_password(password, admin):
            return self.admin_credentials_page("Choose a new password, not the current one.", 400)
        record = hash_password(password)
        with self.store.lock:
            self.store.data["admin"] = {"name": name, "must_change": False, **record}
            self.store.save()
        remove_first_login_file()
        # Sign every other admin session out; keep this one.
        token = self.cookie("oa_admin")
        with self.admin_lock:
            for k in [k for k in self.admin_sessions if k != token]:
                del self.admin_sessions[k]
        self.log_message("admin login changed")
        self.redirect("/admin?m=saved")

    def admin_home(self):
        s = self.require_admin()
        if s is None:
            return
        query = parse_qs(self.path.split("?", 1)[1]) if "?" in self.path else {}
        messages = {"saved": "Admin login saved.", "added": "Added to the whitelist.", "removed": "Removed from the whitelist.",
                    "deleted": "Account deleted.", "bad": "Use 3 to 16 letters, numbers or underscores.",
                    "full": "The whitelist is full.", "exists": "That name is already on the whitelist."}
        m = query.get("m", [""])[0]
        note = f'<div class="msg{" err" if m in ("bad", "full", "exists") else ""}">{esc(messages[m])}</div>' if m in messages else ""
        csrf = self.csrf_field(s)

        with self.store.lock:
            data = self.store.data
            admin_name = data["admin"]["name"]
            whitelist = sorted((k, dict(v)) for k, v in data["whitelist"].items())
            users = sorted((k, dict(v)) for k, v in data["users"].items())
            wl = set(data["whitelist"])
        accounts = dict(users)

        rows = []
        for key, entry in whitelist:
            account = accounts.get(key)
            status = (f'<span class="ok">registered {esc(fmt_time(account["created"]))}</span>' if account
                      else '<span class="no">not registered yet</span>')
            rows.append(f"""<tr><td class="name">{esc(entry["name"])}</td><td>{status}</td>
<td style="text-align:right"><form method="post" action="/admin/whitelist/remove">{csrf}
<input type="hidden" name="username" value="{esc(key)}"><button class="small danger">Remove</button></form></td></tr>""")
        wl_table = ("<table><tr><th>Name</th><th>Launcher account</th><th></th></tr>" + "".join(rows) + "</table>"
                    if rows else '<p class="muted">Nobody yet. Add a name above.</p>')

        urows = []
        for key, u in users:
            if key in wl:
                access = '<span class="ok">✔ has access</span>'
                action = f"""<form method="post" action="/admin/whitelist/remove">{csrf}
<input type="hidden" name="username" value="{esc(key)}"><button class="small">Revoke</button></form>"""
            else:
                access = '<span class="no">no access</span>'
                action = f"""<form method="post" action="/admin/whitelist/add">{csrf}
<input type="hidden" name="username" value="{esc(u["name"])}"><button class="small">Grant</button></form>"""
            urows.append(f"""<tr><td class="name">{esc(u["name"])}</td><td>{access}</td>
<td class="muted">{esc(fmt_time(u.get("created")))}</td><td class="muted">{esc(fmt_time(u.get("seen")))}</td>
<td style="text-align:right;white-space:nowrap">{action}
<form method="post" action="/admin/account/delete">{csrf}<input type="hidden" name="username" value="{esc(key)}">
<button class="small danger">Delete</button></form></td></tr>""")
        users_table = ("<table><tr><th>Account</th><th>Access</th><th>Registered</th><th>Last seen</th><th></th></tr>"
                       + "".join(urows) + "</table>" if urows else '<p class="muted">No launcher accounts yet.</p>')

        self.html(page("Whitelist", f"""
<div class="top"><div><div class="eyebrow">OALGOCRAFT · ADMIN</div><h1>Player whitelist</h1></div>
<div><span class="muted">Signed in as <b>{esc(admin_name)}</b> · <a href="/admin/credentials">change login</a></span>
<form method="post" action="/admin/logout" style="display:inline">{csrf} <button class="small">Sign out</button></form></div></div>
{note}
<div class="card"><h2>Add a player</h2>
<form method="post" action="/admin/whitelist/add" class="row">{csrf}
<div><label for="n">Launcher username</label><input id="n" type="text" name="username" maxlength="16" required
 pattern="[A-Za-z0-9_]{{3,16}}" placeholder="e.g. Steve_42"></div><button type="submit">Add to whitelist</button></form>
<p class="muted">Players on this list can use the launcher. You can add a name before the player registers it.</p></div>
<div class="card"><h2>On the whitelist ({len(whitelist)})</h2>{wl_table}</div>
<div class="card"><h2>Launcher accounts ({len(users)})</h2>
<p class="muted">Anyone can register. Grant access only to accounts you recognise. If someone else took a friend's
name, delete that account so your friend can register it.</p>{users_table}</div>"""))

    def admin_whitelist_add(self):
        s = self.require_admin()
        if s is None:
            return
        form = self.admin_form(s)
        if form is None:
            return
        name = form.get("username", "").strip()
        if not USERNAME_RE.match(name):
            return self.redirect("/admin?m=bad")
        key = name.lower()
        with self.store.lock:
            wl = self.store.data["whitelist"]
            if key in wl:
                return self.redirect("/admin?m=exists")
            if len(wl) >= MAX_WHITELIST:
                return self.redirect("/admin?m=full")
            account = self.store.data["users"].get(key)
            wl[key] = {"name": account["name"] if account else name, "added": now()}
            self.store.save()
        self.log_message("whitelist add %s", key)
        self.redirect("/admin?m=added")

    def admin_whitelist_remove(self):
        s = self.require_admin()
        if s is None:
            return
        form = self.admin_form(s)
        if form is None:
            return
        key = form.get("username", "").strip().lower()
        with self.store.lock:
            if self.store.data["whitelist"].pop(key, None) is not None:
                self.store.save()
        self.log_message("whitelist remove %s", key)
        self.redirect("/admin?m=removed")

    def admin_account_delete(self):
        s = self.require_admin()
        if s is None:
            return
        form = self.admin_form(s)
        if form is None:
            return
        key = form.get("username", "").strip().lower()
        with self.store.lock:
            if self.store.data["users"].pop(key, None) is not None:
                self.store.drop_sessions(key)
                self.store.save()
        self.log_message("account delete %s", key)
        self.redirect("/admin?m=deleted")


# --------------------------------------------------------------------------------------------- server

class Server(ThreadingMixIn, HTTPServer):
    """A thread per connection, at most MAX_CONCURRENT at once, with TLS done in the worker thread
    so a slow handshake never holds up the accept loop."""

    daemon_threads = True
    allow_reuse_address = True
    request_queue_size = 32

    def __init__(self, address, handler, cert=None, key=None):
        self.cert, self.key = cert, key
        self.tls_context, self.tls_stamp, self.tls_checked = None, None, 0.0
        self.tls_lock = threading.Lock()
        if cert:
            self.tls()
        self.slots = threading.BoundedSemaphore(MAX_CONCURRENT)
        self.per_ip = {}
        self.per_ip_lock = threading.Lock()
        super().__init__(address, handler)

    def _leave(self, ip):
        with self.per_ip_lock:
            n = self.per_ip.get(ip, 1) - 1
            if n <= 0:
                self.per_ip.pop(ip, None)
            else:
                self.per_ip[ip] = n
        self.slots.release()

    def process_request(self, request, client_address):
        ip = client_address[0]
        with self.per_ip_lock:
            busy = self.per_ip.get(ip, 0) >= MAX_PER_IP
            if not busy:
                busy = not self.slots.acquire(blocking=False)
            if not busy:
                self.per_ip[ip] = self.per_ip.get(ip, 0) + 1
        if busy:
            self.shutdown_request(request)
            return
        try:
            super().process_request(request, client_address)
        except Exception:
            self._leave(ip)
            raise

    def process_request_thread(self, request, client_address):
        try:
            super().process_request_thread(request, client_address)
        finally:
            self._leave(client_address[0])

    def tls(self):
        """The TLS context, rebuilt when the certificate files change (Let's Encrypt renewals need no restart)."""
        with self.tls_lock:
            t = time.monotonic()
            if self.tls_context is not None and t - self.tls_checked < 60:
                return self.tls_context
            self.tls_checked = t
            try:
                stamp = (os.stat(self.cert).st_mtime_ns, os.stat(self.key).st_mtime_ns)
            except OSError:
                return self.tls_context
            if stamp != self.tls_stamp:
                ctx = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
                ctx.minimum_version = ssl.TLSVersion.TLSv1_2
                try:
                    ctx.load_cert_chain(self.cert, self.key)
                except (ssl.SSLError, OSError) as e:
                    if self.tls_context is None:
                        raise
                    sys.stderr.write("could not reload the certificate, keeping the old one: %r\n" % e)
                    return self.tls_context
                if self.tls_context is not None:
                    sys.stderr.write("certificate reloaded\n")
                self.tls_context, self.tls_stamp = ctx, stamp
            return self.tls_context

    def finish_request(self, request, client_address):
        request.settimeout(SOCKET_TIMEOUT)
        if self.cert:
            try:
                request = self.tls().wrap_socket(request, server_side=True)
            except (ssl.SSLError, OSError):
                return
        try:
            self.RequestHandlerClass(request, client_address, self)
        finally:
            if self.cert:
                try:
                    request.close()
                except OSError:
                    pass

    def handle_error(self, request, client_address):
        pass  # broken connections and timeouts are normal on the internet


HERE = os.path.dirname(os.path.abspath(__file__))
FIRST_LOGIN_FILE = None


def remove_first_login_file():
    if FIRST_LOGIN_FILE and os.path.exists(FIRST_LOGIN_FILE):
        try:
            os.remove(FIRST_LOGIN_FILE)
        except OSError:
            pass


def ensure_certificate(cert, key):
    if os.path.exists(cert) and os.path.exists(key):
        return
    print("Making a self-signed TLS certificate (10 years) with openssl...")
    try:
        subprocess.run(["openssl", "req", "-x509", "-newkey", "ec", "-pkeyopt", "ec_paramgen_curve:prime256v1",
                        "-nodes", "-keyout", key, "-out", cert, "-days", "3650", "-subj", "/CN=oalgocraft-access"],
                       check=True, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
    except (OSError, subprocess.CalledProcessError) as e:
        sys.exit("Could not make a certificate: openssl is missing or failed (%s).\n"
                 "Install openssl, or pass --cert and --key for a certificate you have." % e)
    try:
        os.chmod(key, 0o600)
    except OSError:
        pass


def fingerprint(cert):
    with open(cert, "r", encoding="ascii") as f:
        text = f.read()
    end = "-----END CERTIFICATE-----"
    first = text[text.index("-----BEGIN CERTIFICATE-----"):text.index(end) + len(end)]  # the server's own, not the chain
    der = ssl.PEM_cert_to_DER_cert(first)
    return hashlib.sha256(der).hexdigest().upper()


def main():
    global FIRST_LOGIN_FILE
    parser = argparse.ArgumentParser(description="OalgoCraft access server (launcher whitelist + admin panel).")
    parser.add_argument("--host", default="0.0.0.0")
    parser.add_argument("--port", type=int, default=6767)
    parser.add_argument("--data", default=os.path.join(HERE, "data"), help="folder for the data file and certificate")
    parser.add_argument("--cert", help="TLS certificate (PEM). Default: data/cert.pem, made on first start")
    parser.add_argument("--key", help="TLS private key (PEM). Default: data/key.pem")
    parser.add_argument("--insecure-http", action="store_true",
                        help="plain HTTP, for testing on this computer only: passwords travel unencrypted")
    parser.add_argument("--reset-admin", action="store_true", help="make a new one-time admin login, then start")
    args = parser.parse_args()

    os.makedirs(args.data, exist_ok=True)
    try:
        os.chmod(args.data, 0o700)
    except OSError:
        pass
    store = Store(os.path.join(args.data, "access.json"))
    FIRST_LOGIN_FILE = os.path.join(args.data, "first-login.txt")

    if store.data["admin"] is None or args.reset_admin:
        name, password = store.reset_admin()
        with open(FIRST_LOGIN_FILE, "w", encoding="utf-8") as f:
            f.write(f"One-time admin login for the OalgoCraft panel (you choose your own at first sign-in):\n"
                    f"  username: {name}\n  password: {password}\n")
        try:
            os.chmod(FIRST_LOGIN_FILE, 0o600)
        except OSError:
            pass
        print("=" * 64)
        print(" One-time admin login (also saved in %s):" % FIRST_LOGIN_FILE)
        print("   username: %s" % name)
        print("   password: %s" % password)
        print(" Sign in at /admin and choose your own login straight away.")
        print("=" * 64)

    with store.lock:
        store.prune_sessions()
        store.save()

    cert = key = None
    if not args.insecure_http:
        cert = args.cert or os.path.join(args.data, "cert.pem")
        key = args.key or os.path.join(args.data, "key.pem")
        if not args.cert:
            ensure_certificate(cert, key)
        print("Certificate SHA-256: %s" % fingerprint(cert))
        print("(only needed in the launcher for a self-signed certificate; a Let's Encrypt one needs nothing)")
    else:
        print("WARNING: plain HTTP. Use this only for testing on this computer.")

    Handler.store = store
    Handler.secure_cookie = cert is not None
    threading.stack_size(512 * 1024)
    server = Server((args.host, args.port), Handler, cert, key)
    scheme = "https" if cert else "http"
    print("OalgoCraft access server %s on %s://%s:%d  (admin panel: /admin)" % (VERSION, scheme, args.host, args.port))
    sys.stdout.flush()
    try:
        server.serve_forever(poll_interval=1.0)
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
