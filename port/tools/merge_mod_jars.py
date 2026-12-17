#!/usr/bin/env python3
"""Category JAR merger for NeoForge 26.4 mod jars (Python stdlib only, UTF-8).

Merges multiple NeoForge 26.4 mod jars belonging to the same category into a
single bundle jar while preserving mod metadata and detecting collisions:

- Merges all META-INF/neoforge.mods.toml entries ([[mods]], [[mixins]],
  [[dependencies.<modId>]], [[accessTransformers]], and other tables).
- Concatenates and deduplicates META-INF/services/* and
  META-INF/accesstransformer.cfg.
- Strips JAR signature files (META-INF/*.SF, *.RSA, *.DSA, *.EC) and per-entry
  manifest digests.
- Merges NeoForge Jar-in-Jar metadata (META-INF/jarjar/metadata.json) and
  deduplicates identical nested jars.
- Merges colliding Minecraft/NeoForge JSON resources:
    - data/*/tags/**/*.json       ("values" list union)
    - assets/*/atlases/*.json     ("sources" list union)
    - data/*/data_maps/**/*.json  ("values" dict merge)
    - META-INF/enumextensions.json ("entries" list union)
- Detects split packages and non-identical class/resource collisions.
- Supports --store-classes to store .class entries with ZIP_STORED for faster
  classloading (zero inflate overhead) vs default ZIP_DEFLATED.

Usage:
    python port/tools/merge_mod_jars.py --out bundle.jar [--store-classes] jar1.jar jar2.jar ...
"""

import argparse
import hashlib
import json
import os
import sys
import time
import tomllib
import zipfile


SIGNATURE_EXTS = (".SF", ".RSA", ".DSA", ".EC")
SKIPPED_META_NAMES = {
    "pack.mcmeta",
    "fabric.mod.json",
    "quilt.mod.json",
    "META-INF/mods.toml",
}


def is_signature_file(name):
    if not name.startswith("META-INF/"):
        return False
    upper = name.upper()
    return any(upper.endswith(ext) for ext in SIGNATURE_EXTS)


def is_tag_json(name):
    parts = name.split("/")
    return len(parts) >= 4 and parts[0] == "data" and parts[2] == "tags" and name.endswith(".json")


def is_atlas_json(name):
    parts = name.split("/")
    return len(parts) == 4 and parts[0] == "assets" and parts[2] == "atlases" and name.endswith(".json")


def is_datamap_json(name):
    parts = name.split("/")
    return len(parts) >= 4 and parts[0] == "data" and parts[2] == "data_maps" and name.endswith(".json")


def is_skipped_metadata(name):
    if name in SKIPPED_META_NAMES:
        return True
    base = os.path.basename(name).upper()
    return "/" not in name and (base == "LICENSE" or base.startswith("LICENSE.") or base.startswith("LICENSE-"))


# --- TOML serializer (stdlib only, tailored for neoforge.mods.toml) ---

def toml_escape_string(value):
    out = []
    for ch in value:
        if ch == "\\":
            out.append("\\\\")
        elif ch == '"':
            out.append('\\"')
        elif ch == "\b":
            out.append("\\b")
        elif ch == "\t":
            out.append("\\t")
        elif ch == "\n":
            out.append("\\n")
        elif ch == "\f":
            out.append("\\f")
        elif ch == "\r":
            out.append("\\r")
        elif ord(ch) < 0x20:
            out.append(f"\\u{ord(ch):04x}")
        else:
            out.append(ch)
    return '"' + "".join(out) + '"'


def toml_format_key(key):
    if key and all(ch.isalnum() or ch in ("_", "-") for ch in key):
        return key
    return toml_escape_string(key)


def toml_format_value(value):
    if isinstance(value, bool):
        return "true" if value else "false"
    if isinstance(value, int):
        return str(value)
    if isinstance(value, float):
        return repr(value)
    if isinstance(value, str):
        if "\n" in value and '"""' not in value and not value.endswith('"'):
            escaped = value.replace("\\", "\\\\")
            return '"""\n' + escaped + '"""'
        return toml_escape_string(value)
    if isinstance(value, list):
        items = ", ".join(toml_format_value(v) for v in value)
        return "[" + items + "]"
    if isinstance(value, dict):
        pairs = ", ".join(f"{toml_format_key(k)} = {toml_format_value(v)}" for k, v in value.items())
        return "{ " + pairs + " }"
    return toml_escape_string(str(value))


