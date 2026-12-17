# my-nethers-delight (26.4 NeoForge Port)

- **Origin:** `MyNethersDelight-1.21.1-1.10.4.1.jar` (`ARR`, 1.21.1 NeoForge; no public 26.x NeoForge branch)
- **Decompilation:** `vineflower.jar` into non-repo workspace (`_build/port-src-lan/projects/my-nethers-delight`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/MyNethersDelight-26.4-1.10.4.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `neoforge.mods.toml` for MC `26.4` (`[26.4,27.0)`), NeoForge `26.4.0.32-beta`, MDG `2.0.150`, Java 25, and `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`.
- Migrated `ResourceLocation` -> `Identifier`, `EntityType.*` -> `EntityTypes.*`, `SoundEvents` / `BlockSoundSets`, `PathType`, `PushReaction`, `BonemealSource`, `ItemAbilities`, `HolderGetter.Provider`, `ValueInput` / `ValueOutput`, `BlockEntityType` constructors, `DataComponents.CONSUMABLE`, `SlotDisplay` JEI crafting extension, `Item.Properties.dispensed(DispenseBehaviorIds.DEFAULT_PROJECTILE)` for Strider Rock, `WoodType` / `FlowerPotBlock` registrations, and restored `ModList.get().isLoaded("minersdelight") -> MDItems.register()` (plus 5 `assets/minersdelight/items/*_cup.json` definitions) so Miner's Delight cup variants register cleanly.
- Replaced removed `KeepResurgentSoilGiantTreeMixin` entry (`mynethersdelight.mixins.json` updated to `JAVA_25`), updated `KeepResurgentSoilTreeMixin` (`ResurgentSoilTreeDecorator` / `TreeConfiguration`), `FrogEntityMixin`, and `LivingEntityMixin`.
- Migrated all 19 `loot_modifiers/*.json` to MC 26.4 `neoforge:add_table`, integer counts, single `"condition"` objects, `"entity_type"` predicates, and `minecraft:match_block` (`"blocks"`) for slicing modifiers (removing obsolete `global_loot_modifiers.json`), guarded `MNDConfiguration.SPEC.isLoaded()` inside `PowderyCaneGenerationEnabledCondition`/`BlazierEnabledCondition`/`StoneCabinetsEnabledCondition` for datapack/biome modifier evaluation, updated `powdery_hanging_sign.json` (`minecraft:chain` -> `minecraft:iron_chain`), removed duplicate `data/minecraft/recipe/food_serving.json` (FD owns `farmersdelight:food_serving`), wrapped 18 `farmersdelight:cutting` array `tool` entries in `neoforge:compound`, and converted `worldgen/configured_feature/patch_powdery_cane.json` to `worldgen/feature/patch_powdery_cane.json`.

> Per ARR / decompiled-origin policy, no decompiled source or diffs are committed to this repository.
