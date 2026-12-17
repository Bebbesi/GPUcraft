# more-mekanism-processing (More Mekanism Processing)

- **Upstream**: https://github.com/gisellevonbingen-Minecraft/MoreMekanismProcessing
- **Branch/Base**: `1.21.1` (46 non-datagen Java files, `mc_version=26.4`, `mod_version=6.8`, `mekanism_version=10.8.0`)
- **License**: `MIT` (verified locally)
- **Status**: `BUILD_GREEN` (**0 errors, 1 warning**, `0/0/0/0/0` GL, datagen + `EmptyExistingFileHelper` excluded)
- **Artifact**: `_build/port-26-jars/MoreMekanismProcessing-26.4-6.8.jar` (`701,289` B, `1,891` entries, `52` classes, `80` Mekanism 10.8 slurry JSONs, sha256 `cbc8c2df45521f7b30318803033820df6e3113864db1bc2ab5a9a6716aa27e55`)

## Summary of MC 26.4 / NF 26.4 / Mekanism 10.8 fixes
- **Mekanism 10.8 chemicals**: Migrated `MMPChemicals`, `MMPSlurry`, `MMPSlurryBuilder`, `ChemicalDeferredRegister2` to datapack `ResourceKey<Chemical>` / `CleanDirtySlurryId` (`MekanismRegistries.Keys.CHEMICAL`); removed `MMPChemicals.CHEMICALS.register(...)` from `MoreMekanismProcessing`; generated 80 slurry JSON definitions in `src/main/resources/data/moremekanismprocessing/mekanism/chemical/{clean,dirty}_*.json`.
- **Client / Config**: Cleared removed `RegisterColorHandlersEvent.Item` / `ItemColor` from `ClientHandler` and `CommonItemColor`; updated `MMPConfigs` (`@EventBusSubscriber`, `ModConfig.Type.LOCAL`/`SYNCED`, `FMLEnvironment.getDist()`).
- **Recipes & Serializers**: Migrated `CookingTaggedOutputSerializer` and `MMPRecipeSerializers` to `RecipeSerializer` record (`(MapCodec, StreamCodec)`); updated `BlastingTaggedOutputRecipe`, `SmeltingTaggedOutputRecipe`, `CrushingTaggedOutputRecipe`, `EnrichingTaggedOutputRecipe`, `InjectingTaggedOutputRecipe`, `PurifyingTaggedOutputRecipe`, `ChemicalCrystallizerTaggedOutputRecipe` to `Recipe.CommonInfo`, `*BookInfo`, `ItemStackTemplate`, `TypedInstance`, `ContextMap`.
- **Items / Tags / Integrations**: `ItemStatedMaterial` accepts `Item.Properties` and uses `getDescriptionId()`; `MMPItems` uses `BuiltInRegistries.ITEM.getValue(...)` and `registry.registerItem(...)`; `MaterialState` uses `commonTag("ores")`/`commonTag("storage_blocks")`; `MaterialTypeBuilder` uses `holder.getId()`; `RepresentationUtils` uses `SizedIngredient`; excluded `EmptyExistingFileHelper.java` in `build.gradle`; removed datagen-only `addBlockTags`/`addItemTags` from `IntegrationMod` and 6 subclasses.
