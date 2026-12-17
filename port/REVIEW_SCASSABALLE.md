# REVIEW_SCASSABALLE — Adversarial Audit, Vulkan & Java 25 Enforcement Report

**Scope:** `port/mods-src/oalgocraft-core/`, `port/mods-src/oalgocraft-client/`, `port/platform/*`, `port/patches/*`, `_build/port-26-jars/*`
**CI baseline (read-only):**
- `python scripts/ci_checks.py` -> **PASS** (`0 problem(s)`)
- `python scripts/ci_coverage.py` -> **PASS** (`3083 files, 3078 checked, 0 problem(s)`)
- Encoding / `.patch.txt` / CRLF audit across `port/` -> **PASS** (`BAD_ENC: []`, `WRONG_PATCH: []`, `BAD_CRLF: []`)
- Git status -> **CLEAN** (no accidental edits to 1.21.1 `modsrc/`, `mods/`, `config/`)
- **Missing tooling gap:** `scripts/scan_gl_calls.py` **DOES NOT EXIST** in `port-26/scripts/` even though `@coordinator` briefed `@w3-bump` to run it. (Use bytecode scan script or restore it.)

---

## Bytecode GL / GLFW / RenderSystem Scan (`_build/port-26-jars/`, 9 jars)

| Jar | Hits | Details |
|---|---|---|
| `oalgocraft-client-1.0.0-mc26.4.jar` | **0** | Pure `GuiGraphicsExtractor` + `GuiPipeline.TEXTURED` (Vulkan-safe) |
| `oalgocraft-core-1.0.0-mc26.4.jar` | **0** | Clean |
| `Mekanism-26.4-10.8.0.homebaked.jar` | **1** | `mekanism/client/render/lib/effect/LaserFeatureRenderer.class` -> `com/mojang/blaze3d/systems/RenderSystem` (official 26.4 branch — likely Vulkan-safe `RenderSystem`, still needs client smoke test) |
| `MekanismAdditions/Generators/Tools-26.4-10.8.0.homebaked.jar` | **0** | Clean |
| `noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` | **0** | Clean |
| `ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` | **0** | Clean |
| `torchmaster-neoforge-26.4-26.4.0-port.jar` | **0** | Clean |

**Direct `org/lwjgl/opengl/`, `GlStateManager`, `org/lwjgl/glfw/` calls:** **0** across all 9 built jars and all Java files in `port/mods-src/`.

---

## CRITICAL Findings

### C1. `AgeJeiPlugin.java:63-81` — Permanently hides unlocked items in JEI
- **File:** `port/mods-src/oalgocraft-core/src/main/java/com/oalgocraft/core/jei/AgeJeiPlugin.java`
- **Problem:** `getAllItemStacks()` returns only currently **visible/registered** ingredients. Once `removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hide)` runs, those stacks disappear from future `getAllItemStacks()` calls. When the player advances an Age and `refreshVisibility()` runs again, `show` is always **empty** and `hiddenItems = Set.copyOf(nextHidden)` wipes the previously hidden items — they stay **permanently hidden until restart**.
- **Fix:** Cache removed stacks in `Map<Item, List<ItemStack>> hiddenStacks` (instead of `Set<Item> hiddenItems`), evaluate locked status over both `current` and `hiddenStacks`, and restore stacks from `hiddenStacks` when unlocked. Also delete unused imports `UidContext` (line 9) and `EnumSet` (line 19).

### C2. `port/patches/torchmaster/` — Missing `changes.patch.txt` (unreproducible port)
- **File:** `port/patches/torchmaster/README.md`
- **Problem:** `torchmaster-neoforge-26.4-26.4.0-port.jar` was built from a standalone copied dir (`torchmaster-nf26.4/`) with **12 code changes**, yet **zero `changes.patch.txt`** was committed to `port/patches/torchmaster/`. If `_build/` is wiped, the port is lost.
- **Fix:** Generate a relative unified diff `port/patches/torchmaster/changes.patch.txt` (UTF-8, `.patch.txt` extension) against upstream `mc/1.21.9`.

