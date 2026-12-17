# platform — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/ItsBlackGear/Platform` (branch `1.21.1`, commit `aad0b6c`; note `main` is `1.19.2`)
- **License**: `LGPL-3.0-only` (verified in `LICENSE.md`)
- **26.x branches**: None (only `1.16.5`, `1.20.1`, `1.21.1`, `main`)
- **Build & Status**: **`GREEN`** — `0` compiler errors, `jar` + `publishToMavenLocal` passed (`com.blackgear:Platform-neoforge-26.4:1.4.0.2640.1`)
- **Artifact**: `Platform-neoforge-26.4-1.4.0.2640.1.jar` (`555,440` B)
- **GL / GLES / GLFW / `GlStateManager` / `blaze3d/opengl` (`scan_gl.py`)**: **`0/0/0/0/0` (`GL11=0`)**
- **Build tooling**: MDG `2.0.150` + NeoForge `26.4.0.32-beta` + JDK 25 + AT (`accesstransformer.cfg`) green

## Summary of Changes (Wave 29 + T1.6 Completion)
1. **Architectury & Fabric Removal**: Rewired `@ExpectPlatform` classes directly to `com.blackgear.platform.*.neoforge.*Impl`, removed Fabric `@Environment` annotations and `net.fabricmc.api.*` imports.
2. **MC 26.4 Core & Registry Migrations**:
   - `ResourceLocation` → `Identifier`, `.location()` → `.identifier()` across `BuiltInCoreRegistry`, `RegistrarImpl`, `RegistryBuilder`, `CoreRegistryImpl`, `RegistryBuilderImpl` (NF `NewRegistryEvent`), `DynamicRegistryImpl` (`NewDatapackRegistryEvent`).
   - `ModInstanceBuilderImpl` (`FMLEnvironment.getDist().isClient()`), `EnvironmentImpl` (`EffectiveSide`, `ModConfig.Type` `LOCAL`/`SYNCED`), `PayloadDistributorImpl` (`ClientPacketDistributor`), `ItemRegistryImpl` (`SpawnEggItem` with `properties.spawns(...)`), `AttachmentRegistryImpl`, `EntityRegistry`, `BlockEntityTypeBuilder`, `BlockRegistry`, `BlockEntityTypeMixin`, `WoodTypeRegistryImpl`.
   - `LootModifier` / `LootModifierImpl` (`UniformContainerBase`, `HolderGetter.Provider`), `RegistryAwareJsonReloadListener` (`ExtraCodecs.JSON`), `MathAnimator` / `KeyframeAnimations` / `AnimatedModel` (`Model<?>`).
3. **Block Integration & Data Components**:
   - `BlockIntegrationImpl` + `DataMapHooksMixin` + `accesstransformer.cfg`: migrated furnace fuels to `DataComponents.COOKING_FUEL` (`ResolvableInt.Constant` / `ResolvableFloat.Constant`), compostables to `DataComponents.COMPOSTABLE` (`ContextIntProviders.COMPOSTABLE_*`, replacing deleted `ComposterBlock.getValue` / `ComposterBlockMixin`), dispenser behavior to `DataComponents.DISPENSE_BEHAVIOR`, strippables/flattenables via `DataMapHooksMixin.appendDatamapTransformers` (`BlockTransformers.AXE` / `SHOVEL`), and AT for `FireBlock.setFlammable`.
4. **Dynamic Recipes & Advancements (`DynamicRecipeProvider`, `DynamicRecipeManager`, `RecipeManagerMixin`, `ServerAdvancementManagerMixin`)**:
   - Migrated recipe builders to `HolderGetter<Item>` + `CookingBookCategory` + `Items.IRON_CHAIN` + `net.minecraft.advancements.predicates.*` + `EnterBlockTrigger.TriggerInstance`.
   - Rewrote `RecipeManagerMixin` and `ServerAdvancementManagerMixin` to inject into MC 26.4 datapack-backed `<init>(HolderLookup.Provider)` constructors (`RecipeMap.createClient`, `AdvancementTree.repositionNodes`).
5. **Worldgen (`WorldGenRegistry`, `*Registrar`, `BiomeContext`, `BiomeWriter`, `BiomeManagerImpl`)**:
   - Migrated removed `ConfiguredFeature`/`FeatureConfiguration`/`ConfiguredWorldCarver`/`NoiseParameters` onto MC 26.4 non-generic `Feature`, `PlacedFeature`, `WorldCarver`, and `NormalNoise.createParity`.
   - Updated `BiomeManagerImpl` (`BiomeModifier.modify(RegistryAccess, ...)`, `WeightedList<SpawnerData>`) and `BiomeContext.hasEntity` (`EnvironmentAttributes.NATURAL_MOB_SPAWNS`).
6. **NeoForge 26.4 Events, Trades, Resource Packs & Client Pipelines**:
   - `CommonLoaderPipelines`, `ClientLoaderPipelines`, `ClientModPipelines`, `ResourceReloadManagerImpl` (`SortedReloadListenerEvent.addListener`), `ResourcePackManagerImpl` (`JarContentsPackResources` + `OverlayedPackResources` + `MetadataSectionType`), `TradeIntegrationImpl` + `VillagerTradeMixin` / `WanderingTraderTradeMixin`, `FovRendering` (`ComputeFovModifierEvent`), `FogRendering` (removed `FogShape`/`FogMode`).
   - Client rendering & models: `GameRendering`, `GameRenderingImpl` (`RegisterColorHandlersEvent.BlockTintSources`, `RegisterEvent` client registries, `ModelEvent.RegisterStandalone`, `ModelEvent.ModifyBakingResult`), `HudElementRegistryImpl` wired via `RegisterHudLayersEvent` + `VanillaHudLayers` (replacing deleted `GuiMixin`), `CustomBoatModel` + `BoatRendererMixin` (`AbstractBoatRenderer` + `ContextKey`), `ItemPropertyRegistry*` (`RangeSelectItemModelProperty` adapter), `BlockRendererRegistry` + `BlockStateModelSetMixin` + `BlockStateModelLoaderMixin`, `ItemRendererRegistry` / `HandHeldItemRenderer` / `DynamicItemRenderer` / `BuiltinItemRendererRegistry` + `ItemModelResolverMixin`, `AbstractContainerScreenMixin` (`extractContents`/`extractLabels`/`getRawHoveredSlot()`/`slotClicked(SlotWidget, ...)`/`handleContainerInput`), `CameraAccessor` (`Level getLevel()`), `ScreenAccessor`/`ScreenAccessImpl`, and `MinecraftMixin`.
7. **Publishing**: Configured `maven-publish` `MavenPublication` (`com.blackgear:Platform-neoforge-26.4:1.4.0.2640.1`) and published to `mavenLocal()`.

## Patch
- `port/patches/platform/changes.patch.txt` (UTF-8 no-BOM, LF, `CR=0`, `NUL=0`, relative `a/`/`b/` paths vs upstream `ItsBlackGear/Platform` `1.21.1` `aad0b6c`).
