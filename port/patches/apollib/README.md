# Apollib (`apollib`) — MC 26.4 / NeoForge `26.4.0.32-beta`

- **Upstream repo:** `https://github.com/Apollounknowndev/apollib` (`main` branch, `1.1.6`)
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\apollib-1.1.6-neoforge-26.4.jar` (17 classes, **0/0/0/0/0** GL/GLES/GLFW/GlStateManager/blaze3d/opengl)
- **Changes:**
  - Disabled unused Stonecutter nodes (`21.1`/`26.1`/`26.2`) and added `26.4-neoforge` targeting `26.4.0.32-beta` with `net.neoforged.moddev` `2.0.147`.
  - `ApollibConfigScreen.java`: `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`, 4-arg `extractRenderState` -> 1-arg `extractRenderState(GuiGraphicsExtractor)`.
  - `NeoforgeApollibRegistrar.java`: `DataPackRegistryEvent.NewRegistry` -> `NewDatapackRegistryEvent`, `event.dataPackRegistry(...)` -> `event.worldRegistry(...)`, `DeferredRegister.create(registry.key().identifier(), ...)` -> `DeferredRegister.create(registry.key(), ...)`.
- **Patch:** `changes.patch.txt` (10497 B)
