# FTB Teams — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/FTBTeam/FTB-Teams`
- **Base branch:** `feature/26.3`
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`, Fabric Loom `1.20.2`
- **Status:** **PASS** — `BUILD SUCCESSFUL in 34s`
- **Built jar:** `ftb-teams-neoforge-26.4.0.5.jar` (350,883 B, 176 classes)
- **MavenLocal:** `dev.ftb.mods:ftb-teams:26.4.0.5-SNAPSHOT` & `dev.ftb.mods:ftb-teams-neoforge:26.4.0.5-SNAPSHOT`
- **Bytecode GL/GLFW scan:** `0` hits (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`, `RenderSystem`)
- **Patch:** `changes.patch.txt` (14 files, +97 / -145, UTF-8 without BOM, `NUL=False`, relative paths only)

## Summary of Changes

1. **Build toolchain (`build.gradle`, `gradle.properties`, `gradle-wrapper.properties`):**
   - Gradle `9.4.0` -> `9.9.4` (required by `fabric-loom:1.20.2`).
   - `net.fabricmc.fabric-loom` `1.15.2` -> `1.20.2`, `net.neoforged.moddev` `2.0.147` -> `2.0.150`.
   - `minecraft_version=26.4`, `neoforge_version=26.4.0.32-beta`, `fabric_api_version=0.169.4+26.4`, `ftb_library_version=26.4.0.1-SNAPSHOT`.
2. **Properties (`DoubleProperty`, `IntProperty`, `EnumProperty`, `StringListProperty`, `StringMapProperty`, `StringSetProperty`):**
   - `Mth.clamp` -> `Math.clamp`.
   - Replaced removed `FriendlyByteBuf.readList/writeCollection/readMap/writeMap` with explicit `readVarInt`/`writeVarInt` loops.
3. **Commands (`TeamArgument`, `TeamPropertyArgument`, `FTBTUtils`, `ArgumentTypes`, `FTBTeamsNeoForge`):**
   - Inlined case-insensitive prefix filter in `listSuggestions` (replacing removed `SharedSuggestionProvider.suggest`).
   - Removed legacy `ArgumentTypeInfo` / `ArgumentTypeInfos` registration (replaced by `SerializableArgumentTypes` in MC 26.4).
   - **Caveat for upstream PR / runtime testing:** `FTBTUtils.canPlayerUseCommand` currently returns `player.level().getServer() != null` because MC 26.4 removed `Commands.getDispatcher()`; upstream should wire this to a permission check / `ParseBox` or permission plugin hook, and migrate custom command arguments to `SerializableArgumentTypes` for multiplayer tab-completion.
