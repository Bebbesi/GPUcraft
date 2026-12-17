# applied-energistics-2-wireless-terminals (AE2WTLib)

- **Upstream**: https://github.com/Mari023/AE2WirelessTerminalLibrary
- **Branch/Base**: `main` (commit `b120401`, includes upstream `5b90910` 26.4 port)
- **License**: `MIT`
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`, merged cleanly into staged `AE2-Suite-26.4.jar`)
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Local deps**: `AE2-Suite-26.4.jar`, `jei-26.4-neoforge-32.4.0.8.jar`, `curios-neoforge-18.0.0-beta.2+26.4.jar`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, LF, relative paths)

## Patches applied (MC 26.4 / NeoForge 26.4)
- `gradle.properties`, `settings.gradle.kts`, `build.gradle.kts`, `ae2wtlib_api/build.gradle.kts`: bumped ModDevGradle to `2.0.150`, NeoForge to `26.4.0.32-beta`, JEI to `32.4.0.8`, Curios to `18.0.0-beta.2+26.4`.
- `ae2wtlib_api/.../AE2wtlibSlotSemantics.java`: adapted `register(...)` to AE2's 2-arg `SlotSemantics.register(String, boolean)` signature.
- `AE2wtlib.java`, `AE2wtlibForge.java`, `AE2wtlibClient.java`: isolated `registerScreens` (`ClientRegistries.MENU_SCREEN`) and client bus subscribers (`ClientTickEvent.Post`, `InputEvent.MouseScrollingEvent`) inside `AE2wtlibClient` (`@Mod(dist = Dist.CLIENT)`, `@EventBusSubscriber(value = Dist.CLIENT)`), leaving 0 client class references in common `AE2wtlib.class` / `AE2wtlibForge.class` for dedicated server boots.
- `src/main/resources/ae2wtlib.mixins.json`: bumped `compatibilityLevel` to `JAVA_25`.
