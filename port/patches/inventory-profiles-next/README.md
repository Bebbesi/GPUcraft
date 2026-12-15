# inventory-profiles-next — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://codeberg.org/Inventory-Profiles-Next-Mod/IPN` (`all-in-one`, native `platforms:neoforge-26.4`)
- **License:** `AGPL-3.0-or-later`
- **Side:** Client-only
- **Status:** **BUILT & GL-CLEAN** (with JDK 25 / Gradle `9.9.3` / NeoForge `26.4.0.32-beta`, default `~/.gradle` cache)
- **Jar:** `_build/port-26-jars/InventoryProfilesNext-neoforge-26.4-2.3.9-SNAPSHOT.jar` (copied from `InventoryProfilesNext-neoforge-26.4-2.3.9-SNAPSHOT-shaded.jar`, `1,995,020 B`, `771` classes, `0` GL / `0` GLFW / `0` `GlStateManager` hits; relocates `org.antlr` and `com.yevdo`)
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, `NUL=False`, relative paths)
- **Build notes:**
  - Bumped `mod.neoforge.build.version` `26.4.0.10-beta` -> `26.4.0.32-beta`, `-Xmx12048M` -> `-Xmx4G`, trimmed `settings.gradle.kts` to `:platforms:neoforge-26.4`.
  - Added `maven.isxander.dev/releases`, `maven.quiltmc.org/repository/release`, and `cursemaven.com` (`content { includeGroup("curse.maven") }`) to `platforms/neoforge-26.4/build.gradle.kts` because project-level NeoGradle repositories caused Gradle to ignore `settings.gradle.kts` repositories.
  - Built with `:platforms:neoforge-26.4:shadowJar :platforms:neoforge-26.4:assemble --no-daemon` (skipping optional `advzip` post-process).
