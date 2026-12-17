# aquaculture (Aquaculture 2)

- **Upstream**: https://github.com/TeamMetallurgy/Aquaculture
- **Branch/Base**: `AQ2-26.2` @ `be11a28` (v2.10.2)
- **License**: `All Rights Reserved` (README-only documentation — no `changes.patch.txt` ARR code committed in repo; do not redistribute modified binaries)
- **Status**: `PASS` (`compileJava` + `jar` succeeded with 0 errors on MC 26.4 / NeoForge `26.4.0.32-beta` / Temurin JDK 25; `GL_SCAN=0/0/0/0/0 GL11=0`)

## Build
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, JEI `32.4.0.8`
- Built jar: `_build/port-26-jars/Aquaculture-26.4-2.10.2.jar`

## Key MC 26.4 / NeoForge 26.4 migrations
- `SoundType.*` → `BlockSoundSets.*` (`FarmlandMoistBlock`, `NeptunesBountyBlock`, `WormFarmBlock`, `TackleBoxBlock`, `AquaBlocks`).
- Removed removed `Block.codec()` / `CODEC` overrides; `FarmlandBlock(Blocks.DIRT, properties)`.
- `ModConfig.Type.COMMON` → `ModConfig.Type.LOCAL` (FML 13).
- `ClientHandler`: migrated `BlockEntityRenderers`, `EntityRenderersEvent.RegisterRenderers`, `RegisterMenuScreensEvent`, and `RegisterSpecialModelRendererEvent` to `RegisterEvent` on `ClientRegistries.{BLOCK_ENTITY_RENDERER, ENTITY_RENDERER, MENU_SCREEN, SPECIAL_MODEL_RENDERER_TYPE}` (T3.3: fish entity loop uses per-entity anonymous `EntityRendererProvider` instances to avoid `MappedRegistry` duplicate-value crash).
- `PoseStack.mulPose(Quaternionf)` → `PoseStack.rotate(Quaternionf)` across renderers.
- `SubmitNodeCollector.submitModel` / `submitModelPart` updated to 9-arg / 8-arg MC 26.4 signatures; removed `RenderTypes.entityGlint()`.
- `TackleBoxScreen`: `RenderPipelines.GUI_TEXTURED` → `GuiPipeline.TEXTURED`, single-arg `extractRenderState`/`extractLabels`.
- `AquaTooltip`: dropped `org.lwjgl.glfw.GLFW` → `InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)`.
- `Slot` / `ResourceHandlerSlot`: added `Slot.Section.{CONTAINER, INVENTORY, HOTBAR}`.
- `AquaFishingRodItem` & `FishingRodContainerWrapper` & `AquaFishingHookEntity`: replaced removed `ItemContainerContents.getStackInSlot` with `copyInto(NonNullList)`; `player.swing(hand, SwingAnimation.DEFAULT, true)`.
- `TackleBoxBlock`: `player.openMenu(MenuProvider, BlockPos)` wrapped to override `IMenuProviderExtension#writeClientSideData`; `Fluids.WATER.getSource()`.
- `NeptuniumHoe`, `NeptuniumShovel`, `AquaItems`: replaced removed `HoeItem`/`ShovelItem`/`AxeItem` with `Item.Properties.{hoe, shovel, axe}`.
- `AquaEntities`: `setTrackingRange` → `clientTrackingRange`, `updateInterval`, spawn eggs via `DataComponents.ENTITY_DATA`.
- `AquaLootTables`: resolve `Holder<LootTable>` via `event.getRegistries().lookupOrThrow(Registries.LOOT_TABLE).getOrThrow(...)`.
- `AquaBiomeModifiers`: added `RegistryAccess` parameter and updated `addSpawn(type, weight, count)`.
- `BiomeTagCheck`: added `validate` & `constantValue` overrides; `getOptionalParameter` → `getOptional`.
- `LootBoxItem` & `StackHelper`: `player.drop(stack, false, Prediction.SERVER_ONLY)`.
- `BaitItem`: `Mth.clamp` → `Math.clamp`.
- `TurtleLandEntity`: removed `canDrownInFluidType` (`FluidType` removed).
- `TurtleLandModel`: replaced `BabyModelTransform` with `MeshTransformer.scaling(0.5F)`.
- `AquaFishEntity`: `bucketItem.content` → `handStack.is(Items.WATER_BUCKET)`.
- `AquaFishingHookRenderer`: added `partialTicks` to `shouldRender`, `getAttackAnim` → `getSwingAnimation`.

## Caveats (not yet runtime-tested)
- `FurnaceFuel` (`FurnaceFuelBurnTimeEvent`) and `AquaRecipes` (`RegisterBrewingRecipesEvent`) were disabled as those NeoForge events were removed in 26.4; fuel and brewing mixes should be migrated to data components/recipes.
- `WormFarmBlock` compostable chance currently uses `0.65F` placeholder when `DataComponents.COMPOSTABLE` is present (`Compostable` now wraps `ResolvableInt layers`).
- `TackleBoxSpecialRenderer` foil pass uses the base model render type instead of removed `RenderTypes.entityGlint()`.
- `TackleBoxBlockEntity` / `neoforge.mods.toml` not yet tested in a live MC 26.4 server.
