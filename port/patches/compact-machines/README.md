# compact-machines (`CompactMods/CompactMachines`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/CompactMods/CompactMachines` (`21.1/main` branch @ `200ccc03`, version `7.0.89`)
- **Upstream Note:** `26.x/port` (Compact Machines 9) is blocked on unpublished GitHub Packages `dev.robotgryphon.screenlib:{ui,graph,screenlib}:0.2.0` and newer unpublished `feather:0.1.8` APIs (`GraphEdge`). `21.1/main` (`Compact Machines 7.x`) has no `screenlib` dependency and builds cleanly in full without stubbing.
- **License:** `MIT` (`neoforge-main/src/main/resources/META-INF/neoforge.mods.toml`) / `LGPL-3.0-only` (upstream repo / `SPEC.md` metadata)
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, ModDevGradle `2.0.150`, Gradle `9.4.1`, Temurin JDK `25`
- **Status:** `COMPLETED` (`compactmachines-neoforge-7.0.89.jar` staged; `GL_SCAN=0/0/0/0/0 GL11=0` on main jar and all 8 nested Jar-in-Jar artifacts; no features stubbed)

## Dependency & JiJ Setup

All bundled Jar-in-Jar dependencies are built/published to `mavenLocal()` with zero OpenGL calls (`0/0/0/0/0 GL11=0`):
- `dev.compactmods:feather:0.1.8` (`CompactMods/feather@d2f1b78`)
- `dev.compactmods:spatial:0.2.1` (ported to NeoForm `26.4-1`: `ChunkPos.containing`, `Direction.getUnitVec3i()`, `Math.clamp`)
- `dev.compactmods.gander:{core,levels,rendering,ui}:0.2.33` (`CompactMods/Gander@21.10/port` ported to MC `26.4` / NeoForge `26.4.0.32-beta` `PictureInPictureRenderer`, `GuiGraphicsExtractor`, `GameProfile` components, `RegistryAccess`, `BlockSoundType`, and `BakedLevel.close()` buffer release)
- `com.aventrix.jnanoid:jnanoid:2.0.0`
- `dev.compactmods.compactmachines.core-api:7.0.89` (subproject `:core-api`)

Optional compile-only mod integrations (`Curios 18.0.0-beta.2+26.4`, `Jade 26.4.1`, `JEI 32.4.0.8`) are compiled against their MC 26.4 APIs with zero stubbing.

## Port Summary

1. **Gradle & Catalogs (`gradle/*.versions.toml`, `gradle.properties`, `gradle-wrapper.properties`, `*/build.gradle.kts`):**
   - Upgraded to Gradle `9.4.1`, JDK `25`, ModDevGradle `2.0.150`, MC `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`.
   - Removed stale 1.21 Gander AT forwarding (`META-INF/additional-ats/rendering-*-accesstransformer.cfg` containing 1.21 `GlStateManager`/`RenderType` entries) and excluded `.cache/**` from jar resources.
2. **Core API (`:core-api`):**
   - Migrated `ResourceLocation` -> `Identifier`, `FastColor.ARGB32` -> `ARGB`, `CodecExtensions` -> `ExtraCodecs`, `Player.UUID`, `GameRules` -> `GameRule`, `Component` `ValueOutput`/`ValueInput`, `RoomTemplate` / `RoomDimensions` `StreamCodec` & `Block.BLOCK_STATE_REGISTRY` `ByteBufCodecs.idMapper`, `Mth.clamp` -> `Math.clamp`, `RoomUpgradeInventory` NeoForge Transfer API (`ItemStackResourceHandler` / `ItemResource`).
3. **NeoForge Main (`:neoforge-main`):**
   - **Registries & Data:** `DeferredRegister` -> `BuiltInRegistries` / `NewRegistryEvent`, `EntityType.Builder` `setId` / `ResourceKey`, `BlockBehaviour.Properties.setId`, `Item.Properties.setId`, `BlockSoundSets.METAL`, `PushReaction.IGNORE_ENTITY`, `CMDataComponents` & `CMDataAttachments` using `ValueInput`/`ValueOutput` & `HolderGetter.Provider` `getUpdateTag`.
   - **Dimensions, Rooms, Upgrades & Commands:** `DimensionTransition` -> `TeleportTransition`, `ServerLevel` border handling (removed removed `DelegateBorderChangeListener` AT), `StructureTemplate.createFromWorld`, `LevelChunk` / `ChunkSource`, `HolderLookup.Provider` / `RegistryAccess` (`CommandSourceStack.holderLookups()`, `Permissions.COMMANDS_GAMEMASTER`), `ResourceHandler<ItemResource>` + `Transaction` in `TreeCutterUpgradeComponent`, `RoomUpgradeMenu`, `ItemHandlerScan`, and `ItemHandlerUtil`.
   - **Client, Rendering & UI:** `KeyMapping.Category` (`RegisterKeyMappingsEvent.registerCategory`), `ClientRegistries.MENU_SCREEN` & `ClientRegistries.ITEM_TINT_SOURCE_TYPE` (`MachineColorTintSource`), `RegisterColorHandlersEvent.BlockTintSources`, `RegisterPictureInPictureRenderersEvent` (`GanderPictureInPictureRenderer`), `RegisterHudLayersEvent` / `HudLayer` (`RoomMetadataDebugOverlay`), `GuiGraphicsExtractor` + `Matrix3x2fStack` (`MachineRoomScreen`, `RoomUpgradeScreen`, `NineSliceRenderer`, `CMPlayerFaceRenderer` via `PlayerFaceExtractor`), `mc.gui.screen()` / `mc.gui.setScreen(...)`, `ClientPacketDistributor.sendToServer(...)`.
   - **Compat:** `CuriosSlotTypes.registerPredicate`, Jade `JadeUI` + `Element.extractRenderState` + `CompoundTag.read(...)` / `getString`, JEI `ISubtypeInterpreter.getSubtypeData`.
4. **Datagen (`:neoforge-datagen`):**
   - Ported to `GatherDataRegistryEntriesEvent`, `GatherDataEvent.Client` (`subpack` + `gatherFor`), `ModelProvider` / `BlockModelGenerators` / `ItemModelGenerators` (emitting 26.4 `assets/compactmachines/items/*.json`, blockstates, machine frame/tint/overlay models, lang, dimension/biome, recipes, loot tables, block/item/Curios tags, and `basic_templates` built-in datapack with all 8 room templates and recipes).

## Verification

- `:neoforge-datagen:runData` -> `BUILD SUCCESSFUL` (72 generated asset/data files written; FML + mod construction verified).
- `:neoforge-main:jar` (`VERSION=7.0.89`) -> `BUILD SUCCESSFUL`.
- `scan_gl.py` on staged `compactmachines-neoforge-7.0.89.jar` and all 8 nested `META-INF/jarjar/*.jar` (`core-0.2.33.jar`, `levels-0.2.33.jar`, `rendering-0.2.33.jar`, `ui-0.2.33.jar`, `spatial-0.2.1.jar`, `feather-0.1.8.jar`, `jnanoid-2.0.0.jar`, `dev.compactmods.compactmachines.core-api-7.0.89.jar`) -> **`GL_SCAN=0/0/0/0/0 GL11=0`** on every jar.

## Files

- `changes.patch.txt`: UTF-8 (no BOM), LF, relative `a/`/`b/` paths (`git diff` against `CompactMods/CompactMachines` `21.1/main` @ `200ccc03`).
