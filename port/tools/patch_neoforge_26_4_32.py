#!/usr/bin/env python3
"""NeoForge 26.4.0.32-beta mod compatibility patcher and verifier (Python stdlib + OW2 ASM).

Applies reproducible ASM bytecode fixes for mods built against earlier NeoForge 26.4 betas
or merged multi-mod bundles:

1. NeoForge 26.4.0.32-beta API remapping & factory rewrites:
   - IContainerFactory -> ExtendedMenuSupplier
   - DeferredClientRegister ($MenuScreen, $BlockEntityRenderers, $EntityRenderers,
     $ParticleProviders) -> DependentDeferredRegister (+ rewrites private <init>(String)
     constructions to DependentDeferredRegister.create*(String))
   - RenderGuiEvent ($Pre, $Post) -> RenderHudEvent ($Pre, $Post)
   - RenderGuiLayerEvent ($Pre, $Post) -> RenderHudLayerEvent ($Pre, $Post)
   - VanillaGuiLayers -> VanillaHudLayers
2. Merged multi-mod jar @EventBusSubscriber scoping:
   - Adds explicit modid to unscoped @EventBusSubscriber annotations in merged jars
     (QoL-Bundle-26.4.jar, AE2-Suite-26.4.jar) so listeners do not register once per mod.
3. Ars Nouveau KeyHandler.MINECRAFT NPE fix:
   - Replaces GETSTATIC KeyHandler.MINECRAFT with INVOKESTATIC Minecraft.getInstance().

Usage:
    python port/tools/patch_neoforge_26_4_32.py --apply <mods_dir_or_jar>...
    python port/tools/patch_neoforge_26_4_32.py --check <mods_dir> [--neoforge-jar <path>]
"""

import argparse
import os
import struct
import subprocess
import sys
import tempfile
import tomllib
import zipfile
from pathlib import Path

