# re-avaritia — MC 26.4 Port

- **Modrinth slug:** `re-avaritia`
- **License:** `MIT`
- **Upstream repo:** `https://github.com/Nova-Committee/Re-Avaritia`
- **Branch / Commit:** `neo/26.3` @ `ef72cd5`
- **Outcome:** `DEFERRED` (build config pre-bumped; batch finalized before compile pass per coordinator #80)
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Patch:** `changes.patch.txt` (1,527 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of prepared changes:**
  1. `gradle.properties`: bumped `minecraft_version` `26.3` -> `26.4`, `minecraft_version_range` `[26.4,26.5)`, `neo_version` `26.3.0.45-beta` -> `26.4.0.32-beta`, `neo_version_range` `[26.4.0.32-beta,)`.
  2. `gradle/libs.versions.toml`: bumped `minecraft` -> `26.4`, `neoforge` -> `26.4.0.32-beta`, `moddevgradle` `2.0.148` -> `2.0.150`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.1.0` -> `9.9.4`.
- **Note:** `libs.versions.toml` pins `26.3` optional deps (`jei`, `jade`, `curios`, `kubejs`, `rhino`, `equivox`) that need 26.4 updates or stubbing when compiling.
