# natures-compass — MC 26.4 Port

- **Modrinth slug:** `natures-compass`
- **License:** `CC BY-NC-SA 4.0` (verified in `META-INF/neoforge.mods.toml`)
- **Upstream repo:** `https://github.com/MattCzyr/NaturesCompass`
- **Branch / Commit:** `neoforge-26.2` @ `5dcb4ea`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\naturescompass-26.4-3.3.0-neoforge.jar` (225,727 bytes)
- **Bytecode scan:** `0` `org/lwjgl/opengl/`, `0` `org/lwjgl/glfw/`, `0` `GlStateManager`
- **Build environment:** Temurin JDK 25, Gradle `9.9.4` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 39s` (0 errors)
- **Patch:** `changes.patch.txt` (18,454 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.141` -> `2.0.150`.
  2. `gradle.properties`: bumped `minecraft_version` `26.2` -> `26.4`, `minecraft_version_range` `[26.2]` -> `[26.4]`, `neo_version` `26.2.0.1-beta` -> `26.4.0.32-beta`, `mod_version` `26.2-3.3.0-neoforge` -> `26.4-3.3.0-neoforge`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.5.1` -> `9.9.4`.
  4. `NaturesCompass.java`: `ModConfig.Type.COMMON` -> `ModConfig.Type.LOCAL`.
  5. `NaturesCompassClient.java`: replaced `RegisterRangeSelectItemModelPropertyEvent` with `RegisterEvent` on `ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE`; replaced `RegisterGuiLayersEvent` / `VanillaGuiLayers` with `RegisterHudLayersEvent` / `VanillaHudLayers`.
  6. `NaturesCompassOverlay.java`: `GuiLayer` -> `HudLayer`, `render(GuiGraphicsExtractor)`.
  7. `BiomeSearchEntry.java`: `extractContent(GuiGraphicsExtractor, boolean)`; `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`.
  8. `BiomeSearchList.java`: updated `extractWidgetRenderState`, `extractListItems`, `extractScrollbar` signatures; `Mth.clamp` -> `Math.clamp`.
  9. `TransparentEditBox.java` / `TransparentButton.java`: dropped removed mouse/partialTick params on `extractWidgetRenderState` / `extractContents`.
  10. `NaturesCompassScreen.java`: `visible` -> `isVisible()`/`setVisible(boolean)`, `extractRenderState(GuiGraphicsExtractor)`, `SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)`.
  11. `BiomeSearchWorker.java`: `getNoiseBiome(..., randomState().sampler())` -> `createUncachedResolver(randomState()).getNoiseBiome(...)`.
