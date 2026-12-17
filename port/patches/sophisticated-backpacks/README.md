# sophisticated-backpacks (`P3pp3rF1y/SophisticatedBackpacks`) — MC 26.4 / NeoForge Port

- **Upstream:** `https://github.com/P3pp3rF1y/SophisticatedBackpacks`
- **Base branch:** `26.3` (`a2d8435f`)
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`
- **Status:** **BUILD_MIGRATED / UNBLOCKED** — `sophisticated-core` (`26.4-1.5.48.-SNAPSHOT`) is now built and published in `mavenLocal()`. Ready for next wave to compile & port its 8 files touching 26.4-broken APIs.
- **Patch:** `changes.patch.txt` (2,551 B, 71 lines, UTF-8 no BOM, `NUL=False`, relative paths)

## Applied Changes
- Upgraded wrapper to Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, `sc_version=[26.4-1.5.48,26.5)`.
- Added `mavenLocal()` ahead of GitHub Packages in `build.gradle`.
- Disabled unavailable `org.openrewrite.rewrite:7.35.0` & remote `code-quality.gradle`.
