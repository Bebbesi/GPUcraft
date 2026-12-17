# Mekanism Turrets & Fences (`mekanism_turrets`)

- **Status:** `PORTED_VERIFIED`
- **Mod ID:** `mekanism_turrets`
- **Version:** `26.4-2.2.4`
- **Upstream Source:** `https://github.com/x3rdev/MekanismTurrets.git` (branch `1.21` @ `cc246137ad5be7d3282ea38cf1a188241437c482`, plus PR #37 / Issue #31 unloaded-chunk fix & full hardening)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / JDK 25+26
- **Dependencies:** Mekanism `10.8.0` (`Mekanism-Suite-26.4.jar`), GeckoLib `5.6-alpha-1` (`[5.6-alpha-1,)`)
- **Output Jar:** `mekanism_turrets-26.4-2.2.4.jar` (`GL_SCAN=0/0/0/0/0` across 40 classes)

## MC 26.4 Porting Summary
- **Build & Metadata:** Migrated to ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, Java `25`, `ModConfig.Type.LOCAL`, `neoforge.mods.toml` with `type="required"` and `geckolib` range `[5.6-alpha-1,)`, and Mojmap `accesstransformer.cfg` (`createTickerHelper`).
- **Mekanism 10.8.0 & NeoForge 26.4 APIs:**
  - Migrated `LaserTurretBlockEntity` to `MekContainerHelper`, `BasicSingleHolder`, `onUpdateServer(ServerLevel)`, `ValueInput`/`ValueOutput` (`saveAdditional`, `loadAdditional`, `writeReducedUpdatedTag`, `handleUpdateTag`), `UpgradeIds` / `AttributeUpgradeSupport.DEFAULT_MACHINE_UPGRADES`, `withEnergyUsage(() -> 0, tier::getEnergyCapacity)`, `preRemoveSideEffects`, and `Transaction`-based `EnergyInventorySlot` / `MachineEnergyContainer` calls.
  - Migrated `MTEnergyStorage` & `ElectricFenceBlockEntity` to NeoForge `Capabilities.Energy.BLOCK` (`SimpleEnergyHandler` / `EnergyHandler` + `Transaction.openRoot()`).
  - Updated `ResourceLocation` -> `Identifier`, `Entity.hurtServer(...)`, `BlockSoundSets.METAL`, `GuiGraphicsExtractor`, `DependentDeferredRegister.EntityRenderers`, `BlockEntityRendererDeferredRegister`, and `MenuScreenDeferredRegister`.
- **GeckoLib 5.6 & Vulkan-Safe Rendering:**
  - Migrated `LaserTurretModel`, `LaserTurretRenderer`, `DefaultedBlockItemGeoModel`, `GeckoBlockItem`, and `LaserTurretBlockItem` to `com.geckolib.*` (`DataTicket`, `GeoRenderState`, `addAdditionalStateData`, `adjustModelBonesForRender` with `BoneSnapshots`).
  - Migrated `LaserRenderer` to `EntityRenderer<T, LaserRenderState>` + `SubmitNodeCollector.submitCustomGeometry(..., RenderTypes.eyes(...))` with zero OpenGL/GLFW calls.
- **Resources & Datapack:**
  - Updated all 5 `data/mekanism_turrets/recipe/*.json` files to MC `26.4` string ingredients.
  - Added `assets/mekanism_turrets/items/*.json` item model definitions for all 5 items.
  - Updated `mixins.mekanism_turrets.json` to `JAVA_21` without `refmap`.

## Bug Fixes & Performance Optimizations
1. **Unloaded-Chunk Laser Accumulation Fix (`LaserEntity` + `EntityMixin`):**
   - Check `serverLevel.isPositionEntityTicking(...)` on current position, next position, and intermediate chunk steps (if speed > 16 blocks/tick) **before** entity/block checks or movement; discard immediately if entering any non-entity-ticking chunk.
   - Override `shouldBeSaved()` to `return false;` so laser bolts are never serialized to chunk NBT.
   - Bound vertical coordinates to `serverLevel.getMinY() - 64` .. `serverLevel.getMaxY() + 100` and remove unused `ClientLevel` import.
   - Remove `System.out.println("discarded");` stdout spam from `EntityMixin`.
2. **Turret Targeting, Aim Math & Network Optimization (`LaserTurretBlockEntity`, `MekanismTurretsConfig`):**
   - Fixed `getShootLocation(...)` world-coordinate prediction bug to compute turret-relative squared distance with zero intermediate `Vec3` allocations.
   - Cached entity blacklist into an O(1) `Set<EntityType<?>>` in `MekanismTurretsConfig` (`ModConfigEvent.Loading` + `Reloading`).
   - Reordered `isValidTarget(...)` cheapest-first (alive -> rangeSqr -> flags -> blacklist -> `canBeSeenAsEnemy` -> `isPositionEntityTicking` -> line-of-sight raycast last, throttled to every 4 ticks for locked targets and verified right before firing).
   - Eliminated idle `tryInvalidateTarget()` sync spam and replaced 4-packet/tick GeckoLib `setAnimData` updates with delta-checked `sendUpdatePacket()` (throttled to max once every 2 ticks when target aim moves `> 0.01` blocks squared).
   - Skipped target scans (`idleTicks = 40`) when energy is below `laserShotEnergy()`, and replaced stream `.min(...)` with a zero-allocation loop.
3. **Electric Fence Tick Optimization (`ElectricFenceBlockEntity`):**
   - Early-return when `energyStorage.getEnergyStored() <= 0`, check `pLevel.isLoaded(neighborPos)` before `getBlockEntity`, use a single `Transaction.openRoot()`, and call `setChanged()` only when energy actually transfers (eliminating 20-Hz per-fence chunk-dirty/block-update spam).
4. **Scheduler Fix (`Scheduler`):**
   - Removed `value = Dist.DEDICATED_SERVER` so Ultimate turret double-shots work in singleplayer/LAN as well as dedicated servers.
   - Switched to `ConcurrentSkipListMap` draining all keys `<= currentTick` and added `ServerStoppedEvent` cleanup to prevent stale `BlockEntity` lambda leaks across world reloads.

## Live Verification (`2026-12-17`)
- **Gradle Build & Bytecode Scan:** `BUILD SUCCESSFUL` (`gradle-9.4.1`, JDK 25), `CLASSES=40 GL_SCAN=0/0/0/0/0`.
- **Isolated MC `26.4` Server (`server-turrets-test`, JDK 26, NeoForge `26.4.0.32-beta`):**
  - `Done (1.814s)!`, `0` `RegistryDataLoader`/recipe errors, `0` mixin errors, `0` `"discarded"` stdout spam.
  - `/setblock` succeeded for `mekanism_turrets:ultimate_laser_turret` and `mekanism_turrets:electric_fence`.
  - `/summon mekanism_turrets:laser` at chunk border (`14 100 4` moving toward unloaded chunk) and in unloaded area (`50000 100 50000`) both discarded cleanly (`0` `STILL_ALIVE` entities after 3s).
  - Clean shutdown (`SERVER_RC=0`).
