# refined-storage (Refined Storage)

- **Upstream**: https://github.com/refinedmods/refinedstorage2
- **Branch/Base**: `v3.2.1` (`minecraft_version=26.4`, `mod_version=3.2.1`, `neo_version=26.4.0.32-beta`)
- **License**: `MIT`
- **Status**: `BUILD_GREEN` (**0 errors**, `0/0/0/0/0` GL, `GL11=0`)
- **Artifact**: `_build/port-26-jars/refinedstorage-neoforge-3.2.1-26.4.jar` (`4,511,022` B, sha256 `0ddc694f94836b79b9012b2d53595cfdcad4cccb9d2777694b928982ef88dd9b`)
- **Patch**: `changes.patch.txt` (`650,040` B, `12,175` lines, UTF-8 no BOM, LF, `CR=0`, `NUL=0`, relative `a/`/`b/` paths)

## Summary of MC 26.4 / NF 26.4 Client Fix
- Removed eager `Platform.INSTANCE.getConfig().isDebug()` read from `ClientModInitializer.onClientSetup(FMLClientSetupEvent)` and moved the `isDebug()` check into `NetworkDebugRenderer.renderDebugOverlay(AddSectionGeometryEvent)`, preventing `IllegalStateException: Cannot get config value before config is loaded` during client startup.
