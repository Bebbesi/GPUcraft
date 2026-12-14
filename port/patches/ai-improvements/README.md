# ai-improvements (AI Improvements)

- **Upstream**: https://github.com/BuiltBrokenModding/AI-Improvements
- **Branch/Base**: `26.3`
- **License**: `MIT` (verified in repo `LICENSE`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 6m 31s`, 0 errors, 1 deprecation note in `ConfigMain.java`)
- **Built jar**: `_build/port-26-jars/AI-Improvements-26.4-0.5.5.jar` (28,839 bytes)
- **Toolchain**: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.2.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- `build.gradle`: bumped `net.neoforged.moddev` `2.0.147` -> `2.0.150`; removed `vendor = JvmVendorSpec.MICROSOFT` so Temurin JDK 25 is accepted.
- `gradle.properties`: `file_name=AI-Improvements-26.4`, `neoforge_version=26.4.0.32-beta`.
- `src/main/resources/META-INF/neoforge.mods.toml`: version ranges `[26.4.0.0-beta,)` and `[26.4,)`.
- `src/main/resources/META-INF/accesstransformer.cfg`: `LookControl` -> `StandardLookControl` (MC 26.4 split `LookControl` into an interface with concrete impl `StandardLookControl`).
- `FixedLookControl.java`: extends `StandardLookControl`; `copyDataIntoSelf(StandardLookControl)` reads `oldHelper.getWantedPosition()`.
- `ModifierSystem.java`: checks `StandardLookControl.class` and safely casts `oldHelper instanceof StandardLookControl` before calling `copyDataIntoSelf`.
