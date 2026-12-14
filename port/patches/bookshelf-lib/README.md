# bookshelf-lib — MC 26.4 Port

- **Modrinth slug:** `bookshelf-lib` (6 pack dependents)
- **License:** `LGPL-2.1-only` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Darkhax-Minecraft/Bookshelf`
- **Branch / Commit:** `26.3` @ `80744a6`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\Bookshelf-neoforge-MC26.4-26.4.0.0.jar` (291,558 bytes)
- **Build environment:** Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.9.4`, `net.darkhax.mmc` `26.4.0.1` (targets MC `26.4`, NeoForge `26.4.0.4-beta`)
- **Result:** `BUILD SUCCESSFUL in 29s` (0 errors, deprecation/unchecked notes only)
- **Bytecode GL/GLFW/RenderSystem scan:** `CLEAN (0 hits)`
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
- **Notes:**
  - `fabric/` subproject not updated (NeoForge-only build).
  - Runtime boot test against NeoForge `26.4.0.32-beta` recommended.
