# aquaculture-delight (26.4 NeoForge Port)

- **Origin:** ARR / closed-source jar (`aquaculturedelight-1.2.0-neoforge-1.21.1.jar`, Modrinth `aquaculture-delight`)
- **Decompilation:** `vineflower.jar` into non-repo workspace (`_build/port-src-lan/decompiled/aquaculture-delight`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/aquaculturedelight-26.4-1.2.0.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Migrated `build.gradle` / `gradle.properties` / `neoforge.mods.toml` to MC `26.4` + NeoForge `26.4.0.32-beta` + MDG `2.0.150` (`AquacultureDelight` uses vanilla MC + NeoForge APIs; `Aquaculture2` item/entity references resolved dynamically by registry lookup or updated to 26.4 item/loot APIs).
- Reconstructed `EntityDiesProcedure.java` from Vineflower bytecode AST dump (`EntityType` registry lookup via `BuiltInRegistries.ENTITY_TYPE.getKey(...)` + `Level.addFreshEntity(ItemEntity)`).
- Migrated `DeferredRegister` items/blocks (`setId(ResourceKey)`, `BlockSoundSets`, `Item.Properties.sword(...)`, `KnifeItem` attributes via `ToolMaterial` / `ItemAttributeModifiers`, `Consumable` data components replacing deprecated `FoodProperties.Builder` effects, `Player.drop(..., Prediction.SERVER_ONLY)`).
- Updated `FishingEvent` / `LootTable` / `GlobalLootModifier` / `BlockEntity` / `FeastBlock` calls to 26.4 (`BuiltInRegistries`, `HolderLookup.Provider`, `Component`, `MutableComponent`, `InteractionResult`).
- Migrated all 45 recipe JSONs in `data/aquaculturedelight/recipe/` to MC 26.4 ingredient string format (`{"item": "..."}` / `{"tag": "..."}` -> `"..."` / `"#..."`).

> Per ARR policy, no decompiled source or diffs are committed to this repository.