### C3. Runtime Boot Verification Missing on 8 of 9 Built Jars
- Only `noisiumforked` and empty platform (0 mods) passed a dedicated server boot test.
- **Unverified at runtime:**
  - `oalgocraft-core-1.0.0-mc26.4.jar` (16 mixins, `defaultRequire: 1`)
  - `oalgocraft-client-1.0.0-mc26.4.jar` (5 mixins, `defaultRequire: 1` — `TitleScreenMixin`, `TitleButtonMixin`, `LogoRendererMixin`, `SplashRendererMixin`, `RenderTargetMixin`; zero client smoke tests!)
  - `Mekanism*-26.4-10.8.0.homebaked.jar` (built against `26.4.0.25-beta`, **not** pinned `26.4.0.32-beta`)
  - `torchmaster-neoforge-26.4-26.4.0-port.jar` (never server-booted; built with Gradle `9.9.0` instead of `9.9.4`)
  - `ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar`

### C4. `scripts/scan_gl_calls.py` Missing
- `@w3-bump` was instructed to run `python scripts/scan_gl_calls.py C:\Users\SHC\Desktop\bebbe\_build\port-26-bump-jars`, but the script does not exist in `port-26/scripts/`.
- **Action for `@w3-bump`:** Use a Python bytecode scan over `zipfile` checking `org/lwjgl/opengl/`, `GlStateManager`, `RenderSystem`, `org/lwjgl/glfw/` (and note the missing script in `BUMP_REPORT.md`).

---

## HIGH Findings

### H1. `torchmaster` — Semantic Bug in `MixinTitleScreen.java` & Suspicious `ModConfig.Type` Change
- **File:** `port/patches/torchmaster/README.md` (lines 17, 26)
- **Problem 1:** `MixinTitleScreen.java: getVersionType() -> getLaunchedVersion()` changes semantics (returns `"26.4"` instead of `"release"`/`"modified"`).
- **Problem 2:** `ModConfig.Type.COMMON -> ModConfig.Type.LOCAL` must be verified on NeoForge 26.4 dedicated server so server configs do not silently split or fail to sync.
- **Problem 3:** Built with Gradle `9.9.0` instead of pinned `9.9.4`.

### H2. `noisiumforked` — Two Fragile `@Overwrite` Mixins & Non-Portable Patch Paths
- **File:** `port/patches/noisiumforked/changes.patch.txt` (lines 1-4, 41, 171)
- **Problem 1:** `ChainedBlockSourceMixin` (`SequenceRule.compile`) and `NoiseChunkGeneratorMixin` (`ChunkTerrainBuilder.fillChunk`) both use **`@Overwrite`**. In a 400+ mod pack, `@Overwrite` causes fatal Mixin conflicts with other worldgen/optimization mods (e.g., Lithium/C2ME).
- **Problem 2:** Patch headers use absolute Windows paths (`a/C:\Users\SHC\Desktop\bebbe\_build\port-src\...`), making `git apply` non-portable.
- **Fix:** Replace absolute paths with relative paths (`a/common/src/...`, `b/src/...`); document `@Overwrite` conflict risk in `README.md` and prefer `@Inject`/`@WrapOperation` where feasible.

### H3. `CoreEvents.java:342` — Legacy Pre-1.21.5 `CustomName` NBT Format & Unchecked Parse
- **File:** `port/mods-src/oalgocraft-core/src/main/java/com/oalgocraft/core/events/CoreEvents.java`
- **Line 342:** `{CustomName:'"The Singularity"',...}` uses legacy JSON-string NBT format. MC 1.21.5+/26.x uses text component NBT (`CustomName:"The Singularity"` or structured compound). Also `cataclysm:ender_guardian` is ARR/`CC-BY-NC-ND-4.0` and absent on 26.4, so summoning fails silently at runtime.
- **Line 285:** `Integer.parseInt(...substring("attunement_age".length()))` throws uncaught `NumberFormatException` if any `attunement_age*` item has a non-numeric suffix. Guard with `try/catch` or parse via regex.
- **Lines 233-255:** Curios `IItemHandler` eject was completely removed with **no runtime warning log** (locked items in Curios slots silently bypass Age lock!). Log a one-time warning when `curios` is loaded until migrated to `ResourceHandler<ItemResource>`. Same one-time warning for stubbed `AccessoriesCompat.eject`.

### H4. `run-client.ps1` — Dead Parameters & Missing Vulkan Backend Enforcement
- **File:** `port/platform/run-client.ps1` (lines 2-3, 29-37)
- **Problems:**
  - `$MaxMemGB` and `$Username` are declared as `param(...)` but **never passed** to `gradlew.bat runClient` or `client-harness/build.gradle`.
  - `$GraphicsApiVulkan` only writes `onboardAccessibility:false` to `options.txt`; it does not explicitly enforce Vulkan backend config.
  - Hardcodes `C:\Users\SHC\Desktop\bebbe\_build\gradle-home` (line 24).
  - Running `gradlew.bat runClient --no-daemon` on every launch incurs full Gradle startup overhead and omits Java 25 LTS flags.
