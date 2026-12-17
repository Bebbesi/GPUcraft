# torchmaster

- **Upstream**: https://github.com/Xalcon/TorchMaster
- **Branch/Base**: `mc/1.21.9` (common + neoforge merged into standalone ModDevGradle project, 45 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally)
- **Status**: `COMPILED` (Wave 4 fixed & rebuilt)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\torchmaster-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 18s` (deprecation/unchecked notes only, 0 errors)
- Output: `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\torchmaster-neoforge-26.4-26.4.0-port.jar`
- Patch: `port/patches/torchmaster/changes.patch.txt` (relative-path UTF-8 unified diff, 17 files changed against upstream `mc/1.21.9`, 0 absolute paths, 0 NUL bytes)

## Patches applied (1.21.9 -> MC 26.4 / NeoForge 26.4)
- Replaced `net.minecraft.resources.ResourceLocation` -> `net.minecraft.resources.Identifier` (9 files).
- `ModRegistry.java`: `SoundType.WOOD` / `LANTERN` -> `BlockSoundSets.WOOD` / `LANTERN`.
- `TorchmasterNeoforge.java`: removed unused `ItemBlockRenderTypes`/`RenderType` imports; `ModConfig.Type.COMMON` -> `ModConfig.Type.LOCAL`.
- `NeoforgeRegistrationFactory.java`: `obj.getKey()` -> `ResourceKey.create(obj.getRegistryKey(), obj.getId())`.
- `FeralFlareLanternBlock.java`: removed obsolete `simpleCodec` / `codec()` override.
- `FeralFlareLanternBlockEntity.java`: `level.random` -> `level.getRandom()`.
- `Torchmaster.java`: `level.dimension().location()` -> `level.dimension().identifier()`.
- `CommandTorchmaster.java` (**Wave 4/5 fix**): replaced lambda predicate `(cmdSrc) -> cmdSrc.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)` with `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))` (returns `PermissionProviderCheck`, fixing `UnsupportedOperationException: Unsupported predicate: CommandTorchmaster$$Lambda, use PermissionProviderCheck instead` on MC 26.4 server command load); also changed `torchdump` log from `level.dimension().registry()` (prints `minecraft:dimension`) to `level.dimension().identifier()` (prints actual dimension ID).
- `PatrolSpawnerWrapper.java`: `pos.getBottomCenter()` -> `Vec3.atBottomCenterOf(pos)`.
- `TorchmasterEventHandler.java`: `EntityType.PHANTOM` -> `EntityTypes.PHANTOM`.
- `FilteredLightManager.java`: `SavedDataType` now takes `(Identifier, Supplier<T>, Codec<T>)`.
- `MixinTitleScreen.java` (**Wave 4 fix**): `Minecraft.getVersionType()` was removed in MC 26.4 (only `getLaunchedVersion()` exists on `Minecraft`). Replaced `Minecraft.getInstance().getLaunchedVersion()` (previous Wave 2 semantic mismatch) with `SharedConstants.getCurrentVersion().name()` to accurately match the `"MC Version: {}"` log message.
