# moonlight — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/MehVahdJukaar/Moonlight` (`26.1.2`)
- **MC / NeoForge target:** `26.4` / `26.4.0.32-beta` (`neoformVersion = "26.4-1"`, `neoForge.neoFormRuntime.version = 2.0.31`, JDK 25)
- **Dependency resolved:** `net.mehvahdjukaar:codecui-{common,neoforge}:26.4-1.4.12` (published to `mavenLocal()`).
- **GL scan (`common` + `neoforge`, `548` `.java`):** `0/0/0/0/0` (`opengl`/`opengles`/`glfw`/`GlStateManager`/`blaze3d/opengl`).
- **Artifacts:** `:common:createMinecraftArtifacts` **UP-TO-DATE (GREEN)**, `:common:transformAccessWidener` **UP-TO-DATE (GREEN)**.
- **Status:** **`:common` GREEN (`BUILD SUCCESSFUL`!) — `:common:compileJava` reduced `746 → 574 → 496 → 380 → 267 → 244 → 77 → 38 → 4 → 0` errors (`-746`, `-100%`!). `:common:jar` + `:common:publishToMavenLocal` `BUILD SUCCESSFUL` (`moonlight-26.1.2-4.4.3-common.jar`, `1,759,938` B copied to `_build/port-26-jars/`).**

## Wave 29 Completed Fixes (`162` modified files total)

1. **Texture / RenderPearl rewrite (`52 → 0` errors):**
   - `RenderableDynamicTexture.java`: migrated from `AbstractTexture`/`TickableTexture` to `TextureHandle`/`AutoCloseable`, `TextureTarget(..., GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT)`, `ExternalTextureProvider`, `Vector4f` clear color, `GpuFormat.blockSize()`, 4-arg `copyTextureToBuffer`, `buffer.map(true, false)`, `NativeImage.writeToGpuTexture`.
   - `MipmappedDynamicTexture.java`: rewritten on `TextureHandle`/`AutoCloseable` with `GpuFormat.RGBA8_UNORM` and `NativeImage.writeToGpuTexture`.
   - `DynamicTextureRenderer.java`: migrated to `mc.gameRenderer.lighting()`, `featureRenderDispatcher()`, `SubmitNodeStorage` + `PreparedFrame` + `RenderPass` (`RenderPassLayouts.COLOR_DEPTH`).
   - `ModIconCache.java` & `RemoteImagesCache.java`: migrated to `ExternalTextureProvider(TextureResources.from2dImage(...))`.
   - `MapInstanceMixin.java`: no-op placeholder (`DynamicTexture` removed in MC 26.4).
2. **GUI / Client / Rendering (`45+ → 0` errors):**
   - `AnimatedGuiItem.java` & `QuickPictureInPicture.java` & `ClientHelper.PictureInPictureEvent`: migrated to MC 26.4 `PictureInPictureRenderer` (no-arg ctor, `renderToTexture(..., SubmitNodeCollector)`, `GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA`).
   - `RenderUtil.java`, `FallingBlockRendererGeneric.java`, `GuiHelper.java`, `MoonlightClient.java`, `LOD.java`, `PostShadersHelper.java`, `DynamicRenderedBlockTile.java`, `MoonlightConfigScreen.java`, `GearButton.java`, `IconButton.java`, `BooleanToggleWidget.java`, `ChatBubbleWidget.java`, `SyntaxEditBox.java`, `MediaButton.java`, `ConfigGuiColors.java`, `TextUtil.java`, `VertexUtil.java`, `MapDecorationClientManager.java`, `DiscoverModsScreen.java`, `ModsTilesScreen.java`, `ConfigAvailability.java`, `ItemCarouselWidget.java`, `BakedQuadEmitter.java`, `QuadEmitter.java`, `SoftFluidColors.java`.
