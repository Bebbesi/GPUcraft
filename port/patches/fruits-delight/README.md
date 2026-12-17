# Fruits Delight (MC 26.4 Port)

- **Upstream:** `dev.xkmc:fruitsdelight` `1.2.14+2` (LGPL-2.1)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / NeoForm `26.4-1` / JDK 25 / MDG `2.0.150`
- **Staged jar:** `fruitsdelight-1.2.14+2.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`, JarJar-bundles `Registrate MC26.4-1.6.0+nknown`, `l2serial 3.0.9+5`, `l2core 3.0.8+16`, `l2modularblocks 3.0.0`, `l2harvester 3.0.0`)

## Summary of Changes
- Upgraded Gradle `9.4.1`, MDG `2.0.150`, Java 25, `neoforge.mods.toml`, `fruitsdelight.mixins.json` (`JAVA_25`), and wired `farmers-delight:26.4-1.3.0`.
- Migrated `ResourceLocation` -> `Identifier`, `GuiGraphics` -> `GuiGraphicsExtractor`, `advancements.critereon` -> `advancements.predicates`, `BlockSoundSets`, `ItemUseAnimation`, `Consumable` / `ApplyStatusEffectsConsumeEffect`, `DataComponents.DISPENSE_BEHAVIOR` (`CauldronDispenseBehavior` codec in `BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE`), `CauldronInteraction.Dispatcher` / `CauldronInteractions.WATER`, `BlockTintSources` / Registrate 26.4 `FluidBuilder` (`FluidModel.Unbaked`), `BonemealableBlock(..., BonemealSource)`, `LootModifier(Optional<Holder<LootItemCondition>>, int)`, and `MobEffect.applyEffectTick(ServerLevel, ...)`.
- Migrated generated resources (`275` `assets/fruitsdelight/items/*.json` including `134` constant item tints, `loot_modifiers/*.json`, `worldgen/feature/*.json`, `56` `tags/fluid/*.json` cleaned of `fruitsdelight:flowing_*` for Registrate 26.4 single-fluid entries, and `258` `create:*` processing recipes migrated to Create 26.4 `"id"` outputs & `{"ingredient": ..., "amount": ...}` fluid inputs).
- Excluded datagen-only providers and unloaded optional mod compats (`create`, `thirst`, `botanypot`, `sereneseasons`, `biomes`).
- Fixed nested `l2core` (`3.0.8+16`) and `l2harvester` (`3.0.0`) `META-INF/neoforge.mods.toml` template expansion (`processResources` + `${mod_id}`).
