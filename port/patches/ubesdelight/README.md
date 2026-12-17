# ubesdelight (MC 26.4 / NeoForge 26.4.0.32-beta Port Notes)

- **License:** MIT (`README.md` + `changes.patch.txt`).
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`.
- **Dependencies:** `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`, JEI `32.4.0.8` (`compileOnly`).

## Port Summary
- Updated Gradle (`9.4.1`), MDG (`2.0.150`), Java `25`, `gradle.properties`, `neoforge.mods.toml`, and `ubesdelight.mixins.json` (`JAVA_25`), excluding datagen (`data/**`), optional compat (`integration/{emi,rei,wthit}/**`), `RecipeUtil`, and `UDWildCropGeneration`.
- Replaced `MidnightLib` config with NeoForge `ModConfigSpec` in `Configuration` and migrated `VillagerEvents` to data-driven `villager_trade` JSONs (`farmer/level_1` + `wandering_trader/common`).
- Ported worldgen (`WildTertiaryCropConfiguration`, `WildTertiaryCropFeature` via `Feature` interface / `Registries.FEATURE_TYPE`, `BiomeIsOverworldPlacementModifier`, `AddFeaturesByFilterModifier`), advancements (`net.minecraft.advancements.triggers.*`), `BakingMatRecipe` / `UbesDelightRecipeSerializers`, and `DataComponents.DISPENSE_BEHAVIOR` behaviors (`BakingMatDispenseBehavior`, `BaseLeafFeastDispenseBehavior`, `DrinkableFeastDispenseBehavior`, including `ModifyDefaultComponentsEvent` for FD `cooked_rice`/`fried_rice`).
- Ported `UbesDelightBlocks`, `UbesDelightItems`, `FoodValues` (`FoodProperties` + `Consumable`), `RollingPinItem` (`ToolMaterial`), leaf feast / drinkable feast / cake / crop blocks (`BlockSoundSets`, 8-arg `updateShape`, 4-arg `getAnalogOutputSignal`, `BonemealSource`, `affectNeighborsAfterRemoval`, `finishUsingItem`, `sendOverlayMessage`), renderers (`BlockEntityRenderer<T, S>` + `ItemModelResolver`), and JEI integration (`RecipesReceivedEvent` + `GuiGraphicsExtractor`).
- Migrated resources: generated 125 `assets/ubesdelight/items/*.json`, moved `worldgen/configured_feature` -> `worldgen/feature` with flattened config, migrated `loot_modifiers/*.json`, migrated 6 `create/{milling,mixing}/*.json` recipes to Create 26.4 `"id"` outputs & `"processing_time"`, and added 8 `villager_trade` JSONs.
- Verified `:jar` build (`ubesdelight-neoforge-26.4-0.4.13.jar`) and `scan_gl.py` (`GL_SCAN=0/0/0/0/0 GL11=0`).
