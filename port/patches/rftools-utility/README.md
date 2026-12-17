# rftools-utility (`McJtyMods/RFToolsUtility`)

- **Upstream**: https://github.com/McJtyMods/RFToolsUtility
- **Branch/Base**: `26.3_neo` (`minecraft_version=26.4`, `version=26.4-10.0.3`, `neo_version=26.4.0.32-beta`)
- **License**: `MIT`
- **Status**: `BUILD_GREEN` (**0 errors**, `0/0/0/0/0` GL, `GL11=0`, bundled in `McJty-Suite-26.4.jar`)
- **Suite Artifact**: `_build/port-26-jars/McJty-Suite-26.4.jar` (`4,415,549` B, `2,878` entries, `1,369` classes, 5 mods: `mcjtylib`, `rftoolsbase`, `rftoolsbuilder`, `rftoolsutility`, `xnet`, sha256 `8f46c9c948774189c9d487419f033d9efe0206a0044946111c902f63a39e876b`)
- **Patch**: `changes.patch.txt` (`112,528` B, `1,960` lines, UTF-8 no BOM, LF, `CR=0`, `NUL=0`, relative `a/`/`b/` paths)

## Summary of MC 26.4 / NF 26.4 Fixes
- Split `GuiTabletScreen`'s duplicate `MenuScreens.ScreenConstructor` factory lambda into two distinct anonymous instances (`GuiTabletScreen$1`, `GuiTabletScreen$2`) and isolated all `Gui*`/`*Renderer`/`TankModelLoader`/`UtilityItemProperties`/`ClientSetup`/`ClientCommandHandler` registrations behind `@OnlyIn(Dist.CLIENT)` `RFToolsUtilityClient.register(IEventBus)` guarded by `dist.isClient()`.
