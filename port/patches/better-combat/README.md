# better-combat

- **Upstream**: https://github.com/ZsoltMolnarrr/BetterCombat
- **Branch/Base**: `26.3` @ `b8ca7bd` (v3.2.2) — latest upstream branch (no `26.4` branch yet)
- **License**: `All Rights Reserved` (PR patch only)
- **Status**: `BLOCKED_DEPENDENCY_AND_TOOLCHAIN`

## Findings
- Build metadata in `_build/port-src/better-combat/` was bumped to MC `26.4`, NeoForge `26.4.0.32-beta`, Gradle `9.9.4`, `cloth_config_version=26.4.173`, `enabled_platforms=neoforge`.
- **Important dependency mismatch**: Better Combat `26.3` depends on **ZigyTheBird's** `com.zigythebird.playeranim:PlayerAnimationLibNeo:1.2.10+mc.26.3` (latest on `repo.redlance.org`, no `mc.26.4` build yet), **NOT** KosmX's `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` currently in `_build/port-26-jars/`.
- Also uses `dev.architectury.loom-no-remap:1.17-SNAPSHOT` (`common` + `neoforge` subprojects), and `common` compiles against `cloth-config-fabric`, `PlayerAnimationLibCommon:1.2.10+mc.26.3`, `tiny-config:4.0.1-fabric`, and `first-person-model`.
- Needs either an upstream `26.4` release of `PlayerAnimationLibNeo` / `BetterCombat` or a standalone ModDevGradle migration porting `BetterCombat` + `PlayerAnimationLib` together.
