# Alternate Current (`alternate_current`) — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/SpaceWalkerRS/alternate-current` (`neoforge-26.3` branch)
- **License:** MIT
- **Built jar:** `alternate_current-mc26.4-1.9.0.jar` (51,998 bytes)
- **Toolchain:** JDK 25 (`25.0.5.1+2-LTS`), Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Bytecode GL/GLFW scan:** **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`)

## Changes
1. `gradle.properties`: bumped `minecraft_version=26.4`, `minecraft_version_range=[26.4,)`, `neo_version=26.4.0.32-beta`, `neo_version_range=[26.4.0.32-beta,)`.
2. `gradle/wrapper/gradle-wrapper.properties`: bumped wrapper to `gradle-9.9.4-bin.zip`.
3. `build.gradle`: migrated from NeoGradle `7.1.39` to ModDevGradle `2.0.150` (minimal single-project config).
4. `src/main/java/alternate/current/command/AlternateCurrentCommand.java`: replaced removed `SharedSuggestionProvider.suggest(...)` with inline prefix matching on `UPDATE_ORDERS`.
5. `src/main/java/alternate/current/wire/WireNode.java`: replaced removed `Mth.clamp(int, int, int)` with JDK `Math.clamp(...)`.

Patch exported via `git diff --output=changes.patch.txt` (UTF-8, no BOM, relative paths).
