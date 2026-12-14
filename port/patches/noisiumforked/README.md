# noisiumforked

- **Upstream**: https://github.com/coredex-source/noisium
- **Branch/Base**: `dev/26.2` (MC `26.2-pre-2`, commit `33660e8`, Fabric-only, Java 25)
- **License**: `LGPL-3.0-only` (verified locally)
- **Status**: `OPTIMIZED_AND_COMPILED` (Wave 5: replaced all `@Overwrite` mixins with `@Redirect` and dropped redundant `ChainedBlockSourceMixin`)
- **Built jar**: `_build/port-26-jars/noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` (14,542 bytes)
- **Diff patch**: `port/patches/noisiumforked/changes.patch.txt` (12,165 bytes)

## Port & Optimization summary (Wave 2 + Wave 5)
Built in standalone NeoForge 26.4 project `_build/port-src/noisiumforked-nf26.4/` (`net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, Gradle `9.9.4`, Java 25).

MC 26.4 rewrote the worldgen pipeline (`DensityFunctionCompiler` / `MaterialSystem` / `ChunkTerrainBuilder` / `BiomeResolver.fillSection`). Each upstream mixin was audited against the decompiled MC 26.4 sources:

- **`ChainedBlockSourceMixin` — REMOVED (Wave 5)**: In MC 26.4, `SequenceRule.compile` already compiles into a `RuleEvaluator[]` array and iterates with `for (RuleEvaluator rule : sequence)`, which `javac` compiles to identical indexed-array bytecode (`aaload`/`iinc`/`if_icmpge`). Keeping an `@Overwrite` offered zero speedup and risked mod incompatibility.
- **`NoiseChunkGeneratorMixin` — `@Overwrite` -> `@Redirect` (Wave 5)**: Targets `net.minecraft.world.level.levelgen.ChunkTerrainBuilder`:
  - `@Redirect` on `LevelChunkSection.setBlockState(...)` inside `setBlock` -> writes directly via `section.getStates().getAndSetUnchecked(x, y, z, state)`.
  - `@Redirect` on `LevelChunkSection.release()` inside `fillChunk` -> calls `section.recalcBlockCounts()` once per section before `section.release()` (accurately updating `fluidCount`).
- **`LithiumNoiseChunkGeneratorMixin` — `@Overwrite` -> `@Redirect` (Wave 5)**: Identical `@Redirect` implementation for Lithium compatibility (`!C2ME && Lithium`).
- **Removed obsolete mixins** (subsumed by MC 26.4):
  - `GenerationShapeConfigMixin` (`NoiseSettings` is now `record NoiseSettings(int minY, int height)` with no `getCellWidth()` / `getCellHeight()`).
  - `ChunkSectionMixin` (`BiomeResolver.fillSection` already loops `y -> z -> x` with `setUnchecked`).
  - `LevelChunkSectionAccessor` (no longer needed once `recalcBlockCounts()` is used).

## Verification
- **Build**: `gradle build --no-daemon --console=plain` (Gradle `9.9.4`, JDK 25) -> `BUILD SUCCESSFUL in 2m 43s` (0 errors).
- **Server boot + worldgen smoke test** (`_build/port-26-runtime/server/` with `--world noisium_test_world`):
  - Loaded `Noisium (NeoForge 26.4 Port) 2.8.5+mc26.4-neoforge`, `Loaded Noisium config from resource`.
  - `Preparing spawn area: 100%` -> `Done (3.278s)! For help, type "help"`.
  - Zero mixin errors, warnings, or exceptions. Test world and temporary mod jar removed afterwards.
