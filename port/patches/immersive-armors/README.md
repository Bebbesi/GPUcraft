# Immersive Armors (`immersive-armors`)

- **Upstream MC:** `26.3` (`Luke100000/ImmersiveArmors`, branch `26.3`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 / Gradle `9.9.4` / ModDevGradle `2.0.150`
- **License:** `GPL-3.0-only`
- **Static GL/GLFW source scan:** **0 hits**
- **Status:** `PASS` (`:neoforge:jar` succeeded on MC `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 and merged into `Immersive-Suite-26.4.jar`).
- **Changes staged:** `gradle.properties`, `build.gradle`, `gradle/wrapper/gradle-wrapper.properties`, commented out `include("fabric")` in `settings.gradle`, and updated `MixinHud.java` (`Hud.extractRenderState(GuiGraphicsExtractor)` drops `DeltaTracker` in MC `26.4`).
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, `NUL=False`, `abs_hdr=0`).
