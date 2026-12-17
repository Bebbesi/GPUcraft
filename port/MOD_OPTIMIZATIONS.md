# Mod Optimizations & Wave 4 QA Caveat Resolutions (MC 26.4 / NeoForge 26.4.0.32-beta)

All rebuilds executed with portable Temurin JDK 25 (`25.0.5.1+2-LTS`), Gradle `9.9.4`, ModDevGradle `2.0.150`, and NeoForge `26.4.0.32-beta`. All updated `changes.patch.txt` files are UTF-8 (no BOM, `NUL=False`) with relative diff paths only.

## 1. `torchmaster` — `torchdump` Dimension Identifier Fix (**FIXED & REBUILT**)
- **Issue (`scassaballe-w4`)**: `CommandTorchmaster.SubCommands.DUMP_TORCHES` logged `level.dimension().registry()`, which prints `minecraft:dimension` instead of the actual dimension ID.
- **Fix**: Replaced with `level.dimension().identifier()` in `_build/port-src/torchmaster-nf26.4/src/main/java/net/xalcon/torchmaster/commands/CommandTorchmaster.java`.
- **Build & Jar**: `BUILD SUCCESSFUL in 5m 29s` (0 errors) -> `_build/port-26-jars/torchmaster-neoforge-26.4-26.4.0-port.jar` (`127,945 B`, `GL/RS_hits=0`).
- **Patch**: [changes.patch.txt](patches/torchmaster/changes.patch.txt) (`22,577 B`, UTF-8, no BOM, relative paths) and [README.md](patches/torchmaster/README.md).

## 2. `cerbons-api` — `openExtendedMenu` Extra-Data Writer (**FIXED & REBUILT**)
- **Issue (`scassaballe-w4`)**: `NeoForgeMenuTypeHelper.openExtendedMenu(...)` called `serverPlayer.openMenu(menuProvider)` and silently dropped `extraDataForge` because NeoForge 26.4 removed the 2-arg `openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)` overload.
- **Root Cause (verified in NeoForge `26.4.0.32-beta` sources)**: `ServerPlayer.openMenu(MenuProvider)` now serializes extra data via `IMenuProviderExtension#writeClientSideData(ServerPlayer, AbstractContainerMenu, RegistryFriendlyByteBuf)`.
- **Fix**: Wrapped `menuProvider` in a delegating `MenuProvider` inside `NeoForgeMenuTypeHelper.openExtendedMenu(...)` that preserves `getDisplayName()`, `createMenu(...)`, `shouldTriggerClientSideContainerClosingOnOpen()`, and overrides `writeClientSideData(...)` to call `menuProvider.writeClientSideData(...)` followed by `extraDataForge.accept(buffer)`.
- **Build & Jar**: `BUILD SUCCESSFUL in 1m 38s` (0 errors) -> `_build/port-26-jars/CerbonsAPI-NeoForge-26.4-1.5.0+mc26.4-neoforge.jar` (`244,310 B`, `GL/RS_hits=0`).
- **Patch**: [changes.patch.txt](patches/cerbons-api/changes.patch.txt) (`26,815 B`, UTF-8, no BOM, relative paths) and [README.md](patches/cerbons-api/README.md).

## 3. `atlas-lib` — `RenderingUtils.drawText` Audit (**DOCUMENTED — READ-ONLY**)
- **Coordination**: Left `atlas-lib` untouched to avoid interfering with `w5-fix-w3-and-boot`'s `FuelHandler` fix.
- **Audit (verified in MC `26.4.0.32-beta` sources)**: `Font.drawInBatch` and `Font.DisplayMode` were removed in MC 26.4. `Font.prepareText(...)` returns a `Font.PreparedText` that only draws when passed to `PreparedText.visit(Font.GlyphVisitor)` (or submitted via `GuiGraphicsExtractor.text` / `SubmitNodeCollector.submitText`).
- **Conclusion**: The legacy `RenderingUtils.drawText(PoseStack, ..., float, float, int, boolean)` signature has no `GuiGraphicsExtractor` or `SubmitNodeCollector` target, so it cannot draw directly inside that method without changing its public API. Downstream callers must migrate to `GuiGraphicsExtractor.text(...)` or a `PreparedText`-accepting helper.

