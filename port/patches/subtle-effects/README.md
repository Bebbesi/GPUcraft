# Subtle Effects (`subtle-effects`)

- **Upstream MC:** `26.4` (`1.15.3`)
- **License:** `All Rights Reserved` (`README.md`-only documentation; decompiled rebuild staged in private `port-src-lan/w31_sources/subtle-effects/`, no ARR source/diff committed under `repo/`)
- **Output Jar:** `SubtleEffects-neoforge-26.4-1.15.3.jar` (`GL_SCAN=0/0/0/0/0 GL11=0` on both outer jar and embedded `META-INF/jarjar/mixinconstraints-1.1.0.jar`)

## Client Mixin & Registry Fixes (MC `26.4` / Native Vulkan `T3.3`)
1. **`einstein/subtle_effects/platform/NeoForgeParticleHelper.java` & `SubtleEffectsNeoForgeClient.java`**:
   - Replaced empty `registerParticleProvider` stubs with real `ClientRegistries.PARTICLE_PROVIDER` registrations on `RegisterEvent` using `ParticleResources.instantiateSpriteParticleRegistration(...)` (fixing `ParticleResources.buildProviderLookup` `NullPointerException` on `subtle_effects:snoring` and all mod particle types).
2. **`einstein/subtle_effects/mixin/client/entity/ClientEntityMixin.java`**:
   - Updated `inside(BlockState, CallbackInfo)` to `inside(BlockState, BooleanSupplier, CallbackInfo)` matching MC `26.4` `Entity.onInsideBlock(BlockState, BooleanSupplier)`.
   - Updated `preformSplash` (which previously used MixinExtras `@Expression("inWater")` on `Entity.updateFluidInteraction()`, where MC `26.4` replaced the `inWater` local with `EntityFluidInteraction.update` `inAnyFluid`) to `@Inject(method = {"updateFluidInteraction"}, at = {@At("RETURN")})` passing `this.subtleEffects$me.isInWater()`.
   - Updated `cancelWaterSplash` `@At("INVOKE")` target from `Mth;floor(D)I` to `Mth;floor(F)I` matching MC `26.4` `Entity.doWaterSplashEffect()`.
   - Retargeted `einstein/subtle_effects/mixin/client/entity/SnowballMixin.java` from `Snowball` to `ThrowableBallProjectile` (`handleEntityEvent(byte)` moved to `ThrowableBallProjectile` in MC `26.4`), guarding with `(Object)this instanceof Snowball`.
2. **`einstein/subtle_effects/mixin/client/ParticleResourcesMixin.java` (+ `MissingSpriteSet.java`, `DynamicSpriteSetsManager.java`)**:
   - Migrated removed `@Shadow spriteSets` (`Map<Identifier, MutableSpriteSet>`) to MC `26.4` static `@Shadow SPRITE_SETS` (`Map<ResourceKey<ParticleProvider<?>>, MutableSpriteSet>`).
3. **`einstein/subtle_effects/mixin/client/fluid/LavaFluidMixin.java`**:
   - Removed missing `@Shadow isSame(Fluid)` and checked `level.getFluidState(relativePos).is(FluidTags.LAVA)`.
4. **`einstein/subtle_effects/mixin/client/particle/bubbles/{BubbleColumnUpParticleProviderMixin,WaterCurrentDownParticleProviderMixin}.java`**:
   - Updated `createParticle(...)` descriptor from `SimpleParticleType` to `BubbleColumnUpParticleOptions` / `WaterCurrentDownParticleOptions`.
5. **`einstein/subtle_effects/mixin/client/item/BlockTransformerMixin.java`**:
   - Updated `@At("INVOKE")` target from 6-arg `Level.playSound(..., float, float)` to 4-arg `Level.playSound(Entity, BlockPos, SoundEvent, SoundSource)` matching MC `26.4` `BlockTransformer.transformBlock(...)`.
6. **`AmethystClusterBlockAccessor` / `ModBlockTickers.java`**:
   - Removed broken `@Accessor("height")` / `@Accessor("width")` mixin (`AmethystClusterBlock` / `AbstractCrystalClusterBlock` no longer store those fields in MC `26.4`) from `subtle_effects.mixins.json` and computed crystal bounds from `state.getShape(level, pos).bounds()`.
