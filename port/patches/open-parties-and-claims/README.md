# open-parties-and-claims — MC 26.4 Port

- **Modrinth slug:** `open-parties-and-claims`
- **License:** `LGPL-3.0-only`
- **Upstream repo:** `https://github.com/thexaero/open-parties-and-claims`
- **Branch / Commit:** `26.3` @ `bd4d16f`
- **Outcome:** `DEFERRED` (build config pre-bumped; batch finalized before compile pass per coordinator #80)
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta` (uses NeoGradle `net.neoforged.gradle.userdev 7.1.39`)
- **Patch:** `changes.patch.txt` (2,094 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of prepared changes:**
  1. `gradle.properties`: bumped `minecraft_version` `26.3` -> `26.4`, `minecraft_version_range` `>=26.4 <26.5`, `neoforge_version` `26.3.0.48-beta` -> `26.4.0.32-beta`, `neoforge_version_range` `[26.4.0.32-beta, 26.5)`.
  2. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.4.1` -> `9.9.4`.
  3. `NeoForge/src/main/resources/META-INF/neoforge.mods.toml`: changed minecraft `versionRange` from `${forge_minecraft_version_range}` to `${minecraft_version_range}`.
