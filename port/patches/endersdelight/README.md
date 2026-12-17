# endersdelight (MC 26.4 / NeoForge 26.4.0.32-beta Port Notes)

- **License:** All Rights Reserved (`mod_license=All Rights Reserved` in `gradle.properties`; `README.md` only, no patch diff exported).
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`.
- **Dependencies:** `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`, JEI `32.3.0.7` (`compileOnly`).

## Port Summary
- Updated build tooling to MDG `2.0.150`, Java `25`, Gradle `9.4.1`, and `neoforge.mods.toml` for `26.4`.
- Ported client registration (`EndersDelightClient`) to `DependentDeferredRegister` (`BLOCK_ENTITY_RENDERERS.registerRenderer`, `PARTICLE_PROVIDERS.registerSpriteRegistration`) and `SingleQuadParticle` (`getLayer()`), `EndstoneStoveRenderer` (`DefaultStoveRenderer`), and `JEIPlugin` (`addCraftingStations`).
- Ported `EndstoneStoveBlock`, `EndstoneStoveBlockEntity`, `VoidPepperBush`, `VoidPepperBushBlockEntity`, `CustomBushBlock`, `ChorusFlameBlock`, `AmberveilMushroom`, `EtherealSaffronBush`, `EnderPhasingEffect`, `EnderPhasingHandler`, `EdDamageSource`, `EdBlockEntityTypes`, `EdBlocks`, `EdItems`, `EdFoods`, and `TooltipItem` to 26.4 APIs (`Identifier`, `FarmlandBlock`, `ValueInput`/`ValueOutput`, `ItemStacksResourceHandler`, `Entity#isInWater`/`isInWaterOrRain`, `setId`, `usingConvertsTo`, `BlockItem(..., useBlockDescriptionPrefix())`).
- Migrated resources: generated 37 `assets/endersdelight/items/*.json`, moved `worldgen/configured_feature` to `worldgen/feature` (`minecraft:overlay` + `id`/`properties`), updated `template_pool/end_house.json` (`"id"`), fixed `chorus_pie_slice.json` FD cutting `result.item`, and migrated `loot_modifiers/*.json` `conditions` -> `condition`.
- Verified `:jar` build and `scan_gl.py` (`GL_SCAN=0/0/0/0/0 GL11=0`).
