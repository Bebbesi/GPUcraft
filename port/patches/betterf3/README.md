# betterf3 (BetterF3)

- **Upstream**: https://github.com/TreyRuffy/BetterF3 (moved from `cominixo/BetterF3`)
- **Branch/Base**: `architectury/26.3`
- **License**: `MIT` (verified in repo `LICENSE.txt`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 35s`, 0 errors, 1 deprecation note in `ModConfigFile.java`)
- **Built jar**: `_build/port-26-jars/BetterF3-NeoForge-26.4-20.0.0+mc26.4.jar` (492,058 bytes)
- **Standalone project**: `_build/port-src/betterf3-nf26.4/`
- **Toolchain**: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.2.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Local dep**: `_build/port-26-bump-jars/cloth-config-neoforge-26.4.173.jar`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- `neoforge/src/main/resources/META-INF/neoforge.mods.toml`: bumped version ranges to `[26.4,)` and `[26.4.0,)`.
- `ModConfigScreen.java`, `ModulesScreen.java`: `extractRenderState(GuiGraphicsExtractor)` (dropped `mouseX, mouseY, delta`).
- `ModuleListWidget.java`: `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`; `extractContent(GuiGraphicsExtractor, boolean)` using `mouseHandler.getScaledXPos/YPos`.
- `KeyboardMixin.java`: `Mth.clamp(...)` -> `Math.clamp(...)`.
- `SoundModule.java`: removed `SoundManager.getChannelDebugString()` call (placeholder `"0"/"0"` arrays).
- `DebugMixin.java`: `Collection<ResourceKey<DebugScreenEntry>>` and empty `BETTERF3_LIST` (removed `DebugScreenEntries.register`).
