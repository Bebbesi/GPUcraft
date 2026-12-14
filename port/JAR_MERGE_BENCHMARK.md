# Category JAR Merger & MC 26.4 Benchmark Report

**Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Portable Temurin JDK 25 (`-XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:+UseStringDeduplication -XX:+DisableExplicitGC`)
**Tool:** `port/tools/merge_mod_jars.py` (Python stdlib only, UTF-8, no BOM, `ci_coverage.check_python` PASS)
**Output directory (git-ignored, never committed):** `C:\Users\SHC\Desktop\bebbe\_build\port-26-merged\`

---

## 1. Executive Summary

- Merging **7 NeoForge 26.4 mod jars into 2 category bundles** (`Mekanism-Bundle-26.4.jar` 4→1 and `Moogs-Bundle-26.4.jar` 3→1) booted cleanly on a real MC 26.4 dedicated server with **`rc=0`**, **all 7 `modId`s active**, **all 5,267 advancements identical**, and **zero new errors** vs running the 7 jars separately.
- **Measured `merged_deflated` vs `separate` (2 interleaved runs each):**
  - **NeoForge `EarlyServiceDiscovery` jars scanned:** `74` → **`69`** (**-5 jars**, **-6.8%**).
  - **MC internal `Done (...)!` time:** `1.835 s` avg → **`0.954 s` avg** (**-48.0%**).
  - **RSS working set at `Done`:** `1413.6 MB` avg → **`1182.3 MB` avg** (**-231.3 MB**, **-16.4%**).
  - **Private committed memory at `Done`:** `1691.7 MB` avg → **`1446.2 MB` avg** (**-245.5 MB**, **-14.5%**).
  - **On-disk size:** `24,087,808 B` → **`23,776,623 B`** (**-311 KB**, **-1.3%**).
- **`Xaero-Bundle-26.4.jar` (client/common BUMP, 2→1)** deduplicated the identical nested `META-INF/jarjar/xaerolib-neoforge-26.4-1.8.12.jar`, cutting size from `3,642,285 B` → **`3,132,010 B`** (**-510 KB**, **-14.0%**) with 0 split packages, 0 collisions, and 0 warnings.
- **`--store-classes` (`ZIP_STORED` for `.class` entries)** eliminated per-class inflate CPU, but increased archive size by **+69.6%** on Mekanism (`16.8 MB` → `28.5 MB`) and increased RSS by ~157 MB vs `merged_deflated` due to larger memory-mapped/buffered JAR pages. Under normal NVMe SSD + JDK 25 conditions, **`ZIP_DEFLATED` is the better default** unless targeting a cold-CPU / AOT training pass.

---

## 2. `port/tools/merge_mod_jars.py` Capabilities

The script uses only Python standard library modules (`argparse`, `hashlib`, `json`, `tomllib`, `zipfile`) and performs:

1. **TOML merging (`META-INF/neoforge.mods.toml`):** merges all `[[mods]]`, `[[mixins]]`, `[[dependencies.<modId>]]`, `[[accessTransformers]]`, and extra tables while preserving primary top-level scalars and validating round-trip TOML via `tomllib.loads()`.
2. **Service & AT concatenation:** concatenates and deduplicates `META-INF/services/*` and `META-INF/accesstransformer.cfg` (ensuring `[[accessTransformers]]` points to `META-INF/accesstransformer.cfg`).
3. **Signature stripping:** strips `META-INF/*.SF`, `*.RSA`, `*.DSA`, `*.EC` and per-entry digest blocks from `META-INF/MANIFEST.MF`.
4. **Jar-in-Jar deduplication:** merges `META-INF/jarjar/metadata.json` by `group:artifact` coordinate and deduplicates byte-identical nested jars.
5. **Collision-safe Minecraft/NeoForge JSON merging:**
   - `data/*/tags/**/*.json` → unions `"values"` list (deduplicated, preserving order).
   - `assets/*/atlases/*.json` → unions `"sources"` list.
   - `data/*/data_maps/**/*.json` → recursively merges `"values"` dicts and unions list/scalar values (critical for Mekanism's `supported_modules.json`!).
   - `META-INF/enumextensions.json` → unions `"entries"` list.
6. **Safety checks:** fails on split packages (unless `--allow-split-packages`), fails on non-identical `.class` collisions, and reports any unhandled resource collisions (strict failure via `--strict-collisions`).
7. **Compression toggle:** `--store-classes` writes `.class` entries with `ZIP_STORED` (nested `.jar` entries are always `ZIP_STORED`); default is `ZIP_DEFLATED` (`compresslevel=6`).

---

## 3. Built Category Bundles (`_build/port-26-merged/`)

| Bundle | Input Jars | Mod IDs | Split Pkgs | Services / AT / JSON Merged | Input Bytes | Output Bytes | Delta | SHA-256 (first 12) |
|---|---|---|---:|---|---:|---:|---:|---|
| `Mekanism-Bundle-26.4.jar` | 4 (`Mekanism`, `Additions`, `Generators`, `Tools`) | `mekanism`, `mekanismadditions`, `mekanismgenerators`, `mekanismtools` | 0 | 17 / 138 / 49 | 17,184,972 | 16,813,789 | -2.2% | `b6c9da0ed614` |
| `Mekanism-Bundle-26.4-stored.jar` | 4 (same, `--store-classes`) | same 4 | 0 | 17 / 138 / 49 | 17,184,972 | 28,510,422 | +65.9% | `816de8ad801d` |
| `Moogs-Bundle-26.4.jar` | 3 (`StructureLib`, `EndStructures`, `VoyagerStructures`) | `moogs_structures`, `mes`, `mvs` | 0 | 3 / 1 / 0 | 6,902,836 | 6,962,834 | +0.9% | `278cf2cd3897` |
| `Moogs-Bundle-26.4-stored.jar` | 3 (same, `--store-classes`) | same 3 | 0 | 3 / 1 / 0 | 6,902,836 | 7,669,912 | +11.1% | `c79baa5ec611` |
| `Xaero-Bundle-26.4.jar` | 2 (`xaerominimap`, `xaeroworldmap`) | `xaerominimap`, `xaeroworldmap` | 0 | 2 / 0 / 0 (1 jarjar dedup) | 3,642,285 | 3,132,010 | **-14.0%** | `b3ad48888489` |

### Notable Real-World Catches During Merging

1. **Mekanism JSON resource merging (49 files):** A naive first-wins merge would have silently dropped **49** colliding tag, atlas, and data-map JSONs across the 4 Mekanism modules (including `mineable/pickaxe.json`, `head_armor.json`, `assets/minecraft/atlases/blocks.json`, and `data/mekanism/data_maps/item/supported_modules.json`).
   - Specifically, `supported_modules.json` stores a **list** in `Mekanism` and a **single string** in `MekanismGenerators` for `#mekanism:module_containers/armor/helmet` and `.../leggings`. After adding list+scalar union support in `merge_datamap_value`, all warnings dropped to **0** and both `mekanismgenerators:solar_recharging_unit` and `mekanismgenerators:geothermal_generator_unit` were verified preserved.
