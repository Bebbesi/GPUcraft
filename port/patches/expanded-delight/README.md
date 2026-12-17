# Expanded Delight (MC 26.4 / NeoForge 26.4.0.32-beta)

- **Origin / License:** Open-source (`MIT`), upstream `ianm1647/expanded-delight` (`1.21.1` branch).
- **Output Artifact:** `expandeddelight-0.1.4.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`).
- **Key Changes:**
  - Updated build toolchain to MDG `2.0.150`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, and `FarmersDelight` `26.4-1.3.0`.
  - Migrated `ResourceLocation` -> `Identifier`, `ModConfig.Type.COMMON` -> `SYNCED`, `@EventBusSubscriber` (removed `Bus.MOD`), `Boat`/`ChestBoat`/`BoatRenderer` + `BoatModel` layer defs, `ClientRegistries.*`, `BlockSoundSets.*`, `DataComponents.CONSUMABLE` (`Consumables.MILK_BUCKET`), `ItemStackTemplate`, `ResourceHandler<ItemResource>` / `ItemStacksResourceHandler` / `ResourceHandlerSlot` for Juicer, `ValueInput`/`ValueOutput`/`DataComponentGetter`, `GuiGraphicsExtractor`, `AbstractContainerScreen`, `LootModifier` (`LootModifier(condition, priority)`), and KubeJS/JEI 26.4 signatures.
  - Migrated all data JSONs (`loot_modifiers/*.json`, `worldgen/configured_feature/*` -> `worldgen/feature/*` + updated `placed_feature/*`, recipes/advancements, and emitted 26.4 `villager_trade` + `minecraft/tags/villager_trade` JSONs replacing legacy trade events).
  - Configured `processResources` in `build.gradle` + `neo_version_range` in `gradle.properties` so `META-INF/neoforge.mods.toml` expands `${...}` placeholders cleanly, and removed obsolete `META-INF/enumextensions.json` + `enumExtensions` entry from `neoforge.mods.toml` (already migrated to `RegisterRecipeBookSearchCategoriesEvent` / `RecipeBookCategories.CRAFTING_MISC` / `RecipeBookType.CRAFTING` in 26.4).
  - Full diff captured in `changes.patch.txt`.
