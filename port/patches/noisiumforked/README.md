# noisiumforked

- **Upstream**: https://github.com/coredex-source/noisium
- **Branch/Base**: `dev/26.2` (MC `26.2-pre-2`, Fabric-only, 16 Java files, Java 25)
- **License**: `LGPL-3.0-only` (verified locally)
- **Status**: `FAILED_API_REFACTOR` (MC 26.4 rewrote the targeted worldgen classes)

## Port attempt
- Created standalone NeoForge 26.4 project at `_build/port-src/noisiumforked-nf26.4/` (`net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, Java 25).
- Replaced `FabricLoader` in `ModUtil.java` with `ModList` / `FMLLoader` lookup, added `NoisiumNeoForge.java`, `META-INF/neoforge.mods.toml`, and converted `noisium.accesswidener` to `META-INF/accesstransformer.cfg`.
- `createMinecraftArtifacts` succeeded; `:compileJava` failed with **8 errors** due to major MC 26.4 worldgen changes (verified via `javap`):
  - `net.minecraft.world.level.levelgen.NoiseSettings` is now a 2-arg record `(int minY, int height)` — `getCellWidth()` / `getCellHeight()` no longer exist (`GenerationShapeConfigMixin` obsolete).
  - `net.minecraft.world.level.levelgen.DensityFunction` and `net.minecraft.world.level.levelgen.material.MaterialRuleList` no longer exist (`ChainedBlockSourceMixin` obsolete).
  - `NoiseBasedChunkGenerator` no longer has `doFill(...)` (`NoiseChunkGeneratorMixin` / `LithiumNoiseChunkGeneratorMixin` obsolete).
  - `BiomeResolver.getNoiseBiome(int,int,int,Sampler)` replaced by `getBiome(int,int,int)` and `fillSection(...)` (`ChunkSectionMixin` obsolete).

## Recommendation
Wait for upstream `coredex-source/noisium` to target MC 26.4's new worldgen pipeline (or evaluate whether MC 26.4's rewritten worldgen even needs Noisium). Do not ship obsolete mixins.
