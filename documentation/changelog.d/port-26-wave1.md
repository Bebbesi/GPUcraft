# MC 26.4 port wave 1

- Verified empty Minecraft 26.4 / NeoForge `26.4.0.32-beta` platform on portable Temurin JDK `25.0.5.1+2` (Gradle `9.9.4`, ModDevGradle `2.0.150`): dedicated server boots (`Done (4.180s)!`) and client confirms Mojang's native Vulkan backend (`1.4.357 NVIDIA 621.47`, `lwjgl-sdl` replacing GLFW).
- Added `port/PORT_TRIAGE.md` with Modrinth, `maven.ftb.dev`, `maven.latvian.dev`, GitHub branch, and raw LICENSE verification for blockers and priority mods.
- Ported `oalgocraft-client` (`0` errors, `0` warnings, `0` direct GL calls) and `oalgocraft-core` (`0` errors, `20/20` JUnit tests passing; optional 1.21.1-only integrations guarded) under `port/mods-src/`.
- Built 5 open-source third-party jars for 26.4 into `_build/port-26-jars/` (git-ignored): `Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools` (from official `26.4` branch, MIT) and `torchmaster` (MIT, 12 API updates, patch documented in `port/patches/torchmaster/`).
- Documented compile/API blockers and ARR/non-AI/ND license blocks for `farmers-delight`, `noisiumforked`, `mousetweaks-x-accessories-fix`, `rustic-delight`, `owo-lib`, `modelfix`, `nourished`, `kubejs`, `rhino`, `skills`, `almostunified`, `ftb-*`, and `create-ultimate-factory`.
- The 1.21.1 pack is unchanged.
