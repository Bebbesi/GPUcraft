# moonlight — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/MehVahdJukaar/Moonlight` (`26.1.2`)
- **MC / NeoForge target:** `26.4` / `26.4.0.32-beta` (`neoformVersion = "26.4-1"`, `neoForge.neoFormRuntime.version = 2.0.31`, JDK 25)
- **Dependency resolved:** `net.mehvahdjukaar:codecui-{common,neoforge}:26.4-1.4.12` (published to `mavenLocal()`).
- **GL scan (`common` + `neoforge` jars, incl. nested `META-INF/jarjar/*.jar`):** `0/0/0/0/0` (`GL11=0`).
- **Artifacts:** `:common:createMinecraftArtifacts` **UP-TO-DATE (GREEN)**, `:neoforge:createMinecraftArtifacts` **GREEN** (`transformSources` + AccessTransformers validated), `:common:transformAccessWidener` / `:neoforge:transformAccessWidener` **GREEN**.
- **Status:** **`:common` + `:neoforge` GREEN (`BUILD SUCCESSFUL`!) — `:common:jar` + `:neoforge:jar` + `:common:publishToMavenLocal` + `:neoforge:publishToMavenLocal` (`net.mehvahdjukaar:moonlight-{common,neoforge}:26.1.2-4.4.3`) `BUILD SUCCESSFUL`. `moonlight-26.1.2-4.4.3-neoforge.jar` (`2,271,947` B) staged to `_build/port-26-jars/`.**

## T1.3 Completed Fixes (`:neoforge` + buildscript, `187` total in patch)

1. **Buildscript & Candlelight ASM 9.11 (`build.gradle.kts`):**
   - Removed unused `com.possible-triangle.fabric` declaration (`settings.gradle.kts` includes only `common`, `neoforge`) so Gradle `9.4.1` configures cleanly without pulling `fabric-loom:1.18.4`.
   - Forced `org.ow2.asm:asm*:9.11` in root `buildscript` classpath so `:common:candleLightTransform` (`candlelight:1.2.7`) handles Java 25 classfile major version `69`.
2. **AccessWidener (`moonlight.accesswidener`):**
   - Added `accessible method net/minecraft/world/entity/Entity unsetRemoved ()V` (vanilla MC 26.4) for `ForgeHelperImpl.reviveEntity`.
   - Kept NeoForge-patched `MappedRegistry.unfreeze(boolean)` out of common AW and invoked it via `ObfuscationReflectionHelper.findMethod` in `SoftFluidInternalImpl`.
3. **NeoForge Client Registration & Rendering (`ClientHelperImpl.java`, `MoonlightForgeClient.java`, `ClientHooksMixin.java`, `QuadEmitterImpl.java`):**
   - Migrated removed NeoForge 26.1 client registration events (`RegisterParticleProvidersEvent`, `EntityRenderersEvent.RegisterRenderers`, `RegisterColorHandlersEvent.ItemTintSources`, `RegisterItemModelsEvent`, `RegisterConditionalItemModelPropertyEvent`, `RegisterSelectItemModelPropertyEvent`, `RegisterRangeSelectItemModelPropertyEvent`, `RegisterBlockStateModels`, `RegisterSpecialModelRendererEvent`, `RegisterMenuScreensEvent`) to `RegisterEvent` against `BuiltInClientRegistries` (`ClientRegistries.*`) and `NeoForgeClientRegistries.Keys.BLOCK_STATE_MODEL_TYPE`.
   - Updated `EntityType.PLAYER` → `EntityTypes.PLAYER`; `RegisterFluidModelsEvent.register(fluid, model)` argument order; `Pack.ResourcesSupplier` → `openMetadata` / `openResources`; `RegisterRenderPipelinesEvent` → `registerStaticPipeline(..., RenderPassLayouts.COLOR_DEPTH, RenderPassLayouts.COLOR_ONLY)`; `RegisterPictureInPictureRenderersEvent` → `event::register`.
   - `MoonlightForgeClient`: `IClientItemExtensions.renderFirstPersonOverlay` dropped `DeltaTracker` (uses `Minecraft.getInstance().getDeltaTracker()`).
   - `ClientHooksMixin`: updated `@WrapOperation` target `GameRenderer.setSpectatedEntityPostEffect` and `clearSpectatedEntityPostEffect()`.
   - `QuadEmitterImpl`: `MutableQuad.setShadeOverride(this.shade ? null : Direction.UP)`.
