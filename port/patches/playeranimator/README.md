# playeranimator (Player Animation Library)

- **Upstream**: https://github.com/KosmX/fabricPlayerAnimation
- **Branch/Base**: `1.21.6/7` (commit `dd491f9`, `coreLib` + `minecraft/common` + `minecraft/forge` merged into standalone ModDevGradle project, 102 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `PARTIAL` (94/102 files compile cleanly; **20 javac errors remain** in 8 client rendering mixin files; no jar emitted)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\playeranimator-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, Lombok `1.18.42`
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

## Remaining blockers (20 errors across 8 client rendering mixins)
MC 26.4 replaced immediate `MultiBufferSource` rendering with `SubmitNodeCollector` and renamed `ItemInHandRenderer` -> `FirstPersonHandsAndItemsRenderer`:
- `mixin/CapeLayerMixin.java` (`MultiBufferSource` -> `SubmitNodeCollector`)
- `mixin/ElytraLayerMixin.java` (`MultiBufferSource` -> `SubmitNodeCollector`)
- `mixin/HeldItemMixin.java` (`MultiBufferSource` -> `SubmitNodeCollector`)
- `mixin/LivingEntityRendererMixin.java` (`MultiBufferSource` -> `SubmitNodeCollector`)
- `mixin/firstPerson/EntityRenderDispatcherMixin.java` (`renderShadow` pipeline changed)
- `mixin/firstPerson/ItemInHandRendererMixin.java` (`ItemInHandRenderer` -> `FirstPersonHandsAndItemsRenderer`)
- `mixin/firstPerson/LevelRendererMixin.java` (`collectVisibleEntities`/`renderEntity` pipeline changed)
- `mixin/firstPerson/LivingEntityRendererMixin.java` (`MultiBufferSource` -> `SubmitNodeCollector`)
