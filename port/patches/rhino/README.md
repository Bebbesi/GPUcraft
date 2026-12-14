# rhino

- **Upstream**: https://github.com/KubeJS-Mods/Rhino
- **Branch/Base**: `main` (commit `c08084e`, MC `1.21.1` / NeoForge `21.1.97` -> MC `26.4` / NeoForge `26.4.0.32-beta`)
- **License**: `MPL-2.0` (verified locally)
- **Status**: `BUILT`

## Output
- Jar: `rhino-2101.2.8-local.1797283071.jar` (981,795 bytes)
- Published to `mavenLocal()`: `dev.latvian.mods:rhino:2101.2.8-local.1797283071`
- OpenGL/GLFW/LWJGL scan: **0** hits in class constant pools (pure Java `lowcodefml` mod).

## Changes (`changes.patch.txt`)
- `gradle.properties`: `minecraft_version=26.4`, `neoforge_version=26.4.0.32-beta`, added `26.4` to `supported_versions`.
- `build.gradle`: ModDevGradle `2.0.150`, commented out `me.shedaniel.unified-publishing`, `base.archivesName`, Java 25 toolchain/`options.release`, added NeoForged maven repository.
- `settings.gradle`: added NeoForged maven repository, renamed rootProject to `Rhino-26.4`.
- `gradle/wrapper/gradle-wrapper.properties`: bumped wrapper to Gradle `9.2.0-all` (cached locally).
- `src/main/resources/META-INF/neoforge.mods.toml`: updated `issueTrackerURL` `mc=2604`.

## Verification
- `./gradlew.bat build publishToMavenLocal --no-daemon -x test` -> **BUILD SUCCESSFUL**.
- Zero source code changes required in Java files.
