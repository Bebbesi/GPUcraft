# mekanism-unleashed (Mekanism Unleashed)

- **Upstream**: https://github.com/WhitePhant0m/Mekanism-Unleashed
- **Branch/Base**: `master` (15 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.220`, `mekanism_version=10.7.18.84`)
- **License**: `MIT` (verified locally)
- **Status**: `BUILT` (`mekanism_unleashed-0.3.4.jar`, `23,096` B, `0/0/0/0/0` GL, copied to `_build/port-26-jars/`)

## Porting notes (Mekanism 10.8 / MC 26.4)
- `Utils.java`: replaced `Upgrade.SPEED` / `Upgrade.ENERGY` enum references with `getUpgrades(IUpgradeTile, ResourceKey<Upgrade>)` scanning `tile.getComponent().getInstalledTypes()` against `UpgradeIds.SPEED` / `UpgradeIds.ENERGY`.
- `MixinUpgrade.java`: retargeted `@ModifyVariable` to the canonical record constructor `Upgrade(Component, Component, Either, int)` matching `upgrade.mekanism.speed` / `upgrade.mekanism.energy` translation keys (and clearing `Temp.name`).
- `MixinDigiMiner.java`, `MixinFluidicPlenisher.java`, `MixinFormulaicAssemblicator.java`, `MixinPump.java`: updated `onUpdateServer(ServerLevel)` and Mekanism 10.8 helper descriptors (`tryMineBlock(ServerLevel, TransactionContext)`, `recalculateUpgrades(HolderGetter<Upgrade>, Holder<Upgrade>, int)`, `doPlenish(...)`, `doSingleCraft(Level)`, `suck(ServerLevel, TransactionContext)`).
- `MixinUpgradeUtils.java`: updated to compile against `Holder<Upgrade>` / `upgrade.value().max()` / `UpgradeIds.*`, and removed `MixinUpgradeUtils`, `MixinMekanismUtils`, `MixinItemMekaTool`, `MixinMekanismArmorMaterials` from `mekanism_unleashed.mixins.json` because those target methods no longer exist in Mekanism 10.8.
- `MekanismUnleashed.java`: `FMLEnvironment.dist` -> `FMLEnvironment.getDist()`.
