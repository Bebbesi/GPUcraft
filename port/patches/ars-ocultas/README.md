# Ars Ocultas (`ars_ocultas`) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream**: `mystchonky/ars-ocultas` (`2.6.2`, base commit `8190e1a`)
- **License**: `LGPL-3.0-only`
- **Dependencies**:
  - `net.neoforged:neoforge:26.4.0.32-beta`
  - `com.hollingsworth.ars_nouveau:ars_nouveau-26.4:5.14.0`
  - Occultism (`occultism-26.4-neoforge-1.272.1.jar`, plus JarInJar'd `codedefinedgui-26.4-neoforge-1.17.2.jar` and `magicparticleslib-26.4-neoforge-1.11.2.jar` as compileOnly)

## Port Summary
- Updated Gradle / NeoGradle 7.1 build configuration (`build.gradle`, `gradle.properties`) for MC 26.4 / Java 25, local Ars Nouveau 26.4 Maven artifact, and Occultism JarInJar compile dependencies.
- Ported NeoForge 26.4 registries & config (`ModConfig.Type.SYNCED`, `DeferredRegister.Blocks.registerBlock`, `BlockEntityType` constructor, `MenuTypeRegistrar` `DeferredHolder` types, client screen registration via `DependentDeferredRegister.MenuScreen` in `ArsOcultasClient`).
- Ported Transfer/Item/Block/Entity/Network APIs (`ItemStacksResourceHandler`, `ResourceHandlerUtil.insertStacking` + `Transaction`, `Capabilities.Item.BLOCK`/`ENTITY`, `IMenuProviderExtension` on `AltarBlockEntity` and `SpiritMenuWrapper`, `BlockEntity.preRemoveSideEffects` + `affectNeighborsAfterRemoval`, `TypedEntityData` + `TagValueOutput` for Soul Gem containment jar interactions, `Slot.Section`, `AbstractContainerScreen.extractBackground` + `GuiPipeline.TEXTURED`, `ClientPacketDistributor.sendToServer`, `SoundEvents.GLASS.breakSound()`).
- Updated Occultism 26.4 spirit GUI wrapper (`SpiritScreenWrapper` / `MessageSpiritSetFilter`) to match Occultism's item-filter architecture, and ported all datagen providers (`DataProvider`, `BlockLootProvider`, `BlockTagsProvider`, `ItemTagsProvider`, `LanguageProvider`, `BlockStateProvider`/`ItemModelProvider` via `ModelProvider`, `BookProvider` via `DocProvider`, `EnchantingAppProvider`, `ImbuementProvider`).
- Added MC 26.4 `assets/ars_ocultas/items/altar.json`.
- Pre-boot & server boot fixes: moved `itemTooltips` (`I18n.get`) out of server-loaded `EventHandler` into `Dist.CLIENT` `ArsOcultasClient`, added explicit `neoforge` dependency to `META-INF/neoforge.mods.toml`, moved `data/ars_ocultas/recipes/craft_stabilizer_tier4.json` -> `recipe/`, migrated the Occultism ritual (`#c:storage_blocks/iesnium`) + 4 Ars Nouveau recipe JSONs to MC 26.4 string/tag ingredient format, and migrated `data/ars_ocultas/loot_table/blocks/altar.json` to MC 26.4 `"condition": { "type": "minecraft:survives_explosion" }`.
- Verified clean build (`BUILD SUCCESSFUL`) and bytecode scan (`GL_SCAN=0/0/0/0/0 GL11=0`).
