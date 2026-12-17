# formicapi — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/RealAntEngineer/FormicAPI` (branch `1.21.1-released`, commit `56ec0a9`)
- **License**: `MIT` (verified in `LICENSE.txt`)
- **26.x branches**: None (only `1.20.1-dev`, `1.20.1-release`, `1.21.1-dev`, `1.21.1-released`)
- **GL / RenderSystem hits**: 0
- **Status**: `BLOCKED_ON_DEPS` (Create / Flywheel / Ponder 26.4 not available)

## Details
Single-loader NeoForge library (`87` Java files), already using ModDevGradle (`2.0.107`). Targets:
- `minecraft_version=1.21.1`, `neo_version=21.1.219`
- `create_version=6.0.9-216`
- `flywheel_version=1.0.6`
- `ponder_version=1.0.82`

9 source files (15 imports) directly depend on Create / CreateMod / EngineRoom APIs:
- `src/main/java/com/rae/formicapi/FormicApiLang.java`
- `src/main/java/com/rae/formicapi/content/config/FormicAPICfgCommon.java`
- `src/main/java/com/rae/formicapi/content/config/FormicAPIConfigs.java`
- `src/main/java/com/rae/formicapi/content/config/UnitConfig.java`
- `src/main/java/com/rae/formicapi/content/data/CodecUtil.java`
- `src/main/java/com/rae/formicapi/content/multiblock/MBKineticController.java`
- `src/main/java/com/rae/formicapi/content/multiblock/MBStructureBlock.java`
- `src/main/java/com/rae/formicapi/content/thermal_utilities/FullTableBased.java`
- `src/main/java/com/rae/formicapi/init/PacketInit.java`

Revisit once Create / Flywheel / Ponder publish MC 26.4 NeoForge artifacts.
