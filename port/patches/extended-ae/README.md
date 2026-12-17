# extended-ae (ExtendedAE)

- **Upstream**: https://github.com/GlodBlock/ExtendedAE (branch `26.1.2-neoforge`)
- **Status**: `WIP_API_PORT` — `Glodium-26.4-1.2-neoforge.jar` and `AppliedFlux-26.4-1.1.0-neoforge.jar` are now built for MC 26.4 (unblocking both hard/soft deps).
- **Remaining errors**:
  - Optional integrations not present on 26.4 (`xmod/aae`, `xmod/kjs`, `xmod/rei`, `mixins/MixinEnderSavedData` for functionalstorage).
  - `xmod/wt` needs `ae2wtlib_api` jar extracted from `ae2wtlib-260.0.0-SNAPSHOT.jar` (`META-INF/jarjar/`).
  - `org.lwjgl.glfw.GLFW` -> `com.mojang.blaze3d.platform.InputConstants` across GUI/hotkey files (`GuiModExportBus`, `GuiModStorageBus`, `GuiRenamer`, `MultilineTextFieldWidget`, `TagHook`, `EAEHotKey`).
  - `RenderPipelines` / `MultiBufferSource` in `GuiAssemblerMatrix`, `GuiExPatternTerminal`, `GuiPatternModifier`, `MultilineTextFieldWidget`, `WorldDisplay`, `client/gui/pattern/*`.
  - `ClientRegistryHandler` (`RegisterMenuScreensEvent` / `RegisterBlockStateModels` / `EntityRenderersEvent.RegisterRenderers` -> `RegisterEvent` + `ClientRegistries.MENU_SCREEN` + `InitializeClientRegistriesEvent`).
