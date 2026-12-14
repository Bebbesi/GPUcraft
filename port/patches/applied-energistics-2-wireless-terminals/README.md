# applied-energistics-2-wireless-terminals (AE2WTLib)

- **Upstream**: https://github.com/Mari023/AE2WirelessTerminalLibrary
- **Branch/Base**: `main`
- **License**: `MIT` (verified in repo `LICENSE`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 1m 5s`, 0 errors, 1 deprecation warning on `DeferredRegister.create`)
- **Built jar**: `_build/port-26-jars/ae2wtlib-260.0.0-SNAPSHOT.jar` (249,294 bytes, includes JarJar `ae2wtlib_api`)
- **Toolchain**: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.2.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Local deps**: `_build/port-26-jars/appliedenergistics2-26.4.0-homebaked.jar`, `_build/port-26-bump-jars/jei-26.4-neoforge-32.4.0.8.jar`, `_build/port-26-bump-jars/curios-neoforge-18.0.0-beta.2+26.4.jar`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- `gradle.properties`, `settings.gradle.kts`, `build.gradle.kts`, `ae2wtlib_api/build.gradle.kts`: bumped ModDevGradle `2.0.148` -> `2.0.150`, `neoforgeVersion=26.4.0.32-beta`, pointed `appliedenergistics2`, `jei`, and `curios` to local 26.4 jars.
- `ae2wtlib_api/.../IconButton.java`: `extractContents(GuiGraphicsExtractor)` (removed `mouseX, mouseY, a` args).
- `AE2wtlib.java`: replaced removed `RegisterMenuScreensEvent` with `RegisterEvent` on `ClientRegistries.MENU_SCREEN` via `InitScreens.ScreenRegistrar`.
- `AE2wtlibForge.java`: replaced removed `ArrowLooseEvent.hasAmmo()` with `player.getProjectile(event.getBow()).isEmpty()`.
- `WCTScreen.java`: updated `extractSlot(GuiGraphicsExtractor, AESlotWidget)` using `slotWidget.slot()`.
- `PlayerEntityWidget.java`: `extractWidgetRenderState(GuiGraphicsExtractor)` (no-op stub; MC 26.4 removed `InventoryScreen.extractEntityInInventoryFollowsMouse`).
