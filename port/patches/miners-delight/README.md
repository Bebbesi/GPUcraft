# Miner's Delight (`miners-delight`) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Mod ID:** `minersdelight`
- **Source type:** ARR (decompiled from Modrinth `1.21.1-1.4.5`; README-only per license hygiene, no upstream source or patch diff redistributed)
- **Built artifact:** `minersdelight-26.4-1.4.5.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)
- **Dependencies:** `farmersdelight` (`26.4-1.3.0`), `lodestone` (`26.4-1.8.2`), `jei` (`compileOnly` / optional integration)

## Summary of 26.4 Changes
1. **Build & Metadata (`build.gradle`, `gradle.properties`, `neoforge.mods.toml`, `minersdelight.mixins.json`):**
   - Updated to NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`, Java `25`, `JAVA_25` mixin compatibility, and FarmersDelight `26.4-1.3.0`.
2. **Data Components, Foods & Items (`MDFoodValues`, `MDItems`, `CopperCupItem`, `HoneyBarItem`, `MilkCupItem`, `SolidCupItem`, `SilverfishEggsItem`):**
   - Migrated food properties to `DataComponents.CONSUMABLE` (`Consumable`, `Consumables`, `ApplyStatusEffectsConsumeEffect`), `FoodValues` soup/comfort mappings, `Item.Properties.setId(...)`, `SolidCupItem extends SolidBucketItem` with `Holder<SoundEvent>`, `CopperCupItem extends BucketItem` with `CriteriaTriggers` under `net.minecraft.advancements.triggers`, and `HoneyBarItem` using `MobEffects.POISON` removal.
3. **Blocks, Block Entities & Transfer API (`MDBlocks`, `MDBlockEntities`, `CopperPotBlock`, `CopperPotBlockEntity`, `CopperPotItemHandler`, `CopperPotMenu`, `CopperPotResultSlot`, `CopperPotScreen`, `StickyBasketBlock`, `StickyBasketBlockEntity`):**
   - Replaced `IItemHandler`/`ItemStackHandler`/`SlotItemHandler` with NeoForge 26.4 Transfer API (`ResourceHandler<ItemResource>`, `ItemStacksResourceHandler`, `ResourceHandlerSlot`, `ItemUtil`, `ItemResource`).
   - Migrated `BlockEntity` NBT serialization to `ValueInput`/`ValueOutput`/`TagValueOutput`, `DataComponentGetter`, `ComponentSerialization.CODEC`, `ResourceKey<Recipe<?>>` + `ServerLevel.recipeAccess().byKey(...)`, and `MenuScreens` registration via `RegisterEvent(ClientRegistries.MENU_SCREEN)`.
   - Ported `CopperPotScreen` to `AbstractContainerScreen` (`GuiGraphicsExtractor`, `GuiPipeline.TEXTURED`, `setTooltipForNextFrame`, `getHoveredSlot()`).
   - Updated `BlockBehaviour` overrides (`affectNeighborsAfterRemoval`, `updateShape`, `neighborChanged`, `entityInside`, `getCloneItemStack`, `getAnalogOutputSignal`), `EnumProperty<Direction>`, `FlowerPotBlock` constructor registration, and `BlockSoundSets`.
4. **Loot, Worldgen, Potions & JEI (`LootItemBlockTagCondition`, `ModifyDroppedItemsModifier`, `WildCaveCropFeature*`, `MDWorldgen`, `MDPotions`, `JEIPlugin`, `CopperPotCookingRecipeCategory`):**
   - Updated `LootItemCondition` to `MapCodec` + `validate(ValidationContext)`, `GlobalLootModifier` codec/testing, `WildCaveCropFeature` block placement, and `JEI` to `IRecipeType` + `RecipeHolder<CookingPotRecipe>` via `FDRecipes.getCookingPotRecipes()`.
5. **Resources:**
   - Added `69` `assets/minersdelight/items/*.json` item client definitions, migrated `22` `loot_modifiers/*.json` and `11` `loot_table/**/*.json` to MC 26.4 / NeoForge 26.4 (`condition`/`function` -> `type`, `conditions`/`functions` -> `condition`/`modifier`, `can_tool_perform_action` -> `can_item_perform_ability`, `block_state_property` -> `match_block`, `EntityPredicate.type` -> `entity_type`, integer `ContextIntProvider` rolls/counts) and removed obsolete `data/neoforge/loot_modifiers/global_loot_modifiers.json`, moved `tags/blocks/` -> `tags/block/`, moved `recipes/create/` -> `recipe/create/` (`neoforge:conditions` / `neoforge:mod_loaded` + migrated `emptying`/`filling` to Create 26.4 `"id"` & `{"ingredient": ..., "amount": ...}` schema), moved `worldgen/configured_feature` -> `worldgen/feature` (`minecraft:weighted`), converted cooking/crafting mixed tag/multi-tag ingredient arrays (`alt_insect_wrap`, `cooking/bat_rolls`, `insect_sandwich`, `insect_wrap`) to `neoforge:compound` (`children`), and added `27` `minecraft:brewing` recipe JSONs for `copper_carrot` haste/mining-fatigue potions.
