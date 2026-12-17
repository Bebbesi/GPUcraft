# codxlib

- **Upstream**: https://github.com/Codx-org/codxlib (`main` @ `5bc0ab9`, v1.6.1)
- **License**: `CC-BY-NC-ND-4.0` (Modrinth metadata; repo `README`/patch policy prohibits committing source patches, so `README.md` only — no `changes.patch.txt`)
- **Target**: Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25` (`codx:codxlib:1.6.1-neoforge+26.4`)
- **Status**: `BUILT_CLEAN_GL_0_0_0_0_0` (installed to `mavenLocal()` and staged in `_build/port-26-jars/codxlib-1.6.1-neoforge+26.4.jar`)

## Changes Made in Local LAN Workspace (`port-src-lan/projects/codxlib/`)
- **`gradle.properties` / `gradle/libs.versions.toml`**: Set `org.gradle.jvmargs=-Xmx1536m`, updated local JDK configuration, and bumped `neoforge-moddev` from `2.0.141` to `2.0.150`.
- **`stonecutter.properties.toml` / `settings.gradle.kts` / `build-logic/src/main/kotlin/ModPlatformPlugin.kt`**: Added `[neoforge."26.4"]` (`deps.minecraft = "26.4"`, `deps.neoforge = "26.4.0.32-beta"`), added `26.4-neoforge` node (with optional `-Ponly264` property), and added `"26.4" -> 129` in `packFormatFor`.
- **`CodxSettingsCommand.java` / `CodxLibCommands.java`**: Migrated `net.minecraft.commands.SharedSuggestionProvider.suggest(...)` to `net.minecraft.commands.suggestions.SuggestionContext.suggest(...)`, wrapped all `.suggests(...)` providers with `net.minecraft.commands.suggestions.SuggestionProviders.serverOnly(...)` (`ServerOnlyCustomSuggestion`), migrated all Brigadier `*ArgumentType` calls (`StringArgumentType.word()`, `StringArgumentType.greedyString()`, `IntegerArgumentType.integer(1)`, `getString`, `getInteger`) to `net.minecraft.commands.arguments.StringArgument` and `IntegerArgument` (`SerializableArgument`), and migrated `.requires(...)` predicates to `Commands.hasPermission(CommandPermissionLevels.LEVEL_MODERATORS / LEVEL_GAMEMASTERS)` (`PermissionProviderCheck`) plus `CodxSettingsCommand.operatorPermission()` for MC 26.4 `CommandBox` / `ClientboundCommandsPacket` compatibility.
- **`CodxMenu.java`**: Updated `new Slot(...)` calls to pass `Slot.Section.CONTAINER`, `Slot.Section.INVENTORY`, and `Slot.Section.HOTBAR` on `>=26.4`.
- **`CodxColorButton.java`**: Migrated `extractContents(GuiGraphicsExtractor, int, int, float)` to `extractContents(GuiGraphicsExtractor)` and `isHoveredOrFocused()` to `isHighlighted()` on `>=26.4`.
- **`CodxConfigScreen.java`**: Migrated `extractRenderState(GuiGraphicsExtractor, int, int, float)` to `extractRenderState(GuiGraphicsExtractor)` using `graphics.mouseX()`, `graphics.mouseY()`, and `graphics.partialTicks()` while keeping `drawExtras(GuiGraphicsExtractor, int, int, float)` signature intact for subclasses.

## Verification
- Built `:26.4-neoforge:jar` with `MOD_IS_RELEASE=true` -> `BUILD SUCCESSFUL` (`0` errors).
- Bytecode Vulkan/GL scan (`scan_gl.py`): `codxlib-1.6.1-neoforge+26.4.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
- Published `codx:codxlib:1.6.1-neoforge+26.4` to `mavenLocal()`.
