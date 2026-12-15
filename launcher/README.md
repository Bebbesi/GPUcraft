# OalgoCraft Launcher

This Windows launcher starts the prepared Minecraft **26.4 / NeoForge 26.4.0.32-beta** client in `../_client`. It uses the modpack files already in this project; it does not download the pack.

## Start it

Run `Start OalgoCraft Launcher.bat` from the project folder. If a compiled launcher is present, the batch file opens it. Otherwise it builds and runs the WPF app with the .NET 8 SDK. The compiled launcher needs the .NET 8 Desktop Runtime.

The computer needs Java 25 to run Minecraft 26.4. The launcher adds `-XX:+UseCompactObjectHeaders`, which keeps about 0.5 GB less in memory; it reads the version from the `release` file of the Java it starts (`JAVA_HOME` first, then `PATH`), or asks that Java when the file is missing. Microsoft login also needs an internet connection. The launcher shows a one-time code; **Open sign-in page** copies it and opens microsoft.com/link, where you enter it and sign in. Passwords are entered only on Microsoft's page. The saved refresh token is protected with Windows DPAPI for the signed-in Windows user.

Sign-in uses the Minecraft Java title client on Microsoft's consumer endpoints (`login.live.com/oauth20_connect.srf`, scope `service::user.auth.xboxlive.com::MBI_SSL`), so the Xbox Live ticket is sent with the `t=` prefix.

The launcher starts Minecraft with `-Xms1G` and the `-Xmx` chosen on the memory slider (8 GB by default). 8 GB is enough to join a server; singleplayer needs 10 GB ([INSTALL.md](../documentation/INSTALL.md)). Minecraft uses about 2 GB of RAM more than the heap.

## Access (whitelist)

The launcher opens only for an **OalgoCraft account on the whitelist**. At start it asks for a username and password
(**Log in**, or **Create an account**; no email). It then asks the OalgoCraft access server
(`https://access.setupr.xyz:6767`, see [whitelistserver/README.md](../whitelistserver/README.md)) whether that account
is on the list:

* on the list: the normal launcher opens;
* not on the list: it stays locked and says *You don't have access to this modpack yet*. **Check again** asks the
  server again without a restart;
* server unreachable: it stays locked, with **Try again**.

The server is asked again before **Play** and **Repair files**, so a player you remove is locked out straight away.
The login token is kept with Windows DPAPI in `%APPDATA%\OalgoCraftLauncher\access.json`; **Log out** (bottom right)
removes it. Debug builds can point at a test server with the `OALGOCRAFT_ACCESS_URL` environment variable; release
builds always use the real server.

## Accounts

The launcher stores one active account. Sign out before choosing another account. Offline login creates a local player name and works in singleplayer or on servers configured for offline accounts. It does not authenticate ownership or allow access to online-mode servers.

## Pack files

The launcher points Minecraft at `_client/game`; that client already contains 413 mod jars and links its `config`, `defaultconfigs`, and `kubejs` folders to the project. **Repair** restores missing or size-mismatched mod jars from the local `mods` folder and checks the installed client. **Files** opens the game directory.

## Future pack downloads

The launcher is currently wired to the local client folders. A future release can replace the fixed local paths with a versioned GitHub download and update flow.
