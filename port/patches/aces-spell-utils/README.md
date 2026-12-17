# aces-spell-utils (Ace's Spell Utils) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream source:** `Ace-The-Eldritch-King/Aces-Spell-Utils` (`master` / `1.2.7.5-1.21.1`, license: `MIT`)
- **Artifact:** `aces_spell_utils-26.4-1.2.7.5.jar` (`net.acetheeldritchking.aces_spell_utils:aces_spell_utils:26.4-1.2.7.5`, published to `mavenLocal()`)
- **GL/GLFW scan (`scan_gl.py`):** `0/0/0/0/0 GL11=0`
- **Patch diff:** `changes.patch.txt`

## Summary of 26.4 Changes
- Built against `net.neoforged.moddev:2.0.150`, NeoForge `26.4.0.32-beta`, Java 25, `irons_spellbooks:26.4-3.16.4`, `irons_lib:26.4-2.4.0`, `geckolib-neoforge-26.4-5.6-alpha-1.jar`, and `curios-neoforge-18.0.0-beta.2+26.4.jar`.
- **Rendering & Post-Processing VFX (`client/`):**
  - Migrated `RoarEffect`, `DomeWarpEffect`, `ImpactFrameEffect`, and `ChromaticAberrationEffect` from legacy `new PostChain(...)` / `chain.setUniform(...)` / `RenderSystem.disableBlend/disableDepthTest/resetTextureMatrix` to `Minecraft.getInstance().getShaderManager().getPostChain(...)`, `PostChain.process(main, GraphicsResourceAllocator.UNPOOLED)`, and a `Std140Builder` UBO writer (`PostChainHelper`) backed by `META-INF/accesstransformer.cfg` (`PostChain.passes`, `PostPass.customUniforms`).
  - Migrated all 6 post-effect JSONs (`post_effect/{roar,dome_warp,impact_frame,chromatic_aberration,grayscale,grayscale_darker}.json`) and 4 GLSL fragment shaders (`shaders/post/*.fsh`) to `#version 330`, `InSampler`, `std140` uniform blocks, and `minecraft:core/screentriangle` / `minecraft:post/blit` / `minecraft:post/color_convolve`.
  - Updated `DomeRenderTypes`, `DomeRenderer`, `RibbonRenderTypes`, `RibbonRenderer`, and `AcesSpellUtilsClient` to `RenderTypes.lightning()`, `RenderTypes.debugQuads()`, `SubmitCustomGeometryEvent` (`SubmitNodeCollector.submitCustomGeometry`), `RenderLevelStageEvent.AfterLevel`, and `RenderHudEvent.Pre`.
  - Updated `TrailParticle` and `TrailParticleOptions` to `SingleQuadParticle` (`Layer.TRANSLUCENT`, `RandomSource`, `Vector3fc`, `ARGB`), registered via `DependentDeferredRegister.createParticleProviders(...)` when `FMLEnvironment.getDist() == Dist.CLIENT`.
- **Client/Server Split & Networking:**
  - Removed `@EventBusSubscriber(bus = ...)` parameters and extracted client-only shader/input calls out of `PayloadHandler` (`ClientShaderEffectHelper`) and weapon tooltips (`ClientInputHelper`).
  - Updated `RoarCommand` to `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))` and `FloatArgument`/`IntegerArgument`.
- **GeckoLib 5.6, Curios 18.0, Entities, Weapons & Armor:**
  - Updated `UniqueAbstractSpellCastingMob`, `UniqueAbstractMeleeCastingMob`, `GenericBossEntity`, `GenericUniqueBossEntity`, and `AbstractDomainEntity` to `StandardLookControl` (`public rotateTowards`), GeckoLib 5.6 `AnimationTest`/`PlayState`/`controller.reset()`, `customServerAiStep(ServerLevel)`, `ValueInput`/`ValueOutput`/`ValueIOSerializable`, and `ServerChunkCache.addTicketWithRadius`.
  - Updated `ExampleArmorMaterialRegistry`, `ExtendedGeoArmorItem` (extending `ExtendedArmorItem`), `ImbuableExtendedGeoArmorItem`, `ExampleWarlockArmorItem`, `ExampleWarlockMaskModel`, `GeoArmorGlowmaskLayer` (extending `TextureLayerGeoLayer`), `EmissiveGenericCustomArmorRenderer`, `EmissiveTransmogArmorRenderer`, and `SheathCurioRenderer` (`ICurioRenderer.register`, `ItemStackRenderState.submit`, `PoseStack.rotate`).
  - Updated `ASWeaponTiers`, `ExtendedSpearLikeItem`/`MagicSpearLikeItem` (using vanilla 26.4 `DataComponents.{ATTACK_RANGE,KINETIC_WEAPON,USE_EFFECTS}`), `ActiveAndPassiveAbility*`/`MagicGunItem` (`TooltipDisplay` + `Consumer<Component>`), `LootBagItem` (`ServerPlayer.drop(stack, true, Prediction.SERVER_ONLY)`), `ExampleItemRegistry` (`ArmorType`, `registerItem`, `setId`), and generated all 27 `assets/aces_spell_utils/items/*.json` item definitions.
- **Mixins & Dependencies (`aces_spell_utils.mixins.json`, `neoforge.mods.toml`):**
  - Updated `LivingEntityMixin` (`hurtServer` / `handleDamageEvent` -> `LivingEntity.damageCooldownTime:I`) and `PlayerMixin` (`dropEquipment(ServerLevel)`), set `JAVA_25`, and declared `irons_spellbooks`, `geckolib` `[5.6-alpha-1,)`, and `curios` `[18.0.0-alpha,)`.
