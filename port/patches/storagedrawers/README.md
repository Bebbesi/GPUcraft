# storagedrawers — MC 26.4 Port

- **Modrinth slug:** `storagedrawers`
- **Upstream repo:** `https://github.com/jaquadro/StorageDrawers`
- **Branch / Commit:** `26.3` @ `3af5f8e`
- **Outcome:** `DEFERRED` (build config pre-bumped; batch finalized before compile pass per coordinator #80)
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Patch:** `changes.patch.txt` (2,161 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of prepared changes:**
  1. `buildSrc/src/main/kotlin/com/texelsaurus/Versions.kt`: bumped `mod` `26.3.0.2` -> `26.4.0.2`, `minecraft` `26.3` -> `26.4`, `minecraftRange` `[26.4.0,26.5.0)`, `neoForge` `26.3.0.69-beta` -> `26.4.0.32-beta`, `neoForgeVersionRange` `[26.4.0.32-beta,)`.
  2. `neoforge/build.gradle.kts`: bumped ModDevGradle `2.0.147` -> `2.0.150`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.6.0` -> `9.9.4`.
- **Note:** `neoforge/build.gradle.kts` also declares `runtimeOnly("mezz.jei:jei-26.4-neoforge:31.10.0.63")` and `implementation("curse.maven:jade-324717:9042207")` which may need version bumps to 26.4 during compile.
