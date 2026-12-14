# noisiumforked

- **Upstream**: https://github.com/coredex-source/noisium
- **Branch/Base**: `dev/26.2` (MC `26.2-pre-2`, commit `33660e8`, Fabric-only, Java 25)
- **License**: `LGPL-3.0-only` (verified locally)
- **Status**: `PORTED_AND_VERIFIED` (builds cleanly and passes MC 26.4 dedicated server boot + spawn worldgen)
- **Built jar**: `_build/port-26-jars/noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` (17,649 bytes)
- **Diff patch**: `port/patches/noisiumforked/changes.patch.txt` (23,179 bytes)

## Port summary (Wave 2)
Built in standalone NeoForge 26.4 project `_build/port-src/noisiumforked-nf26.4/` (`net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, Gradle `9.9.4`, Java 25).

MC 26.4 rewrote the worldgen pipeline (`DensityFunctionCompiler` / `MaterialSystem` / `ChunkTerrainBuilder` / `BiomeResolver.fillSection`). Each upstream mixin was mapped cleanly against the decompiled MC 26.4 sources:

- **`ChainedBlockSourceMixin`** — ported from `MaterialRuleList.calculate` to `net.minecraft.world.level.levelgen.material.rule.SequenceRule.compile(MaterialRuleContext)`: replaces the enhanced `for-each` loop over compiled `RuleEvaluator[]` with an indexed `for` loop.
- **`NoiseChunkGeneratorMixin`** — ported from `NoiseBasedChunkGenerator.doFill` / `lambda$fillFromNoise$0` to `net.minecraft.world.level.levelgen.ChunkTerrainBuilder.fillChunk` / `setBlock`:
  - Reuses `chunk.getSections()` once with reverse indexed `fori` loops for `acquire()` / `release()`.
  - Writes directly via `section.getStates().getAndSetUnchecked(...)` in `setBlock`.
  - Calls `section.recalcBlockCounts()` once per section in `finally` before `release()` (safe even when `extendFrozenOcean` / `fillColumn` overwrites blocks, and accurately updates the new `private short fluidCount` field introduced in MC 26.4).
- **`LithiumNoiseChunkGeneratorMixin`** — ported identically to `ChunkTerrainBuilder` for Lithium compatibility (`!C2ME && Lithium`).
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
