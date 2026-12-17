# barbequesdelight (MC 26.4 / NeoForge 26.4.0.32-beta Port Notes)

- **License:** LGPL-2.1 (`README.md` + `changes.patch.txt`).
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`.
- **Dependencies:** `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`, `com.tterrag.registrate:Registrate:MC26.4-1.6.0+nknown`, `dev.xkmc:l2serial:3.0.9+5`, `dev.xkmc:l2core:3.0.8+16`, `dev.xkmc:l2modularblocks:3.0.0`, JEI `32.4.0.8` (`compileOnly`), Jade `26.4.1` (`compileOnly`).

## Port Summary
- Updated Gradle (`9.4.1`), MDG (`2.0.150`), Java `25`, `gradle.properties`, `neoforge.mods.toml`, and `barbequesdelight.mixins.json` (`JAVA_25`), excluding datagen-only `BBQRecipeGen` / `*RecipeBuilder` classes.
- Ported `BarbequesDelight`, `BBQDClient`, `BBQOverlay` (`HudLayer` / `RegisterHudLayersEvent` / `GuiGraphicsExtractor`), `GrillBlockEntityRenderer`, `StorageTileRenderer` (`BlockEntityRenderer<T, S>` + `ItemModelResolver`), `CuttingBoardBlockMixin` (`InteractionResult`), `ClickStorageMethod`, `GrillBlock`, `GrillPlace`, `TrayBlock`, `StorageTileBlockEntity` (`VanillaContainerWrapper` / `Capabilities.Item.BLOCK`), `GrillBlockEntity`, and `BasinBlockEntity` (`ServerLevel.recipeAccess()`).
- Ported `FoodItem`, `BBQSkewerItem`, `BBQSandwichItem`, `SeasoningItem`, `BBQSeasoning`, `BBQSkewers`, `BBQDItems`, `BBQDRecipes`, `CombineItemRecipe`, `SimpleGrillingRecipe`, `SimpleSkeweringRecipe`, `GrillInfo` (`JadeUI.smallItem`), and JEI categories (`BaseRecipeCategory.getAll`, `addCraftingStations`, `addRichTooltipCallback`) to 26.4 `Consumable` / `DataComponents.CONSUMABLE` and `Identifier`.
- Migrated resources: generated 33 `assets/barbequesdelight/items/*.json` and 6 butcher `villager_trade` JSONs + `minecraft:tags/villager_trade/butcher/level_1.json`.
- Verified `:jar` build, nested `l2core` `neoforge.mods.toml` template expansion (`processResources`), and `scan_gl.py` (`GL_SCAN=0/0/0/0/0 GL11=0`).
