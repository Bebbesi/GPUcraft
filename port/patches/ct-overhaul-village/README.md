# ct-overhaul-village — MC 26.4 / NeoForge 26.4.0.32-beta

- **Status:** BUILT
- **Repository:** https://github.com/ChoiceTheorem/ChoiceTheorem-s-overhauled-village (branch `26.3`, commit `acd0e4a`)
- **License:** `CC-BY-NC-ND-4.0`
- **Jar:** `[neoforge]ctov-26-4-4.2.2b-dev-shadow.jar` (7242513 bytes)
- **Build:** `:neoforge:build --no-daemon` with Gradle 9.9.4, Architect Plugin 3.5.170, Architectury Loom 1.17.495, Temurin JDK 25 (`BUILD SUCCESSFUL`)
- **Changes:**
  - `gradle.properties`: bumped `minecraft_version=26.4`, `minecraft_required=~26.4`, `minecraft_supported_versions=26.4`, `minecraft_version_range=[26.4)`, `architectury_version=23.2.3`, `neo_version=26.4.0.32-beta`, `neo_mc_version_range=[26.4,)`.
  - `build.gradle`: bumped `archivesName` suffix from `-26-3` to `-26-4`.
  - `settings.gradle`: commented out `include("fabric")` and non-existent `include("fabric-base")`.
  - `neoforge/src/main/resources/META-INF/neoforge.mods.toml`: bumped `neoforge` and `minecraft` dependency `versionRange` to `[26.4.0,)` and `[26.4,)`.
- **Runtime note:** Declares required dependency `lithostitched >= 1.7` (compiled against Modrinth `lithostitched` `2.0.6-neoforge-26.3`; no 26.4 build on Modrinth yet).
- **Vulkan / GL / GLFW scan:** Clean (0 hits).
- **Patch:** `changes.patch.txt`