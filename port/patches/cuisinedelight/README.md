# cuisinedelight (MC 26.4 / NeoForge 26.4.0.32-beta Port Notes)

- **License:** LGPL-2.1 (`README.md` + `changes.patch.txt`).
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`.
- **Dependencies:** `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`, `com.tterrag.registrate:Registrate:MC26.4-1.6.0+nknown`, `dev.xkmc:l2serial:3.0.9+5`, `dev.xkmc:l2core:3.0.8+16`, `dev.xkmc:l2modularblocks:3.0.0`, JEI `32.4.0.8` (`compileOnly`).

## Port Summary
- Updated Gradle (`9.4.1`), MDG (`2.0.150`), Java `25`, `gradle.properties`, `neoforge.mods.toml`, and `cuisinedelight.mixins.json` (`JAVA_25`), excluding datagen-only (`CDConfigGen`, `RecipeGen`, `PlateCuisineBuilder`) and commented/external-mod-compat classes (`FoodAlex`, `FoodCroptopia`, `FoodDelight`, `DietEvents`, `Sol*Events`).
- Ported rendering & HUD to 26.4: `CookingOverlay` (`HudLayer` + `Matrix3x2fStack`), `PieRenderer` (`GuiElementRenderState` + `GuiPipeline.TEXTURED` + `TextureSetup`), `CommonDecoUtil`, `FoodItemDecorationRenderer` (`IItemDecorator`), `FluidRenderer` (`AtlasIds.BLOCKS` + `RenderTypes.translucentMovingBlock()` + `SubmitNodeCollector.submitCustomGeometry`), `CuisineSkilletRenderer` (`BlockEntityRenderer<T, S>` + `ItemModelResolver`), `SkilletBEWLR` (`SpecialModelRenderer` + `ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE` + composite `items/cuisine_skillet.json`).
- Ported `CuisineSkilletBlock`, `CuisineSkilletItem`, `BaseFoodItem`, `PlateItem`, `SpatulaItem`, `CookedFoodData` (`FoodProperties` + `Consumable` / `ApplyStatusEffectsConsumeEffect`), `FoodTypeIngredient` (`items()` / `SlotDisplay`), `BaseCuisineRecipe` (`RecipeMap`), `CopySkilletFunction` (`LootItemFunction` `MapCodec`), `SkilletUseEventListeners`, `EventListeners`, and `JEICompat`/`CuisineRecipeCategory`.
- Migrated resources: generated 25 `assets/cuisinedelight/items/*.json` and updated `items/cuisine_skillet.json` to `minecraft:composite` with `cuisinedelight:skillet` special model.
- Verified `:jar` build, nested `l2core` `neoforge.mods.toml` template expansion (`processResources`), and `scan_gl.py` (`GL_SCAN=0/0/0/0/0 GL11=0`).
