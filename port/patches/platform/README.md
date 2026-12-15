# platform — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/ItsBlackGear/Platform` (branch `1.21.1`, commit `aad0b6c`; note `main` is `1.19.2`)
- **License**: `LGPL-3.0-only` (verified in `LICENSE.md`)
- **26.x branches**: None (only `1.16.5`, `1.20.1`, `1.21.1`, `main`)
- **GL / GLES / GLFW / `GlStateManager` / `blaze3d/opengl` (`common/` + `neoforge/`)**: **`0/0/0/0/0`**
- **Build tooling**: MDG `2.0.150` + NeoForge `26.4.0.32-beta` + JDK 25 + AT (`accesstransformer.cfg`) green (`createMinecraftArtifacts` passes)
- **Wave 29 Status**: **`IN_PROGRESS` (`1000+ → 446` compile errors, untruncated)** — no jar emitted yet

## Completed in Wave 29 (`98` changed files)
1. **Rewired all 25 `@ExpectPlatform` files (67 methods)** directly to `com.blackgear.platform.*.neoforge.*Impl` (and `ModInstanceBuilderImpl` for `ModInstance.Builder.builder`), eliminating `dev.architectury.injectables.annotations.ExpectPlatform`.
2. **Stripped all Fabric `@Environment(EnvType.CLIENT)` annotations** and `net.fabricmc.api.*` imports across 18 files.
3. **Bulk MC 26.4 renames (63 + 22 files)**:
   - `ResourceLocation` → `Identifier`
   - `FastColor` / `FastColor.ARGB32` → `ARGB`
   - `Mth.clamp(` → `Math.clamp(`
   - `GuiGraphics` → `GuiGraphicsExtractor`
   - `VillagerTrades` → `net.minecraft.world.item.trading.VillagerTrades`
   - `VillagerProfession` → `net.minecraft.world.entity.npc.villager.VillagerProfession`
   - `Criterion` / `CriteriaTriggers` / `InventoryChangeTrigger` / `EnterBlockTrigger` → `net.minecraft.advancements.triggers.*`
   - `ItemPredicate` / `MinMaxBounds` → `net.minecraft.advancements.predicates.*`
   - `SkullModelBase` → `net.minecraft.client.model.object.skull.SkullModelBase`
   - `BlockAndTintGetter` → `net.minecraft.client.renderer.block.BlockAndTintGetter`
   - `Boat` → `net.minecraft.world.entity.vehicle.boat.AbstractBoat`
   - `FogRenderer` → `net.minecraft.client.renderer.fog.FogRenderer`
   - `ClickType` → `ContainerInput`
   - `.getTimer()` → `.getDeltaTracker()`, `.isClientSide` → `.isClientSide()`
   - Removed `bus = EventBusSubscriber.Bus.{GAME,MOD}` on `@EventBusSubscriber`
4. **`SoundRegistry.java`**: migrated `SoundType` / `SoundTypeImpl` → `net.minecraft.world.level.block.sounds.BlockSoundSet` record factory using `Holder.direct(...)`.
5. **`EnvironmentImpl.java`**: migrated `FMLLoader.getDist()` / `FMLLoader.isProduction()` → `FMLLoader.getCurrent().getDist()` / `FMLLoader.getCurrent().isProduction()`.

## Remaining Clusters (`446` errors across ~65 files)
1. **`DynamicRecipeProvider.java`**: MC 26.4 `RecipeBuilder` / `ShapedRecipeBuilder.shaped(HolderGetter<Item>, ...)` / `Ingredient` API rewrite.
2. **Client rendering & models**: `GameRendering.java`, `GameRenderingImpl.java`, `DynamicItemRenderer.java`, `HandHeldItemRenderer.java`, `ItemRendererRegistry.java`, `BlockRendererRegistry.java`, `FogRendering.java`, `CustomBoatModel.java`, and rendering mixins (`ItemRendererMixin`, `BlockRenderDispatcherMixin`, `BlockModelShaperMixin`, `ModelBakeryMixin`, `BEWLRMixin`).
3. **Worldgen**: `WorldGenRegistry.java`, `ConfiguredFeatureRegistrar.java`, `PlacedFeatureRegistrar.java`, `NoiseRegistrar.java`, `BiomeManagerImpl.java`, `BiomeWriter.java`, `BiomeContext.java` (`ConfiguredFeature`, `FeatureConfiguration`, `ConfiguredWorldCarver`, `NoiseParameters`, non-generic `Feature`).
4. **NeoForge 26.4 event bus pipelines**: `CommonLoaderPipelines.java`, `ClientLoaderPipelines.java`, `ClientModPipelines.java` (removed `AddReloadListenerEvent`, `FurnaceFuelBurnTimeEvent`, `VillagerTradesEvent`, `WandererTradesEvent`, `ContainerScreenEvent.Render.*`, `RegisterParticleProvidersEvent`, `ModelEvent.RegisterAdditional`).
5. **`ItemPropertyRegistry` / `ItemPropertyRegistryImpl` / `ItemPropertiesAccessor`**: MC 26.4 removed `ItemProperties`.
6. **Misc**: `ResourcePackManagerImpl.java` (`MetadataSectionSerializer` → `MetadataSectionType`, `PackMetadataSection` record, `ModPathResourcesSupplier.openResources`), `EnvironmentImpl.java` (`LogicalSidedProvider`, `ModConfig.Type` switch), `BlockIntegration.java` (`AxeItem`/`ShovelItem`/`DispenserBlock`/`FireBlock`).

## Patch
- `port/patches/platform/changes.patch.txt` (`194,495` B, `3,775` lines, UTF-8 no-BOM, LF, `BOM=False`, `CR=0`, `NUL=0`).