def is_array_of_tables(value):
    return isinstance(value, list) and len(value) > 0 and all(isinstance(v, dict) for v in value)


def dump_toml_table(lines, data, prefix=None):
    scalars = []
    subtables = []
    array_tables = []
    for k, v in data.items():
        if isinstance(v, dict):
            subtables.append((k, v))
        elif is_array_of_tables(v):
            array_tables.append((k, v))
        else:
            scalars.append((k, v))

    if prefix is not None:
        lines.append(f"[{prefix}]")
    for k, v in scalars:
        lines.append(f"{toml_format_key(k)} = {toml_format_value(v)}")
    if prefix is not None or scalars:
        lines.append("")

    for k, v in array_tables:
        header = f"{prefix}.{toml_format_key(k)}" if prefix else toml_format_key(k)
        for item in v:
            lines.append(f"[[{header}]]")
            nested_tables = []
            nested_arrays = []
            for ik, iv in item.items():
                if isinstance(iv, dict):
                    nested_tables.append((ik, iv))
                elif is_array_of_tables(iv):
                    nested_arrays.append((ik, iv))
                else:
                    lines.append(f"{toml_format_key(ik)} = {toml_format_value(iv)}")
            lines.append("")
            for nk, nv in nested_tables:
                dump_toml_table(lines, nv, f"{header}.{toml_format_key(nk)}")
            for nk, nv in nested_arrays:
                dump_toml_table(lines, {nk: nv}, header)

    for k, v in subtables:
        header = f"{prefix}.{toml_format_key(k)}" if prefix else toml_format_key(k)
        # If every value inside this subtable is an array of tables (e.g. dependencies.<modId>),
        # emit [[dependencies.<modId>]] directly without an empty [dependencies] header.
        if v and all(is_array_of_tables(sv) for sv in v.values()):
            for sk, sv in v.items():
                sub_header = f"{header}.{toml_format_key(sk)}"
                for item in sv:
                    lines.append(f"[[{sub_header}]]")
                    for ik, iv in item.items():
                        lines.append(f"{toml_format_key(ik)} = {toml_format_value(iv)}")
                    lines.append("")
        else:
            dump_toml_table(lines, v, header)


def serialize_toml(data):
    lines = []
    dump_toml_table(lines, data)
    return "\n".join(lines).rstrip() + "\n"


# --- Metadata & Resource Mergers ---

def merge_neoforge_toml(toml_docs, has_merged_at):
    merged = {}
    mods = []
    seen_mod_ids = set()
    mixins = []
    seen_mixins = set()
    access_transformers = []
    seen_ats = set()
    dependencies = {}
    extra_tables = {}

    scalar_keys_order = [
        "modLoader",
        "loaderVersion",
        "license",
        "licenseURL",
        "issueTrackerURL",
        "showAsResourcePack",
        "showAsDataPack",
        "clientSideOnly",
    ]
    all_scalars = {}

    for jar_name, raw in toml_docs:
        doc = tomllib.loads(raw.decode("utf-8-sig"))
        for k, v in doc.items():
            if k == "mods" and isinstance(v, list):
                for entry in v:
                    mod_id = entry.get("modId")
                    if mod_id in seen_mod_ids:
                        raise ValueError(f"Duplicate modId '{mod_id}' in {jar_name}")
                    seen_mod_ids.add(mod_id)
                    mods.append(entry)
            elif k == "mixins" and isinstance(v, list):
                for entry in v:
                    cfg = entry.get("config")
                    if cfg not in seen_mixins:
                        seen_mixins.add(cfg)
                        mixins.append(entry)
            elif k == "accessTransformers" and isinstance(v, list):
                for entry in v:
                    f = entry.get("file")
                    if f not in seen_ats:
                        seen_ats.add(f)
                        access_transformers.append(entry)
            elif k == "dependencies" and isinstance(v, dict):
                for mod_id, dep_list in v.items():
                    target = dependencies.setdefault(mod_id, [])
                    for dep in dep_list:
                        if dep not in target:
                            target.append(dep)
            elif isinstance(v, (dict, list)):
                if k not in extra_tables:
                    extra_tables[k] = v
                elif isinstance(v, list) and isinstance(extra_tables[k], list):
                    for item in v:
                        if item not in extra_tables[k]:
                            extra_tables[k].append(item)
                elif isinstance(v, dict) and isinstance(extra_tables[k], dict):
                    for sk, sv in v.items():
                        extra_tables[k].setdefault(sk, sv)
            else:
                if k not in all_scalars:
                    all_scalars[k] = v

    for k in scalar_keys_order:
        if k in all_scalars:
            merged[k] = all_scalars.pop(k)
    for k, v in all_scalars.items():
        merged[k] = v

    if has_merged_at and "META-INF/accesstransformer.cfg" not in seen_ats:
        access_transformers.append({"file": "META-INF/accesstransformer.cfg"})
    if access_transformers:
        merged["accessTransformers"] = access_transformers
    if mixins:
        merged["mixins"] = mixins
    if mods:
        merged["mods"] = mods
    if dependencies:
        merged["dependencies"] = dependencies
    for k, v in extra_tables.items():
        merged[k] = v

    text = serialize_toml(merged)
    # Validate round-trip TOML before returning
    tomllib.loads(text)
    return text.encode("utf-8"), sorted(m for m in seen_mod_ids if m)


