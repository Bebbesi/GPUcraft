# bookshelf-lib — MC 26.4 Port

- **Modrinth slug:** `bookshelf-lib` (6 pack dependents)
- **License:** `LGPL-2.1-only` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Darkhax-Minecraft/Bookshelf`
- **Branch / Commit:** `26.3` @ `80744a6`
- **Outcome:** `PASS`
- **Built jar:** `Bookshelf-neoforge-MC26.4-26.4.0.0.jar` (`289,395` bytes; merged into `Darkhax-Suite-26.4.jar`, `446,596` bytes)
- **Build environment:** Temurin JDK 25, Gradle `9.9.4`, `net.darkhax.mmc` `26.4.0.1` (targets MC `26.4`, NeoForge `26.4.0.4-beta`)
- **Result:** `BUILD SUCCESSFUL in 46s` (0 errors, deprecation/unchecked notes only)
- **Bytecode GL/GLFW/RenderSystem scan:** `GL_SCAN=0/0/0/0/0 GL11=0` (`scan_gl.py`)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `build.gradle.kts`: bumped `net.darkhax.mmc` from `26.3.0.3` to `26.4.0.1`.
  2. `FontArgument.java` & `TagArgument.java`: migrated from removed `ArgumentTypeInfo` / `SharedSuggestionProvider` to MC 26.4 `SerializableArgument` (`ContextFree` / `singletonType`) and `SuggestionContext`.
  3. `CommandArgumentAdapter.java`: updated to wrap `SerializableArgument.Type<?>`.
  4. Removed obsolete `ArgumentSerializer.java` and `SingletonArgumentInfo.java` (only implemented removed `ArgumentTypeInfo`, unused elsewhere).
  5. `PermissionLevel.java`: `Commands.LEVEL_*` -> `CommandPermissionLevels.LEVEL_*`; Wave 5 fix: added `providerCheck()` returning `Commands.hasPermission(check)` (`PermissionProviderCheck<CommandSourceStack>`) and updated all `.requires(...)` call sites (`CommandHelper`, `EnchantCommand`, `FontCommand`, `RenameCommand`, `StructureCommand`, `TranslateCommand`, `BookshelfContent`).
  6. `InputSlot.java` & `OutputSlot.java`: added MC 26.4 `Slot.Section.INPUT` / `Slot.Section.RESULT` to `super(...)`.
  7. `EnchantCommand.java`, `RenameCommand.java`, `TranslateCommand.java`: dropped removed `CommandBuildContext` arg from `ResourceArgument.resource(...)` and `ComponentArgument.textComponent()`; Wave 5 fix: migrated `IntegerArgumentType` -> `IntegerArgument` and `StringArgumentType` -> `StringArgument` for `SerializableArgument.castOrThrow`.
  8. `NeoForgeRegistryHelper.java`: migrated `COMMAND_ARGUMENT_TYPE` registration to `SerializableArgument.Type<?>` (dropped `ArgumentTypeInfos.registerByClass`); migrated `RegisterMenuScreensEvent` and `EntityRenderersEvent.RegisterRenderers` to `RegisterEvent` on `ClientRegistries.MENU_SCREEN` / `ClientRegistries.BLOCK_ENTITY_RENDERER`.
  9. Client mixin audit fix (`MC 26.4`): removed unused 0-caller `AccessorBlockEntityRenderers` (`bookshelf.common.mixins.json`) and `AccessorMenuScreens` (`bookshelf.neoforge.mixins.json`) whose 2-arg `@Invoker("register")` targets moved to 3-arg `(WritableRegistry, ...)` in MC `26.4` (`NeoForgeRegistryHelper` already uses `RegisterEvent`).
- **Notes:**
  - `fabric/` subproject not updated (NeoForge-only build).
  - Runtime boot test against NeoForge `26.4.0.32-beta` recommended.
