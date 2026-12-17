# rustic-delight (26.4 NeoForge Port)

- **Origin:** `PhantomWing/RusticDelight` (`version/1.21`, `MIT`), with 26.x datapack patterns cross-checked against upstream `fabric/26.3`
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/rusticdelight-neoforge-26.4-1.7.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `neoforge.mods.toml` for MC `26.4` + NeoForge `26.4.0.32-beta` + MDG `2.0.150` + `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`; excluded `datagen/**`, `compat/**` (uninstalled `ThirstWasTaken`), and datagen-only `ModConfiguredFeatures`/`ModPlacedFeatures`/`ModBiomeModifiers`.
- Updated `RusticDelight.java` (`ModConfig.Type.SYNCED`) and `Configuration.java` (`COMMON_CONFIG.isLoaded()` guard on `isEnabled()`).
- Migrated `ModBlocks` (`setId`, `Blocks.WOOL.white()`, `BlockSoundSets.WOOD`, `.noCollision()`), `ModItems` (`ITEMS.register(name, id -> ...setId...)`, `BlockItem` replacing `ItemNameBlockItem`, `ConsumableValues`, `DataComponents.VILLAGER_FOOD` on cotton boll/coffee beans/bell peppers), `FuelItem` (`DataComponents.COOKING_FUEL`), `FoodValues` + new `ConsumableValues`, `MilkCoffeeItem`/`ChocolateCoffeeItem` (`EventHooks.onEffectRemoved`), `PancakeBlock` (`EnumProperty<Direction>`, `Prediction.SERVER_ONLY`, `BlockSoundSets.WOOL` registry lookup), and `ModPotions`/`ModVillageStructures`/tags.
- Migrated `ModPlacementModifiers` & `ConfigurableRarityFilter` to 26.4 `MapCodec<? extends PlacementModifier>` / `PlacementFilter` interface, and `SquidsDropCalamariModifier` to 26.4 `LootModifier(condition, priority)` + `nextIntBetweenInclusive`.
- Preserved full villager/wandering trader trades and Haste potion brewing mixes via MC 26.4 datapack JSONs (`recipe/brewing/`, `villager_trade/`, `minecraft/tags/villager_trade/`) gated by `rusticdelight:config_boolean` conditions; migrated 287 recipes, 239 advancements, 10 loot modifiers, and 4 worldgen features (`worldgen/feature/` + `bell_pepper_block_patch_placed.json`).
