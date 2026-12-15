# nourished

- **Upstream**: https://github.com/kgbcupcake/nourished
- **Branch/Base**: `main` @ `2218a4d` (MC `1.21.1`, NeoForge `21.1.229`, 415 main Java files, 5 test Java files)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_ON_MARIESLIB_1_21_1` (Wave 27 verified: `Marieslib` is still MC `1.21.1` / NF `21.1.229`, not 26.4, and `:Marieslib:marie-core:compileJava` now fails offline on `dev.emi:emi-neoforge:1.1.22+1.21.1` from unreachable `repo.sleeping.town`; `nourished` itself has **0/0/0/0/0** GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` across 420 Java files; patch refreshed in [`changes.patch.txt`](changes.patch.txt) — `138` files, `+504/-508`, `256,117` B)

## Dependencies Verified for MC 26.4 / NeoForge `26.4.0.32-beta`

| Dependency | Version for 26.4 | Status | Notes |
| --- | --- | --- | --- |
| `neoforge` | `26.4.0.32-beta` | Ready | Gradle `9.9.4`, ModDevGradle `2.0.150`, Java `25` |
| `cloth-config-neoforge` | `26.4.173` | Ready | HTTP 200 on `maven.architectury.dev` / `maven.shedaniel.me` |
| `modonomicon-26.4-neoforge` | `2.28.0` | Ready | HTTP 200 on `dl.cloudsmith.io/public/klikli-dev/mods/maven/` |
| `jei-26.4-neoforge` | `32.4.0.8` | Ready | HTTP 200 on `maven.blamejared.com` (0 Java imports in `nourished`) |
| `kubejs-neoforge` | `26.1.2-8.0.9` (latest) | No 26.4 yet | `compileOnly`, 14 files import `dev.latvian.mods.kubejs` |
| **`marieslib`** (`kgbcupcake/MariesLib`) | `0.1.2-beta.3` (1.21.1 only) | **Hard blocker** | **LGPL-3.0**, public GitHub (`main`/`dev`), **708 Java files** across 7 modules (`marie-core` 334, `marie-editor` 147, `marie-ui` 123, `marie-diagnostics` 45, `marie-commands` 32, `marie-resources` 18, `marie-config` 9); imported by **264 / 415** files in `nourished` |

## Applied Changes (`changes.patch.txt`: 98 files, `+349/-351`)

- `gradle/wrapper/gradle-wrapper.properties`: Gradle `9.5.0` -> `9.9.4` (cached locally).
- `build.gradle`: ModDevGradle `2.0.141` -> `2.0.150`, Java toolchain `21` -> `25`, removed obsolete `parchment` block, added `content { includeGroup 'dev.marie.MariesLib' }` to `GitHubPackages` Maven repo (fixes `Username must not be null!` when resolving `modonomicon`).
- `gradle.properties`: MC `26.4`, NeoForge `26.4.0.32-beta`, `loader_version_range=[13,)`, `cloth_config_version=26.4.173`, `modonomicon_version=2.28.0`, `jei_version=32.4.0.8`, `kubejs_version=26.1.2-8.0.9`.
- `src/main/resources/nourished.mixins.json`: `compatibilityLevel` `JAVA_21` -> `JAVA_25` (only 1 mixin: `FoodDataMixin`).
- `src/main/resources/META-INF/neoforge.mods.toml`: `cloth_config` versionRange `[15.0.0,)` -> `[26.4.0,)`.
- `src/main/java/dev/maire/nourished/client/ClientNetworkCallbacks.java`: removed obsolete `bus = EventBusSubscriber.Bus.MOD`.
- Mechanical migration across **92 Java files (329 hits)**: `net.minecraft.resources.ResourceLocation` -> `net.minecraft.resources.Identifier` (0 remaining refs).
- Confirmed **0 direct OpenGL/GL11/GL30 calls** (all 4 `org.lwjgl.*` hits are `org.lwjgl.glfw.GLFW` keycodes).

## Remaining Compile Delta (810 javac errors via `-Xmaxerrs 2000`)

Build probe (`./gradlew.bat compileJava --no-daemon` with JDK 25) resolves all 26.4 deps and compiles `Marieslib` (via `includeBuild('../Marieslib')` against 1.21.1), then fails on `nourished:compileJava` with **810 errors**:

- **`GuiGraphics` -> `GuiGraphicsExtractor`**: 272 symbol errors across 46 files.
- **`method does not override or implement`**: 173 errors (UI/Screen/Widget/Modonomicon/ClothConfig signature changes).
- **`MariesLib` 1.21.1 ABI mismatch**: 124 errors (`Identifier` <-> `ResourceLocation`: 100 + 24) — **hard blocker** until `MariesLib` is ported to 26.4.
- **Modonomicon 2.28.0 / UI changes**: 55 errors (`GuiSprite` vs `Pair<Integer,Integer>`).
- **GLFW removed (`lwjgl-sdl` in MC 26.4)**: 5 `package org.lwjgl.glfw does not exist`, 30 `KEYSYM`, 26 `GLFW` across 4 files (`NourishedKeys`, `HotkeysCategory`, `NutrientDetailView`, `NutritionalHudScreen`).
- **`Screen` / `Minecraft` UI API**: `setScreen` (34 + 4), `minecraft.screen` (28), `ToastComponent`/`getToasts()` (36), `keyPressed`/`mouseClicked` signature changes.
- **Permissions / Gameplay / Tags**: `hasPermission(int)` (38), `CompoundTag.get*` returning `Optional<*>` (35+), `Mth.clamp` (72), `RenderSystem.setShaderColor`/`enableBlend`/`defaultBlendFunc` (44), `getRecipeManager()` (12), `displayClientMessage` (6), `ItemArgument.item()` (6), `MouseHandler.xpos()/ypos()` (12).

## Next Steps

1. Wait for upstream `kgbcupcake/MariesLib` (LGPL-3.0, 708 files) and `kgbcupcake/nourished` (MIT, 415 files) to port to MC 26.x, OR schedule a dedicated multi-session port starting with `MariesLib` (core -> resources -> commands -> config -> ui -> editor -> diagnostics) followed by `nourished`.
2. Re-enable/update KubeJS integration once KubeJS 26.4 lands on `maven.latvian.dev` (or guard the 14 `compileOnly` files).
