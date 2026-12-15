# mekanism-unleashed (Mekanism Unleashed)

- **Upstream**: https://github.com/WhitePhant0m/Mekanism-Unleashed
- **Branch/Base**: `master` (15 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.220`, `mekanism_version=10.7.18.84`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (16 compile errors; `Upgrade` enum & `UpgradeUtils` methods removed in Mekanism 10.8; no jar emitted)

## Blocking API changes in Mekanism 10.8 (MC 26.4)
- `mekanism.api.Upgrade` (enum) was replaced by data-driven record `mekanism.api.upgrade.Upgrade` (with `UpgradeIds` / `Holder<Upgrade>`).
- `MixinUpgrade` targets the old `Upgrade.<init>(String, ...)` enum constructor and cannot be applied to the new record.
- `MixinUpgradeUtils` `@Overwrite`s `getExpScaledInfo` and `getMultScaledInfo`, which no longer exist on `mekanism.common.util.UpgradeUtils`.
- `Utils.java` and `MixinDigiMiner.java` reference `Upgrade.SPEED` / `Upgrade.ENERGY` enum constants.
- `MekanismUnleashed.java`: `FMLEnvironment.dist` -> `FMLEnvironment.getDist()` (minor NeoForge 26.4 API change).

## Next steps
Port mixins to intercept data-driven `mekanism:upgrade` registry loading (or `TileComponentUpgrade`) and new `UpgradeDisplay` / `IUpgradeHelper` tooltip logic for Mekanism 10.8.