- **Fix:** Wire `$MaxMemGB` and `$Username` through Gradle properties (`-Poalgo.maxMemGB=...`, `-Poalgo.username=...`) or launch the generated script directly with Java 25 flags (see Java 25 section).

### H5. `run-server.ps1` — Missing `-Dneoforge.readTimeout=300` (Required by `KeepAliveGraceMixin`)
- **File:** `port/platform/run-server.ps1` (lines 22-29) vs `KeepAliveGraceMixin.java:17`
- **Problem:** `KeepAliveGraceMixin` explicitly instructs: *"Pair with `-Dneoforge.readTimeout=300` on the server."* `run-server.ps1` omits it, omits `-Dfile.encoding=UTF-8`, omits `--world` parameter, and hardcodes `-Xms1G` regardless of `$MaxMemGB`.

### H6. License Verification Discipline (`hybrid-api` Precedent)
- `port/patches/hybrid-api/README.md` caught a real trap: Modrinth claims `MIT`, but the GitHub repo `LICENSE` is **`Hybrid Labs - All Rights Reserved`**.
- `port/patches/azimuth-api/README.md` has **NO `LICENSE` file** in the repo root (only Modrinth + `gradle.properties`).
- **Rule enforced for `@w3-libs-a`, `@w3-libs-b`, `@w3-attesa-26x`, `@w3-bump`:** Always verify the raw repo `LICENSE` file BEFORE modifying/porting anything. Never trust Modrinth metadata alone.

### H7. `oalgocraft-core` Gameplay Regressions & Dead Code (Documented 26.4 Guards)
- `QuestAgeProgression.java`:
  - `highestCompletedAge()` always returns `MIN_AGE` (1) and `unlockTeam()` only unlocks the claimant (no team sync until FTB Quests 26.4 arrives).
  - Lines 52-57: `ageByQuestId()` is **dead code**.
  - Line 71: allocates `ConcurrentHashMap` inside a `synchronized` method only to immediately call `Map.copyOf(parsed)` — use plain `HashMap`.
- `AgeCommands.java:213-218`: `writeRecipes()` silently emits header-only `recipes.tsv` and returns `0`, breaking downstream validators (`check_quest_content.py`, `validate_ages.py`) without warning. Log a `WARN` explicitly when running `/oalgocraft dump`.
- `PaviseBlockEntityMixin.java:28`: `saveAdditional(CompoundTag, HolderLookup.Provider)` is a **dead 1.21.1 signature** (MC 1.21.6+/26.x uses `ValueOutput`). `require = 0` prevents crash, so it will silently do nothing once Epic Knights updates.

---

## MEDIUM Findings

### M1. `oalgocraft-client/build.gradle:69` — Broken `installToPack` Path
- `def modsDir = file('../../mods')` resolves to `port/mods` (nonexistent) instead of `_build/port-26-jars`. Leftover from 1.21.1 `modsrc/`.

### M2. `oalgocraft-client/src/main/java/com/oalgocraft/client/mixin/TitleButtonMixin.java`
- Line 24: `button.isHovered()` drops keyboard/gamepad focus highlight; use `button.isHoveredOrFocused()`.
- Lines 16, 33, 34: calls `Minecraft.getInstance()` **3 times per button per frame**. Bind `final Minecraft mc = Minecraft.getInstance();` and `final Font font = mc.font;` once.
- Line 32: uses FQCN `net.minecraft.client.gui.components.SpriteIconButton` instead of import.

### M3. `oalgocraft-client` Missing `LoadingLogoTextureMixin`
- Removed during port copy because `LoadingOverlay$LogoTexture` became `VanillaTextureProvider2d`. Loading splash currently falls back to vanilla Mojang branding (needs 26.4 hook once runtime-tested).