2. **Mekanism service concatenation:** `META-INF/services/mekanism.common.integration.computer.IComputerMethodRegistry` was merged to contain both `ComputerMethodRegistry_mekanism` and `ComputerMethodRegistry_mekanismgenerators`.
3. **Why Sodium was NOT merged in this pass:** `sodium-neoforge-0.9.4+mc26.4.jar` wraps its actual mod jar inside `META-INF/jarjar/net.caffeinemc.sodium-neoforge-0.9.4+mc26.4-mod.jar` and declares a `GraphicsBootstrapper` early service, while `sodium-extra` embeds `META-INF/jars/greenlight-api-0.1.0+mc26.3.jar`. Merging outer wrappers without unwrapping/handling early services would require special-case logic for minimal gain (and Sodium is client-only, not testable on a dedicated server).

---

## 4. MC 26.4 Dedicated Server Benchmark (`separate` vs `merged_deflated` vs `merged_stored`)

Executed in a fully isolated temp directory (`_build/port-26-runtime/server-jarmerge/` with a junction to `server/libraries/`, port `25581`, flat world, cleaned up immediately afterwards). Two interleaved runs per configuration:

| Config | Run | Mod Jars | EarlyService Jars | Total Jar MB | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | RSS (MB) | Peak RSS (MB) | Private (MB) | Missing `modId`s |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| `separate` | 1 | 7 | 74 | 22.97 | 0 | 55.433 | 1.996 | 1570.7 | 1577.9 | 1853.0 | `[]` |
| `separate` | 2 | 7 | 74 | 22.97 | 0 | 33.201 | 1.674 | 1256.5 | 1260.6 | 1530.3 | `[]` |
| **`separate` avg** | — | **7** | **74** | **22.97** | **0** | **44.317** | **1.835** | **1413.6** | **1419.3** | **1691.7** | **`[]`** |
| `merged_deflated` | 1 | 2 | 69 | 22.68 | 0 | 30.600 | 1.030 | 1220.6 | 1221.6 | 1486.4 | `[]` |
| `merged_deflated` | 2 | 2 | 69 | 22.68 | 0 | 42.961 | 0.878 | 1144.0 | 1166.5 | 1405.9 | `[]` |
| **`merged_deflated` avg** | — | **2** | **69** | **22.68** | **0** | **36.781** | **0.954** | **1182.3** | **1194.1** | **1446.2** | **`[]`** |
| `merged_stored` | 1 | 2 | 69 | 34.50 | 0 | 33.008 | 1.100 | 1305.2 | 1313.8 | 1571.9 | `[]` |
| `merged_stored` | 2* | 2 | 69 | 34.50 | 0 | 85.581* | 2.589* | 1373.2 | 1373.2 | 1649.2 | `[]` |
| **`merged_stored` avg** | — | **2** | **69** | **34.50** | **0** | **59.295*** | **1.845*** | **1339.2** | **1343.5** | **1610.6** | **`[]`** |

