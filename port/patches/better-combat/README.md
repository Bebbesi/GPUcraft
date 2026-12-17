# better-combat

- **Upstream**: https://github.com/ZsoltMolnarrr/BetterCombat
- **Branch/Base**: `26.3` @ `b8ca7bd` (v3.2.2)
- **License**: `All Rights Reserved` (`README.md` only — no source/patch committed)
- **Status**: `COMPILED_AND_SCANNED` (`0/0/0/0/0` GL/Vulkan scan; pending R3 live server boot)

## Build
- Standalone ModDevGradle project: `_build/port-src-lan/projects/better-combat/`
- Toolchain: Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, MC `26.4`, NeoForge `26.4.0.32-beta`
- Built jar: `_build/port-26-jars/bettercombat-neoforge-3.2.2+26.4.jar` (nested `META-INF/jarjar/tiny-config-4.0.1-neoforge.jar`)
- Dependencies wired:
  - `com.zigythebird.playeranim:PlayerAnimationLibNeo:1.3.1+mc.26.x:26.4-neoforge` + `PlayerAnimationLibCore:1.3.1+mc.26.x` from `mavenLocal()`
  - `cloth-config-neoforge-26.4.173.jar` from LIVE pack mods
  - `maven.modrinth:tiny-config:4.0.1-neoforge` embedded via MDG `jarJar` (`[26.1,)` compatible with MC 26.4 / NeoForge 26.4, `0` GL refs)
  - `dev.ftb.mods:ftb-teams-neoforge:26.4.0.5-SNAPSHOT` & `ftb-library-neoforge:26.4.0.1-SNAPSHOT` (`compileOnly` from `mavenLocal()`, runtime guarded by `Platform.isModLoaded("ftbteams")`)
  - Optional `first-person-model` / `realcamera` compatibility preserved via `FirstPersonAnimationCompatibility` (`Platform.isModLoaded("firstperson") || Platform.isModLoaded("realcamera")`)

## Port Summary (26.3 Architectury Loom -> 26.4 Standalone MDG 2.0.150)
- Converted multi-module Architectury Loom build (`common` + `neoforge`) into a standalone `net.neoforged.moddev:2.0.150` project with `common/src/main` and `neoforge/src/main` source directories.
- Replaced `@ExpectPlatform` stubs in `Platform` and `PlatformClient` with direct delegation to `net.bettercombat.neoforge.PlatformImpl` and `PlatformClientImpl`.
- Fixed `BetterCombatMixinPlugin` check from KosmX `dev.kosmx.playerAnim.api.layered.IAnimation` to ZigyTheBird `com.zigythebird.playeranim.api.PlayerAnimationAccess`.
- Updated `neoforge.mods.toml` dependency ranges for `neoforge` (`[26.4,)`), `minecraft` (`[26.4,26.5)`), `player_animation_library` (`[1.2.7,)`), and `cloth_config` (`[26.4.0,)`).
- Migrated MC 26.3 -> 26.4 / NeoForge 26.4 APIs without stubbing combat mechanics:
  - `InGameHudInject`: updated `GuiGraphicsExtractor.blitSprite` wrap target from `com.mojang.renderpearl.api.pipeline.RenderPipeline` to `net.minecraft.client.gui.GuiPipeline`.
  - `NeoForgeClientMod`: migrated `RegisterParticleProvidersEvent` to `RegisterEvent` on `ClientRegistries.PARTICLE_PROVIDER` with `ParticleResources.instantiateSpriteParticleRegistration(...)`.
  - `AttackHand` & `TargetFinder`: replaced `Mth.clamp(double, int, int)` with `Math.clamp(double, double, double)`.
  - `ServerNetwork`: migrated `BlockState.getSoundType()` to `BlockState.getSounds(world).hitSound()`.

## Verification
- `bettercombat-neoforge-3.2.2+26.4.jar`: `GL_SCAN=0/0/0/0/0 GL11=0` (and nested `META-INF/jarjar/tiny-config-4.0.1-neoforge.jar`: `0` GL/GLFW/GlStateManager/blaze3d.opengl refs)
- Verified all 15 mixin target classes/methods/fields in `bettercombat.mixins.json` against MC `26.4` + NeoForge `26.4.0.32-beta` bytecode via `javap`.
