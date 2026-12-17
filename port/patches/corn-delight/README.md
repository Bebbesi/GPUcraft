# corn-delight (26.4 NeoForge Port)

- **Origin:** `CornDelight` (`_build/port-src/corn-delight`, `MIT`, 1.21.1 NeoForge)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Dependencies:** `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`, `cn.mcmod_mmf.mysterious_mountain_lib:mmlib:1.3.16-1.21.1`
- **Output:** `_build/port-26-jars/corn_delight-1.1.8-1.21.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `META-INF/neoforge.mods.toml` for `26.4` (`26.4.0.32-beta`, MDG `2.0.150`, Java 25) and `cn.mcmod_mmf.mysterious_mountain_lib:mmlib:1.3.16-1.21.1`.
- Migrated `CornDelight.java` (`ModConfig.Type.SYNCED`), `BlockRegistry.java` (`BlockSoundSets.WOOD`, `Blocks.WOOL.white()`), `PopcornBoxBlock.java` (`InteractionResult`, `SoundEvents.WOOL.breakSound()`, `Prediction.SERVER_ONLY`, `sendOverlayMessage`, `getCraftingRemainder().create()`, `Blocks.WOOL.yellow()`), `CobPipeItem.java` (`DataComponents.EQUIPPABLE`), `ItemRegistry.java` (`MobEffects.STRENGTH`, `villagerFood(1)` on `CORN`), `ClientSetupEvents.java` (replaced `MultiModelBakedModel` baking hook with native `assets/corn_delight/items/cob_pipe.json` `minecraft:select` `display_context`), and `VillageStructures.java` (`Identifier`, `lookupOrThrow`).
- Added `assets/corn_delight/items/*.json` for all 27 items, migrated `loot_modifiers/*.json` to single `"condition"` objects, converted `worldgen/configured_feature/patch_wild_corn.json` to `worldgen/feature/patch_wild_corn.json`, and replaced removed `VillagerTradesEvent` / `WandererTradesEvent` (`VillagerTradeHandler.java`) with MC 26.4 `villager_trade` and `tags/villager_trade` datapack JSONs.