def merge_services(chunks):
    lines = []
    seen = set()
    for _jar_name, raw in chunks:
        for line in raw.decode("utf-8-sig").splitlines():
            stripped = line.strip()
            if not stripped or stripped.startswith("#"):
                continue
            if stripped not in seen:
                seen.add(stripped)
                lines.append(stripped)
    return ("\n".join(lines) + "\n").encode("utf-8")


def merge_accesstransformers(chunks):
    lines = []
    seen = set()
    for jar_name, raw in chunks:
        jar_lines = []
        for line in raw.decode("utf-8-sig").splitlines():
            stripped = line.strip()
            if not stripped or stripped.startswith("#"):
                continue
            if stripped not in seen:
                seen.add(stripped)
                jar_lines.append(stripped)
        if jar_lines:
            lines.append(f"# From {jar_name}")
            lines.extend(jar_lines)
    return ("\n".join(lines) + "\n").encode("utf-8"), len(seen)


def merge_manifest(manifests, bundle_name):
    header_order = []
    headers = {}
    skip_keys = {"SHA-256-Digest", "SHA-1-Digest", "MD5-Digest", "Name"}

    for _jar_name, raw in manifests:
        text = raw.decode("utf-8-sig", errors="replace")
        # Stop at the first blank line to discard per-entry signature sections
        main_section = text.replace("\r\n", "\n").split("\n\n", 1)[0]
        unfolded = []
        for line in main_section.splitlines():
            if line.startswith(" ") and unfolded:
                unfolded[-1] += line[1:]
            else:
                unfolded.append(line)
        for line in unfolded:
            if ":" not in line:
                continue
            key, val = line.split(":", 1)
            key = key.strip()
            val = val.strip()
            if not key or key in skip_keys:
                continue
            if key == "Automatic-Module-Name":
                continue
            if key not in headers:
                headers[key] = val
                header_order.append(key)

    if "Manifest-Version" not in headers:
        headers["Manifest-Version"] = "1.0"
        header_order.insert(0, "Manifest-Version")
    headers["X-Merged-By"] = "merge_mod_jars.py"
    if "X-Merged-By" not in header_order:
        header_order.append("X-Merged-By")
    headers["Implementation-Title"] = bundle_name
    if "Implementation-Title" not in header_order:
        header_order.append("Implementation-Title")

    out_lines = [f"{k}: {headers[k]}" for k in header_order]
    return ("\r\n".join(out_lines) + "\r\n").encode("utf-8")


def canonical_json_key(value):
    return json.dumps(value, sort_keys=True, separators=(",", ":"))


