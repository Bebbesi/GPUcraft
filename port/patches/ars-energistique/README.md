# Ars Énergistique (`arseng`) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream**: `62832/ArsEnergique` (`2.1.1-beta`, base commit `7a5e2ab`)
- **License**: `LGPL-3.0-only`
- **Dependencies**:
  - `net.neoforged:neoforge:26.4.0.32-beta`
  - `com.hollingsworth.ars_nouveau:ars_nouveau-26.4:5.14.0`
  - AE2 26.4 (`AE2-Suite-26.4.jar`)

## Port Summary
- Updated Gradle / NeoGradle 7.1 build configuration (`settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`) for MC 26.4 / Java 25 and local Ars Nouveau 26.4 Maven artifact.
- Ported NeoForge 26.4 registries & configs (`ModConfig.Type.LOCAL`, `DeferredRegister.Blocks.registerBlock`, `BlockEntityType` constructor, `DependentDeferredRegister.BlockEntityRenderers`), block/fluid/interaction APIs (`BlockSoundSets`, `Fluids.WATER.getSource()`, `ScheduledTickAccess`, `InteractionResult`, `Prediction.SERVER_ONLY`, `ValueInput`/`ValueOutput` serialization).
- Ported AE2 26.4 integration (`Actionable` ternary conversion, `AEKeyRendering`/`AEKeyRenderer<SourceKey, RenderState>` with `SpriteId`/`Blitter`/`SubmitNodeCollector`, `CubeBuilder` + `QuadInstance` in `MESourceJarBlockEntityRenderer`, 5-arg `appendHoverText`, removed `@PartModels` Java annotations).
- Added MC 26.4 `assets/arseng/items/*.json` item definitions (with AE2 tint sources for cells and cable acceptor) and `assets/arseng/ae2/parts/*.json` part model definitions.
- Pre-boot & server boot fixes: fixed `META-INF/neoforge.mods.toml` (`[[dependencies.arseng]]` + `neoforge`/`minecraft` dependencies), migrated all vanilla + `ars_nouveau:enchanting_apparatus` recipe ingredients to MC 26.4 string/tag format, updated `ae2:chest` -> `ae2:me_chest` across all 10 `portable_source_cell_*` crafting/disassembly recipes, updated `recipe_unlocked` advancement criteria `"recipe"` -> `"recipes"`, and migrated `data/arseng/loot_table/blocks/{me_source_jar,source_acceptor}.json` to MC 26.4 `"condition": { "type": "minecraft:survives_explosion" }`.
- Verified clean build (`BUILD SUCCESSFUL`) and bytecode scan (`GL_SCAN=0/0/0/0/0 GL11=0`).