4. **NeoForge Common Platform, Fluids, Configs, Loot (`PlatHelperImpl.java`, `ForgeHelperImpl.java`, `RegHelperImpl.java`, `SoftFluidImpl.java`, `SoftFluidInternalImpl.java`, `ForgeConfigHolder.java`, `NeoforgeConfigBridge.java`, `ModLootModifiers.java`):**
   - `PlatHelperImpl`: migrated `getBurnTime` to `DataComponents.COOKING_FUEL` + `ResolvableInt.getFromItem`; `getIgniteOdds` / `getBurnOdds` / 5-arg `onCaughtFire`; `properties.spawns(...)` for `SpawnEggItem`; removed `setShouldReceiveVelocityUpdates`; wrapped `MenuProvider.writeClientSideData` in `openCustomMenu`.
   - `ForgeHelperImpl`: `timer::accept` in `canLivingConvert`, `railBlock.getRailShape`, `entity.unsetRemoved()`, `RegistryManager.getBlockItemMap()`, `fluid.canExtinguish(level, pos)`.
   - `RegHelperImpl`: `DeferredHolder.key()`, `RegistryBuilder` + `NewRegistryEvent` in `registerRegistry`, `NewDatapackRegistryEvent.worldRegistry`, and `event.getRegistries().get(...)` for `NestedLootTable.lootTableReference`.
   - `SoftFluidImpl` & `SoftFluidInternalImpl`: `fluid.getLightEmission()` / `fluid.getDescription()`, unified MC 26.4 `FlowingFluid` (`flowingFluid.getSource().getType() != f`), `ObfuscationReflectionHelper` for `MappedRegistry.unfreeze`.
   - `ForgeConfigHolder` & `NeoforgeConfigBridge`: `ModConfig.Type.COMMON`/`SERVER` → `LOCAL`/`SYNCED`, `I18n.exists` → `Language.getInstance().has`.
   - `ModLootModifiers`: updated `LootModifier` constructors from `LootItemCondition[]` to `Optional<Holder<LootItemCondition>>`.
5. **Restored Mixins (`ChunkMapMixin.java`, `MapInstanceMixin.java`):**
   - `ChunkMapMixin.java`: restored `FakeServerLevel` hooks on `ChunkMap.<init>` (`RandomState.createForGenerator` -> `NoiseRouterData.none()` + `VerticalAnchor.Context.from(...)`, `ChunkGenerator.createState` -> `ChunkGeneratorStructureState.createForFlat(..., ChunkPos.ZERO, ...)`).
   - `MapInstanceMixin.java`: restored `ClientConfigs.MAPS_MIPMAP` on `MapTextureManager$MapInstance` (`GpuDevice.createTexture` mipLevels, `SamplerCache.getRepeat(..., true)`, `MipmapGenerator.generateMipLevels` + `writeToGpuTexture(..., level, ...)`).
6. **Commands Brigadier SerializableArgument Migration (`ConfigCommand.java`, `IUsedToRollTheDice.java`, `RandomTeleportCommand.java`, `RegistryCommand.java`):**
   - Migrated all `5` raw Brigadier `*ArgumentType` usages (`StringArgumentType`, `IntegerArgumentType`, `DoubleArgumentType`) to MC 26.4 `net.minecraft.commands.arguments.{String,Integer,Double}Argument` (`0` `*ArgumentType` hits remaining in jar).
