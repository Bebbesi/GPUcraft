# SimpleBackups (`simplebackups`) — MC 26.4 / NeoForge 26.4.0.32-beta Notes

- **Upstream repo:** `https://github.com/MelanX/SimpleBackups` (`26.4` branch)
- **License:** Apache-2.0
- **Static GL/GLFW source scan:** `0` hits in mod sources (620 matches only under decompiled MC files in `build/`)
- **Status:** **STOPPED_ON_PING / NOT YET BUILT** — `.\gradlew.bat build --no-daemon -x test` stalled >21 min in `:neoFormTransformSource` (`jst`) under heavy host contention (~16 concurrent Java processes); killed on coordinator ping (#94).
- **Change staged:** `build.gradle`: bumped `neoforge "${baseVersion}.0.16-beta"` -> `neoforge "${baseVersion}.0.32-beta"`.
- **Patch:** `changes.patch.txt` (317 bytes, UTF-8 no BOM, `NUL=False`, `abs_hdr=0`).