3. **Fake levels / Worldgen / Loot / Criteria:**
   - `FakeLevel.java` (6-arg `Level` ctor, `getUncachedBiome`, removed `PotionBrewing`/`FuelValues`, `ClockManager`), `FakeServerLevel.java` (8-arg `ServerLevel` ctor, 10-arg `ServerChunkCache` ctor, `setAllowCommands`).
   - `HeightRangeFilter.java` (`implements PlacementFilter`, `verticalAnchorContext()`, `context.level()`), `SpawnBoxPoolElement.java`, `SpawnBoxBlockEntity.java` / `ItemDisplayTile.java` / `MimicBlockTile.java` (`HolderGetter.Provider`).
   - `OptionalPropertyCondition.java` (`LootItemCondition.ContextUser`), `ResourceLootItemCondition.java` & `PatternMatchLootItemCondition.java` (`constantValue` + `validate`), `GrindItemTrigger.java` (`Optional<Holder<LootItemCondition>>`).
4. **Wood / Map / Fluid / Block / Pack / Commands / Mixins:**
   - `WoodType.java` (`TypedEntityData.getType`, `EntityTypes.OAK_BOAT`/`BAMBOO_RAFT`, vanilla `WoodType` switch, removed `AxeItem.STRIPPABLES`, `BlockSoundSets.WOOD` fallback).
   - `RPUtils.java` (`HolderGetter.Provider`, `Recipe.CODEC` with `Holder`), `PalettedPermutationsHelper.java` (self-contained ARGB palette mapping), `MapHelper.java`, `MLJsonMapDecorationType.java`, `SoftFluid.java`, `SoftFluidTank.java`, `FoodProvider.java`, `ModLiquidBlock.java`, `ModStairBlock.java`, `WaterBlock.java`, `ILightable.java`, `BlockTypeRegistry.java`, `BlockSetInternal.java`, `LenientHolderSetCodec.java`, `CodecUtils.java`, `Utils.java`, `InvPlacer.java`.
   - `StaticPackResourcesSupplier.java`, `DynamicResourcesProvider.java`, `MergedDynamicClientResourcesProvider.java`, `CachePathPackResources.java`, `CacheZipPackResources.java`, `FilteredResManager.java`, `ResourceSink.java` (`LootTable.DIRECT_CODEC`, `ints.ConstantValue`).
   - `RegistryCommand.java`, `ConfigCommand.java`, `ChangeDimensionCommand.java`, `MapMarkerCommand.java`, `BlockStateStatsCommand.java`, `IUsedToRollTheDice.java`.
   - `ChunkMapMixin.java` (no-op placeholder), `LoomMenuMixin.java` (`Items.BANNER.white()`), `MinecraftMixin.java` (`SwingAnimation.DEFAULT`), `ServerLevelMixin.java` (6-arg `Level` ctor), `ShearItemMixin.java`, `DispenserBlockAccessor.java`.
- **Patch:** `port/patches/moonlight/changes.patch.txt` (`335,002` B, `162` files, UTF-8 no-BOM, LF, `CR=0`, `NUL=0`).
- **Next step:** `:neoforge:createMinecraftArtifacts` (update NeoForge access transformer entries for MC 26.4) + `:neoforge:compileJava` + `:neoforge:jar`.

## Wave 28 Completed Fixes (`110` modified files total)

1. **`RegHelper.java` (`26 → 0` errors):**
   - Migrated `WeatheringCopperBlocks` / `WeatheringCopperItems` → `WeatheringCopperCollection<Block>` / `WeatheringCopperCollection<Item>`.
   - Migrated `registerPlacementModifier`, `registerStructureProcessor`, `registerStructurePlacementType` → `RegSupplier<MapCodec<T>>` (MC 26.4 codec registries).
   - Updated `registerFeature` to non-generic `<T extends Feature>`.
2. **`DispenserHelper.java` (`19 → 0` errors):**
   - Rewritten cleanly on MC 26.4 codec-based `DispenseBehavior` (`execute(BlockSource, ItemStack) -> DispenseResult`, `DropItemDispenseBehavior.spawnItem`), preserving public `AdditionalDispenserBehavior`, `Event`, `Priority` API.