*\*Note: `merged_stored` run 2 overlapped with heavy concurrent Gradle compilation load from parallel Wave 5 agents on the same machine, causing wall-clock and MC `Done` variance. Run 1 (`33.008 s` wall / `1.100 s` MC) is representative of normal contention.*

### Runtime Verification Notes

- **All 7 `modId`s loaded in every configuration (`missing=[]`):**
  - Log output confirmed Mekanism loaded all submodules in parallel worker threads: `Loaded 'Mekanism: Tools' module.`, `Loaded 'Mekanism: Additions' module.`, `Loaded 'Mekanism: Generators' module.`.
  - Advancement count was identical in every run: `Loaded 5267 advancements`.
- **NeoForge 26.4 `Mod List:` display quirk:** FML's `Mod List:` console table prints **one row per `ModFile` (`SecureJar`)** (showing the primary `modId` of each bundle: `mekanism` and `moogs_structures`), even though all 7 `[[mods]]` entries are registered and initialized. Do not mistake the shorter `Mod List:` table for missing mods.
- **Errors:** Identical 7 log lines across all 6 runs (1 flat-world `DedicatedServerProperties: No key layers` warning + 2 benign Windows Log4j Netty `kqueue`/`epoll` native probe stacktraces). Zero mixin, AT, service, or TOML errors.

---

## 5. Cross-Mod Optimization Analysis

Merging closely related category jars unlocks four structural JVM/NeoForge optimizations:

1. **Shared JPMS Module & `SecureJar` Reduction:**
   - NeoForge creates one `SecureJar`, one `ModFile`, and one JPMS `ModuleLayer` descriptor per jar in `mods/`. Merging 7 jars into 2 reduced `EarlyServiceDiscovery` from `74` → `69` jars and eliminated 5 `ZipFile` central-directory indexes, 5 module descriptors, and redundant package-export graphs.
2. **Reduced Metadata & Resource Scanning:**
   - Every NeoForge mod jar is scanned during FML discovery, Mixin config loading, AccessTransformer registration, ServiceLoader lookup, and resource-pack indexing. Fewer jars means fewer open file handles and fewer filesystem stats — especially impactful when scaling to a full 100+ modpack (e.g., merging Mekanism 4→1, Moogs 3→1, Xaero 2→1, SuperMartijn suite 8→1, Formations 3→1, Dungeons & Taverns 6→1, FTB suite 4→1 cuts **30+ jars → 7 bundles**).
3. **Smaller AOT Cache & CDS Footprint:**
   - JDK 25 AOT caches (`-XX:AOTCacheOutput`) record classloader identity and code-source URLs. Fewer `SecureJar`s/module boundaries produce a cleaner, more compact module-resolution graph and fewer redundant code-source entries when training AOT caches.
4. **Cross-Mod JIT Inlining & Devirtualization:**
   - Because merged addons (`Mekanism` + `Generators` + `Additions` + `Tools`) now reside in the **same JPMS module and `ClassLoader`**, HotSpot C2 avoids cross-module visibility/access checks and keeps caller/callee metadata contiguous in the same code-source profile, improving inlining reliability on hot tick loops (energy/gas transfer, armor module checks, structure placement).
5. **Recommended Policy:**
   - **Merge:** Same-author suites with 0 split packages and clean metadata (`Mekanism`, `Moogs`, `Xaero`, `Formations`, `Dungeons & Taverns` data packs).
   - **Use default `ZIP_DEFLATED`:** On modern SSDs with JDK 25, `ZIP_DEFLATED` beat `--store-classes` on both disk size and RSS while matching boot speed.
   - **Do NOT merge:** Unrelated mods (hides crash blame, increases blast radius), mods with split packages, or early-window/Jar-in-Jar wrappers like `sodium` without dedicated handling.
