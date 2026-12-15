# primity (`baunilla/primity`) — MC 26.4 / NeoForge Port

- **Upstream:** `https://gitlab.com/baunilla/primity`
- **Branch/Commit:** `main` @ `64a41a78` (v`0.3.0-beta.2`)
- **License:** `Tonis MMC License` (`LicenseRef-Tonis-MMC-License`)
- **Status:** **BUILT_CLEAN** (JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, Kotlin `2.4.0`)
- **Jar:** `_build/port-26-jars/primity-0.3.0-beta.2+26.4-neoforge.jar` (`150,076` B)
- **Bytecode scan:** `GL=0 / GLFW=0 / GSM=0` (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `blaze3d/opengl`, `org/lwjgl/glfw/`, `GlStateManager`)
- **Patch:** `changes.patch.txt` (manual edits only; Stonecutter comment-flip noise from switching `1.21.1-fabric` -> `26.4-neoforge` excluded)

## Required runtime deps (all present locally)
- `kotlinforforge` (`kotlinforforge-6.6.0-all.jar` in `_build/port-26-bump-jars/`)
- `yet_another_config_lib_v3` (`yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar` in `_build/port-26-bump-jars/`)

## Changes
1. Enabled `26.4-neoforge` in `settings.gradle.kts` (commented out legacy versions to isolate build) and switched `stonecutter.gradle.kts` active project to `26.4-neoforge`, bumping ModDevGradle `2.0.147` -> `2.0.150`.
2. Added `versions/26.4-neoforge/gradle.properties` targeting NeoForge `26.4.0.32-beta` and `kotlinForForge` `6.6.0` (matching local jar; upstream used `kotlinLangForge`).
3. Updated `stonecutter.properties.toml` `["26.4"]` from `26.4-snapshot-8` / YACL `3.9.10+26.4` to `26.4` / YACL `3.9.12+26.4`; disabled optional `comp.reliableRemover` (Modrinth Maven HTTP 500) and switched `ReliableRemoverCompat.kt` to invoke `com.evandev.reliable_remover.config.RuleManager.load()` via reflection.
4. Added `"26.4"` to `data_pack_format` mapping in `build.gradle.kts` (`127`) and bumped Gradle wrapper `9.6.1` -> `9.9.4`.
5. Ran `Set active project to 26.4-neoforge` and built `:26.4-neoforge:build --no-daemon` (including `test` and `check`) -> `BUILD SUCCESSFUL`.
