# azimuth-api — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/Aztech-Modding/Azimuth` (branch `main`, commit `7609839`)
- **License**: `MIT` declared in Modrinth metadata and `gradle.properties` (`mod_license=MIT`), **NO `LICENSE` file in the repository root** (not modified).
- **26.x branches**: None (only `main`, `gh-pages`, `refactor/misc-reshuffling`)
- **GL / RenderSystem hits**: 7
- **Status**: `BLOCKED_ON_DEPS` (Create / Flywheel / Ponder 26.4 not available; also verify missing upstream `LICENSE` file before modifying/redistributing)

## Details
Single-loader NeoForge addon API for Create (`73` Java files), already using ModDevGradle. Targets:
- `minecraft_version=1.21.1`, `neo_version=21.1.219`
- `create_version=6.0.6-98`
- `ponder_version=1.0.58`
- `flywheel_version=1.0.4`

**95 direct imports** from `com.simibubi.create`, `net.createmod`, and `dev.engine_room`.

Revisit once Create / Flywheel / Ponder publish MC 26.4 NeoForge artifacts and confirm license file presence with upstream.
