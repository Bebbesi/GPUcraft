# modelfix

- **Upstream**: https://github.com/MehVahdJukaar/modefix-multi
- **Branch/Base**: `1.21.10` (MC `1.21.10`, NeoForge `21.10.16-beta`, `common` + `neoforge` merged into standalone ModDevGradle project, 11 Java files, `0/0/0/0/0` GL)
- **License**: `GPL-3.0-only` (verified locally)
- **Status**: `BUILT` (**0 errors**, `BUILD SUCCESSFUL in 1m 15s`)

## Build
- Standalone project: `_build/port-src/modelfix-nf26.4/`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Artifact: `_build/port-26-jars/modelfix-neoforge-26.4-26.4-1.12.jar` (`42,451` B, GL=`0/0/0/0/0`)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no-BOM, LF, relative paths, 850 lines)

## Port Notes
- Replaced `ResourceLocation` → `Identifier`, `net.minecraft.Util` → `net.minecraft.util.Util`, removed Architectury `@ExpectPlatform` / Fabric `@Environment` annotations.
- Updated `ItemModelMixin` to target MC 26.4 `net.minecraft.client.resources.model.cuboid.ItemModelGenerator.bakeSideFaces` (`FaceBakery.bakeQuad` with `Vector3fc`, `CuboidRotation`, `ExtraFaceData`).
- Removed `TextureAtlasSpriteMixin` (MC 26.4 removed `TextureAtlasSprite.uvShrinkRatio()`).
- Fixed `META-INF/neoforge.mods.toml` dependency header (`[[dependencies.modelfix]]`), `compatibilityLevel` → `JAVA_25`, `ConfigSpecWrapper` → `ModConfig.Type.CLIENT`.