### M4. `oalgocraft-core` Unused Imports & Misplaced Javadoc
- `CoreEvents.java`: unused imports (`EntityCapability` line 32; check `Objective` line 29, `BlockEvent` line 44, `CommandSyntaxException` line 11). Two stacked Javadoc blocks orphaned before `ACCESSORIES_LOADED` (lines 220-232).
- `AgeCommands.java:4`: unused import `StringArgumentType`.
- `AgeJeiPlugin.java:9, 19`: unused imports `UidContext`, `EnumSet`.
- `oalgocraft-core/src/main/resources/META-INF/neoforge.mods.toml`: missing optional `[[dependencies]]` entry for `accessories`.

### M5. `port/platform/bootstrap.ps1` — Unverified NeoForge Installer Download
- JDK 25 download checks SHA-256 (good), but `neoforge-26.4.0.32-beta-installer.jar` (lines 47-50) is downloaded with **no checksum verification**. Add SHA-256/SHA-512 check against Maven `.sha1`/`.sha256` sidecar.

### M6. `port/platform/client-harness/build.gradle`
- Lines 17, 22 hardcode `C:/Users/SHC/Desktop/bebbe/_build/port-26-runtime/...`.
- Line 18 uses legacy `systemProperty 'forge.logging.console.level', 'info'` — confirm whether NeoForge 26.4 still reads `forge.*` or prefers `neoforge.*`.

### M7. `port/mods-src/oalgocraft-core/gradle.properties:4` & `oalgocraft-client/gradle.properties:2`
- `oalgocraft-core` disables Gradle build cache (`org.gradle.caching=false`) while `oalgocraft-client` enables it.
- `oalgocraft-client` disables Gradle daemon (`org.gradle.daemon=false`), slowing iterative dev builds.

---

## OPTIMIZATION Findings — Native Vulkan (RenderPearl / `lwjgl-vulkan` / `lwjgl-sdl`)

### V1. `TitleScreenMixin.java:25-39` — 3x Overdraw & Precision Drift on 4K Parallax Layers
- **File:** `port/mods-src/oalgocraft-client/src/main/java/com/oalgocraft/client/mixin/TitleScreenMixin.java`
- **Issue 1 (GPU fill-rate / overdraw):** `FAR` (2880×1080) and `NEAR` (3840×1080) draw `drawnWidth = screenWidth * textureWidth / 1920` (up to **2× viewport width**) at `x = -offset`, relying on clipper to discard half the quad every frame. Plus 3 uncompressed RGBA textures (`~37.3 MB` VRAM before mipmaps).
- **Fix:** Draw strictly to `(0, 0, screenWidth, screenHeight)` and pan via **UV offset**:
  ```java
  float u = (float) offset * textureWidth / drawnWidth;
  int regionW = Math.max(1, screenWidth * textureWidth / drawnWidth);
  graphics.blit(GuiPipeline.TEXTURED, texture, 0, 0, u, 0.0F, screenWidth, screenHeight,
          regionW, 1080, textureWidth, 1080);
  ```
- **Issue 2 (float precision drift):** `long time = System.nanoTime() / 1_000_000L` loses mantissa precision over long uptimes when multiplied in `double`. Anchor with `private static final long START_NANOS = System.nanoTime();` and compute `(System.nanoTime() - START_NANOS) / 1_000_000L`.
- **Issue 3:** Mark helper `drawLayer` with `@Unique`.

### V2. NeoForge `EARLYDISPLAY` GL 3.3 Splash Window Overhead
- Empty client boot log confirmed NeoForge `EARLYDISPLAY 13.0.0` still spins up a transient OpenGL 3.3 splash window before handing off to MC 26.4's native Vulkan (`com.mojang.renderpearl.backend.vulkan.VulkanBackend`).
- **Recommendation:** Test disabling the GL early splash window (`fml.earlyprogresswindow` / `earlyWindowControl=false` in `config/fml.toml`) on MC 26.4 client runs so the process stays 100% Vulkan + `lwjgl-sdl` without creating/destroying an unnecessary GL context on startup.

### V3. `TitleScreenEvents.java:49` — Uncached String & Logger Lookup
- Line 49 passes raw `String` `"A JOURNEY THROUGH SIXTEEN AGES"` on every title screen frame — cache as `private static final Component TAGLINE = Component.literal("A JOURNEY THROUGH SIXTEEN AGES");`.
- Line 30 calls `LogUtils.getLogger()` inline instead of a `private static final Logger LOG`.

### V4. `VoskNatives.java:55` — Unconditional DLL Overwrite on Startup
- Always calls `Files.copy(in, dir.resolve(name), REPLACE_EXISTING)` when `voicespells` is present. Check `Files.exists(target) && Files.size(target) == expectedSize` (or skip if already identical) to avoid disk I/O and Windows file-lock errors.

