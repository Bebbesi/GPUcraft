# Citadel 2.7.1 (Minecraft 26.4 / NeoForge 26.4.0.32-beta)

- **Upstream:** `AlexModGuy/Citadel` (`1.21` branch, commit `badebf6`)
- **License:** LGPL-3.0
- **Artifact:** `com.github.alexthe666.citadel:citadel-26.4:2.7.1` (`citadel-26.4-2.7.1.jar`)
- **Toolchain:** NeoForge ModDevGradle `2.0.150`, Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`

## Port Summary
- Migrated all registries, datapacks, networking (`RegisterPayloadHandlersEvent` + `RegisterClientPayloadHandlersEvent` for bidirectional `citadel:properties`), worldgen, pathfinding, entity synched data (`COMPOUND_TAG_SERIALIZER`), saved data (`SavedDataStorage` / `SavedDataType`), block sound sets (`BlockSoundSet`), and mod config (`ModConfig.Type.LOCAL`) to MC `26.4` / NeoForge `26.4.0.32-beta`.
- Ported client rendering to RenderPearl (`SubmitNodeCollector`, `RenderPipeline` / `RenderSetup`, `PostChain` + `FrameGraphBuilder` + `TextureTarget`, `PictureInPictureRenderer`, `SpecialModelRenderer`, `TextureProvider2d` / `ExternalTextureProvider` / `TextureResources`, `GuiGraphicsExtractor` / `GuiPipeline`, `DependentDeferredRegister.BlockEntityRenderers`, `#version 330` + `GL_ARB_separate_shader_objects` shaders, `post_effect/rainbow_aura.json`, `shaders/post/{blur,bumpy}.fsh`).
- Removed all GL11/OpenGL/legacy `MultiBufferSource`/`Tesselator`/`RenderSystem.setShader` calls (`scan_gl.py` = `0/0/0/0/0 GL11=0`).
