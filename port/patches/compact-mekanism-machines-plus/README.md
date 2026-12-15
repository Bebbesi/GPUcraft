# compact-mekanism-machines-plus (Compact Mekanism Machines Plus)

- **Upstream**: https://github.com/nanaios-modding/CompactMekanismMachinesPlus
- **Branch/Base**: `1.21.1` (29 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.207`, `mekanism_version=1.21.1-10.7.15.81`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (**100 errors** hit javac cap; deep Mekanism 10.8 tile/tank/heat Transfer API rewrite required; no jar emitted)

## Blocking API changes
- Mekanism 10.8 removed `Action`, `ChemicalTankHelper`/`IChemicalTankHolder`, `FluidTankHelper`, `ChemicalAttributes` (moved to `mekanism.api.datamaps.chemical.attribute.*`), and `IChemicalTank` (`getStored`, `getNeeded`, `shrinkStack`, `insert`).
- `BasicHeatCapacitor.handleHeat` now requires `TransactionContext`.
- NeoForge 26.4 removed `RegisterMenuScreensEvent` (replaced with client screen registration).
- MC 26.4 renamed `ResourceLocation` -> `Identifier` and `MekanismUtils.ResourceType` changed.

## Next steps
Perform a full tile/container Transfer API rewrite against Mekanism 10.8 (`IContainerHolder`, `TransactionContext`, `datamaps.chemical.attribute`) or wait for an upstream 26.x branch.