3. **`SoundType` → `BlockSoundSet` (`ModSoundType`, `MimicBlock`, `BlockPlacerItem`, `BlockType`):**
   - Converted `ModSoundType` to a standalone lazy wrapper with `toSoundSet() -> BlockSoundSet`.
   - Updated `MimicBlock`, `BlockPlacerItem`, `BlockType` to `BlockSoundSet`/`BlockSoundSets`.
4. **`MLRenderTypes.java` (`22 → 0` errors):**
   - Migrated `BlendFunction`/`DepthStencilState`/`ColorTargetState` → `com.mojang.renderpearl.api.pipeline.*` (+ `BlendFactor`, `CompareOp`).
   - Updated `RenderSetup.nonOitBuilder(...)`, `RenderPipelines.{text,particle,entity}` parameter records, and `SingleQuadParticle.Layer` `Function<OitStage, RenderPipeline>`.
5. **GUI `extractRenderState` signature migration (`33` files, `37` methods + mixins):**
   - Migrated `Screen.{extractRenderState,extractBackground}`, `AbstractWidget.extractWidgetRenderState`, `AbstractSelectionList.Entry.extractContent` to MC 26.4 no-mouse/no-delta signatures using `graphics.{mouseX(),mouseY(),partialTicks()}`.
   - Replaced `isHoveredOrFocused()` → `(isHovered() || isFocused())`, `b.visible = false` → `b.setVisible(false)`, `CyclingSlotBackground.extractRenderState` dropped `partialTicks`.
6. **Loot / Worldgen / Pack / Utils / TabAdderHelper:**
   - `OptionalItemPoolEntry` & `ConfigItemPoolEntry` → `SingleEntryContainerBase` + `uniformFields(instance)` + `Optional<Holder<...>>`.
   - `MoonlightRegistry.HEIGHT_RANGE` → `MapCodec<HeightRangeFilter>`; `HeightRangeFilter.type()` → `codec()`.
   - `FastSearch{File,Path}PackResources` & `InMemoryPackResources` → `implements PackResources` (`AbstractPackResources` removed in 26.4).
   - `Utils.java`: removed obsolete `ConfiguredFeature` overload + import, resolving **all 10 `reference to getID is ambiguous` errors**.
   - `TabAdderHelper.java`: `WeatheringCopperItems`/`Blocks` → `WeatheringCopperCollection`.
   - `ItemInHandRenderer` → `FirstPersonHandsAndItemsRenderer` (kept `ItemInHandRendererMixin` class name intact).

## Remaining Blockers (`244` errors)

- **Texture / RenderPearl rewrite:** `RenderableDynamicTexture.java` (`27`), `MipmappedDynamicTexture.java` (`13`), `DynamicTextureRenderer.java` (`12`).
- **MC 26.4 misc API updates:** `FakeLevel.java` (`13`), `AnimatedGuiItem.java` (`9`), `QuickPictureInPicture.java` (`8`), `WoodType.java` (`7`), `RPUtils.java` (`7`), `RenderUtil.java` (`6`), `MapHelper.java` (`5`), `HeightRangeFilter.java` (`5`), `GuiHelper.java` (`5`), `PalettedPermutationsHelper.java` (`5`), `MoonlightClient.java` (`5`).
- **Patch:** `port/patches/moonlight/changes.patch.txt` (`232,507` B, `110` files, UTF-8 no-BOM, LF, `CR=0`, `NUL=0`).

## Wave 27 Completed Fixes (`78` modified files)

