# appleskin (AppleSkin)

- **Upstream**: https://github.com/squeek502/AppleSkin
- **Branch/Base**: `26.3-neoforge`
- **License**: `Unlicense` (verified in repo `LICENSE`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 2m 17s`, 0 errors)
- **Built jar**: `_build/port-26-jars/appleskin-neoforge-mc26.4-3.0.10.jar` (80,250 bytes)
- **Toolchain**: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- `build.gradle`: switched `net.neoforged.gradle.userdev:7.1.39` to `net.neoforged.moddev:2.0.150` with `neoForge` block and `accessTransformers`.
- `gradle.properties`: `minecraft_version=26.4`, `neo_version=26.4.0.32-beta`.
- `AppleSkin.java`: `RegisterGuiLayersEvent` -> `RegisterHudLayersEvent`.
- `HUDOverlayHandler.java`: `RegisterGuiLayersEvent` -> `RegisterHudLayersEvent`, `GuiLayer` -> `HudLayer`, `VanillaGuiLayers` -> `VanillaHudLayers`, `HudLayer.render(GuiGraphicsExtractor)` (removed `DeltaTracker` arg), `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`.
- `TooltipOverlayHandler.java`: `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`.
- `FoodHelper.java`: `!player.isHurt()` -> `player.getHealth() >= player.getMaxHealth()`.
- `DebugInfoHandler.java`: skipped F3 debug entry registration (MC 26.4 moved `DebugScreenEntries` to registry-backed `ResourceKey<DebugScreenEntry>` and `DebugScreenDisplayer.addToGroup` now takes `DebugGroup`).
