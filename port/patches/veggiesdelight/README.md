# Veggies Delight (`veggiesdelight`) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Mod ID:** `veggiesdelight`
- **License:** MIT
- **Built artifact:** `VeggiesDelight-26.4-1.9.3.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)
- **Dependencies:** `farmersdelight` (`26.4-1.3.0`)

## Summary of 26.4 Changes
1. **Build & Toolchain:** Updated to MDG `2.0.150`, NeoForge `26.4.0.32-beta`, Minecraft `26.4`, Java `25`, Gradle `9.4.1`, local `farmers-delight:26.4-1.3.0`, and `neoforge.mods.toml` (`[1.3.0,)`). Excluded datagen sources (`data/**`, `ModConfiguredFeatures`, `ModPlacedFeatures`).
2. **Access Transformer & Structure Pools (`accesstransformer.cfg`, `VillageStructures.java`):**
   - Added AT for `StructureTemplatePool.rawTemplates` / `templates`, updated `RegistryAccess.lookupOrThrow`, `Registry.getValue`, `HolderLookup.getOrThrow`, and `Identifier`.
3. **Config, Foods, Items & Blocks (`VeggiesDelight`, `ModFoods`, `ModItems`, `ModBlocks`, `CarrotCakeBlock`, `DandelionBlock`, `BellpepperCropBlock`, `ZucchiniCropBlock`):**
   - Migrated `ModConfig.Type.COMMON` -> `SYNCED`, `FoodProperties` effects/fast into `ModFoods.CONSUMABLES` + `DataComponents.CONSUMABLE`, `usingConvertsTo`, `BlockItem`, explicit `.setId(...)` on all items and `BLOCKS.registerBlock(...)` on all blocks, `BlockSoundSets.WOOD`, `SoundEvents.WOOL.breakSound()`, `CommonTags.Items.TOOLS_KNIFE`, `BonemealSource` methods, `InteractionResult`, and `level.getRandom()`.
4. **Recipes & Placement (`SweetPotatoDoughRecipe`, `ModRecipeSerializers`, `ModPlacementModifiers`, `ConfigurableRarityFilter`, `VDCommonTags`):**
   - Migrated `CustomRecipe` to singleton `MapCodec.unit` / `StreamCodec.unit` + 1-arg `assemble(CraftingInput)`, `PlacementFilter` interface (`codec()`), `DeferredRegister<MapCodec<? extends PlacementModifier>>`, and `Identifier`.
5. **Villager Trades & Resources (`ModVillagerEvents` + data JSONs):**
   - Replaced removed `VillagerTradesEvent`/`WandererTradesEvent` with MC 26.4 data-driven `data/veggiesdelight/villager_trade/` and `data/minecraft/tags/villager_trade/` JSONs.
   - Generated `94` `assets/veggiesdelight/models/item/*.json` and `94` `assets/veggiesdelight/items/*.json`, moved `worldgen/configured_feature/` -> `worldgen/feature/`, and migrated `loot_modifiers/*.json` (`conditions` -> `condition`).
