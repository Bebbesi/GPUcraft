# applied-mekanistics (Applied Mekanistics)

- **Upstream**: https://github.com/AppliedEnergistics/Applied-Mekanistics
- **Branch/Base**: `dev/1.21.1` (commit `137f24b`, 42 Java files, 0 GL/LWJGL calls; no `26.x` branch upstream)
- **License**: `LGPL-3.0-only` (verified locally from repo `LICENSE`)
- **Status**: `BLOCKED_API_REWRITE` (**100 errors** hit javac cap across 26 files; **63 core errors across 16 files** excluding `data/` and `integration/{emi,jei,jade}/`; no jar emitted)

## Dependencies tested
- `_build/port-26-jars/appliedenergistics2-26.4.0-homebaked.jar`
- `_build/port-26-jars/Mekanism-26.4-10.8.0.homebaked.jar`
- `_build/port-26-bump-jars/Jade-mc26.4-NeoForge-26.4.1.jar`
- `_build/port-26-bump-jars/jei-26.4-neoforge-32.4.0.8.jar`
- Missing optional deps on 26.4: `emi`, `ae2jeiintegration`

## Core error breakdown (63 errors across 16 non-datagen/non-integration files)
- `ae2/ChemicalP2PTunnelPart.java` (19 errors) — AE2 26.4 replaced P2P capability base with `ResourceHandlerP2PTunnelPart` / `CapabilityP2PTunnelPart`.
- `ae2/AMChemicalStackRenderer.java` (8 errors) — AE2 26.4 replaced key renderer API with `AEKeyRenderer` / `AEKeyRenderState` / `AEKeyRendering`.
- `ae2/GenericStackChemicalStorage.java` (5 errors) — Mekanism 10.8 removed `IChemicalHandler` in favor of NeoForge Transfer API `ResourceHandler<ChemicalResource>` / `IMekanismResourceHandler`.
- `ae2/stack/{ChemicalHandlerFacade,MekanismStackExportStrategy,MekanismStackImportStrategy}.java` (3 each) + `MekanismExternalStorageStrategy.java` (2) + `ChemicalContainerItemStrategy.java` (1) — full rewrite from `IChemicalHandler`/`ChemicalStack` to `ResourceHandler<ChemicalResource>`/`ChemicalInstance`.
- `item/ChemicalPortableCellItem.java` (3) & `item/ChemicalStorageCell.java` (1) — `mekanism.api.chemical.attribute` moved to `mekanism.api.datamaps.chemical.attribute.*`.
- `MekCapabilities.java` (3), `AMItems.java` (3), `AppliedMekanisticsClient.java` (3), `AMMenus.java` (2), `AppliedMekanistics.java` (2), `ae2/MekanismKey.java` (2).

## Optional / Datagen errors (37 remaining before javac 100-error cap)
- `data/*.java` (5 files — `src/generated/resources` already present)
- `integration/emi/*.java` (2 files — EMI not released for 26.4)
- `integration/jei/*.java` (3 files — `ae2jeiintegration` not released for 26.4)
- `integration/jade/AMJadePlugin.java` (1 file)

## Next steps
Wait for upstream `Applied-Mekanistics` 26.x branch or perform a dedicated Transfer API rewrite against `Mekanism 10.8` (`ResourceHandler<ChemicalResource>`) + `AE2 26.4` (`ResourceHandlerP2PTunnelPart` + `AEKeyRenderer`).
