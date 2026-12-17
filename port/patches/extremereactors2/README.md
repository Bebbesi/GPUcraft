# extremereactors2 (`ZeroNoRyouki/ExtremeReactors2`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/ZeroNoRyouki/ExtremeReactors2` (`1.21.1` / `2.4.28`; local workspace `_build/port-src/extremereactors2`)
- **License:** `MIT`
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25` (`options.release = 25`), `ZeroCore2:26.4-2.4.21` (`mavenLocal()`)
- **Output Artifact:** `ExtremeReactors2-26.4-2.4.28.jar` (`2,427,493` bytes)
- **Status:** `PORTED_BUILT_VERIFIED` (`compileJava` + `jar` succeeded; `scan_gl.py`: `GL_SCAN=0/0/0/0/0 GL11=0`)
- **Diff patch:** [changes.patch.txt](changes.patch.txt)

## Summary of MC 26.4 / NeoForge 26.4 Changes

### Build & Registry Migration
- `build.gradle`: excluded legacy datagen source tree (`it/zerono/mods/extremereactors/datagen/**`) from main compilation while retaining `src/generated/resources`.
- `Config.java`: `ModConfig.Type.COMMON` -> `ModConfig.Type.SYNCED`.
- `Content.java`: updated `BLOCKS.registerBlock` / `ITEMS.registerItem` to `Supplier<Properties>` factories, `MapColor`, `BlockSoundSets`, `PushReaction.POPPED`, `noCollision()`, `ExtendedMenuSupplier`, `DeferredHolder` types for menu screens and BERs, and eliminated the `Blocks`/`Fluids`/`Items` `<clinit>` cycle via lazy `Supplier` wrappers on fluid blocks, bucket items, and fluid properties (`ReactorFluidType.createFluidProperties`).
- Migrated fluids off removed `FluidType` + dual `_SOURCE`/`_FLOWING` registrations onto single `BaseFlowingFluid` registrations per fluid (`ReactorFluidType.createFluidProperties(...)`, `Fluid.Properties.bucketItem(...)`, `SoundActions.BUCKET_EMPTY`, `ReactantFluidBlock` 6-arg `entityInside` with `InsideBlockEffectApplier`).

### Transfer API, Serialization, Commands & Gameplay
- Migrated capabilities and handlers across `ExtremeReactors`, `PassiveFluidPortBlock`, `FluidContainer`, `IFluidContainer`, `AbstractFluidGeneratorMultiblockController`, `MultiblockReactor`, `MultiblockTurbine`, `MultiblockFluidizer`, `MultiblockReprocessor`, and all access/fluid/power port & injector block entities onto NeoForge 26.4 `Capabilities.{Item,Fluid,Energy}.BLOCK`, `ResourceHandler<FluidResource>`, `ResourceHandler<ItemResource>`, `EnergyHandler`, `Transaction`, `ResourceHandlerUtil`, and `FluidUtil.interactWithFluidHandler`.
- Migrated `CompoundTag` reads to `Optional` / `*Or` accessors, `DataComponentInput` -> `DataComponentGetter`, `Math.clamp`, `Identifier` (`IdentifierArgument`, `Identifier.validPathChar`), `ExtremeReactorsCommand` Brigadier arguments onto MC `26.4` `FloatArgument` / `StringArgument` (`SerializableArgument`) and `.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))`, `OreBiomeModifier.modify(RegistryAccess, ...)`, `IModRecipe` `group()`/`showNotification()`, `MobEffects.{SLOWNESS,SPEED,HASTE}`, and `Fluid.getBucket()` `ResourceKey<Item>` lookup.

### RenderPearl Models, BlockEntityRenderers & Client Events (0 GL/GLFW)
- `ClientProxy.java`: migrated BERs (`TurbineRotorBearingEntity`, `ReprocessorCollectorEntity`, `FluidizerControllerEntity`) and menu screens onto `DependentDeferredRegister`, fluid visuals onto `RegisterFluidModelsEvent`, block colors onto `RegisterColorHandlersEvent.BlockTintSources`, reload listeners onto `AddClientReloadListenersEvent` + `PreparableReloadListener`, standalone models onto `ModelEvent.RegisterStandalone`, and removed obsolete `ItemBlockRenderTypes`.
- Migrated `ReactorFuelRodModel` / `ReactorFuelRodModelBuilder` onto `DynamicBlockStateModel`, `SimpleModelWrapper`, `QuadCollection`, `FaceBakery.bakeQuad`, `ReactorFuelRodBlockColor` (`BlockTintSource`), and `ClientFuelRodsLayout` (`BakedQuad.FLAG_TRANSLUCENT`).
- Migrated `TurbineRotorModelBuilder`, `RotorDescriptor`, `RotorBearingEntityRenderer`, `ReprocessorCollectorRender`, `FluidizerClientTankData`, and `FluidizerControllerEntityRenderer` onto `BlockStateModel`, `BlockEntityRenderer<T, S>` / `BlockEntityRenderState`, `SubmitNodeCollector`, `ItemModelResolver` / `ItemStackRenderState`, and `GuiTheme` `PreparableReloadListener`.

### MC 26.4 Resources
- Added Client Item definitions (`assets/bigreactors/items/*.json`) for all 114 items (102 generated block/material items, `wrench`, `erguide`, and all 10 fluid buckets migrated to `"type": "neoforge:fluid_container"`), removing obsolete `"loader": "neoforge:fluid_container"` entries from `models/item/*_bucket.json`.
- Cleaned `*_flowing` fluid IDs out of `data/c/tags/fluid/*.json`, renamed `data/bigreactors/tags/blocks/dry_ice.json` -> `data/bigreactors/tags/block/dry_ice.json`, moved `data/thermal/recipes/machine/*.json` -> `data/thermal/recipe/machine/*.json`, migrated `worldgen/configured_feature/*.json` -> `worldgen/feature/*.json` (flattening `"config"` and `"Name"` BlockStates and normalizing `VerticalAnchor` single-key entries in `worldgen/placed_feature/*.json`), and updated all 155 `minecraft:recipe_unlocked` advancements from `"recipe"` to `"recipes"` arrays.
