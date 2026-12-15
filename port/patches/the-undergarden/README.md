# the-undergarden — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/quek04/The-Undergarden` (`26.1` @ `a8ab434`)
- **Size:** `414` Java files in `src/main/java`
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` (src):** `0/0/0/0/0`
- **Status:** **Partial / Blocked (`100` javac error cap in `compileJava`, 0 jars built)**
- **Ported in Wave 26 (`30` modified files total, `port/patches/the-undergarden/changes.patch.txt` `54,562` B, UTF-8 no-BOM LF):**
  - Pre-existing prep: `build.gradle` (`moddev 2.0.150`, disabled `-Werror` & `validateAccessTransformers`, excluded `compat/{jade,jei}/**`), `gradle.properties` (`minecraft_version=26.4`, `neo_version=26.4.0.32-beta`), `IrisCompat` stub.
  - Advancements & predicates: `UthericInfectionTrigger`, `SlingshotFireTrigger`, `StonebornTradeTrigger`, `DenizenCampfireDestroyedTrigger`, `InfectionConsumeEffectPredicate`, `UGCriteria` (`net.minecraft.advancements.triggers.*` / `predicates.*`, `ContextAwarePredicate` -> `Holder<LootItemCondition>`).
  - Codecs & trading: `StonebornTrade`, `StonebornTradeSet`, `HealHitEffect` (`RegistryCodecs` -> `net.minecraft.core.registries.codec.RegistryCodecs`, `NumberProvider` -> `ContextIntProvider`/`ConstantValue`).
  - Blocks: `BasicDeepturfBlock`, `SpreadingDeepturfBlock` (`TreeConfiguration` -> `TreeFeature`, removed `HoeItem.onlyIfAirAbove`), `DeepsoilBlock`, `UGMushroomBlock` (`ConfiguredFeature` -> `Feature`), `CarvedGloomgourdBlock` (`CriteriaTriggers`).
  - Entities & fluids: `Minion`, `Mog`, `Stoneborn`, `ForgottenGuardian` (`canDrownInFluidType` -> `canBreatheUnderFluid`, `isPushedByFluid(Fluid)`, `LookControl` -> `StandardLookControl`), `Gwib`, `Undergar` (`TryFindWaterGoal` -> `TryFindLiquidGoal`), `UGFluids`, `VirulentMixFluid` (removed `FluidType` -> `Fluid.Properties` + `BaseFlowingFluid`), `UndergardenCommonEvents` (`Enderman`, `EndermanAngerEvent`, `FluidInstance.BUCKET_VOLUME`, `FluidInteractionRegistry` with `Fluids.WATER`/`LAVA`).
  - Client pipelines/overlays: `UGRenderTypes`, `InfuserScreen`, `UndergardenReceivingLevelScreen` (`renderer.pipeline.RenderPipelines`), `UGOverlayEvents` (`RegisterHudLayersEvent`, `VanillaHudLayers`).
- **Remaining blockers (`_build_err2.log`, `100` javac error cap):**
  - `UGClientRegistrationEvents.java` (`8` errors: `BedRenderer`, `IClientFluidTypeExtensions`, `EntityRenderersEvent.RegisterRenderers`, `RegisterParticleProvidersEvent`, `RegisterItemModelsEvent`, `RegisterSpecialModelRendererEvent`, `RegisterMenuScreensEvent`)
  - `UndergardenCommonEvents.java` (`4` errors: `PotionBrewing`, `RegisterBrewingRecipesEvent`, etc.)
  - `BucketDispenseBehavior.java` (`4` errors: `DefaultDispenseItemBehavior`, `OptionalDispenseItemBehavior`)
  - `UGBucketItem.java` (`6` errors: `CriteriaTriggers`, `Bucketable`, `FuelValues`, `FluidType`, `FurnaceFuel`)
  - `UGStonebornTradeSets.java` (`1` error), `UGConfiguredCarvers.java` (`4` errors), `UGConfiguredFeatures.java` + `UGBiomes.java` (MC 26.4 `ConfiguredFeature` -> `Feature` worldgen overhaul; `32` files in `world/gen/`, `6` carver files, `5` `ConfiguredFeature` files).
- **Next step:** Run dedicated worldgen (`ConfiguredFeature` -> `Feature`, `carver`) + client registration (`UGClientRegistrationEvents`) + bucket/brewing migration wave.
