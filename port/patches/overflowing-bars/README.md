# Overflowing Bars (`overflowing-bars`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Source:** `https://github.com/Fuzss/overflowingbars` (branch `26.3.x`, shallow clone)
- **License:** `MPL-2.0`
- **Side:** Client-only (`client=required`, `server=unsupported`)
- **Dependency:** `puzzleslib` `26.4.1` (from Fuzs Maven)
- **GL/GLFW Bytecode Scan:** `0` hits

## Changes (`changes.patch.txt`)
- `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.7.1` -> `9.9.3`.
- `gradle.properties`: `project.platforms=Common, NeoForge`, `project.libs=26.4-SNAPSHOT`, `project.plugins=1.2-SNAPSHOT`, `mod.version=26.4.0`.
- `metadata.json`: bumped `minecraft` `26.3` -> `26.4`, `version` `26.3.0` -> `26.4.0`.
- `NeoForge/build.gradle.kts`: commented out `modLocalRuntime(sharedLibs.appleskin.neoforge)` (removed from Fuzs `26.4-SNAPSHOT` catalog).
- `Common/.../ArmorBarRenderer.java`, `HealthBarRenderer.java`, `RowCountRenderer.java`: `RenderPipelines.GUI_TEXTURED` -> `GuiPipeline.TEXTURED`.
- `Common/.../RowCountRenderer.java`: inlined 16-entry `DyeColor` RGB palette (`getTextureDiffuseColor()` removed in MC 26.4).
- `Common/.../OverflowingBarsClient.java`, `GuiLayerHandler.java`: migrated `v1.context.GuiLayersContext` -> `v2.context.HudLayersContext` (`onRegisterHudLayers`, `registerHudLayer`, `replaceHudLayer`, `addLeftHeightProvider`, `addRightHeightProvider`, dropped `DeltaTracker` from layer lambda).
- `NeoForge/.../OverflowingBarsNeoForgeClient.java`: `RenderGuiLayerEvent.Pre` -> `RenderHudLayerEvent.Pre`.

## Build Command
```powershell
$env:JAVA_HOME = "C:\Users\SHC\Desktop\bebbe\_build\jdk25"
.\gradlew.bat :NeoForge:jar --no-daemon --console=plain
```
Result: `BUILD SUCCESSFUL` (JDK 25).