## 4. `noisiumforked` — `@Overwrite` Removal & Refactor (**OPTIMIZED & REBUILT**)
- **Audit (verified in MC `26.4.0.32-beta` sources)**:
  - `SequenceRule.compile` already allocates a `RuleEvaluator[]` array and iterates `for (RuleEvaluator rule : sequence)`, which `javac` compiles to the same indexed-array bytecode as a manual `for (int i = 0; i < len; i++)` loop. **`ChainedBlockSourceMixin`** was therefore a redundant `@Overwrite` with zero speedup and was removed from `noisium-common.mixins.json`.
  - `ChunkTerrainBuilder.fillChunk` calls `section.acquire()` and `section.release()` without `recalcBlockCounts()`, and `setBlock` calls `section.setBlockState(..., false)` (per-block count updates).
- **Optimization**: Replaced all `@Overwrite` annotations in `NoiseChunkGeneratorMixin` and `LithiumNoiseChunkGeneratorMixin` with two targeted `@Redirect`s:
  1. `LevelChunkSection.setBlockState(...)` inside `setBlock` -> `section.getStates().getAndSetUnchecked(x, y, z, state)`.
  2. `LevelChunkSection.release()` inside `fillChunk` -> `section.recalcBlockCounts(); section.release();`.
  This keeps the full optimization (skips per-block count updates, recalculates `fluidCount`/block counts once per section) while remaining cross-mod compatible with other injectors into `ChunkTerrainBuilder`.
- **Build & Jar**: `BUILD SUCCESSFUL in 5m 32s` (0 errors) -> `_build/port-26-jars/noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` (`14,542 B`, down from `17,649 B`, `GL/RS_hits=0`).
- **Patch**: [changes.patch.txt](patches/noisiumforked/changes.patch.txt) (`12,165 B`, UTF-8, no BOM, relative paths) and [README.md](patches/noisiumforked/README.md).

## 5. Java 25/26+ & Vulkan Hot-Path Audit

### Bytecode GL / GLFW Scan (`_build/port-26-jars/`, 23 jars incl. nested `META-INF/jars/`)
- **Direct OpenGL (`org/lwjgl/opengl/`), OpenGLES (`org/lwjgl/opengles/`), GLFW (`org/lwjgl/glfw/`), `GlStateManager`, `blaze3d/opengl/`**: **0 hits across all 23 jars**.
- **`RenderSystem`-only references (2 jars, unchanged from W4)**:
  - `Mekanism-26.4-10.8.0.homebaked.jar`: `mekanism/client/render/lib/effect/LaserFeatureRenderer.class` (1 class)
  - `appliedenergistics2-26.4.0-homebaked.jar`: `appeng/client/renderer/spatialstorage/SpatialStorageSkyRenderer.class` (1 class)
- All other **21/23 jars** (including `oalgocraft-core`, `oalgocraft-client`, `rhino`, `torchmaster`, `CerbonsAPI`, `noisium`) are **100% CLEAN**.

### `oalgocraft-client` & `oalgocraft-core` Source Hot-Path Scan
- **`oalgocraft-client`**: **0 hits** across streams, explicit boxing, `String.format`, inline regex, GL/GLFW/`RenderSystem`, `new ArrayList<>()`, and `Optional.of`.
- **`oalgocraft-core`**: **0 hits** on explicit boxing, GL/GLFW/`RenderSystem`, and `Optional.of`. All `stream()` and `String.format()` hits are on cold paths (commands, rule loading, startup logging):
  - `AgeCommands.java` (2 streams — command dump only)
  - `BlockEntityTypeFixes.java` (1 stream — startup log only)
  - `RulesManager.java` (1 stream — reload summary log only)
  - `AgeRules.java` (2 streams in ctor/loader, 1 `String.format` in summary; `resolve()` checks `exemptIds` `HashSet` and `items` `HashMap` before iterating `patterns` regexes).
  - `StructureRules.java` (1 `String.format` in summary; 1 regex loop).
- **Optional future optimization**: If profiling ever shows pressure in `AgeRules.resolve(...)` during heavy modded inventory syncs, cache `Item -> Resolution` in an immutable/cleared map populated on rule reload (zero allocation after first lookup).
