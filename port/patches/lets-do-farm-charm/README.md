# lets-do-farm-charm — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-Custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/FarmAndCharm`
- **License:** `LicenseRef-Custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-farm_and_charm-neoforge-26.4-1.1.31.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-farm-charm`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)`.
- Migrated custom station renderers, recipes, mixins (`CropBlockMixin`, etc.), worldgen `random_patch` features/placements to MC `26.4` schemas, generated `assets/farm_and_charm/items/*.json` (133 items including `scarecrow` `minecraft:block_state` `has_dungarees` selector), updated all 220 vanilla & custom recipe `Ingredient` definitions, and updated 36 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`) to MC `26.4` format.
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- `FarmlandBlockMixin` & `CampfireBlockMixin`: Updated `fallOn` `fallDistance` parameter from `float` to `double`, and renamed `@Inject(method = "dowse")` to `"douse"`.
- Custom recipes (`CookingPotRecipe`, `CraftingBowlRecipe`, `CuttingBoardAssemblyRecipe`, `CuttingBoardRecipe`, `MincerRecipe`, `RoasterRecipe`, `SiloRecipe`, `StoveRecipe`): Migrated recipe `Codec`/`StreamCodec` from `ItemStack` to `ItemStackTemplate` (with `Optional<ItemStackTemplate>` for optional containers).
- Advancements: Unwrapped `location`/`player` arrays to `LootItemCondition`/`all_of`, `block_state_property` -> `match_block`, `equipment` -> `minecraft:equipment`, `"item"` -> `"items"`, `"tags"` -> `"items": "#..."`, and `root.json` `position` into `player.predicate.minecraft:location`.

### Live REBOOT_W31_BATCH2 Fixes
- `CatGiftChanceMixin`: Replaced removed `@ModifyConstant(doubleValue = 0.7)` on `Cat$CatRelaxOnOwnerGoal.stop()` with `@Redirect` on `Float.floatValue()` (after `EnvironmentAttributes.CAT_WAKING_UP_GIFT_CHANCE`).
- `FarmAndCharm.registerRarities`: Tracked explicit rarity overrides via `Set<Item>` instead of calling `FoundationRarities.get(new ItemStack(item))` during `FMLCommonSetupEvent`.
- `FarmAndCharmNeoForge.patchFood`: Read `builder.build().get(DataComponents.FOOD)` inside `ModifyDefaultComponentsEvent` instead of calling `item.components()` directly.
- Loot tables (`wild_*.json`): Added `"type": "minecraft:uniform"` to `set_count` `NumberProvider` ranges.

### Live REBOOT_W31_BATCH3 Fixes
- `CampfireBlockMixin.getShape`: Added `!above.isAir()` guard before `above.is(TagRegistry.COOKING_POTS)` so `Blocks.<clinit>` shape-cache initialization (`EmptyBlockGetter.INSTANCE`) never accesses unbound block tags.

## Batch 4 Runtime Repair (2026-12-16)
- `ObjectRegistry`: replaced `blockCopy(..., Blocks.WHEAT)` on `lettuce_crop` and `oat_crop` with standalone `cropSettings(name)` (`BlockBehaviour.Properties.of().setId(...).mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(BlockSoundSets.CROP).pushReaction(PushReaction.POPPED)`), avoiding MC 26.4 `Blocks.WHEAT`'s `mapColor(state -> state.getValue(CropBlock.AGE) >= 6 ...)` lambda failing on crops defining custom `IntegerProperty AGE (0..5)` (`IllegalArgumentException` on `Blocks.lambda$static$81`).

## Batch 5 Runtime Repair (2026-12-16)
- `CraftingBowlRecipe`, `CookingPotRecipe`, `CuttingBoardAssemblyRecipe`, `CuttingBoardRecipe`, `RoasterRecipe`, `StoveRecipe`: replaced all `NonNullList.of(Ingredient.of(Items.AIR), ...)` / `NonNullList.withSize(..., Ingredient.of(Items.AIR))` / `StreamCodecUtil.nonNullList(..., Ingredient.of(Items.AIR))` usages with `NonNullList.create()` / `NonNullList.createWithCapacity(...)` and `ByteBufCodecs.collection(NonNullList::createWithCapacity, Ingredient.CONTENTS_STREAM_CODEC)` / loop decoding, avoiding MC 26.4 `Ingredient.of(Items.AIR)` `UnsupportedOperationException: Ingredient can't contain air`.
- Audited all `farm_and_charm` recipe JSONs, advancements, loot tables, worldgen, and NeoForge biome modifiers (`0` remaining schema issues).

## Client Vulkan Boot Fix (2026-12-17)
- `FarmAndCharmClientForge.beforeClientSetup(RegisterEvent)`: guarded on `Registries.BLOCK` so `preInitClient()` registers entity renderers, model layers, and mimic models once instead of re-registering duplicate `ClientRegistryEntries` on every `RegisterEvent`.

## Client HumanoidModel `hat` Layer Fix (2026-12-17)
- `DungareesLeggingsModel`: moved `"hat"` child definition in `createBodyLayer()` from `root` onto `head` (`head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO)`) to satisfy MC 26.4 `HumanoidModel.<init>` (`this.head.getChild("hat")`).

## Client SplashManager `List<Component>` Fix (2026-12-17)
- `SplashManagerMixin`: updated `farm_and_charm$addSplashes` from `CallbackInfoReturnable<List<String>>` to `CallbackInfoReturnable<List<Component>>` and wrapped each line from `texts/splashes.txt` via `@Shadow SplashManager.literalSplash(String)`, preventing `ClassCastException: String cannot be cast to Component` in MC 26.4 `SplashManager`.
