# charm-of-undying (Charm of Undying)

- **Upstream**: https://github.com/illusivesoulworks/charmofundying
- **Branch/Base**: `1.21.x` (commit `79909f5`, `common` + `neoforge` merged into standalone ModDevGradle project, 19 Java files, 0 GL/LWJGL calls)
- **License**: `LGPL-3.0-or-later` (verified locally from repo `LICENSE`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 18s`, 19/19 Java files compile, 0 errors, 1 deprecation note in `VanillaTotemEffectProvider.java`)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\charm-of-undying-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Dependency: `curios-neoforge-18.0.0-beta.2+26.4.jar` (from `_build/port-26-bump-jars/`)
- Built jar: `_build/port-26-jars/charmofundying-neoforge-9.1.0+26.4.jar`
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8, relative paths)

## Patches applied (1.21.1 -> MC 26.4 / NeoForge 26.4)
- `CharmOfUndyingConfig.java`: replaced `SpectreConfigSpec` / `SpectreConfigLoader` with NeoForge `ModConfigSpec` (removes `spectrelib` dependency).
- `CharmOfUndyingNeoForgeMod.java`:
  - Registered config via `ModContainer.registerConfig(ModConfig.Type.SYNCED, CharmOfUndyingConfig.SERVER_SPEC)` (`ModConfig.Type.SERVER` removed in NeoForge 26.4).
  - `ResourceLocation` -> `Identifier`, `BuiltInRegistries.ITEM.get` -> `getValue`.
  - `CuriosRendererRegistry.register` -> `ICurioRenderer.register` (Curios 18.0.0).
- `CharmOfUndyingCommonMod.java`: `net.minecraft.advancements.CriteriaTriggers` -> `net.minecraft.advancements.triggers.CriteriaTriggers`.
- `ClientPacketHandler.java`: `mc.gameRenderer.displayItemActivation` -> `mc.player.displayItemActivation`.
- `BMEnchantedTotemEffectProvider.java`: `MobEffects.DAMAGE_RESISTANCE` -> `MobEffects.RESISTANCE`.
- `SPacketUseTotem.java` & `NeoForgePlatform.java`: `ResourceLocation` -> `Identifier`.
- `CurioTotemRenderer.java`, `TotemRenderer.java`, `NeoForgeClientPlatform.java`, `IClientPlatform.java`:
  - Ported to Curios 18.0.0 `ICurioRenderer.render` + MC 26.4 `SubmitNodeCollector` + `ItemModelResolver.updateForTopItem` + `ItemStackRenderState.submit` (ThreadLocal render state, 0 GL calls).
  - `poseStack.mulPose(Direction.DOWN.getRotation())` -> `poseStack.rotate(...)`.
  - Replaced removed `ICurioRenderer.translateIfSneaking`/`rotateIfSneaking` with `state.hasPose(Pose.CROUCHING)`.
- `charmofundying.mixins.json`: `JAVA_25`, removed `refmap`.