7. **Live Boot Mixin & MC 26.4 Mixin Audit Fixes (`FireBlockMixin.java`, `PistonStructureResolverMixin.java`, `InventoryMixin.java`, `ThrownPotionMixin.java`, `MapDataMixin.java`, `ServerLevelMixin.java`, `MapRendererMixin.java`, `ChunkGeneratorMixin.java`, `JigsawReplacementProcessorMixin.java`, `ShearItemMixin.java`, `moonlight-common.mixins.json`):**
   - `FireBlockMixin.java` (`ml$afterFireReplace`): updated `checkBurnOut` target from 3-arg `Level;setBlock(BlockPos, BlockState, int)` to MC 26.4's 2-arg `Level;setBlockAndUpdate(BlockPos, BlockState)`.
   - `PistonStructureResolverMixin.java`: updated `moonlight$stickyOnAnyFace` (`@WrapOperation` on `isSticky`), `moonlight$stickAlongLine`, and `moonlight$stickSideways` to target MC 26.4 `PistonStructureResolver.canStickToEachOther(BlockState, BlockState)`.
   - `InventoryMixin.java` (`ml$fireDropEvent`): updated `dropAll` target from `Player;drop` to NeoForge MC 26.4 `Player;createItemStackToDrop`.
   - `ThrownPotionMixin.java` (`moonlight$extinguishILightables`): updated target method `dowseFire` → `douseFire` on `AbstractThrownPotion`.
   - `MapDataMixin.java`: removed obsolete `ml$isExplorationMap` (`MapItemSavedData.isExplorationMap()` removed in MC 26.4).
   - `moonlight-common.mixins.json`: removed unused `accessor.DispenserBlockAccessor` (`DispenserBlock.DISPENSER_REGISTRY` removed in MC 26.4).
   - `ServerLevelMixin.java` (`ml$assignFakeChunkCache` in `<init>`): updated `@At(value = "NEW", target = "...ServerChunkCache;")` from 11 args to MC 26.4's 10 args (removed `Supplier<SavedDataStorage>`, passing `null` to `FakeServerLevel.createDummyChunkCache`).
   - `MapRendererMixin.java`: updated `method = "render"` → `method = "submit"` for MC 26.4 `MapRenderer.submit`.
   - `ChunkGeneratorMixin.java` (`ml$getSpecialSpawnsOverrides` on `getMobsAt`): updated first parameter from `Holder<Biome>` → `Level` (MC 26.4 `ChunkGenerator.getMobsAt(Level, StructureManager, MobCategory, BlockPos)`).
   - `JigsawReplacementProcessorMixin.java` (`ml$processSpawnBoxes` on `processBlock`): updated `@ModifyReturnValue` parameter signature to MC 26.4 `StructureProcessor.processBlock(LevelReader, BlockPos targetPosition, BlockPos referencePos, BlockPos templateRelativePos, StructureBlockInfo processedBlockInfo, StructurePlaceSettings settings)`.
   - `ShearItemMixin.java` (`ml$addShearableTag` on `createToolProperties`): replaced eager `BuiltInRegistries.BLOCK.getOrThrow(MoonlightTags.SHEARABLE_TAG)` (crashes `DataComponentInitializers.build` before tags bind) with `@Local(argsOnly = true) HolderGetter.Provider context` → `context.lookupOrThrow(Registries.BLOCK).getOrThrow(MoonlightTags.SHEARABLE_TAG)`.
8. **Commands `SuggestionProviders.serverOnly` Migration (`ConfigCommand.java`, `RegistryCommand.java`):**
   - Migrated both `.suggests(...)` calls (`ConfigCommand` mod list lambda and `RegistryCommand::suggestRegistries`) to MC 26.4 `SuggestionProviders.serverOnly((server, ctx, builder) -> ...)` (`ServerOnlyCustomSuggestion`), verified via `javap` (`0` raw `SuggestionProvider` lambdas in jar).
9. **Static Client Mixin Audit Fixes (`LoomScreenMixin.java`, `IconRadioButtonMixin.java`, `ILoomPatternButton.java`, `ItemInHandRendererMixin.java`, `moonlight-common.mixins.json`):**
   - `LoomScreenMixin.java`: updated `moonlight$skipVanillaBannerIcon` `blitSprite` target to `GuiPipeline`, `moonlight$cycleBannerSlotIcons` & `moonlight$customLoomPreview` to single-arg `extractBackground(GuiGraphicsExtractor)` (`graphics.partialTicks()`), and attached `(bannerStack, pattern)` via `@WrapOperation` on `new IconRadioButton(...)` in `LoomScreen.initPatterns`.
   - `IconRadioButtonMixin.java` & `ILoomPatternButton.java`: wrapped `IconRadioButton$BannerPatternIcon.extractContents(GuiGraphicsExtractor, int, int)` to run `LoomItemRenderer.renderPatternIcon(...)` cleanly in MC 26.4.
   - `ItemInHandRendererMixin.java`: migrated both injectors from `renderArmWithItem` → `FirstPersonHandsAndItemsRenderer.submitArmWithItem` (`ItemStackRenderState;submit` ordinal 1 and `GETFIELD AvatarRenderState;isUsingItem` ordinal 1), using `@Shadow @Final private Minecraft minecraft` and `@Local HumanoidArm`.
