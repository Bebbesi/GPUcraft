# mekanism-lasers (Mekanism Lasers)

- **Upstream**: https://github.com/Ominox0/mekanism_lasers
- **Branch/Base**: `master` (47 Java files; ported from MC `1.21.1` / NeoForge `21.1.224` / Mekanism `10.7.19.85` to MC `26.4` / NeoForge `26.4.0.32-beta` / Mekanism `10.8.0`)
- **License**: `All-Rights-Reserved` (`gradle.properties`) — **no `changes.patch.txt` committed in repo**
- **Status**: `COMPILED_GL_CLEAN` (`mekanism_lasers-1.1.10.3-c-prerelease.jar`, `193468` bytes; `GL_SCAN=0/0/0/0/0 GL11=0` via `scan_gl.py`; pending R3 re-boot verification)

## Port Summary (No Stubbing)
- **Build & Dependencies**: Rewired stale author-local `compileOnly` Mekanism jar paths to the packaged `Mekanism-Suite-26.4.jar` bundle, updated `neoforge.mods.toml` to declare `mekanism` (`[10.8,)`, `ordering="AFTER"`) as a required dependency, removed stale legacy `META-INF/mods.toml`, and migrated `ModConfig.Type.COMMON` to `ModConfig.Type.LOCAL`.
- **RenderPearl & GUI (MC 26.4 Native)**:
  - Converted `ClientSetup` to `@Mod(value = Mekanism_lasers.MOD_ID, dist = Dist.CLIENT)` using `BlockEntityRendererDeferredRegister` and `MenuScreenDeferredRegister`.
  - Rewrote `LaserStopperRenderer` and `ODECM_Renderer` to `BlockEntityRenderer<T, S extends BlockEntityRenderState>` using `MovingBlockRenderState` and `SubmitNodeCollector.submitMovingBlock(...)` (removing legacy `MultiBufferSource`/`RenderType`/`BlockRenderDispatcher`/`ModelData` and dead 1.21.1 line-box helpers).
  - Updated `InterfaceBlockScreen`, `LaserConfiguratorItemScreen`, and `OreGeneratorScreen` to the 1-arg `drawForegroundText(GuiGraphicsExtractor)` signature.
- **Mekanism 10.8 Transfer API & NBT/Registries**:
  - Migrated removed `Action` enum usage across `OreGeneratorBlockEntity`, `EnergyTransformerBlockEntity`, `LaserBlockEntity`, `ToggleableLaserBlockEntity`, `LaserStopperBlockEntity`, `LaserSplitterBlockEntity`, `ODECM_BlockEntity`, `energyStorageMultiblockContainer`, `energyStorageMultiblockData`, and `EnergyStoragePortBlockEntity` to `Transaction.openRoot()` / `TransactionContext`, `receiveLaserEnergy(int, TransactionContext)`, `ChemicalUtils.getResource`, `ItemResource`, and `CapabilityOutputTarget<EnergyHandler>`.
  - Migrated container holders (`ISingleContainerHolder`, `VariableCapacityEnergyContainer`, `ProxiedSingleContainerHolder`), `MekContainerHelper.forSide`, `BlockShapes` (`VoxelShapeUtils.rotateAllLegacy` for directional `ORE_GENERATOR_SHAPE` with `AttributeStateFacing`; single `VoxelShape` via `VoxelShapeUtils.combine` for non-facing `LASER_STOPPER_SHAPE` / `ODECM` / `ENERGY_STORAGE_CELL_SHAPE` to satisfy `BlockBase.getShape`), `BlockTypeRegistry` (`withEnergyStorage`), `ComponentRegistry` (`DeferredRegister.DataComponents`), `MekanismMultiblockRegistry`, `ItemAccess` menu opening (`LaserConfiguratorItem`/`LaserConfiguratorContainer`), and `ValueInput`/`ValueOutput` serialization.
  - Updated `LaserBlockItem`/`ToggleableLaserBlockItem` to extend `MekanismBlockItem`, updated `LaserTier` (`getSerializedName()`), replaced `Pos3D` with `Vec3`, updated block interaction/world-state calls (`InteractionResult`, `world.isClientSide()`, `IConfigurable`, `hurtServer`, `ServerLevel.sendParticles`), and converted all 22 shaped recipe JSONs under `data/mekanism_lasers/recipe/` to MC 26.4 string ingredient format.
