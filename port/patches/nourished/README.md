# nourished

- **Upstream**: https://github.com/kgbcupcake/nourished
- **Branch/Base**: `main` @ `2218a4d` (MC `1.21.1`, NeoForge `21.1.229`, 415 main Java files, 5 test Java files)
- **License**: `MIT` (verified locally)
- **Status**: `PORTED_MC_26_4_JAR_READY` (`jar` and `test` pass against `Marieslib` `0.1.2-beta.3` in `mavenLocal()`; `GL_SCAN=0/0/0/0/0 GL11=0` on `nourished-0.2.7-beta.5.jar`, `4,326,249` B)
- **Patch**: [`changes.patch.txt`](changes.patch.txt) (`198` files, `+1412/-1334`, `512,616` B)

## Dependencies Wired for MC `26.4` / NeoForge `26.4.0.32-beta`

| Dependency | Version for 26.4 | Status | Notes |
| --- | --- | --- | --- |
| `neoforge` | `26.4.0.32-beta` | Ready | Gradle `9.4.1`, ModDevGradle `2.0.150`, Java `25`, FML `[13,)` |
| `marieslib` (`kgbcupcake/MariesLib`) | `0.1.2-beta.3` | Ready (`mavenLocal()`) | Ported all 7 modules (`marie-core` .. `marie-diagnostics`) to MC `26.4` |
| `cloth-config-neoforge` | `26.4.173` | Ready | Migrated `TooltipListEntry.extractRenderState` & `MouseButtonEvent` widgets |
| `modonomicon-26.4-neoforge` | `2.28.1` | Ready (`OALGO_MODS_DIR`) | Wired against live `2.28.1` jar; migrated `GuiSprite`, `NeoBookProvider`, `ResearchCache`, `TooltipDisplay` |
| `kubejs-neoforge` / `rhino` | `26.4-8.0.6` / `2101.2.8-local.1797283071` | Ready (`compileOnly`) | Resolved from `OALGO_MODS_DIR`; nutrition KubeJS plugin & event bridge intact |
| `jei-26.4-neoforge` | `32.4.0.8` | Ready (`compileOnly`) | Resolved from `maven.blamejared.com` |

## Applied Changes (`changes.patch.txt`: `198` files, `+1412/-1334`)

- **Gradle / Build**: ModDevGradle `2.0.141 -> 2.0.150`, Java `21 -> 25`, removed obsolete `parchment` block and `additionalRuntimeClasspath` (disallowed in MDG 26.4), set `localMariesFrameworkPresent = false` in `settings.gradle` so `nourished` consumes `dev.marie.MariesLib:marieslib:0.1.2-beta.3` from `mavenLocal()`, wired `modonomicon` `2.28.1` and `kubejs`/`rhino` via `OALGO_MODS_DIR` `flatDir`.
- **Metadata**: Updated `nourished.mixins.json` (`JAVA_21 -> JAVA_25`, 1 mixin: `FoodDataMixin`) and `META-INF/neoforge.mods.toml` (`cloth_config` `[26.4.0,)`, `marieslib` `[0.1.2-beta.3,)`, `modonomicon` `[2.28.1,)`).
- **MC 26.4 UI, Input & RenderPearl**: Migrated `ResourceLocation` -> `Identifier`, `GuiGraphics` -> `GuiGraphicsExtractor` (`text`, `centeredText`, `outline`, `item`, `setTooltipForNextFrame`, `blit(GuiPipeline.TEXTURED, ...)`, 2D `Matrix3x2fStack`), `Screen` / `AbstractWidget` / `Button` (`extractRenderState`, `extractWidgetRenderState`, `extractContents`, `extractBackground`, `resize(int, int)`), `Minecraft.gui.screen()` / `setScreen` / `toastManager()` / `hud.isHidden()`, `MouseHandler.getScaledXPos`/`getScaledYPos`, `ToastManager`, `TextureResources.from2dImage` + `ExternalTextureProvider` + `IModFile.getContents().openFile(...)` in `DetectedTabState`, `InputConstants.Type.KEYBOARD` & `KeyMapping.Category` (`NourishedKeys`, `HotkeysCategory`), `RenderHudEvent.Post`, lazy `ItemStack` icon creation in `ClientEvents`, `CalorieHistoryBoxPane`, and `ActivityLogBoxPane` (no `ItemStack` in `<clinit>` before `DataComponents` bind), and removed all `RenderSystem` / `RenderTooltipEvent.Color` calls.
- **Core Nutrition, Commands, Networking, Attachments & Book Datagen**: Replaced `CacheAPI.invalidateAll()` with `ItemScanner.invalidateCache()` in `NourishedContextBuilder`; updated `FoodDataMixin` `@WrapOperation` target to `ServerPlayer#healNaturally(float)`; set `Item.Properties.setId(ResourceKey.create(Registries.ITEM, id))` in `NourishedBookItems`; migrated `ModConfig.Type.COMMON -> LOCAL`, `AttachmentType.serialize(...).fieldOf("value")`, `DataComponents.FOOD`, `BuiltInRegistries.ITEM.getValue(...)`, `ResourceKey.identifier()`, `ItemStack.typeHolder()`, `CompoundTag` `get*Or`, `FriendlyByteBuf` `writeIdentifier`/`readIdentifier`, `ByteBufCodecs.fromCodecTrusted`, `SuggestionContext.suggest` + `SuggestionProviders.serverOnly(...)` (`ServerOnlyCustomSuggestion`), `Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)` (`PermissionProviderCheck`), `net.minecraft.commands.arguments.{StringArgument, IntegerArgument, FloatArgument}` (`SerializableArgument` replacing raw Brigadier `*ArgumentType` in `NourishedDeficiencyCommands` & `NourishedNutrientCommands`), `nourished_modonomicon_guide.json` string ingredients, `AddServerReloadListenersEvent`, `TagsUpdatedEvent.shouldUpdateStaticData()`, `PlaceableFoodHandler` (`level().getServer()`, `server.schedule`), `NourishedGuideJoinHandler` (`getNonEquipmentItems()`, `Prediction.SERVER_ONLY`), `ModonomiconItem.appendHoverText(..., TooltipDisplay, Consumer<Component>, ...)`, `EntryProvider.entryBackground() -> GuiSprite` (30 entry classes), and `NourishedDataGenerators` (`GatherDataEvent.Client`, `NeoBookProvider.of(..., ResearchCache, ...)`).

## Verification

- `jar`: `BUILD SUCCESSFUL` -> `nourished-0.2.7-beta.5.jar` (`4,326,249` B).
- `test`: `BUILD SUCCESSFUL` (`compileTestJava` + `test` passed).
- Bytecode GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl`/`GL11` scan (`scan_gl.py`): `nourished-0.2.7-beta.5.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
