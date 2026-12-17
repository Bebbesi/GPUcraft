# mekagenjei (MekaGenJei)

- **Upstream**: https://github.com/DevDyna/MekaGenJei
- **Branch/Base**: `21.1` (21 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.200`)
- **License**: `MIT` (verified locally)
- **Status**: `BUILT` (`mekagenjei-1.2.jar`, `42,652` B, `0/0/0/0/0` GL, copied to `_build/port-26-jars/`)

## Porting notes (MC 26.4 / Mekanism 10.8 / JEI 32.4)
- `zStatic.java` & `IGasCategory.java`: replaced `DeferredChemical<Chemical>` & `GeneratorsChemicals` with `ResourceKey<Chemical>` constants from `mekanism.api.chemical.ChemicalIds` (`HYDROGEN`, `ETHENE`, `STEAM`, `NUCLEAR_WASTE`, `SPENT_NUCLEAR_WASTE`, `POLONIUM`, `PLUTONIUM`, `FUSION_FUEL`, `DEUTERIUM`, `TRITIUM`).
- `utils/x.java`: `ResourceLocation` -> `Identifier`, `BuiltInRegistries.get` returning `Optional<Holder.Reference<T>>`, `Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(tag))`, added `chemical(ResourceKey<Chemical>)` lookup helper via `Minecraft.getInstance().level.registryAccess()`.
- `utils/Image.java`, `ItemIcon.java`, `BaseRecipeCategory.java`, `FuelCategory.java`, `FusionFuelCategory.java`, `PumpExtractionCategory.java`, `RadioactiveBarrelCategory.java`: migrated `GuiGraphics` -> `GuiGraphicsExtractor`, `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`, `PoseStack` -> `Matrix3x2fStack`, `Screen.hasShiftDown()` -> `Minecraft.getInstance().hasShiftDown()`, `drawString` -> `text`, `MekanismItems.FILTER_UPGRADE` -> `MekanismItems.UPGRADE`.
- `MonoGasCategory.java`, `FusionFuelCategory.java`, `GasBurningCategory.java`: migrated `MekanismJEI.TYPE_CHEMICAL` -> `MekanismJEI.chemicalStackHelper.getIngredientType()`, `ChemicalFuel.burnTicks()` -> `maxBurnPerTick()` / `energyPerTick()`.
- `MainPlugin.java`: `getPluginUid()` returns `Identifier`.
- `build.gradle`: excluded `**/datagen/**` (generated resources already present in `src/generated/resources`).
