# farmers-delight

- **Upstream**: https://github.com/vectorwing/FarmersDelight
- **Branch/Base**: `26.1` (commit `22fe987 (ERRORS) More fixes...`, 259 Java files — unfinished upstream WIP port mixing 1.21.1 and 26.1 APIs)
- **License**: `MIT` (verified locally)
- **Status**: `BUILD SUCCESSFUL` (Wave 28: **1,000+ / 579 → 0 compile errors**, datagen excluded since `src/generated/resources` is pre-generated; JAR copied to `_build/port-26-jars/FarmersDelight-26.4-1.3.0.jar`, `2,948,137` B, `256` classes, `2,356` entries, sha256 `0de65f105278fa638aff35943b1558580c54b1803d43d3295014fdad6c27d974`, GL `0/0/0/0/0`).

## Build environment
- JDK 25: `C:\Users\SHC\Desktop\bebbe\_build\jdk25` (Temurin `25.0.5.1`)
- Gradle: `9.9.4` (cached in `_build/gradle-home/wrapper/dists`)
- NeoForge: `26.4.0.32-beta`, NeoForm: `26.4-1`, ModDevGradle: `2.0.150`
- Deps: `jei-26.4:32.4.0.8` (`compileOnly`), `appleskin-neoforge:mc26.3-3.0.10:api` (`compileOnly`)

## Completed in Wave 2 (`changes.patch.txt`)
1. **Build config** (`build.gradle`, `gradle.properties`): updated to MC `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JEI `32.4.0.8`.
2. **Advancements package split** (11 files): migrated `net.minecraft.advancements.{Criterion,CriterionTrigger,CriteriaTriggers}` and `criterion.*`/`critereon.*` -> `net.minecraft.advancements.triggers.*` and `net.minecraft.advancements.predicates.*`.
   - Files: `CuttingBoardTrigger`, `ConsumableItem`, `SkilletItem`, `ModAdvancements`, `LootModifiers`, `FDAdvancementGenerator`, `CookingPotRecipeBuilder`, `CuttingBoardRecipeBuilder`, `FDBlockLoot`, `CraftingRecipes`, `SmeltingRecipes`.
3. **NeoForge 26.4 transfer API** (3 files):
   - `MathUtils.java`: removed unused `IItemHandlerModifiable` import (already using `ResourceHandler<ItemResource>`).
   - `BasketInvWrapper.java`: delegated to `VanillaContainerWrapper.of(basket)` (constructor is package-private in 26.4) and implemented `ResourceHandler<ItemResource>` with `transaction.addCloseCallback(...)` for cooldown on committed insert.
   - `CookingPotItemHandler.java`: migrated from `IItemHandler` to `ResourceHandler<ItemResource>`.

## Exact remaining error breakdown (`compileJava -Xmaxerrs 1000`)
`javac` still hit the **`1000` error ceiling** across **126 files** (plus 4 `DeferredRegister.create(Registry<T>, String)` removal warnings):

### Top affected files
- `data/BlockStates.java` (**100** errors) — MC 26.x block model/state datagen rewrite
- `common/block/entity/CookingPotBlockEntity.java` (**63**) — `ItemStackHandler`/`RecipeWrapper` -> `ItemStacksResourceHandler`, `applyImplicitComponents`/`removeComponentsFromTag`
- `data/advancement/FDAdvancementGenerator.java` (**52**) — `save(Consumer<AdvancementHolder>, String)` removed
- `common/world/WildCropGeneration.java` (**46**) + `WildRiceFeature.java` (**13**) — worldgen refactor
- `client/gui/HUDOverlays.java` (**40**) — `LayeredDraw` & `GuiGraphics` removed
- `common/block/entity/container/CookingPotMenu.java` (**37**) + `CookingPotResultSlot.java` (**17**) — `RecipeBookMenu` no longer generic; `SlotItemHandler` -> `ResourceHandlerSlot(handler, slotModifier, ..., Slot.Section)`
- `client/gui/CookingPotScreen.java` (**36**), `CookingPotTooltip.java` (**12**), `CookingPotRecipeBookComponent.java` (**12**) — `GuiGraphics` -> `GuiGraphicsExtractor`, `ClickType` -> `ContainerInput`, `MultiBufferSource` removed
- `client/renderer/*` (`CanvasSignRenderer` **32**, `SkilletItemRenderer` **20**, `CuttingBoardRenderer` **16**, `DefaultStoveRenderer` **13**, `SkilletRenderer` **12**, `HangingCanvasSignRenderer`) — 26.4 render state pipeline, `BlockEntityWithoutLevelRenderer` removed, `mulPose(Quaternionf)` removed
- `common/block/entity/{CuttingBoardBlockEntity,SkilletBlockEntity,AbstractStoveBlockEntity}` (**29**, **23**, **21**) — `ItemStackHandler`/`IItemHandler` -> `ItemStacksResourceHandler`/`ResourceHandler<ItemResource>`
- `common/crafting/{CookingPotRecipe,CuttingBoardRecipe}` (**25**, **19**) — `RecipeWrapper` removed
- `common/registry/{ModBlocks,ModItems}` (**27**, **18**), `data/BlockTags.java` (**23** — `TagAppender.add(Block)` -> `ResourceKey<Block>`), `CuttingBoardDispenseBehavior.java` (**18**)

### Key NeoForge 26.4 / MC 26.4 API mappings confirmed from jars
- `net.neoforged.neoforge.items.*` -> `net.neoforged.neoforge.transfer.{ResourceHandler,StacksResourceHandler}` + `net.neoforged.neoforge.transfer.item.{ItemResource,ItemStacksResourceHandler,ResourceHandlerSlot,VanillaContainerWrapper,WorldlyContainerWrapper,ItemUtil}`
- `net.minecraft.world.inventory.RecipeBookMenu` is now non-generic (`extends AbstractContainerMenu`).
- `RegisterGuiLayersEvent` -> `RegisterHudLayersEvent`.
- `EntityRenderersEvent.RegisterRenderers`, `RegisterMenuScreensEvent`, and `RegisterParticleProvidersEvent` no longer exist in `neoforge-26.4.0.32-beta` (only `RegisterLayerDefinitions`, `AddLayers`, `CreateSkullModels`, and `RegisterParticleGroupsEvent`).
- `com.mojang.logging.annotations.MethodsReturnNonnullByDefault` and `net.minecraft.MethodsReturnNonnullByDefault` removed (54+ errors across 31+ files).
- `net.minecraft.advancements.{Criterion,CriterionTrigger,CriteriaTriggers}` -> `net.minecraft.advancements.triggers.*`; `*Predicate` -> `net.minecraft.advancements.predicates.*`.

## Recommendation
Upstream `vectorwing/FarmersDelight` `26.1` branch itself does not compile yet (`22fe987 (ERRORS)`). Re-attempt only once upstream finishes a compiling 26.x branch (preferring `26.2+`/`26.4`), or split the port into a dedicated multi-session effort (core/block-entities, recipes/menus, client GUIs/renderers, worldgen/datagen).
