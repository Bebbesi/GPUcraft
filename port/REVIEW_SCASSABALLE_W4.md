# REVIEW_SCASSABALLE_W4 — Wave 3 & 4 QA, Vulkan & Java 25 Audit Addendum

**Scope:** `port/BUMP_REPORT.md`, `port/INTEGRATION_TEST_W4.md`, all `port/patches/*/{README.md,changes.patch.txt}`, all **22** jars in `_build/port-26-jars/`, local `LICENSE` verification in `_build/port-src/`.
**Tools:** Independent Python `zipfile` JVM constant-pool bytecode scan (including nested `META-INF/jars/*.jar`), UTF-8/BOM/NUL/absolute-path header audit, local `LICENSE` keyword scan.

---

## 1. Executive Summary

- **Wave 3 & Wave 4 patch hygiene (`UTF-8`, no BOM, `NUL=False`, relative paths):** **PASS** across every Wave 3 and Wave 4 directory (`rpl`, `cerbons-api`, `atlas-lib`, `bookshelf-lib`, `attributefix`, `enchantment-descriptions`, `get-it-together-drops`, `ae2` [0-patch], `torchmaster`, `playeranimator`, `charm-of-undying`, `better-advanced-tooltips`, `attributes`, `justenoughbreeding`, `armor-of-the-ages`).
- **Pre-existing patch hygiene violations (FAIL — Wave 1/2 leftovers):**
  - `port/patches/noisiumforked/changes.patch.txt`: **UTF-8 BOM (`bom=True`) + 14 absolute Windows diff headers** (`--- "a/C:\\Users\\SHC\\Desktop\\bebbe\\_build\\port-src\\..."` / `+++ "b/C:\\..."` / `diff --git "a/C:\\..."`).
  - `port/patches/farmers-delight/changes.patch.txt`: **UTF-8 BOM (`bom=True`)** (`hdr_abs=0`).
- **Vulkan / OpenGL / GLFW bytecode scan (22/22 jars in `_build/port-26-jars/`):**
  - **0** direct `org/lwjgl/opengl/*`, `org/lwjgl/opengles/*`, `org/lwjgl/glfw/*`, `GlStateManager`, or `com/mojang/blaze3d/opengl/*` hits across all **22** built jars.
  - **2** Blaze3D `RenderSystem`-only abstraction refs (not direct GL):
    - `appliedenergistics2-26.4.0-homebaked.jar`: 1 (`RenderSystem`)
    - `Mekanism-26.4-10.8.0.homebaked.jar`: 1 (`RenderSystem`)
  - All other **20/22** jars: **CLEAN (0 hits)**.
- **License verification (`_build/port-src/`):**
  - **PASS** for all Wave 3 & 4 built jars (`rpl` MIT, `cerbons-api` LGPL-3.0-only, `atlas-lib` LGPL-2.1-only, `bookshelf-lib` LGPL-2.1-only, `attributefix` LGPL-2.1-only, `enchantment-descriptions` LGPL-2.1-only, `get-it-together-drops` MIT, `ae2` LGPL-3.0 [only hit for `noncommercial` is standard LGPLv3 line 437 text], `torchmaster` MIT, `playeranimator` MIT, `charm-of-undying` LGPL-3.0-or-later, `better-advanced-tooltips` MIT, `attributes` LGPL-3.0-only, `justenoughbreeding` MIT, `armor-of-the-ages` MIT).
  - Properly flagged/skipped: `hybrid-api` (`SKIPPED_LICENSE_ARR` — repo `LICENSE` is `All Rights Reserved` despite Modrinth listing `MIT`); `azimuth-api` (no `LICENSE` file in repo root — blocked on Create deps anyway).
- **`BUMP_REPORT.md` cross-check:** **PASS** — `108` jars on disk in `_build/port-26-bump-jars/` match `108` entries in `port/modlist.26.4.lock.json`.
- **Java 25 LTS & `INTEGRATION_TEST_W4.md`:** **PASS** — live JVM report confirms:
  `JVM Flags: 7 total; -Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`
  on Temurin `25.0.5.1+2-LTS`, with **81/84** jars booting cleanly (`Done (1.724s)!`, `rc=0`) and **no silenced errors**. All 3 crashing Wave 3 jars were quarantined cleanly instead of masked.

---

## 2. Actionable Defects & Runtime Caveats

### FAIL — Pre-existing Patch Hygiene (Fix in Wave 5)
1. **`port/patches/noisiumforked/changes.patch.txt`**: Strip UTF-8 BOM and rewrite 14 absolute `C:\Users\SHC\...` diff headers to relative paths (`a/...`, `b/...`).
2. **`port/patches/farmers-delight/changes.patch.txt`**: Strip UTF-8 BOM.

### FAIL — Runtime Crashes Quarantined in `INTEGRATION_TEST_W4.md` (Wave 3 Jars)
1. **`Atlas-Lib-26.4-1.1.14.jar`**: `IllegalArgumentException: class net.smileycorp.atlas.api.FuelHandler has no @SubscribeEvent methods, but register was called anyway.`
2. **`ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar`**: `InjectionError` on `ServerEntityMixin.ritchiesprojectilelib$sendChanges$1 (0/1 succeeded)`.
3. **`Bookshelf-neoforge-MC26.4-26.4.0.0.jar`**: `UnsupportedOperationException: Unsupported predicate: ADMIN, use PermissionProviderCheck instead` in `PermissionLevel`.

### WARN — Silent Behavior Drops / Minor Caveats (Verify Before Pack Release)
1. **`cerbons-api`** (`NeoForgeMenuTypeHelper.openExtendedMenu`): drops the `Consumer<RegistryFriendlyByteBuf>` extra-data writer and calls 1-arg `serverPlayer.openMenu(menuProvider)`. Any downstream mod using extended menus will silently lose its opening payload.
2. **`atlas-lib`** (`RenderingUtils.drawText` & `FuelHandler`): `drawText` calls `Font.prepareText` without submitting/drawing; `FuelHandler` event hook dropped (and registration call left dangling, causing the boot crash above).
3. **`torchmaster`** (`/torchmaster torchdump`): minor cosmetic bug printing `level.dimension().registry()` (`minecraft:dimension`) instead of `level.dimension().identifier()`.
4. **Unbooted Wave 4 jars (6 newly built, compile-only so far):** `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar`, `charmofundying-neoforge-9.1.0+26.4.jar`, `better-advanced-tooltips-2604.1.1-local.1797281639.jar`, `puffish_attributes-0.8.3-26.4-neoforge.jar`, `justenoughbreeding-neoforge-26.4-3.4.1.jar`, `armoroftheages-neoforge-26.4-1.8.0.jar`. Include them in the Wave 5 dedicated server + client smoke test.

---

## 3. Cleanliness Verdict

- No 1.21.1 files modified, no jars committed, no `git push`.
- `port/REVIEW_SCASSABALLE_W4.md` written UTF-8 (no BOM, `NUL=False`).
