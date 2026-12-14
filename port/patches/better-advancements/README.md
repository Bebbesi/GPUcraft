# better-advancements (Better Advancements)

- **Upstream**: https://github.com/way2muchnoise/BetterAdvancements
- **Branch/Base**: `master`
- **License**: `"Don't Be a Jerk" non-commercial care-free license` (verified in repo `LICENSE.md`; explicitly permits compiling, modifying, and putting in modpacks for non-commercial use with license intact; `LICENSE.md` bundled in jar).
- **Status**: `PASS` (`BUILD SUCCESSFUL in 25s`, 0 errors)
- **Built jar**: `_build/port-26-jars/BetterAdvancements-NeoForge-26.4-0.6.0+mc26.4.jar` (104,189 bytes)
- **Standalone project**: `_build/port-src/better-advancements-nf26.4/`
- **Toolchain**: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.2.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- Converted 4-line `betteradvancements.accesswidener` to `META-INF/accesstransformer.cfg` in the standalone ModDevGradle project (no Fabric/Loom needed, 0 mixins on NeoForge).
- `BetterAdvancementsScreen.java`, `BetterAdvancementTab.java`, `BetterAdvancementWidget.java`, `BetterAdvancementTabType.java`, `BetterAdvancementsScreenButton.java`, `RenderUtil.java`: `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`.
- `BetterAdvancementTab.java`: `Mth.clamp(...)` -> `Math.clamp(...)`.
- `BetterAdvancementsScreen.java`: `super.extractRenderState(guiGraphics)` (dropped `mouseX, mouseY, partialTicks`).
- `BetterAdvancementsScreenButton.java`: `extractContents(GuiGraphicsExtractor)` (dropped `mouseX, mouseY, partialTicks`; uses `this.isHovered` and button center for tooltip).
