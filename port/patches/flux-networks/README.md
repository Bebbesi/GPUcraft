# flux-networks (`SonarSonic/Flux-Networks`) — MC 26.4 / NeoForge Port (In Progress)

- **Source:** `https://github.com/SonarSonic/Flux-Networks` (`1.21` branch; cloned to `_build/port-src/flux-networks`)
- **Modrinth 26.4:** HTTP 404 on slug `flux-networks`
- **Status:** `IN_PROGRESS` (Wave 27: **466 → 128 compiler errors, -72.5%**, **94 modified files**, **0/0/0/0/0 GL/GLFW**)
- **Build tool:** MDG `2.0.150`, Gradle `9.1.0`, JDK 25 (`_build/jdk25`), `--no-daemon -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.workers.max=2`

## Completed in Wave 27
- **GLFW elimination (`0` remaining hits):** All 17 GUI files migrated from `org.lwjgl.glfw.GLFW` → `com.mojang.blaze3d.platform.InputConstants`; removed commented `GL11.GL_QUADS` from `FluxStorageRenderType.java`. Verified `0/0/0/0/0` GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` across all 203 `.java` files.
- **Energy Transfer API (`0` errors):** Migrated `ForgeEnergyConnector`, `TileFluxPlug` (transactional `SnapshotJournal<Long>`), `TileFluxPoint`, `RegistryBlockEntityTypes`, `FNEnergyStorage`, `IFNEnergyStorage`, and `FluxUtils` (`ItemAccess.forStack` + `getVoid` helper) to `Capabilities.Energy` / `EnergyHandler` / `Transaction`.
- **`isClientSide()` (`0` remaining field hits):** Migrated all 8 files (`FluxConnectorBlock`, `FluxDeviceBlock`, `TileFluxConnector`, `TileFluxDevice`, `TileFluxStorage`, `ItemAdminConfigurator`, `ItemFluxConfigurator`, `EventHandler`).
- **`CompoundTag` `Optional<*>` / UUID / `ValueInput`/`ValueOutput`:** Migrated `TileFluxDevice` (40 → 0 errors), `FluxNetwork` (16 → 0), `TransferHandler` (15 → 0), `NetworkStatistics` (11 → 0), `NetworkMember` (5 → 0), `PhantomFluxDevice` (2 → 0), `FluxNetworkData`, `ServerFluxNetwork`, `FluxConfigurationType`, `FluxPlayerData` (`ValueIOSerializable`), `FluxUtils`.
- **Blocks/Items/Data/Commands/Registry:** Migrated `FluxDeviceBlock` (`InteractionResult`), `FluxConnectorBlock` (`Orientation` / `ScheduledTickAccess` / `getSource()`), `RegistryBlocks` (`BlockSoundSets.METAL`), `RegistryBlockEntityTypes` (2-arg `BlockEntityType`), `FluxCommands` (`Permissions.COMMANDS_MODERATOR`/`ADMIN`, `BooleanArgument`, `NameAndId`), `FluxChunkLoading` (`TicketSet`), `FluxControllerHandler` (`Inventory` 26.4), `Messages` (`p.level().getServer()`, `GameProfile.name()`), `ClientMessages`, `Registration` (`GatherDataEvent.Server`), `FluxBlockTagsProvider`/`FluxItemTagsProvider` (removed `ExistingFileHelper`), `FluxBlockLoot` (`floats.ConstantValue`), `FluxConfig`/`FluxNetworks` (`ModContainer`, `FMLEnvironment.getDist()`), `ConfigWipeRecipe`/`FluxStorageRecipe` (`RecipeSerializer` record), `MethodsReturnNonnullByDefault` removed from 7 files.
- **Client Rendering & GUI:** Migrated `FluxStorageRenderType` (`RenderTypes.entityTranslucentCull`), `FluxStorageEntityRenderer` (`BlockEntityRenderer<T, S>` + `SubmitNodeCollector`), `FluxStorageItemRenderer` + `FluxStorageItem` (removed legacy `BlockEntityWithoutLevelRenderer`), `FluxColorHandler` (`ARGB.opaque`, `gui.screen()`), `GuiTabCore` (`gui.setScreen()`, `SimpleSoundInstance.forUI(Holder.direct(...))`), `GuiTabStatistics` (pure `GuiGraphicsExtractor` chart, zero `Tesselator`/`BufferUploader`), `GuiFluxCore` (`item`/`itemDecorations`), `InventoryButton` (`GuiPipeline.TEXTURED`), `SimpleButton`, `SwitchButton`, `GuiTabConnections`, `GuiTabCreate`, `GuiFluxDeviceHome`, `PopupConnectionEdit`, plus batch migration of 27 GUI files (`text`, `centeredText`, `setComponentTooltipForNextFrame`, `pushMatrix`/`popMatrix`, 2D `translate`/`scale`).

## Remaining (128 errors across 23 files)
1. `client/jei/CreatingFluxRecipeCategory.java` (32) — JEI 26.4 rendering migration
2. `client/gui/basic/GuiPopupHost.java` (22), `GuiFocusable.java` (9), `GuiPopupCore.java` (6), `FluxEditBox.java` (4), `GuiFluxCore.java` (2), `GuiTabEditAbstract.java` (1) — MC 26.4 `Screen` event records (`MouseButtonEvent`, `KeyEvent`, `CharacterEvent`), `extractWidgetRenderState`, `ToastManager`, `blitF`
3. `common/crafting/ConfigWipeRecipe.java` (9), `FluxStorageRecipe.java` (8) — MC 26.4 `ShapelessRecipe`/`ShapedRecipe` changes
4. `register/ClientRegistration.java` (8) — MC 26.4 `ClientRegistries` / `@EventBusSubscriber`
5. `FluxConfig.java` (4) — `ModContainer.registerConfig`
6. `data/loot/FluxBlockLoot.java` (3), `FluxLootTableProvider.java` (2), `register/Registration.java` (1)
7. `common/integration/CuriosIntegration.java` (2) — `ResourceHandler<ItemResource>`
8. `common/connection/FluxNetworkData.java` (2) — `SavedDataType`
9. `appendHoverText` (7 files, 1-2 errors each): `FluxControllerBlock`, `FluxPlugBlock`, `FluxPointBlock`, `FluxStorageBlock`, `FluxDeviceItem`, `FluxDustItem`, `ItemFluxConfigurator`
