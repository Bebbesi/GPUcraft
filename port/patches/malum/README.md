# Malum (`com.sammy.malum`) — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream Repository:** `SammySemicolon/Malum`
- **Upstream Tag / Version:** `1.8.2`
- **License:** `LGPL-3.0-or-later`
- **Target Runtime:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`, Lodestone `26.4-1.8.2` (`.m2`)
- **Output Artifact:** `malum-26.4-1.8.2.jar`
- **GL Scan (`scan_gl.py`):** `GL_SCAN=0/0/0/0/0 GL11=0`

## Port Summary

1. **Build, Dependencies & Tooling:**
   - Updated `gradle.properties`, `settings.gradle.kts`, and `build.gradle.kts` for MC `26.4`, NeoForge `26.4.0.32-beta`, MDG `2.0.150`, Java `25`, `mavenLocal()` Lodestone `26.4-1.8.2`, Curios `18.0.0-beta.2+26.4` (`neoforge.mods.toml` `curios` range `[18.0.0-alpha,)`), JEI, KubeJS `26.4`, and updated Access Transformers under `src/main/resources/META-INF/accesstransformer.cfg` + `malum.mixins.json` (`JAVA_25`, including server mixins `ExplosionMixin`, `FoodPropertiesMixin`, `LivingEntityMixin`, `PlayerMixin`, `ItemStackMixin`, `FoodDataMixin`, `MobEffectInstanceMixin`, `ApplyBonusCountMixin`, `AttributesMixin`, and client mixin `LocalPlayerMixin` targeting `isSprintingPossible` / `hasEnoughFoodToDoExhaustiveManoeuvres`).
2. **Rendering, Shaders, Post-Processing & HUD (RenderPearl / RenderPipelines):**
   - Ported all Malum shaders (`dissolving_hud_element`, `soulless_creature_outline`, `touch_of_darkness`, `weeping_distortion`, `weeping_spyhole`, `parallel_world/weeping_skybox`) to GLSL `#version 330` SPIR-V rules (`layout(location = 0) out vec4 fragColor;` + UBO uniform blocks `#include <lodestone:lodestone_uniforms.glsl>`), registered via `MalumRenderPipelines` / `MalumRenderTypes` / `MalumBindGroupLayouts`.
   - Ported `TouchOfDarknessShader`, `MalumShaders`, `ClientRuntimeEvents` (`RenderLevelStageEvent.AfterLevel`), all block entity renderers (using 26.4 `BlockEntityRenderState` + `SubmitNodeCollector`), entity renderers (`EntityRenderState`), armor/item/codex screens (`GuiGraphicsExtractor`, `AbstractContainerScreen` 5-arg ctor, `EntityPortraitWidget`, `SDLMouse`), and HUD overlays (`SoulWardRenderHandler`, `MalignantAegisRenderHandler`, `StaffAbilityRenderHandler`, `HiddenBladeRenderHandler`, `TouchOfDarknessRenderHandler`).
   - Ported particle effects and `WorldParticleBuilder`/`SpiritBasedParticleBuilder` callers cleanly onto `LodestoneWorldParticleRenderType` and MC 26.4 `ItemModelResolver`/`ItemStackRenderState`/`DeltaTracker`.
3. **Gameplay, Registries, Recipes, Compats & Datagen:**
   - Migrated `ResourceLocation` -> `Identifier`, `FastColor` -> `ARGB`, `BlockSoundSet`/`BlockSetType`/`WoodType`, `PushReaction`, `EntityTypes`, `ValueInput`/`ValueOutput` serialization, `ItemResource`/`ResourceHandler` fluid & item slots, `DataComponents.COMPOSTABLE`/`CONSUMABLE`/`REPAIRABLE`/`FOOD`, `BlockTransformer` behaviors, `SpawnPlacementRegisterEvent`, `HurtServer`, and `LivingEntity` damage/swing/knockback hooks.
   - Updated JEI recipe categories/handlers (`IJeiGuiEventHandler`/`IRecipeCategory`/`IDrawable`), KubeJS recipe schema components (`SpiritRepairRegexDataJSComponent`, `SpiritJSComponent`, `SoundEventHolderJSComponent`), Block/Item registry ID & `useBlockDescriptionPrefix()` wiring, `BlightedCoverageBlock` inherited `MultifaceBlock.WATERLOGGED`, lazy `WindNucleusItem`/`CurioRisingEdgeRing` explosion calculators, `SpiritInfusionRecipe`/`RuneworkingRecipe`/`SpiritFocusingRecipe`/`UnchainedTransmutationRecipe`/`VoidFavorRecipe` onto `ItemStackTemplate`, `MetalNodeSmeltingRecipe` extending `SmeltingRecipe`, `WeepingWellStructure` handling MC 26.4 `NoiseColumn.SOLID == null`, `ReapingDataReloadListener` MC 26.4 `Ingredient.CODEC` parsing, and regenerated/migrated all 3,284 generated + static MC 26.4 datapack JSONs (`worldgen/feature/`, `loot_table/`, `recipe/`, `advancement/`, `data_maps/`, `reaping_data/`, `create/milling/grim_talc` `"id"`/`"count"`, `minecraft:iron_chain`) verified via `runServerData` and schema audit.
