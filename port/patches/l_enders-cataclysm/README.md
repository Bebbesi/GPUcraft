# L_Ender's Cataclysm (`cataclysm`) — Minecraft 26.4 Port

- **Mod ID:** `cataclysm`
- **Version:** `26.4-3.33`
- **License:** `CC-BY-NC-ND-4.0` (source-patch file intentionally omitted per license restriction)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Java `25`
- **Maven Artifact:** `com.github.L_Ender:L_Enders_Cataclysm:26.4-3.33` (published to `mavenLocal()`)
- **Output JAR:** `_build/port-26-jars/L_Enders_Cataclysm-26.4-3.33.jar`

## Summary of Changes

1. **Build & Metadata (`build.gradle`, `gradle.properties`, `neoforge.mods.toml`, `accesstransformer.cfg`, `cataclysm.mixins.json`)**:
   - Upgraded ModDevGradle to `2.0.150` targeting Java `25`, NeoForge `26.4.0.32-beta`, MC `26.4`, `lionfishapi:26.4-3.1`, JEI `26.4:32.4.0.8`, and Curios `18.0.0-beta.2+26.4` (`[18.0.0-alpha,)`).
   - Validated `accesstransformer.cfg` and added `AbstractArrow.life` & `AbstractArrow.baseDamage` public accessors.
   - Removed legacy refmap from `cataclysm.mixins.json` and removed obsolete/unused `LivingEntityRendererAccessor` (`scale` changed signature in 26.4); verified all remaining 20 mixins against 26.4 bytecode (`FoodDataMixin`, `ItemMixin`, `LivingEntityMixin`, structure suppression mixins, `NoteBlockInstrumentMixin`, `NoteBlockMixin`, `HumanoidArmorLayerMixin`, `HumanoidModelMixin`, and accessors).

2. **Identifiers, Registries, Data & Entities**:
   - Migrated `ResourceLocation` -> `net.minecraft.resources.Identifier`, `ResourceKey.location()` -> `.identifier()`, `Util` -> `net.minecraft.util.Util`, and `PushReaction` enum updates.
   - Implemented `Entity.hurtServer(ServerLevel, DamageSource, float)` across all 22 non-living entities, migrated NBT serialization to `ValueInput` / `ValueOutput` + `Codec`, updated `ThrowableProjectile` / `ThrowableItemProjectile` constructors, replaced `EntityDataSerializers.OPTIONAL_UUID` with `STRING` UUID serialization in `CREATOR_ID`/`CONTROLLER_UUID`, updated `Entity.snapTo`, `setInvulnerableTime`, `Projectile.deflect`, `onDeflection(boolean)`, and `Mob.doHurtTarget(ServerLevel, Entity)`.
   - Moved client swing-arm packet dispatch out of `ServerEventHandler` into `ServerProxy`/`ClientProxy`, isolated all client-bound packet handlers (`MessageBossBar`, `MessageCameraZoom`, `MessageEntityCameraSwitch`, `MessageMeatShredder`, `MessageMusic`, `MessageOpenInventory`, plus cleaned `MessageParticle`/`MessageTidalTentacle`) behind `ServerProxy`/`ClientProxy` -> `ClientPacketHandler` (preventing dedicated-server `NoClassDefFoundError` during `Cataclysm.setupPackets`), and removed unused client imports from `Door_Of_Seal_BlockEntity`.

3. **Items, Shields, Curios & JEI**:
   - Updated `Item` methods (`void hurtEnemy`, `boolean releaseUsing`, `inventoryTick(ItemStack, ServerLevel, Entity, EquipmentSlot)`, `canDestroyBlock`, `ItemCooldowns.addCooldown/isOnCooldown(ItemStack, ...)`), `StandingAndWallBlockItem`, `MobBucketItem`, `CurioAttributeModifierEvent` (`SlotAttribute.getOrCreate`), and added `DataComponents.BLOCKS_ATTACKS` to `BULWARK_OF_THE_FLAME`, `BLACK_STEEL_TARGE`, and `AZURE_SEA_SHIELD` via `ModItems.modifyComponents`.
   - Ported JEI plugin & categories (`AltarOfAmethystRecipeCategory`, `WeaponfusionRecipeCategory`) to 26.4 `GuiGraphicsExtractor` / `RecipeSlot` APIs.

