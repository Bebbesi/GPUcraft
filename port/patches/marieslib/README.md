# marieslib

- **Upstream**: https://github.com/kgbcupcake/MariesLib
- **Base / Version**: `0.1.2-beta.3` (ported from MC `1.21.1` / NeoForge `21.1.229` to MC `26.4` / NeoForge `26.4.0.32-beta`)
- **License**: `LGPL-3.0-only`
- **Modules (7)**: `marie-core`, `marie-resources`, `marie-commands`, `marie-config`, `marie-ui`, `marie-editor`, `marie-diagnostics`
- **Status**: `PORTED_MC_26_4_JAR_READY` (`shadowJar`, `publishToMavenLocal`, and `test` all pass; `GL_SCAN=0/0/0/0/0 GL11=0` on `marieslib-0.1.2-beta.3.jar`, `1,790,584` B)
- **Patch**: [`changes.patch.txt`](changes.patch.txt) (`177` files, `+1368/-1540`, `510,591` B)

## Dependencies Wired for MC `26.4` / NeoForge `26.4.0.32-beta`

| Dependency | Version | Scope | Notes |
| --- | --- | --- | --- |
| `neoforge` | `26.4.0.32-beta` | Required | Gradle `9.4.1`, ModDevGradle `2.0.150`, Java `25`, FML `[13,)` |
| `cloth-config-neoforge` | `26.4.173` | Runtime/API | Updated `ClothConfigScreen` / `TooltipListEntry` (`extractRenderState`) |
| `jei-26.4-neoforge` | `32.4.0.8` | `compileOnly` | Updated JEI compat against 26.4 APIs |
| `Jade-mc26.4-NeoForge` | `26.4.1` | `compileOnly` | Resolved from local `OALGO_MODS_DIR` `flatDir` |
| `kubejs-neoforge` / `rhino` | `26.4-8.0.6` / `2101.2.8-local.1797283071` | `compileOnly` | Resolved from local `OALGO_MODS_DIR` `flatDir` |
| `emi` / `rei` / `spice-of-life-onion` | Removed | Excluded | Unreachable `repo.sleeping.town` (`emi`) and unported 1.21.1 `compat/emi` + `compat/rei` sources excluded cleanly in module build scripts and REI service file |

## Summary of Changes

- **Gradle / Toolchain / Metadata**: Updated `gradle.properties`, root `build.gradle`, all 7 module `build.gradle` scripts (`MDG 2.0.141 -> 2.0.150`, JDK `21 -> 25`, FML `13.0.0` in `marie-editor`, removed `parchment`, removed `maven.terraformersmc.com` and `emi`), `marieslib.mixins.json` (`JAVA_21 -> JAVA_25`), and `neoforge.mods.toml`.
- **MC 26.4 / RenderPearl UI & Input**: Migrated `ResourceLocation` -> `Identifier`, `GuiGraphics` -> `GuiGraphicsExtractor` (`text`, `centeredText`, `outline`, `item`, `setTooltipForNextFrame`, `pose()` 2D `Matrix3x2fStack`), `Screen` / `AbstractWidget` (`extractRenderState`, `extractBackground`, `MouseButtonEvent`, `KeyEvent`, `CharacterEvent`), `Toast` / `ToastManager`, `Minecraft.gui.screen()` / `setScreen` / `toastManager()`, and `InputConstants.Type.KEYBOARD`. Removed `RenderSystem` / GL state calls.
- **Gameplay / Server / Commands / Networking / Tests**: Migrated `CompoundTag` (`get*Or`, `getCompoundOrEmpty`, `getListOrEmpty`, `keySet`), `SavedDataType` codecs (`OffTime` in `DiminishingReturnsOffTimeListener`), `SuggestionContext.suggest` + `SuggestionProviders.serverOnly(...)` (`ServerOnlyCustomSuggestion`), `Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)` (`PermissionProviderCheck`), `net.minecraft.commands.arguments.{StringArgument, FloatArgument}` (`SerializableArgument` replacing raw Brigadier `*ArgumentType` across `marie-commands`), `MarieDataManager.registerReloadListener` duplicate-key/instance guard (`AddServerReloadListenersEvent.getRegistry()`), `AutoCompatDiscovery` deferral until `DefaultDataComponentsBoundEvent` when item components are unbound, `ItemStack.typeHolder()`, `Registry.getValue(...)`, `FMLEnvironment.getDist()`, `ModFile.getContents().getContentRoots()`, `FriendlyByteBuf` `writeIdentifier`/`readIdentifier`, and `marie-core` unit tests (`DiminishingReturnsOffTimeListenerTest`, `TrackerNetworkingBuildEntryTest`).

## Verification

- `shadowJar` + `publishToMavenLocal`: `BUILD SUCCESSFUL` (published `dev.marie.MariesLib:marieslib:0.1.2-beta.3` to `mavenLocal()`).
- `test`: `BUILD SUCCESSFUL` across all 7 modules.
- Bytecode GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl`/`GL11` scan (`scan_gl.py`): `marieslib-0.1.2-beta.3.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
