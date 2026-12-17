# sparsestructures — MC 26.4 / NeoForge 26.4.0.32-beta

- **Status:** BUILT
- **Repository:** https://github.com/MaxenceDC/sparsestructures (branch `26.3`, commit `a91ebf7`)
- **License:** `MIT`
- **Jar:** `sparsestructures-neoforge-26.4-3.1.5.jar` (120961 bytes)
- **Build:** `:neoforge:build --no-daemon` with Gradle 9.9.4, ModDevGradle 2.0.150, Temurin JDK 25 (`BUILD SUCCESSFUL`)
- **Changes:**
  - `gradle.properties`: bumped `minecraft_version=26.4`, `minecraft_version_range=[26.4, 26.5)`, `neo_form_version=26.4-1`, `neoforge_version=26.4.0.32-beta`.
  - `build.gradle`: bumped ModDevGradle to `2.0.150`.
  - `settings.gradle`: commented out `include('fabric')` (Fabric Loom 1.18.1 `NumberFormatException: "3-mojang"` on MC 26.4).
  - `common/src/main/java/io/github/maxencedc/sparsestructures/command/DumpStructureSetsCommand.java`: replaced `Commands.LEVEL_ADMINS` with `CommandPermissionLevels.LEVEL_ADMINS`.
- **Vulkan / GL / GLFW scan:** Clean (0 hits).
- **Patch:** `changes.patch.txt`