# cc-tweaked — MC 26.4 Port

- **Modrinth slug:** `cc-tweaked`
- **License:** `ComputerCraft Public License` (repo build tooling `MPL-2.0`)
- **Upstream repo:** `https://github.com/cc-tweaked/CC-Tweaked`
- **Branch / Commit:** `mc-26.3` @ `79961bd`
- **Outcome:** `BLOCKED_TOO_LARGE` (multi-loader monorepo; build config pre-bumped only)
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Blocker details:** Large multi-project monorepo (`common`, `common-api`, `core`, `core-api`, `fabric`, `fabric-api`, `forge`, `forge-api`, `lints`, `standalone`, `web`) with custom `build-logic` (`vanilla-extract`, `fabric-loom`, `TeaVMPlugin`, `Illuaminate`, `Node`, `errorprone`, `checkstyle`) and `26.3`-pinned optional mods (`iris`, `sodium`, `jei`, `rei`, `create`). Too large for a single port pass alongside the batch.
- **Patch:** `changes.patch.txt` (1,824 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of prepared changes:**
  1. `gradle/libs.versions.toml`: bumped `minecraft` -> `26.4`, `neoForge` -> `26.4.0.32-beta`, `modDevGradle` `2.0.147` -> `2.0.150`.
  2. `projects/forge/src/main/resources/META-INF/neoforge.mods.toml`: bumped neoforge `versionRange` to `[${neoVersion},26.5)`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.9.0` -> `9.9.4`.
