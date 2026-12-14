# playeranimator (Player Animation Library)

- **Upstream**: https://github.com/KosmX/fabricPlayerAnimation
- **Branch/Base**: `1.21.6/7` (commit `dd491f9`, `coreLib` + `minecraft/common` + `minecraft/forge` merged into standalone ModDevGradle project, 102 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `PASS` (`BUILD SUCCESSFUL in 32s`, 102/102 Java files compile, 0 errors, 9 deprecation warnings)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\playeranimator-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, Lombok `1.18.42`
- Built jar: `_build/port-26-jars/player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` (193,637 bytes)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8, relative paths)

## Patches applied (1.21.7 -> MC 26.4 / NeoForge 26.4)
- Added `org.projectlombok:lombok:1.18.42` (`compileOnly` + `annotationProcessor`, verified working on JDK 25).
- Replaced `ResourceLocation` -> `Identifier`.
- Replaced Fabric `@Environment(EnvType.CLIENT)` -> NeoForge `@OnlyIn(Dist.CLIENT)`.
- Renamed MC 26.4 client model/render classes:
  - `net.minecraft.client.model.PlayerModel` -> `net.minecraft.client.model.player.PlayerModel`
  - `net.minecraft.client.model.PlayerCapeModel` -> `net.minecraft.client.model.player.PlayerCapeModel`
  - `net.minecraft.client.renderer.RenderType` -> `net.minecraft.client.renderer.rendertype.RenderType`
  - `PlayerRenderState` -> `AvatarRenderState`
  - `PlayerRenderer` -> `AvatarRenderer`
- Metadata: `neoforge.mods.toml` (`loaderVersion = "[13,)"`, `neoforge [26.4.0,)`, `minecraft [26.4,26.5)`), `playerAnimator-common.mixins.json` (`JAVA_25`).
- MC 26.4 `SubmitNodeCollector` / rendering mixin migration (Wave 4):
  - `mixin/CapeLayerMixin.java`: `render` -> `submit` with `SubmitNodeCollector` + `submitModel` target + `poseStack.rotate(...)`.
  - `mixin/ElytraLayerMixin.java`: `render` -> `submit` with `SubmitNodeCollector` + `poseStack.rotate(...)`.
  - `mixin/HeldItemMixin.java`: `renderArmWithItem` -> `submitArmWithItem` (`ItemStack` param + `SubmitNodeCollector`) + `matrices.rotate(...)`.
  - `mixin/LivingEntityRendererMixin.java`: `render` -> `submit(..., CameraRenderState)`.
  - `mixin/firstPerson/LivingEntityRendererMixin.java`: `render` -> `submit(..., CameraRenderState)` redirect on `layers`.
  - `mixin/firstPerson/EntityRenderDispatcherMixin.java`: `renderShadow` -> `@WrapWithCondition` on `SubmitNodeCollector.submitShadow` inside `submit`.
  - `mixin/firstPerson/ItemInHandRendererMixin.java`: retargeted `@Mixin(FirstPersonHandsAndItemsRenderer.class)` (`submitHandsWithItems` + `submitArmWithItem` using `PlayerRenderState.avatarRenderState` and `poseStack.rotate(...)`).
  - `mixin/firstPerson/LevelExtractorMixin.java` (new, registered in `playerAnimator-common.mixins.json`): moved `isDetached()` `fakeThirdPersonMode` hook to `LevelExtractor.extractVisibleEntities`.
  - `mixin/firstPerson/LevelRendererMixin.java`: reset `FirstPersonMode.setFirstPersonPass(false)` at `TAIL` of `submitEntities`.
  - `mixin/ArmorFeatureRendererMixin.java`: updated `<init>` for `ArmorModelSet` and `setPartVisibility` -> `renderArmorPiece`.
  - `mixin/BipedEntityModelMixin.java`: cast `ModelPart` via `(Object)` for `IUpperPartHelper`.
  - `mixin/PlayerModelMixin.java`: `this.hat.copyFrom(this.head)` -> `this.hat.loadPose(this.head.storePose())`.
  - `mixin/PlayerRendererMixin.java`: `Minecraft.getInstance().cameraEntity` -> `getCameraEntity()`, `mulPose(Quaternionf)` -> `rotate(Quaternionf)`.
