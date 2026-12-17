# mmlib / mysterious_mountain_lib (26.4 NeoForge Port)

- **Origin:** `MysteriousMountainLib` (`_build/port-src/mmlib`, `MIT`, 1.21.1 NeoForge)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **MavenLocal:** `cn.mcmod_mmf.mysterious_mountain_lib:mmlib:1.3.16-1.21.1`
- **Output:** `_build/port-26-jars/mysterious_mountain_lib-1.3.16-1.21.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle` (excluding datagen-only `Abstract*`/`compat`/`Abstartct*` providers and obsolete 1.21 `BakedModel` classes `DynamicItemBakedModel` & `MultiModelBakedModel` superseded by MC 26.4 `items/*.json`), keeping `AddLootTableModifier` and `GLMRegistry` compiled.
- Migrated `ResourceLocation` -> `Identifier`, `DirectionProperty` -> `EnumProperty<Direction>`, block `CODEC`/`codec()` removals, `BonemealableBlock` (`BonemealSource`), `HolderGetter.Provider` (`SyncedBlockEntity`), `ItemFoodBase` / `ItemDrinkBase` / `ItemFoodSeeds` to `FoodProperties` + `Consumable` + `ApplyStatusEffectsConsumeEffect` + `ItemStackTemplate` remainders, `ResourceHandlerSlot` (`ItemResultSlot`), `FluidStacksResourceHandler` (`ConsumerFluidTank`), `LootModifier` single-condition codec (`AddLootTableModifier`), `Registry.getValue` / `getOrThrow` (`StructuresUtils`), `SingleJsonResourceReloadListener<JsonElement>` (`BedrockModelResourceLoader`), `SingleQuadParticle` / `ParticleRenderType.SINGLE_QUADS` (`TrailParticle`), `EntityModel` / `HumanoidModel` / `HumanoidRenderState` / `ArmorStandRenderState` / `PartPose` / `Matrix4f` (`Bedrock*` models), and `Villager` (`wantsToPickUp(ServerLevel, ItemStack)`) / `TradeWithVillager` mixins & `VillagerUtils`.
- Updated `mixins.mmlib.json` `compatibilityLevel` to `JAVA_25`.
