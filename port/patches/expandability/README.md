# expandability (ExpandAbility)

- **Upstream**: https://github.com/florensie/expandability
- **Base**: `16.0.0` (NeoForge standalone ModDevGradle `2.0.150` port from upstream 16.0.0 common + neoforge sources)
- **License**: `MIT`
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`, embedded via JarJar in `artifacts-neoforge-15.1.3.jar`)
- **Built jar**: `expandability-neoforge-16.0.0.jar`
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, LF, relative paths)

## Patches applied (16.0.0 -> MC 26.4 / NeoForge 26.4)
- `swimming/client/LocalPlayerMixin.java`: updated `aiStep`/`shouldStopSwimSprinting` `isInWater()` -> `LocalPlayer;isInSwimmableLiquid()Z`, `canStartSprinting` `isUnderWater()` -> `LocalPlayer;isEyeInFluid(TagKey)Z`, and `isSprintingPossible` `isInShallowWater()` -> `LocalPlayer;isInShallowLiquid()Z`.
- `swimming/client/LivingEntityRendererMixin.java`: updated `extractRenderState` `isInWater()` -> `LivingEntity;isInSwimmableLiquid()Z`.
- `swimming/EntityMixin.java`: updated `updateSwimming`/`isVisuallyCrawling` -> `isInSwimmableLiquid()Z`, `canSpawnSprintParticle` -> `isInLiquid()Z`, `updateSwimming` -> `isEyeInFluid(TagKey)Z`, and `updateFallDistanceAndCheckFallDamage` -> `EntityFluidInteraction;getFallDistanceMultiplier()F`.
- `swimming/LivingEntityMixin.java` & `forge/swimming/LivingEntityMixin.java`: updated `aiStep` -> `EntityFluidInteraction;getFluidsToJumpIn(D)Ljava/util/List;` and `travelInFluid` -> `LivingEntity;isInLava()Z` / `LivingEntity;isInFluidMatching(...)`.
- `swimming/FallLocationMixin.java`: retargeted renamed `net.minecraft.world.damagesource.FellFromLocation.getCurrentFellFromLocation`.
- `expandability.mixins.json`: removed obsolete `forge.swimming.EntityMixin` and `forge.swimming.client.*` mixins (MC 26.4 unified fluid APIs on `Entity`/`LocalPlayer`/`LivingEntityRenderer`); bumped mixin configs to `JAVA_25` and `neoforge.mods.toml` to `[26.4,26.5)`.
- `EventDispatcher.java`: direct NeoForge delegation to `EventDispatcherImpl`.
