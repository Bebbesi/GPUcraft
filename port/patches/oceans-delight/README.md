# oceans-delight (26.4 NeoForge Port)

- **Origin:** `Scouter456/Oceans_Delight` (`oceans_delight_1.21_neoforge`, `MIT`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/oceansdelight-neoforge-26.4-1.0.4.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `neoforge.mods.toml` for MC `26.4` + NeoForge `26.4.0.32-beta` + MDG `2.0.150` + `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`.
- Excluded legacy `datagen/**` from main compile sourceSet while keeping all `src/generated/resources` assets and migrated recipes/advancements.
- Updated `OceansDelight.java` and `ClientSetup.java` (`FMLClientSetupEvent` + `ItemBlockRenderTypes.setRenderLayer` via `ChunkSectionLayer` in `RenderLayerRegistration.java`).
- Migrated `ODBlocks` (`setId(ResourceKey)`), `ODFoods` (removed `.fast()` / `.effect(...)`), and `ODItems` (`ITEMS.register(name, id -> ...setId...)`, `KnifeItem` via FD `ModItems.knifeItem(...)`, `Consumable` components for fast food and food effects).
- Migrated 31 recipe JSONs and 27 advancement JSONs in `src/generated/resources/data/oceansdelight/` to MC 26.4 format (`{"item"}`/`{"tag"}` -> string ingredients, `minecraft:recipe_unlocked` `recipe` -> `recipes`).
