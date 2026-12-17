# building-gadgets2 (`Direwolf20-MC/BuildingGadgets2`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/Direwolf20-MC/BuildingGadgets2` (`1.21.1` branch, commit `11cd2ef`; cloned to `_build/port-src/building-gadgets2`, 143 Java files)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25` (`options.release = 25`)
- **Output Artifact:** `buildinggadgets2-26.4.0.1.jar` (`3,866,683` bytes, 169 classes)
- **Status:** `PORTED_BUILT_VERIFIED` (`compileJava` + `jar` succeeded; `scan_gl.py`: `GL_SCAN=0/0/0/0/0 GL11=0`; optional AE2 & Curios integrations re-enabled against live 26.4 jars)
- **Diff patch:** [changes.patch.txt](changes.patch.txt)

## Summary of MC 26.4 / NeoForge 26.4 Changes

### Build & Dependencies
- `settings.gradle` / `gradle.properties`: NeoForged plugin repo, `rootProject.name = 'buildinggadgets2'`, `minecraft_version=26.4`, `neo_version=26.4.0.32-beta`, Java `25`.
- `build.gradle`: migrated from NeoGradle userdev to `net.neoforged.moddev:2.0.150` and re-enabled `compileOnly` dependencies against live `AE2-Suite-26.4.jar` and `curios-neoforge-18.0.0-beta.2+26.4.jar` (`AE2Methods.java` and `CuriosMethods.java` both compiled and active).
- `META-INF/accesstransformer.cfg`: removed obsolete 1.21.1 `ModelBlockRenderer` / `RenderStateShard` / `RenderType` / `BufferBuilder` AT entries (no ATs required for the 26.4 RenderPearl port).

### Core, Transfer API, Serialization & World/Block/Item APIs
- `ResourceLocation` -> `Identifier`, `.location()` -> `.identifier()`, `SoundEvent::location`, `FMLLoader.getCurrent().getDist()`, `ModConfig.Type.{LOCAL,SYNCED}`.
- `CompoundTag` `Optional` getters (`getCompound`, `getListOrEmpty`, `getShortOr`, `getLongOr`, etc.), `BlockPos.CODEC` (`read`/`store`), `TagParser.parseCompoundFully`, `BuiltInRegistries.BLOCK` as `HolderGetter<Block>`.
- `Registration.java` / `BG2DataComponents.java` / `ClientSetup.java`: `DeferredRegister.Blocks`/`Items` (`registerBlock`, `registerSimpleBlockItem`, `registerItem`, `BlockEntityType<>(...)`), `Registries.DATA_COMPONENT_TYPE`, `ByteBufCodecs.idMapper`, `DependentDeferredRegister` (`createMenuScreens`, `createBlockEntityRenderers`, `createParticleProviders`) + `RegisterPictureInPictureRenderersEvent`.
- NeoForge 26.4 Transfer API: migrated `BuildingUtils`, `CuriosMethods`, `EnergyStorageItemstack` (`ItemAccessEnergyHandler`), `TemplateManagerHandler` (`ItemStacksResourceHandler`), `BaseContainer`/`TemplateManagerContainer` (`ResourceHandlerSlot`, `Slot.Section`), `TemplateManager` (`affectNeighborsAfterRemoval`), `BG2Data` (`SavedDataType`), `RenderBlockBE`/`TemplateManagerBE` (`ValueInput`/`ValueOutput`).
- Items/Commands/Events/Datagen: updated item properties (`enchantable(3)`), `InteractionResult`, `appendHoverText` (`TooltipDisplay`, `Consumer<Component>`), `BreakBlockEvent`, `Permissions.COMMANDS_ADMIN`, `sendOverlayMessage`/`sendSystemMessage`, `GatherDataRegistryEntriesEvent` + `GatherDataEvent.{Server,Client}`.

### RenderPearl / UI / Client Rendering (0 GL/GLFW)
- Keybinds & Input: migrated `KeyBindings` & `EventKeyInput` off `org.lwjgl.glfw.GLFW` onto `InputConstants` (`KEY_G/U/H/R`, `InputConstants.Type.KEYBOARD`, `KeyMapping.Category`, `mc.gui.screen()`, `mc.setScreenAndShow(...)`, `KeyModifier.getActiveModifiers()`).
- Particles: migrated `FluidFlowParticle` (`ModelManager.getFluidStateModelSet()`, `FluidModel.stillMaterial()`, `FluidTintSource`) and `ItemFlowParticle` (`ItemModelResolver` / `ItemStackRenderState`) to `BreakingItemParticle(ClientLevel, ..., TextureAtlasSprite)` + `ParticleProvider` 9-arg `RandomSource` signature.
- Screens & Widgets: migrated `DireButton`, `GuiIconActionable`, `EntryList`, `ScrollingMaterialList`, `GuiIncrementer`, `GuiTextFieldBase`, `IncrementalSliderWidget`, `CopyGUI`, `PasteGUI`, `DestructionGUI`, `MaterialListGUI` onto `GuiGraphicsExtractor`, `GuiPipeline`, `KeyEvent`, `CharacterEvent`, `MouseButtonEvent`, removing all `GL11`, `GLFW`, `GlStateManager`, `RenderSystem`, `Tesselator`, and `BufferUploader` usage.
- `ModeRadialMenu`: replaced `OurRenderTypes.TRIANGLE_STRIP` + `GameRenderer` + `MultiBufferSource` with a `GuiElementRenderState` (`RadialSectorRenderState`) submitted via `guiGraphics.submitGuiElementRenderState(...)`.
- World / BlockEntity / Template Preview Rendering:
  - Replaced `OurRenderTypes` / `RenderLevelStageEvent` / `MultiBufferSource` / `VertexBuffer` with MC 26.4 `RenderTypes`, `SubmitCustomGeometryEvent`, `SubmitNodeCollector`, `ModelBlockRenderer.tesselateBlock(BlockQuadOutput, ...)`, and `RecordedMesh` (CPU-cached tesselated vertices replayed through `SubmitNodeCollector.submitCustomGeometry`, eliminating per-frame schematic retesselation across both classic and OIT pipelines).
  - Updated `DireVertexConsumer` and `DireVertexConsumerSquished` to override `setColor(int packedColor)` in addition to `setColor(int,int,int,int)`.
  - Migrated `RenderFluidBlock` onto `FluidStateModelSet` / `FluidModel`, `QuadBakingVertexConsumer`, and `putBakedQuad`.
  - Migrated `RenderBlockBER` onto `BlockEntityRenderer<RenderBlockBE, RenderBlockRenderState>` with `ItemStackRenderState` fallback for non-model blocks.
  - Migrated `TemplateManagerGUI` 3D schematic viewport onto `PictureInPictureRenderer<TemplatePreviewRenderState>` (`TemplatePreviewRenderer`) and `guiGraphics.submitPictureInPictureRenderState(...)`, eliminating `GL11.GL_DEPTH_BUFFER_BIT`, `RenderSystem.viewport`, and `VertexBuffer`.

### MC 26.4 Resources
- Added `src/main/resources/assets/buildinggadgets2/items/*.json` Client Item definitions for all 8 registered items.
- Updated shaped & shapeless recipe JSONs in `src/generated/resources/data/buildinggadgets2/recipe/*.json` and `src/main/resources/data/buildinggadgets2/recipe/my_book_recipe_shapeless.json` to MC 26.4 string ingredient format (`#tag` / `mod:item`).
- Cleaned legacy `forge_marker` / `defaults` keys from `assets/buildinggadgets2/blockstates/template_manager.json` and updated `pack.mcmeta` (`min_format: 104`, `max_format: [129, 0]`).
