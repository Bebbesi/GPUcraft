# sophisticated-storage (`P3pp3rF1y/SophisticatedStorage`) — MC 26.4 / NeoForge Port

- **Upstream:** `https://github.com/P3pp3rF1y/SophisticatedStorage`
- **Base branch:** `26.3` (`b24efbc2`)
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`
- **Status:** **BUILD_MIGRATED / BLOCKED_ON_BACKPACKS** — `sophisticated-core` (`26.4-1.5.48.-SNAPSHOT`) is published in `mavenLocal()`, but Storage also depends on `sophisticated-backpacks` (`sb_version=[26.4-3.26.29,26.5)`). Ready for next wave once Backpacks is built & published.
- **Patch:** `changes.patch.txt` (2,676 B, 73 lines, UTF-8 no BOM, `NUL=False`, relative paths)

## Applied Changes
- Upgraded wrapper to Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, `sc_version=[26.4-1.5.48,26.5)`, `sb_version=[26.4-3.26.29,26.5)`.
- Added `mavenLocal()` ahead of GitHub Packages in `build.gradle`.
- Disabled unavailable `org.openrewrite.rewrite:7.35.0` & remote `code-quality.gradle`.