1. **`RegSupplier<T>` vs `sealed interface Holder<T>` RESOLVED:**
   - In MC 26.4 (including NeoForge-patched), `Holder<T>` is `public sealed interface Holder<T> permits Holder.Direct, Holder.Reference`, while `Holder.Reference<T>` is `non-sealed` (same pattern used by NeoForge's `DeferredHolder`).
   - Converted `RegSupplier<T>` to `public abstract class RegSupplier<T> extends Holder.Reference<T> implements Supplier<T>` (with `protected RegSupplier(ResourceKey<T> key) { super(Holder.Reference.Type.STAND_ALONE, null, key, null); }`).
   - Updated `OptRegSupplier<A>` (`extends RegSupplier<A>`) and `RegHelperImpl.Wrapper<T>` (`public static final class Wrapper<T> extends RegSupplier<T>` with `registryObject()` accessor).
2. **Verified MC 26.4 package/class/method relocations (bulk pass 1 — 58 files):**
   - `net.minecraft.advancements.CriteriaTriggers` → `net.minecraft.advancements.triggers.CriteriaTriggers`
   - `net.minecraft.advancements.criterion.{SimpleCriterionTrigger,StatePropertiesPredicate,EntityPredicate,ItemPredicate}` → `net.minecraft.advancements.triggers.SimpleCriterionTrigger` / `net.minecraft.advancements.predicates.*`
   - `net.minecraft.resources.{RegistryFileCodec,RegistryFixedCodec}` → `net.minecraft.core.registries.codec.*`
   - `net.minecraft.client.renderer.RenderPipelines` → `net.minecraft.client.renderer.pipeline.RenderPipelines`
   - `com.mojang.blaze3d.textures.{AddressMode,FilterMode,GpuSampler,GpuTexture,GpuTextureView}` → `com.mojang.renderpearl.api.textures.*`
   - `com.mojang.blaze3d.buffers.GpuBuffer` → `com.mojang.renderpearl.api.buffers.GpuBuffer`
   - `com.mojang.blaze3d.systems.CommandEncoder` → `com.mojang.renderpearl.api.commands.CommandEncoder`
   - `Mth.clamp(` → `Math.clamp(` (`85` calls)
3. **Verified MC 26.4 API updates (bulk pass 2 — 38 files):**
   - `RenderPipelines.GUI_TEXTURED` → `GuiPipeline.TEXTURED` (`30` refs)
   - `Commands.LEVEL_GAMEMASTERS` → `CommandPermissionLevels.LEVEL_GAMEMASTERS` (`5` refs)
   - `mc/minecraft.setScreen(...)` / `.screen` → `.gui.setScreen(...)` / `.gui.screen()` (`29` + `5` refs)
   - `net.minecraft.core.RegistryCodecs` → `net.minecraft.core.registries.codec.RegistryCodecs`
   - `com.mojang.blaze3d.systems.GpuDevice` → `com.mojang.renderpearl.api.device.GpuDevice`
   - `com.mojang.blaze3d.buffers.GpuFence` → `com.mojang.renderpearl.api.commands.GpuFence`
   - `net.minecraft.core.dispenser.DispenseItemBehavior` → `net.minecraft.core.dispenser.DispenseBehavior`

## Remaining Blockers (`496` errors in `128` files)

- **Texture / RenderPearl rewrite (top files):** `RenderableDynamicTexture.java` (`27`), `MLRenderTypes.java` (`22`), `MipmappedDynamicTexture.java` (`13`), `DynamicTextureRenderer.java` (`12`), `AnimatedGuiItem.java` (`9`), `QuickPictureInPicture.java` (`8`).
- **MC 26.4 renames / removals:** `SoundType` → `BlockSoundSet`/`BlockSoundSets` (`9`), `DispenseItemBehavior` / `DISPENSER_REGISTRY` / `DispenserHelper` (`19`), `WeatheringCopperBlocks`/`WeatheringCopperItems` (`16+`), `ItemInHandRenderer` → `FirstPersonHandsAndItemsRenderer` (`9`), `PlacementModifierType` → `PlacementModifierTypes` (`6`), `LootPoolSingletonContainer` (`6`), `AbstractPackResources` (`6`), `RegHelper` (`26`), `FakeLevel` (`13`).
---
