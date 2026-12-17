# toms-storage (Tom's Simple Storage Mod)

- **Upstream**: https://github.com/tom5454/Toms-Storage (`2.13.0` MC `26.4` artifact)
- **License**: `MIT` (verified from `META-INF/neoforge.mods.toml`)
- **Status**: `BUILT` (`toms_storage-26.4-2.13.0.jar`, `GL_SCAN=0/0/0/0/0 GL11=0`)

## Build
- Standalone project: `port-src/toms-storage-nf26.4/`
- Toolchain: JDK 25, Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 10s` (`0` errors)
- Output jar: `port-26-jars/toms_storage-26.4-2.13.0.jar`
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no-BOM, LF `CR=0`, relative paths)

## Patches applied (NeoForge `26.4.0.32-beta` compatibility)
- `StorageModClient`: migrated removed `DeferredClientRegister.MenuScreen` -> `DependentDeferredRegister.createMenuScreens("toms_storage")` and `RegisterGuiLayersEvent` -> `RegisterHudLayersEvent`.
- Resolved Java 25 source-level type-inference/cast issues from the `2.13.0` decompilation (`Config`, `Content`, `EventHandler`, `Util`, `InventorySlot`, `RemoteConnections`, `ConfiguratorComponent`, `SimpleItemFilterComponent`, `TagFilterComponent`, `WorldPos`, `InventoryConfiguratorScreen`, `AbstractStorageTerminalScreen`) and compiled with `libs/polymorph_dummy.jar` + `libs/vc_dummy.jar`.
