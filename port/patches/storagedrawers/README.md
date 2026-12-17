# storagedrawers — MC 26.4 Port

- **Modrinth slug:** `storagedrawers`
- **Upstream repo:** `https://github.com/jaquadro/StorageDrawers`
- **Branch / Commit:** `26.3` @ `3af5f8e`
- **Outcome:** `BUILT` (MC 26.4 / NeoForge `26.4.0.32-beta` / Temurin JDK 25, Gradle `9.9.4`, ModDevGradle `2.0.150`)
- **Artifact:** `StorageDrawers-neoforge-26.4.0.2.jar` (1,189,565 bytes) copied to `_build/port-26-jars/`
- **Bytecode scan:** `385` classes, **`0` GL hits, `0` GLFW hits** (`GL_SCAN=0/0/0/0/0 GL11=0`)
- **Patch:** `changes.patch.txt` (39,622 bytes, UTF-8 no BOM, `NUL=False`, relative paths via `git diff --output=...`)
- **Summary of changes:**
  1. Build scripts:
     - `buildSrc/src/main/kotlin/com/texelsaurus/Versions.kt`: bumped `mod` `26.3.0.2` -> `26.4.0.2`, `minecraft` `26.3` -> `26.4`, `minecraftRange` `[26.4.0,26.5.0)`, `neoForge` `26.3.0.69-beta` -> `26.4.0.32-beta`, `neoForgeVersionRange` `[26.4.0.32-beta,)`.
     - `neoforge/build.gradle.kts`: bumped ModDevGradle `2.0.147` -> `2.0.150`.
     - `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.6.0` -> `9.9.4`.
     - `settings.gradle.kts`: disabled `:forge` and `:fabric` subprojects (Fabric Loom `1.17.20` fails parsing LWJGL `3.4.3-mojang`).
     - `buildSrc/src/main/kotlin/java-conv.gradle.kts`: added `https://libraries.minecraft.net/` for `*-mojang` artifacts (`lz4-java`, `jna`, `jna-platform`) in `:common`.
  2. Common MC 26.4 API fixes (`:common`, 48 errors -> 0):
     - `Slot` constructor now requires `Slot.Section` (`INVENTORY`, `HOTBAR`, `RESULT`, `CONTAINER`) in `ContainerDrawers`, `ContainerFramingTable`, `CraftResultSlot`, `RestrictedSlot`, `SlotDrawer`, `SlotStorage`, `SlotUpgrade`.
     - `RenderPipelines` -> `GuiPipeline` (`DEFAULT` / `TEXTURED`) in `DrawerScreen`, `FramingTableScreen`, `ClientDetachedDrawerTooltip`, `ClientKeyringTooltip`.
     - `AbstractContainerScreen` (`extractLabels`, `extractBackground`) dropped `mouseX, mouseY, partialTicks`; `DrawerScreen` now overrides `extractSlots` instead of removed `extractSlot`.
     - `ClientKeyringTooltip`: `graphics.tooltip(..., true)` -> `0`.
     - `ModBlocks`: `SoundType.WOOD` / `STONE` -> `BlockSoundSets.WOOD` / `STONE`.
     - `BlockDrawers`: `SoundEvents.WOOD_PLACE` -> `SoundEvents.ITEM_FRAME_PLACE`.
     - `BlockKeyButton`: `BlockSetType.OAK` -> `BlockSetType.DEFAULT_WOOD`.
     - `BaseBlockEntity`: `getUpdateTag(HolderLookup.Provider)` -> `HolderGetter.Provider`.
     - `UpgradeData`: `Mth.clamp` -> `Math.clamp`.
  3. NeoForge 26.4 API fixes (`:neoforge`, 5 errors -> 0):
     - `ClientModBusSubscriber.java`: migrated `RegisterMenuScreensEvent`, `EntityRenderersEvent.RegisterRenderers`, and `RegisterItemModelsEvent` into `RegisterEvent` targeting `ClientRegistries.MENU_SCREEN`, `ClientRegistries.BLOCK_ENTITY_RENDERER` (typed with `DrawersRenderState` / `FramingRenderState`; uses per-registration anonymous `BlockEntityRendererProvider` instances inside `DRAWER_TYPES.forEach` to avoid MC 26.4 `MappedRegistry` duplicate-value crash), and `ClientRegistries.ITEM_MODEL_TYPE` (class is `@EventBusSubscriber(value = Dist.CLIENT)`).
     - `NeoforgeContainer.java`: implemented `IMenuProviderExtension` on `PlatformContainerFactory` and switched to `player.openMenu(provider)`.
- **Note for server test:** Not yet runtime-tested on dedicated server; verify `ClientModBusSubscriber` (`Dist.CLIENT`) does not trigger `ClientRegistries` loading on dedicated server.