JAVA_PATCHER_SOURCE = r"""
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public class NeoForge26432Patcher {
    private static final Map<String, String> REMAP = Map.ofEntries(
        Map.entry("net/neoforged/neoforge/network/IContainerFactory",
            "net/neoforged/neoforge/network/ExtendedMenuSupplier"),
        Map.entry("net/neoforged/neoforge/client/registries/DeferredClientRegister",
            "net/neoforged/neoforge/client/registries/DependentDeferredRegister"),
        Map.entry("net/neoforged/neoforge/client/registries/DeferredClientRegister$MenuScreen",
            "net/neoforged/neoforge/client/registries/DependentDeferredRegister$MenuScreen"),
        Map.entry("net/neoforged/neoforge/client/registries/DeferredClientRegister$BlockEntityRenderers",
            "net/neoforged/neoforge/client/registries/DependentDeferredRegister$BlockEntityRenderers"),
        Map.entry("net/neoforged/neoforge/client/registries/DeferredClientRegister$EntityRenderers",
            "net/neoforged/neoforge/client/registries/DependentDeferredRegister$EntityRenderers"),
        Map.entry("net/neoforged/neoforge/client/registries/DeferredClientRegister$ParticleProviders",
            "net/neoforged/neoforge/client/registries/DependentDeferredRegister$ParticleProviders"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiEvent",
            "net/neoforged/neoforge/client/event/RenderHudEvent"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiEvent$Post",
            "net/neoforged/neoforge/client/event/RenderHudEvent$Post"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiEvent$Pre",
            "net/neoforged/neoforge/client/event/RenderHudEvent$Pre"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiLayerEvent",
            "net/neoforged/neoforge/client/event/RenderHudLayerEvent"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiLayerEvent$Pre",
            "net/neoforged/neoforge/client/event/RenderHudLayerEvent$Pre"),
        Map.entry("net/neoforged/neoforge/client/event/RenderGuiLayerEvent$Post",
            "net/neoforged/neoforge/client/event/RenderHudLayerEvent$Post"),
        Map.entry("net/neoforged/neoforge/client/gui/VanillaGuiLayers",
            "net/neoforged/neoforge/client/gui/VanillaHudLayers")
    );

    private static final Map<String, String> FACTORY_METHODS = Map.of(
        "net/neoforged/neoforge/client/registries/DeferredClientRegister$MenuScreen", "createMenuScreens",
        "net/neoforged/neoforge/client/registries/DeferredClientRegister$BlockEntityRenderers", "createBlockEntityRenderers",
        "net/neoforged/neoforge/client/registries/DeferredClientRegister$EntityRenderers", "createEntityRenderers",
        "net/neoforged/neoforge/client/registries/DeferredClientRegister$ParticleProviders", "createParticleProviders"
    );

    private static final Map<String, String> EBS_CLASS_TO_MODID = Map.of(
        "mrbysco/constructionstick/client/ClientHandler", "constructionstick",
        "mrbysco/constructionstick/client/KeybindHandler", "constructionstick",
        "mrbysco/constructionstick/client/RenderBlockPreview", "constructionstick",
        "mrbysco/constructionstick/data/ModData", "constructionstick",
        "appeng/server/testplots/SpawnTestTools", "ae2",
        "de/mari_023/ae2wtlib/AE2wtlibForge", "ae2wtlib"
    );

    private static final String ARS_KEY_HANDLER = "com/hollingsworth/arsnouveau/client/keybindings/KeyHandler";

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: NeoForge26432Patcher <apply|check> <jar>...");
            System.exit(2);
        }
        String mode = args[0];
        int issues = 0;
        for (int i = 1; i < args.length; i++) {
            Path jar = Paths.get(args[i]);
            if ("apply".equals(mode)) {
                applyJar(jar);
            } else if ("check".equals(mode)) {
                issues += checkJar(jar);
            } else {
                throw new IllegalArgumentException("Unknown mode: " + mode);
            }
        }
        if ("check".equals(mode) && issues > 0) {
            System.exit(1);
        }
    }

    private static boolean needsApiPatch(byte[] bytes) {
        String s = new String(bytes, StandardCharsets.ISO_8859_1);
        return s.contains("DeferredClientRegister")
            || s.contains("IContainerFactory")
            || s.contains("RenderGuiEvent")
            || s.contains("RenderGuiLayerEvent")
            || s.contains("VanillaGuiLayers");
    }

    private static int checkJar(Path jarPath) throws Exception {
        String fname = jarPath.getFileName().toString();
        boolean isMerged = fname.contains("Bundle") || fname.contains("Suite");
        int issues = 0;
        try (ZipFile zf = new ZipFile(jarPath.toFile())) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (!name.endsWith(".class")) continue;
                String clsName = name.substring(0, name.length() - 6);
                byte[] b = zf.getInputStream(e).readAllBytes();
                if (isMerged && new String(b, StandardCharsets.ISO_8859_1).contains("EventBusSubscriber")) {
                    ClassNode cn = new ClassNode();
                    new ClassReader(b).accept(cn, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                    if (cn.visibleAnnotations != null) {
                        for (AnnotationNode an : cn.visibleAnnotations) {
                            if (an.desc.equals("Lnet/neoforged/fml/common/EventBusSubscriber;")) {
                                boolean hasModid = false;
                                if (an.values != null) {
                                    for (int i = 0; i < an.values.size(); i += 2) {
                                        if ("modid".equals(an.values.get(i)) && an.values.get(i + 1) != null
                                                && !an.values.get(i + 1).toString().isEmpty()) {
                                            hasModid = true;
                                        }
                                    }
                                }
                                if (!hasModid) {
                                    System.out.println("UNSCOPED_EBS: " + fname + " :: " + clsName);
                                    issues++;
                                }
                            }
                        }
                    }
                }
                if (ARS_KEY_HANDLER.equals(clsName)) {
                    ClassNode cn = new ClassNode();
                    new ClassReader(b).accept(cn, 0);
                    for (MethodNode mn : cn.methods) {
                        for (AbstractInsnNode insn : mn.instructions.toArray()) {
                            if (insn instanceof FieldInsnNode fi
                                    && fi.getOpcode() == Opcodes.GETSTATIC
                                    && fi.owner.equals(ARS_KEY_HANDLER)
                                    && fi.name.equals("MINECRAFT")
                                    && fi.desc.equals("Lnet/minecraft/client/Minecraft;")) {
                                System.out.println("ARS_STATIC_MC: " + fname + " :: " + mn.name);
                                issues++;
                            }
                        }
                    }
                }
            }
        }
        return issues;
    }

    private static void applyJar(Path jarPath) throws Exception {
        String fname = jarPath.getFileName().toString();
        boolean isMerged = fname.contains("Bundle") || fname.contains("Suite");
        boolean anyChanged = false;
        int apiClasses = 0, factoryRewrites = 0, ebsScoped = 0, arsReplaced = 0;

        Path tmp = jarPath.resolveSibling(fname + ".compat.tmp");
        try (ZipFile zf = new ZipFile(jarPath.toFile());
             ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(tmp))) {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String name = e.getName();
                if (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA"))) {
                    continue;
                }
                byte[] bytes = zf.getInputStream(e).readAllBytes();
                if (name.endsWith(".class")) {
                    String clsName = name.substring(0, name.length() - 6);
                    boolean doApi = needsApiPatch(bytes);
                    String ebsModId = isMerged ? EBS_CLASS_TO_MODID.get(clsName) : null;
                    boolean doArs = ARS_KEY_HANDLER.equals(clsName);

                    if (doApi || ebsModId != null || doArs) {
                        ClassNode cn = new ClassNode();
                        new ClassReader(bytes).accept(cn, 0);
                        boolean modified = false;

                        if (doApi) {
                            for (MethodNode mn : cn.methods) {
                                for (AbstractInsnNode insn : mn.instructions.toArray()) {
                                    if (insn instanceof MethodInsnNode mi
                                            && mi.getOpcode() == Opcodes.INVOKESPECIAL
                                            && mi.name.equals("<init>")
                                            && mi.desc.equals("(Ljava/lang/String;)V")
                                            && FACTORY_METHODS.containsKey(mi.owner)) {
                                        String factoryName = FACTORY_METHODS.get(mi.owner);
                                        AbstractInsnNode cur = mi.getPrevious();
                                        AbstractInsnNode newNode = null, dupNode = null;
                                        while (cur != null) {
                                            if (cur instanceof TypeInsnNode ti
                                                    && ti.getOpcode() == Opcodes.NEW
                                                    && ti.desc.equals(mi.owner)) {
                                                AbstractInsnNode next = ti.getNext();
                                                if (next != null && next.getOpcode() == Opcodes.DUP) {
                                                    newNode = ti;
                                                    dupNode = next;
                                                    break;
                                                }
                                            }
                                            cur = cur.getPrevious();
                                        }
                                        if (newNode == null) {
                                            throw new IllegalStateException("Missing NEW+DUP for " + mi.owner + " in " + cn.name + "." + mn.name);
                                        }
                                        mn.instructions.remove(newNode);
                                        mn.instructions.remove(dupNode);
                                        String retType = "L" + REMAP.get(mi.owner) + ";";
                                        mn.instructions.set(mi, new MethodInsnNode(
                                            Opcodes.INVOKESTATIC,
                                            "net/neoforged/neoforge/client/registries/DependentDeferredRegister",
                                            factoryName,
                                            "(Ljava/lang/String;)" + retType,
                                            false
                                        ));
                                        factoryRewrites++;
                                    }
                                }
                            }
                            apiClasses++;
                            modified = true;
                        }

                        if (ebsModId != null && cn.visibleAnnotations != null) {
                            for (AnnotationNode an : cn.visibleAnnotations) {
                                if (an.desc.equals("Lnet/neoforged/fml/common/EventBusSubscriber;")) {
                                    if (an.values == null) an.values = new ArrayList<>();
                                    boolean hasModid = false;
                                    for (int i = 0; i < an.values.size(); i += 2) {
                                        if ("modid".equals(an.values.get(i))) {
                                            if (!ebsModId.equals(an.values.get(i + 1))) {
                                                an.values.set(i + 1, ebsModId);
                                                ebsScoped++;
                                                modified = true;
                                            }
                                            hasModid = true;
                                            break;
                                        }
                                    }
                                    if (!hasModid) {
                                        an.values.add("modid");
                                        an.values.add(ebsModId);
                                        ebsScoped++;
                                        modified = true;
                                    }
                                }
                            }
                        }

                        if (doArs) {
                            for (MethodNode mn : cn.methods) {
                                for (AbstractInsnNode insn : mn.instructions.toArray()) {
                                    if (insn instanceof FieldInsnNode fi
                                            && fi.getOpcode() == Opcodes.GETSTATIC
                                            && fi.owner.equals(ARS_KEY_HANDLER)
                                            && fi.name.equals("MINECRAFT")
                                            && fi.desc.equals("Lnet/minecraft/client/Minecraft;")) {
                                        mn.instructions.set(fi, new MethodInsnNode(
                                            Opcodes.INVOKESTATIC,
                                            "net/minecraft/client/Minecraft",
                                            "getInstance",
                                            "()Lnet/minecraft/client/Minecraft;",
                                            false
                                        ));
                                        arsReplaced++;
                                        modified = true;
                                    }
                                }
                            }
                        }

                        if (modified) {
                            ClassWriter cw = new ClassWriter(0);
                            ClassVisitor cv = doApi ? new ClassRemapper(cw, new SimpleRemapper(REMAP)) : cw;
                            cn.accept(cv);
                            bytes = cw.toByteArray();
                            anyChanged = true;
                        }
                    }
                }
                zos.putNextEntry(new ZipEntry(name));
                zos.write(bytes);
                zos.closeEntry();
            }
        }
        if (anyChanged) {
            Files.move(tmp, jarPath, StandardCopyOption.REPLACE_EXISTING);
            System.out.printf("Patched %s: apiClasses=%d factoryRewrites=%d ebsScoped=%d arsReplaced=%d%n",
                fname, apiClasses, factoryRewrites, ebsScoped, arsReplaced);
        } else {
            Files.deleteIfExists(tmp);
        }
    }
}
"""

