# ends-delight (26.4 NeoForge Port)

- **Origin:** `FoggyHillside/End-s-Delight` (`1.21.1`, `MIT`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/ends_delight-26.4-2.6.1+neoforge.1.21.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `neoforge.mods.toml` for MC `26.4` + NeoForge `26.4.0.32-beta` + MDG `2.0.150` + `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`.
- Updated `EndsDelight.java` (`ModConfig.Type.SYNCED`, `RegisterEvent` on `ClientRegistries.BLOCK_ENTITY_RENDERER` using FD's `DefaultStoveRenderer<EndStoveBlockEntity>::new`) and `EndStoveRenderer.java`.
- Migrated `ModBlocks`, `ModBlockEntityTypes`, `ModItems`, `ModMaterials` (`ToolMaterial` + 4 repair item tags in `data/ends_delight/tags/item/`), `FoodList` + new `ConsumableList` (`Consumable` components for fast foods and status effects).
- Updated `ChorusSucculentBlock`, `ChorusFruitPieBlock`, `DragonLegBlock` (`InteractionResult`, `sendOverlayMessage`, `Prediction.SERVER_ONLY`, `PushReaction.POPPED`, `BlockSoundSets.WOOD`), `EndStoveBlock`, `EndStoveBlockEntity` (`ItemStacksResourceHandler`), `Utils`, `EndermanGristleItem`, `EndermanGristleTransport` (`hurtServer`, `BlockTags.CONSUMABLE_DOES_NOT_TELEPORT_TO`, `EventHooks.onItemConsumptionTeleport`), `EDModDamageTypes`, and `DragonToothKnifeEvent` (`Identifier`).
- Migrated `ModBiomeFeatures` & `ChorusSucculentFeature` to MC 26.4 `Registries.FEATURE_TYPE` / `Feature` + `IntProviders`, all 6 `event/loot/*AdditionModifier` classes to NeoForge 26.4 `LootModifier(condition, priority)`, 9 loot modifier JSONs (`conditions` -> `condition`), `worldgen/feature/chorus_succulent.json`, and 75 recipe JSONs.