---

## OPTIMIZATION Findings — Java 25 LTS (Verified on Temurin `25.0.5.1+2-LTS`)

Verified directly via `C:\Users\SHC\Desktop\bebbe\_build\jdk25\bin\java.exe -XX:+UnlockExperimentalVMOptions -XX:+PrintFlagsFinal -version`:

| Flag | JDK 25 Status | Default | Impact for 400+ Mod MC 26.4 |
|---|---|---|---|
| `-XX:+UseCompactObjectHeaders` (JEP 519) | `{product lp64_product}` | `false` | **HIGH:** 12B -> 8B object headers across millions of `BlockState`/chunk/registry/map objects; ~10–20% lower heap & better cache locality |
| `-XX:AOTCacheOutput=<file>` / `-XX:AOTCache=<file>` (JEP 483/514/515) | `{product}` | empty | **HIGH:** Single-step AOT class loading & linking cache dramatically cuts 400+ mod cold startup time |
| `-XX:+UseStringDeduplication` | `{product}` | `false` | **MEDIUM:** Deduplicates massive repeated `Identifier`/tag/lang/recipe strings on G1 heap |
| `-XX:+DisableExplicitGC` | `{product}` | `false` | **MEDIUM:** Blocks mods from triggering stop-the-world `System.gc()` |
| `-XX:MaxGCPauseMillis=100` | `{product}` | `200` | **MEDIUM:** Tighter frame-time / tick-time pause target |
| `-XX:G1PeriodicGCInterval=60000` | `{manageable}` | `0` | **LOW (server):** Returns idle committed heap to OS |
| `-XX:+ParallelRefProcEnabled` | `{product}` | **`true`** | Already ON in JDK 25 — do **not** add redundantly |
| `-XX:+UseFastUnorderedTimeStamps` | `{experimental}` | **`true`** | Already ON in JDK 25 |

### Concrete Recommended JVM Flag Set for `port/platform/run-server.ps1`
```powershell
$argsList = @(
    "-Xms${MaxMemGB}G"
    "-Xmx${MaxMemGB}G"
    "-Dfile.encoding=UTF-8"
    "-Dneoforge.readTimeout=300"
    "-XX:+UseCompactObjectHeaders"
    "-XX:+UseG1GC"
    "-XX:+UseStringDeduplication"
    "-XX:+DisableExplicitGC"
    "-XX:MaxGCPauseMillis=100"
    "-XX:+UnlockExperimentalVMOptions"
    "-XX:G1NewSizePercent=30"
    "-XX:G1MaxNewSizePercent=40"
    "-XX:InitiatingHeapOccupancyPercent=20"
    "-XX:G1ReservePercent=15"
    "-XX:SurvivorRatio=32"
)
# Optional AOT cache (JEP 514/515): if $AotCache exists, append "-XX:AOTCache=$AotCache"
```
*(Measure before/after with JFR/boot time once the 104 `BUMP` mods are loaded.)*

### Java 25 / Hot-Path Optimizations in `port/mods-src/oalgocraft-core/`
1. **`CoreEvents.java:202-203, 276-282, 327`:** Replace `.identifier().toString().equals(...)` and `BuiltInRegistries.ITEM.getKey(...).toString().equals(...)` with `static final Identifier` / `ResourceKey<Level>` / `Item` reference equality (zero string allocation on `LivingDeathEvent`, `PlayerInteractEvent`, and inventory scans).
2. **`CoreEvents.java:356-384` (`hasAllRelics`):** Currently does `16 × 41 = 656` registry string lookups per catalyst click. Replace with a single inventory pass updating an `int bitmask` against a cached `Map<Item, Integer>` (or `Set<Identifier>`).
3. **`CoreEvents.java:146`:** Guard `state.getBlock().asItem() != Items.AIR` before allocating `new ItemStack(...)` on every block-entity right-click.
4. **`CoreEvents.java:273, 296, 324, 328, 332, 347, 352` & `ClientEvents.java:29`:** Cache static `Component.literal(...)` messages as `static final Component` constants instead of allocating on every notice / tooltip hover.
5. **`QuestAgeProgression.java:71`:** Replace `ConcurrentHashMap` with `HashMap` inside `synchronized readUnlockMap`.
