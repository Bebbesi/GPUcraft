# more-mekanism-processing (More Mekanism Processing)

- **Upstream**: https://github.com/gisellevonbingen-Minecraft/MoreMekanismProcessing
- **Branch/Base**: `1.21.1` (57 Java files, `mc_version=1.21.1`, `mod_version=6.8`, `mekanism_version=10.7.11.76`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (**100 errors** hit javac cap even after mechanical `ResourceLocation` -> `Identifier` & `net.minecraft.Util` -> `net.minecraft.util.Util` rename across 19 files; no jar emitted)

## Blocking API changes
- Mekanism 10.8 removed `ChemicalBuilder`, `ChemicalDeferredRegister`, `DeferredChemical`, `SlurryRegistryObject` (data-driven chemical registry migration required for `ChemicalDeferredRegister2`, `MMPSlurryBuilder`).
- MC 26.4 removed `ItemColor` and `RegisterColorHandlersEvent.Item` (item tint source data-driven model rewrite required).
- MC 26.4 `AbstractCookingRecipe` / `Ingredient.CODEC_NONEMPTY` / `RecipeSerializer` changes break `CookingTaggedOutputSerializer` and custom recipe types.
- NeoForge 26.4 removed `EventBusSubscriber.Bus`.

## Next steps
Wait for upstream 26.x branch or rewrite chemical registration (data-driven JSON/datapack), item tinting, and cooking recipe serializers against MC 26.4 + Mekanism 10.8.