IGNORED_DATAGEN_CLASSES = {
    "net/neoforged/neoforge/data/event/PackGenerator",
    "net/neoforged/neoforge/data/event/PackGenerator$DataProviderFromOutput",
    "net/neoforged/neoforge/data/event/PackGenerator$DataProviderFromOutputLookup",
}


def find_asm_jars(explicit_dir: str | None) -> list[str]:
    candidates = []
    if explicit_dir:
        candidates.append(Path(explicit_dir))
    repo_root = Path(__file__).resolve().parents[2]
    candidates.append(repo_root / "_client" / "libraries" / "org" / "ow2" / "asm")
    local_app_data = os.environ.get("LOCALAPPDATA")
    if local_app_data:
        candidates.append(Path(local_app_data) / "OalgoCraft" / "_client" / "libraries" / "org" / "ow2" / "asm")

    for base in candidates:
        if base.is_dir():
            jars = sorted(str(p) for p in base.rglob("*.jar"))
            if jars:
                return jars
    return []


def find_neoforge_jar(explicit_jar: str | None) -> Path | None:
    if explicit_jar:
        p = Path(explicit_jar)
        return p if p.is_file() else None
    repo_root = Path(__file__).resolve().parents[2]
    candidates = [repo_root / "_client" / "libraries" / "net" / "neoforged" / "neoforge"]
    local_app_data = os.environ.get("LOCALAPPDATA")
    if local_app_data:
        candidates.append(Path(local_app_data) / "OalgoCraft" / "_client" / "libraries" / "net" / "neoforged" / "neoforge")
    for base in candidates:
        if base.is_dir():
            matches = sorted(base.rglob("neoforge-26.4*-universal.jar"))
            if matches:
                return matches[-1]
    return None


