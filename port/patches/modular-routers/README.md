# Modular Routers (`modularrouters`) — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/desht/ModularRouters` (`MC26.4-master` branch)
- **License:** MIT
- **Built jar:** `modular-routers-26.4.0.1.jar` (1,340,128 bytes)
- **Toolchain:** JDK 25 (`25.0.5.1+2-LTS`), Gradle `9.4.0`, ModDevGradle, NeoForge `26.4.0.32-beta`
- **Bytecode GL/GLFW scan:** **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`)

## Changes
1. `gradle.properties`: bumped `neo_version=26.4.0.32-beta`.
2. `src/main/java/me/desht/modularrouters/datagen/ModBlockTagsProvider.java`: removed dropped `modid` constructor argument.
3. `src/main/java/me/desht/modularrouters/datagen/ModEntityTypeTagsProvider.java`: removed dropped `modid` constructor argument.
4. `src/main/java/me/desht/modularrouters/datagen/ModItemTagsProvider.java`: removed dropped `modid` constructor argument.
5. `src/main/java/me/desht/modularrouters/datagen/ModModelProvider.java`: removed dropped `modid` constructor argument.

Patch exported via `git diff --output=changes.patch.txt` (UTF-8, no BOM, relative paths).
