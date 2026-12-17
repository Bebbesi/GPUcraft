# jade (Jade)

- **Upstream**: https://github.com/Snownee/Jade
- **Branch/Base**: `26.4-neoforge` (tag `neoforge-26.4.1`)
- **License**: `CC-BY-NC-SA-4.0` (verified locally from repo `META-INF/neoforge.mods.toml`)
- **Status**: `BUILT` (`Jade-mc26.4-NeoForge-26.4.1.jar`, `1090379` bytes, `GL_SCAN=0/0/0/0/0 GL11=0`)

## Build
- Standalone project: `port-src/jade-nf26.4/`
- Toolchain: JDK 25, Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 1m 5s` (`0` errors)
- Output jar: `port-26-jars/Jade-mc26.4-NeoForge-26.4.1.jar` (`1,090,379` bytes)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no-BOM, LF `CR=0`, relative paths, `4` modified files)

## Patches applied (NeoForge `26.4.0.32-beta` compatibility)
- `ClientProxy`: migrated removed `CustomizeGuiOverlayEvent.BossEventProgress` -> `CustomizeHudOverlayEvent.BossEventProgress`, `RenderGuiEvent.Post` -> `RenderHudEvent.Post`, and `ItemDecoratorHandler#render` -> `ItemDecoratorHandler#extractDecorations(..., false)` (backported from upstream `neoforge-26.4.2`).
- `CommonProxy`: updated `getCreatorModId(registries, stack)` -> `getCreatorModId(stack)`.
- `build.gradle` & `gradle.properties`: updated ModDevGradle `2.0.147` -> `2.0.150`, `neo_version` -> `26.4.0.32-beta`.
