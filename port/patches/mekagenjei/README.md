# mekagenjei (MekaGenJei)

- **Upstream**: https://github.com/DevDyna/MekaGenJei
- **Branch/Base**: `21.1` (21 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.200`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (**70 compile errors**; no jar emitted)

## Error summary (by file)
- `zStatic.java` (24 errors): `DeferredChemical<Chemical>` & `GeneratorsChemicals` replaced by data-driven chemical registry keys/holders in Mekanism 10.8.
- `utils/x.java` (9 errors): `ResourceLocation` -> `Identifier`, `Ingredient.of(TagKey)`.
- `client/jei/api/{FuelCategory,BaseRecipeCategory,IGasCategory,MonoGasCategory}.java` + categories (22 errors): `GuiGraphics` -> `GuiGraphicsExtractor`, `DeferredChemical` migration.
- `datagen/{Controller,client/DataLang}.java` (5 errors): NeoForge 26.4 datagen API changes.
- Other client/JEI helpers (10 errors).

## Next steps
Replace `DeferredChemical` references with Mekanism 10.8 chemical `ResourceKey`/`Holder` lookups and migrate `GuiGraphics` -> `GuiGraphicsExtractor` (optionally excluding `datagen/` since generated resources exist).