10. **Live Vulkan Client `Minecraft.<init>` Fix (`ClientLanguagesMixin.java`):**
   - MC `26.4` NeoForge `ClientLanguage.loadFrom` passes `componentMap` directly to `new ClientLanguage(Map.copyOf(translations), defaultRightToLeft, componentMap)` without a second `Map.copyOf(...)`. Migrated `moonlight$addDynamicEntries2` `@ModifyArg` from `Map.copyOf` (`ordinal = 1`) to `Lnet/minecraft/client/resources/language/ClientLanguage;<init>(Ljava/util/Map;ZLjava/util/Map;)V` (`index = 2`), preserving dynamic component language entries intact.
11. **Live Vulkan Client Shader & SPIR-V Fixes (`MoonlightClient.java`, `additive_particle.fsh`, `text_alpha_color.fsh`):**
   - `MoonlightClient.MLDynamicClientResources.regenerateDynamicAssets`: removed `#version 330` from dynamically generated `shaders/include/light.glsl` (MC 26.4 uses C-preprocessor `#include <minecraft:light.glsl>` after `#version 330`, which failed Vulkan `shaderc` with `'#version' : must occur first in shader`) and wrapped it in vanilla `#ifndef MINECRAFT_LIGHT_GLSL` / `#define MINECRAFT_LIGHT_GLSL` ... `#endif`, preserving `FIX_SHADE` (`Lighting` `std140` UBO + swapped power/ambient constants) intact.
   - `assets/moonlight/shaders/core/additive_particle.fsh` & `text_alpha_color.fsh`: migrated `#moj_import` → `#include`, added `#extension GL_ARB_separate_shader_objects : require`, explicit `layout(location = ...)` matching MC 26.4 `core/particle.vsh` and `core/text.vsh` (`vertexColor` at `2`, `texCoord0` at `3`), `#include <minecraft:oit.glsl>` (`OIT_ALPHA_ONLY`/`OIT_ACCUMULATE`), and `layout(location = 0) out vec4 fragColor`.
- **Patch:** `port/patches/moonlight/changes.patch.txt` (`420,166` B, `187` files, UTF-8 no-BOM, LF, `CR=0`, `NUL=0`, `git apply --check --reverse` clean).
- **Next step:** Runtime boot verification in W31 staging (`T3.1`), unblocking `amendments` (`T2.1`) and `supplementaries` (`T2.2`).

## Wave 29 Completed Fixes (`162` modified files total)

1. **Texture / RenderPearl rewrite (`52 → 0` errors):**
   - `RenderableDynamicTexture.java`: migrated from `AbstractTexture`/`TickableTexture` to `TextureHandle`/`AutoCloseable`, `TextureTarget(..., GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT)`, `ExternalTextureProvider`, `Vector4f` clear color, `GpuFormat.blockSize()`, 4-arg `copyTextureToBuffer`, `buffer.map(true, false)`, `NativeImage.writeToGpuTexture`.
   - `MipmappedDynamicTexture.java`: rewritten on `TextureHandle`/`AutoCloseable` with `GpuFormat.RGBA8_UNORM` and `NativeImage.writeToGpuTexture`.
   - `DynamicTextureRenderer.java`: migrated to `mc.gameRenderer.lighting()`, `featureRenderDispatcher()`, `SubmitNodeStorage` + `PreparedFrame` + `RenderPass` (`RenderPassLayouts.COLOR_DEPTH`).
   - `ModIconCache.java` & `RemoteImagesCache.java`: migrated to `ExternalTextureProvider(TextureResources.from2dImage(...))`.
   - `MapInstanceMixin.java`: ported to MC 26.4 `MapTextureManager$MapInstance` (`GpuDevice.createTexture` mipLevels, `SamplerCache.getRepeat(..., true)`, `MipmapGenerator.generateMipLevels` + per-level `writeToGpuTexture` for `ClientConfigs.MAPS_MIPMAP`).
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
   - `ChunkMapMixin.java` (restored for `FakeServerLevel` via `new RandomState(..., NoiseRouterData.none(), VerticalAnchor.Context.from(...))` and `ChunkGeneratorStructureState.createForFlat(..., ChunkPos.ZERO, ...)`), `LoomMenuMixin.java` (`Items.BANNER.white()`), `MinecraftMixin.java` (`SwingAnimation.DEFAULT`), `ServerLevelMixin.java` (6-arg `Level` ctor), `ShearItemMixin.java`, `DispenserBlockAccessor.java`.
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