def merge_tag_json(chunks, warnings, path):
    merged_values = []
    seen = set()
    replace = False
    for jar_name, raw in chunks:
        obj = json.loads(raw.decode("utf-8-sig"))
        if obj.get("replace"):
            replace = True
            warnings.append(f"tag {path} has replace=true in {jar_name}")
        for v in obj.get("values", []):
            key = canonical_json_key(v)
            if key not in seen:
                seen.add(key)
                merged_values.append(v)
    result = {}
    if replace:
        result["replace"] = True
    result["values"] = merged_values
    return (json.dumps(result, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def merge_atlas_json(chunks):
    merged_sources = []
    seen = set()
    for _jar_name, raw in chunks:
        obj = json.loads(raw.decode("utf-8-sig"))
        for src in obj.get("sources", []):
            key = canonical_json_key(src)
            if key not in seen:
                seen.add(key)
                merged_sources.append(src)
    return (json.dumps({"sources": merged_sources}, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def merge_datamap_value(existing, incoming, warnings, path, key):
    if existing == incoming:
        return existing
    if isinstance(existing, list) and isinstance(incoming, list):
        out = list(existing)
        seen = {canonical_json_key(v) for v in out}
        for v in incoming:
            ck = canonical_json_key(v)
            if ck not in seen:
                seen.add(ck)
                out.append(v)
        return out
    if isinstance(existing, list) and not isinstance(incoming, dict):
        out = list(existing)
        ck = canonical_json_key(incoming)
        if ck not in {canonical_json_key(v) for v in out}:
            out.append(incoming)
        return out
    if isinstance(incoming, list) and not isinstance(existing, dict):
        out = [existing]
        seen = {canonical_json_key(existing)}
        for v in incoming:
            ck = canonical_json_key(v)
            if ck not in seen:
                seen.add(ck)
                out.append(v)
        return out
    if isinstance(existing, dict) and isinstance(incoming, dict):
        out = dict(existing)
        for sk, sv in incoming.items():
            if sk in out:
                out[sk] = merge_datamap_value(out[sk], sv, warnings, path, f"{key}.{sk}")
            else:
                out[sk] = sv
        return out
    warnings.append(f"data_map {path} conflict on key '{key}' (kept first)")
    return existing


def merge_datamap_json(chunks, warnings, path):
    merged_values = {}
    replace = False
    for jar_name, raw in chunks:
        obj = json.loads(raw.decode("utf-8-sig"))
        if obj.get("replace"):
            replace = True
            warnings.append(f"data_map {path} has replace=true in {jar_name}")
        for k, v in obj.get("values", {}).items():
            if k in merged_values:
                merged_values[k] = merge_datamap_value(merged_values[k], v, warnings, path, k)
            else:
                merged_values[k] = v
    result = {}
    if replace:
        result["replace"] = True
    result["values"] = merged_values
    return (json.dumps(result, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def merge_enum_extensions(chunks):
    entries = []
    seen = set()
    for _jar_name, raw in chunks:
        obj = json.loads(raw.decode("utf-8-sig"))
        for entry in obj.get("entries", []):
            key = canonical_json_key(entry)
            if key not in seen:
                seen.add(key)
                entries.append(entry)
    return (json.dumps({"entries": entries}, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def merge_jarjar_metadata(chunks, warnings):
    jars = []
    seen_coords = {}
    for jar_name, raw in chunks:
        obj = json.loads(raw.decode("utf-8-sig"))
        for entry in obj.get("jars", []):
            ident = entry.get("identifier", {})
            coord = f"{ident.get('group', '')}:{ident.get('artifact', '')}"
            if coord in seen_coords:
                if seen_coords[coord] != entry.get("path"):
                    warnings.append(f"jarjar coordinate {coord} differs in {jar_name} (kept first)")
                continue
            seen_coords[coord] = entry.get("path")
            jars.append(entry)
    return (json.dumps({"jars": jars}, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def merge_jars(jar_paths, out_path, store_classes=False, allow_split_packages=False,
               strict_collisions=False, merge_json=True):
    t0 = time.perf_counter()
    warnings = []
    input_total_bytes = sum(os.path.getsize(p) for p in jar_paths)

    pkg_owner = {}
    split_packages = set()

    entries = {}          # path -> (jar_name, bytes)
    toml_docs = []        # [(jar_name, bytes)]
    manifests = []        # [(jar_name, bytes)]
    at_chunks = []        # [(jar_name, bytes)]
    services = {}         # path -> [(jar_name, bytes)]
    jarjar_meta = []      # [(jar_name, bytes)]
    enum_ext_chunks = []  # [(jar_name, bytes)]
    json_collisions = {}  # path -> [(jar_name, bytes)]

    stripped_signatures = 0
    dedup_identical = 0
    skipped_meta = 0
    class_collisions = []
    resource_collisions = []
    class_count = 0

    for jar_path in jar_paths:
        jar_name = os.path.basename(jar_path)
        with zipfile.ZipFile(jar_path, "r") as zf:
            for info in zf.infolist():
                name = info.filename
                if name.endswith("/"):
                    continue
                if is_signature_file(name):
                    stripped_signatures += 1
                    continue
                data = zf.read(name)

                if name == "META-INF/neoforge.mods.toml":
                    toml_docs.append((jar_name, data))
                    continue
                if name == "META-INF/MANIFEST.MF":
                    manifests.append((jar_name, data))
                    continue
                if name == "META-INF/accesstransformer.cfg":
                    at_chunks.append((jar_name, data))
                    continue
                if name.startswith("META-INF/services/"):
                    services.setdefault(name, []).append((jar_name, data))
                    continue
                if name == "META-INF/jarjar/metadata.json":
                    jarjar_meta.append((jar_name, data))
                    continue
                if name == "META-INF/enumextensions.json":
                    enum_ext_chunks.append((jar_name, data))
                    continue

                if name.endswith(".class"):
                    pkg = name.rsplit("/", 1)[0] if "/" in name else ""
                    if pkg in pkg_owner and pkg_owner[pkg] != jar_name:
                        split_packages.add((pkg, pkg_owner[pkg], jar_name))
                    else:
                        pkg_owner.setdefault(pkg, jar_name)

                if name in entries:
                    prev_jar, prev_data = entries[name]
                    if prev_data == data:
                        dedup_identical += 1
                        continue
                    if is_skipped_metadata(name):
                        skipped_meta += 1
                        continue
                    if merge_json and (is_tag_json(name) or is_atlas_json(name) or is_datamap_json(name)):
                        json_collisions.setdefault(name, [(prev_jar, prev_data)]).append((jar_name, data))
                        continue
                    if name.endswith(".class"):
                        class_collisions.append((name, prev_jar, jar_name))
                        continue
                    resource_collisions.append((name, prev_jar, jar_name))
                    continue

                entries[name] = (jar_name, data)

    if split_packages and not allow_split_packages:
        sample = ", ".join(f"{p} ({a} vs {b})" for p, a, b in sorted(split_packages)[:5])
        raise ValueError(f"Detected {len(split_packages)} split package(s): {sample}")

    if class_collisions:
        sample = ", ".join(f"{n} ({a} vs {b})" for n, a, b in class_collisions[:5])
        raise ValueError(f"Detected {len(class_collisions)} non-identical class collision(s): {sample}")

    if strict_collisions and resource_collisions:
        sample = ", ".join(f"{n} ({a} vs {b})" for n, a, b in resource_collisions[:5])
        raise ValueError(f"Detected {len(resource_collisions)} resource collision(s): {sample}")

    if not toml_docs:
        raise ValueError("No META-INF/neoforge.mods.toml found in any input jar")

    # Apply JSON merges
    merged_json_count = 0
    for path, chunks in json_collisions.items():
        if is_tag_json(path):
            merged_bytes = merge_tag_json(chunks, warnings, path)
        elif is_atlas_json(path):
            merged_bytes = merge_atlas_json(chunks)
        else:
            merged_bytes = merge_datamap_json(chunks, warnings, path)
        entries[path] = ("<merged>", merged_bytes)
        merged_json_count += 1

    # Merge special META-INF files
    at_bytes = None
    at_lines = 0
    if at_chunks:
        at_bytes, at_lines = merge_accesstransformers(at_chunks)

    toml_bytes, mod_ids = merge_neoforge_toml(toml_docs, has_merged_at=bool(at_bytes))
    bundle_name = os.path.splitext(os.path.basename(out_path))[0]
    manifest_bytes = merge_manifest(manifests, bundle_name)

    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    tmp_path = out_path + ".tmp"

    def write_entry(zf, name, data):
        zi = zipfile.ZipInfo(name, date_time=(2026, 1, 1, 0, 0, 0))
        if store_classes and name.endswith(".class"):
            zi.compress_type = zipfile.ZIP_STORED
        elif name.endswith(".jar"):
            zi.compress_type = zipfile.ZIP_STORED
        else:
            zi.compress_type = zipfile.ZIP_DEFLATED
        zf.writestr(zi, data, compresslevel=6 if zi.compress_type == zipfile.ZIP_DEFLATED else None)

    written = 0
    with zipfile.ZipFile(tmp_path, "w") as out_zf:
        write_entry(out_zf, "META-INF/MANIFEST.MF", manifest_bytes)
        written += 1
        write_entry(out_zf, "META-INF/neoforge.mods.toml", toml_bytes)
        written += 1
        if at_bytes is not None:
            write_entry(out_zf, "META-INF/accesstransformer.cfg", at_bytes)
            written += 1
        for svc_path in sorted(services):
            write_entry(out_zf, svc_path, merge_services(services[svc_path]))
            written += 1
        if jarjar_meta:
            write_entry(out_zf, "META-INF/jarjar/metadata.json", merge_jarjar_metadata(jarjar_meta, warnings))
            written += 1
        if enum_ext_chunks:
            write_entry(out_zf, "META-INF/enumextensions.json", merge_enum_extensions(enum_ext_chunks))
            written += 1

        for name in sorted(entries):
            _, data = entries[name]
            if name.endswith(".class"):
                class_count += 1
            write_entry(out_zf, name, data)
            written += 1

    os.replace(tmp_path, out_path)

    # Verify output archive integrity and TOML validity
    with zipfile.ZipFile(out_path, "r") as check_zf:
        parsed_toml = tomllib.loads(check_zf.read("META-INF/neoforge.mods.toml").decode("utf-8"))
        out_mod_ids = sorted(m.get("modId", "") for m in parsed_toml.get("mods", []))

    out_bytes = os.path.getsize(out_path)
    out_sha256 = hashlib.sha256(open(out_path, "rb").read()).hexdigest()
    elapsed_ms = (time.perf_counter() - t0) * 1000.0

    return {
        "out": out_path,
        "input_jars": [os.path.basename(p) for p in jar_paths],
        "input_count": len(jar_paths),
        "mod_ids": out_mod_ids,
        "mod_count": len(out_mod_ids),
        "store_classes": store_classes,
        "entries_written": written,
        "class_count": class_count,
        "services_merged": len(services),
        "accesstransformer_rules": at_lines,
        "json_merged": merged_json_count,
        "dedup_identical": dedup_identical,
        "skipped_metadata": skipped_meta,
        "stripped_signatures": stripped_signatures,
        "split_packages": len(split_packages),
        "resource_collisions": [
            {"path": n, "first": a, "second": b} for n, a, b in resource_collisions
        ],
        "warnings": warnings,
        "input_total_bytes": input_total_bytes,
        "output_bytes": out_bytes,
        "sha256": out_sha256,
        "elapsed_ms": round(elapsed_ms, 1),
    }


def main():
    parser = argparse.ArgumentParser(description="Merge NeoForge 26.4 mod jars by category.")
    parser.add_argument("--out", required=True, help="Output merged jar path")
    parser.add_argument("--store-classes", action="store_true",
                        help="Store .class entries uncompressed (ZIP_STORED) for faster classloading")
    parser.add_argument("--allow-split-packages", action="store_true",
                        help="Allow packages split across multiple input jars")
    parser.add_argument("--strict-collisions", action="store_true",
                        help="Fail on unhandled non-class resource collisions")
    parser.add_argument("--no-merge-json", action="store_true",
                        help="Disable JSON merging for tags, atlases, and data_maps")
    parser.add_argument("--report", help="Optional path to write JSON merge report")
    parser.add_argument("jars", nargs="+", help="Input mod jar paths (primary jar first)")
    args = parser.parse_args()

    for p in args.jars:
        if not os.path.isfile(p):
            print(f"ERROR: input jar not found: {p}", file=sys.stderr)
            return 2

    try:
        report = merge_jars(
            jar_paths=args.jars,
            out_path=args.out,
            store_classes=args.store_classes,
            allow_split_packages=args.allow_split_packages,
            strict_collisions=args.strict_collisions,
            merge_json=not args.no_merge_json,
        )
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    if args.report:
        with open(args.report, "w", encoding="utf-8", newline="\n") as f:
            json.dump(report, f, indent=2, ensure_ascii=False)
            f.write("\n")

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    sys.exit(main())
