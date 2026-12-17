# CodeChickenLib 26.4 Port Notes

- Upstream repository: `TheCBProject/CodeChickenLib` (`1.21.1` baseline -> MC `26.4` / NeoForge `26.4.0.32-beta` / JDK `25`)
- License: `LGPL-2.1-or-later`
- Output artifact: `CodeChickenLib-26.4-4.6.1.1.jar` (published to `mavenLocal()` as `io.codechicken:CodeChickenLib:26.4-4.6.1.1` and staged in `port-26-jars/`)
- GL / RenderSystem / GLFW bytecodes in emitted jar (`scan_gl.py`): `0/0/0/0/0`, `GL11=0`

## Summary of Port Changes
1. **Build & Metadata (`build.gradle`, `gradle.properties`, `neoforge.mods.toml`, `accesstransformer.cfg`, `mixins.codechickenlib.json`)**
   - Updated toolchain to JDK 25, NeoForge ModDevGradle `2.0.150` (`neoforge 26.4.0.32-beta`, MC `26.4`), and trimmed obsolete MC 1.21 access transformers.
   - Removed legacy MC 1.21 mixins (`ShaderInstanceMixin`, `EmbeddiumCCLMixin`, `ItemRendererMixin`) and updated mixin compatibility to `JAVA_21`.
2. **RenderPearl / 26.4 Rendering & Shaders (`codechicken.lib.render.*`, `codechicken.lib.texture.TextureUtils`, `codechicken.lib.internal.*`)**
   - Replaced all direct LWJGL `GL*` / `GLFW*` / `RenderSystem` / `ShaderInstance` / `MultiBufferSource` calls onto MC 26.4 RenderPearl/SDL APIs (`RenderPipeline`, `GpuFormat`, `TextureTarget`, `CompiledShaderType`, `TextureUtils` via `NativeImage` + `GlslProcessor` compatibility).
   - Ported `CCRenderState`, `RenderUtils`, `ICCBlockRenderer`, `VBORenderType`, `CCModelLibrary`, `HighlightHandler`, `ItemFileRenderer`, `CustomBreakingParticle`, `CustomParticleHandler`, and `CCRenderEventHandler` (`ExtractBlockOutlineRenderStateEvent` + `CustomBlockOutlineRenderer` and `SubmitCustomGeometryEvent`).
3. **Models & Transforms (`codechicken.lib.model.*`, `codechicken.lib.util.VertexUtils`, `TransformUtils`, `IItemRenderer`)**
   - Migrated `BakedQuad` / `UVPair` / `BakedNormals` / `BakedColors`, `BlockModelRotation`, `Transformation.IDENTITY`, `PerspectiveModel` / `IItemRenderer` (`SpecialModelRenderer<ItemStack>` + `SubmitNodeCollector`), and `ClassModelLoader` / `CompositeItemModel` (`UnbakedModelLoader<?>`).
4. **Modular GUI & Sprites (`codechicken.lib.gui.modular.*`)**
   - Ported `GuiRender`, `ModularGui`, `ModularGuiScreen`, `ModularGuiContainer`, `ScissorHandler`, `GuiEntityRenderer`, `CursorHelper`, `GuiTextField`, `GuiSlots`, `GuiFluidTank`, `ModAtlasHolder`, `GuiTextures`, and `Material` onto `GuiGraphicsExtractor` / `GuiElementRenderState` / `TextureSetup` / `KeyEvent` / `MouseButtonEvent` / `CharacterEvent`.
5. **Gameplay, Commands, Packets, Menus, Data & Datagen (`codechicken.lib.*`)**
   - Migrated `Identifier`, `ValueInput`/`ValueOutput`, `FluidInstance.BUCKET_VOLUME`, `IFluidExtension.getLightEmission`, `EntityTypes.PLAYER`, `Blocks.WOOL` / `Items.WOOL` `ColorCollection`, `LightCoordsUtil`, `ServerLevel.getWeatherData()`, `CCLMenuType` (`IMenuProviderExtension`), `PacketCustomChannel` (`RegisterPayloadHandlersEvent` for serverbound `PLAY` / `configurationToClient` payload registration + `Dist.CLIENT` `RegisterClientPayloadHandlersEvent` registering clientbound `PLAY` and `CONFIGURATION` handlers inside `@OnlyIn(Dist.CLIENT) PacketCustomChannel.Client` so `Minecraft` is isolated from dedicated servers), and `codechicken.lib.datagen.*` (`GatherDataEvent.Client`/`Server`, standalone `ItemModelProvider` & `ClassModelLoaderBuilder` without deleted Forge `ExistingFileHelper`, and `RecipeProvider` with `ResourceKey<Recipe<?>>` + `ItemStackTemplate` + `ConditionalOps`).