4. **Worldgen & Structures**:
   - Ported `CataclysmJigsawStructure`, `CataclysmJigsawManager`, `JigsawManager`, `JigsawStructureAssembler`, `CataclysmJigsawSinglePoolElement`, `FallbackPoolElement`, `CataclysmRandomSpread` (`AbstractSpreadingStructurePlacement`), `Sunken_City_Structure` (`findBiomeHorizontal`), `Cursed_Pyramid_Structure` (`BlockEntityTypes.BRUSHABLE_BLOCK`), `RuinedCitadelStructure`, `Burning_Arena_Structure`, and `CataclysmStructure` (guarded `NoiseColumn.getBlock(centerHeight) == NoiseColumn.SOLID` / `null` fallback to `Blocks.STONE.defaultBlockState()` before `.getFluidState()`) to 26.4 `HolderGetter`, `JigsawBlockInfo`, `ProtectedBlockProcessor(HolderSet)`, `IntProviders`, and `LevelHeightAccessor.getMinY()/getMaxY()`.

5. **Client Rendering & Models**:
   - Ported all entity renderers, living renderers (`CataclysmLivingRenderState` / `CataclysmEntityRenderState`), all 12 block entity renderers (`CataclysmBlockEntityRenderState`), all 9 Curios renderers (Curios 18 `ICurioRenderer.HumanoidRender`), `CustomArmorRenderProperties`, `CMItemstackRenderer` (`SpecialModelRenderer<ItemStack>` registered under `cataclysm:custom_item`), particle renderers, and `ClientSetup` / `ClientEvent` (`RenderPipeline`, `SubmitNodeCollector`, `RenderTypes`, `LightCoordsUtil`).
   - **Live Client Vulkan (`T3.3`) fixes:** Updated `ClientSetup.registerRenderStateModifiers` (`RegisterRenderStateModifiersEvent.registerEntityModifier`) to use `TypeToken<EntityRenderer<Entity, EntityRenderState>>` with a `LivingEntity` runtime guard (fixing `IllegalArgumentException` on `EntityModel<? super LivingEntityRenderState>`), updated `assets/minecraft/atlases/armor_trims.json` (`"palette_key": "minecraft:trim_base"`, `"cataclysm:trim/*"`), and migrated `assets/minecraft/atlases/blocks.json` trim item permutations to `assets/minecraft/atlases/items.json`.
   - Verified `scan_gl.py` = `0/0/0/0/0 GL11=0`.

6. **26.4 Assets & Datapack Schemas**:
   - Generated `assets/cataclysm/items/*.json` for all 284 `ModItems` items (including `minecraft:special` `cataclysm:custom_item` + `minecraft:condition` `minecraft:using_item` models) and `assets/cataclysm/equipment/*.json` for all 4 `Armortier` armor sets.
   - Migrated all 210 `data/cataclysm/recipe/**/*.json` ingredients to flattened 26.4 format, updated `AltarOfAmethystRecipe` and `WeaponfusionRecipe` serializers from `ItemStack.CODEC` to `ItemStackTemplate.CODEC` (lazy `.create()`), updated 4 `trim_material/*.json` entries (`ancient_metal`, `cursium`, `ignitium`, `witherite`) to MC 26.4 `palette_id` + copied palettes to `assets/cataclysm/textures/palettes/trim/*.png`, migrated all 20 broken advancements (`find_*.json`, `kill_all_bosses.json`, and 11 `kill_*.json` to MC 26.4 `LootItemCondition` `"type": "minecraft:entity_properties"` + `"minecraft:location"` / `"minecraft:entity_type"` predicates and single-object `"entity"`), migrated all 68 `loot_table/**/*.json` files (including `endermaptera_has_jaws.json` and converting all 10 `minecraft:block_state_property` conditions to `minecraft:match_block` with `"blocks"`/`"state"`) to MC 26.4 `"condition"` / `"modifier"` / `"type"` / `"type": "minecraft:uniform"`, added all 7 `data/cataclysm/tags/item/repairs_*.json` repair tags (`Armortier` + `Tooltier`) and 3 `data/cataclysm/tags/block/needs_*_tool.json` tool block tags, updated 10 `minecraft:chain` -> `minecraft:iron_chain` tags, and updated 5 structure `SpawnerData` `minCount`/`maxCount` -> `count` entries.
