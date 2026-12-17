# Carry On (`carryon`) — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/Tschipp/CarryOn` (`26.3` branch)
- **License:** LGPL-3.0
- **Built jar:** `carryon-neoforge-26.4-2.12.2.jar` (377,254 bytes)
- **Toolchain:** JDK 25 (`25.0.5.1+2-LTS`), Gradle `9.8.0`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Bytecode GL/GLFW scan:** **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`)

## Changes
1. `gradle.properties`: bumped `minecraft_version=26.4`, `minecraft_version_range=[26.4, 27)`, `neo_form_version=26.4-1`, `mod_dev_version=2.0.150`, `neoforge_version=26.4.0.32-beta`.
2. `settings.gradle`: removed `Fabric` and `Forge` from `include(...)` to avoid Fabric Loom 1.18.2 `NumberFormatException: "3-mojang"` during NeoForge-only build.
3. `Common/src/main/java/tschipp/carryon/common/carry/PickupHandler.java`: migrated `state.getSoundType().getHitSound()` → `state.getSounds(level).hitSound().ifPresent(...)`.
4. `Common/src/main/java/tschipp/carryon/common/carry/PlacementHandler.java`: migrated `state.getSoundType().getPlaceSound()` → `state.getSounds(level).placeSound()` (non-lambda for effectively-final `pos`).
5. `Common/src/main/java/tschipp/carryon/mixin/EntityMixin.java`: migrated `Mth.clamp(float, float, float)` → `Math.clamp(...)`.

Patch exported via `git diff --output=changes.patch.txt` (UTF-8, no BOM, relative paths).