def extract_class_refs(class_bytes: bytes) -> list[str]:
    pos = 8
    cp_count = struct.unpack_from(">H", class_bytes, pos)[0]
    pos += 2
    utf8: dict[int, str] = {}
    class_idx: list[int] = []
    i = 1
    while i < cp_count:
        tag = class_bytes[pos]
        pos += 1
        if tag == 1:
            ln = struct.unpack_from(">H", class_bytes, pos)[0]
            pos += 2
            utf8[i] = class_bytes[pos : pos + ln].decode("utf-8", errors="replace")
            pos += ln
        elif tag in (3, 4):
            pos += 4
        elif tag in (5, 6):
            pos += 8
            i += 1
        elif tag == 7:
            class_idx.append(struct.unpack_from(">H", class_bytes, pos)[0])
            pos += 2
        elif tag in (8, 16, 19, 20):
            pos += 2
        elif tag in (9, 10, 11, 12, 17, 18):
            pos += 4
        elif tag == 15:
            pos += 3
        else:
            break
        i += 1
    return [utf8[idx] for idx in class_idx if idx in utf8]


def run_asm_tool(mode: str, jars: list[Path], asm_dir: str | None) -> int:
    asm_jars = find_asm_jars(asm_dir)
    if not asm_jars:
        print("ERROR: OW2 ASM jars not found. Pass --asm-dir pointing to libraries/org/ow2/asm.", file=sys.stderr)
        return 2
    cp = os.pathsep.join(asm_jars)
    with tempfile.TemporaryDirectory(prefix="nf26432_") as tmp:
        src = Path(tmp) / "NeoForge26432Patcher.java"
        src.write_text(JAVA_PATCHER_SOURCE, encoding="utf-8")
        res = subprocess.run(["javac", "-cp", cp, str(src)], capture_output=True, text=True)
        if res.returncode != 0:
            print(res.stdout, res.stderr, file=sys.stderr)
            return res.returncode
        run_cp = cp + os.pathsep + tmp
        cmd = ["java", "-cp", run_cp, "NeoForge26432Patcher", mode] + [str(j) for j in jars]
        return subprocess.run(cmd).returncode


