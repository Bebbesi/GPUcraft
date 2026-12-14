# Immersive Optimization (`immersive_optimization`) — MC 26.4 / NeoForge 26.4.0.32-beta Notes

- **Upstream repo:** `https://github.com/Luke100000/ImmersiveOptimization` (`26.3` branch)
- **License:** GPL-3.0
- **Static GL/GLFW source scan:** **0 hits**
- **Status:** **MIGRATED / READY TO BUILD** — stopped on coordinator ping (#94) before running `:neoforge:build` to avoid host contention with `simplebackups`.
- **Changes staged:**
  - `gradle.properties`: `minecraft_version=26.4`, `minecraft_version_range=[26.4,)`, `neo_form_version=26.4-1`, `neoforge_version=26.4.0.32-beta`, `neoforge_version_range=[26.4,)`.
  - `build.gradle`: bumped `net.neoforged.moddev` `2.0.148` -> `2.0.150`.
  - `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.5.1` -> `9.9.4`.
  - `settings.gradle`: commented out `include("fabric")`.
- **Patch:** `changes.patch.txt` (2,180 bytes, UTF-8 no BOM, `NUL=False`, `abs_hdr=0`).