def collect_jars(paths: list[str]) -> list[Path]:
    jars: list[Path] = []
    for raw in paths:
        p = Path(raw)
        if p.is_dir():
            jars.extend(sorted(p.glob("*.jar")))
        elif p.is_file() and p.suffix.lower() == ".jar":
            jars.append(p)
    return jars


def check_mods(mods_dir: Path, nf_jar: Path | None, asm_dir: str | None) -> int:
    jars = sorted(mods_dir.glob("*.jar"))
    problems = 0

    # 1. Cross-jar duplicate modIds
    mod_map: dict[str, list[str]] = {}
    for jp in jars:
        ids_in_jar: set[str] = set()
        try:
            with zipfile.ZipFile(jp) as z:
                names = set(z.namelist())
                for meta in ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"):
                    if meta in names:
                        data = tomllib.loads(z.read(meta).decode("utf-8", errors="ignore"))
                        for m in data.get("mods", []):
                            if "modId" in m:
                                ids_in_jar.add(m["modId"])
        except Exception as exc:
            print(f"ZIP_ERR: {jp.name}: {exc}")
            problems += 1
        for mid in ids_in_jar:
            mod_map.setdefault(mid, []).append(jp.name)

    dups = {k: v for k, v in mod_map.items() if len(v) > 1}
    if dups:
        for mid, fns in sorted(dups.items()):
            print(f"DUPLICATE_MODID: {mid} -> {fns}")
        problems += len(dups)

    # 2. Missing net/neoforged/neoforge/* classes
    if nf_jar and nf_jar.is_file():
        with zipfile.ZipFile(nf_jar) as z:
            known_nf = {n[:-6] for n in z.namelist() if n.endswith(".class")}
        for jp in jars:
            missing: set[str] = set()
            with zipfile.ZipFile(jp) as z:
                for n in z.namelist():
                    if n.endswith(".class"):
                        for ref in extract_class_refs(z.read(n)):
                            if ref.startswith("net/neoforged/neoforge/") and ref not in known_nf and ref not in IGNORED_DATAGEN_CLASSES:
                                missing.add(ref)
            if missing:
                print(f"MISSING_NEOFORGE_API: {jp.name} -> {sorted(missing)}")
                problems += len(missing)
    else:
        print("WARN: NeoForge universal jar not found; skipping NeoForge API reference scan.")

    # 3. Unscoped @EventBusSubscriber in merged jars & Ars Nouveau KeyHandler static MINECRAFT
    if find_asm_jars(asm_dir):
        rc = run_asm_tool("check", jars, asm_dir)
        if rc != 0:
            problems += 1
    else:
        print("WARN: OW2 ASM jars not found; skipping ASM @EventBusSubscriber/KeyHandler check.")

    print(f"Checked {len(jars)} jars in {mods_dir}: {problems} problem(s).")
    return 1 if problems else 0


def main() -> int:
    parser = argparse.ArgumentParser(description="NeoForge 26.4.0.32-beta mod compatibility patcher and verifier.")
    group = parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--apply", nargs="+", metavar="PATH", help="Mod jar(s) or mods/ directory to patch in place.")
    group.add_argument("--check", metavar="MODS_DIR", help="Verify a mods/ directory for 26.4.0.32-beta compatibility.")
    parser.add_argument("--asm-dir", help="Directory containing OW2 ASM 9.x jars.")
    parser.add_argument("--neoforge-jar", help="Path to neoforge-26.4*-universal.jar for --check.")
    args = parser.parse_args()

    if args.apply:
        jars = collect_jars(args.apply)
        if not jars:
            print("No .jar files found.", file=sys.stderr)
            return 1
        return run_asm_tool("apply", jars, args.asm_dir)

    mods_dir = Path(args.check)
    if not mods_dir.is_dir():
        print(f"Directory not found: {mods_dir}", file=sys.stderr)
        return 1
    return check_mods(mods_dir, find_neoforge_jar(args.neoforge_jar), args.asm_dir)


if __name__ == "__main__":
    sys.exit(main())
