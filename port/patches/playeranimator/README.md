# playeranimator (Player Animation Library)

- **Upstream**: https://github.com/KosmX/fabricPlayerAnimation
- **Branch/Base**: `1.21.6/7` (commit `dd491f9`, `coreLib` + `minecraft/common` + `minecraft/forge` merged via standalone ModDevGradle `2.0.150` project)
- **License**: `MIT`
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`)
- **Built jar**: `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar`
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, Lombok `1.18.42`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, LF, relative paths)

## Patches applied (1.21.7 -> MC 26.4 / NeoForge 26.4)
- Standalone ModDevGradle `2.0.150` root build merging `coreLib`, `minecraft/common`, and `minecraft/forge` with Lombok `1.18.42` on JDK 25, expanding `META-INF/neoforge.mods.toml` `version` to `2.0.2+mc26.4-neoforge`.
- Migrated MC `26.4` `SubmitNodeCollector`, `AvatarRenderer`, `AvatarRenderState`, `FirstPersonHandsAndItemsRenderer`, `LevelExtractorMixin`, `Identifier`, `@OnlyIn(Dist.CLIENT)`, and `JAVA_25` mixin level.
- `mixin/PlayerRendererMixin.java`: updated `AvatarRenderer` generic signature and `extractRenderState` target/parameters to `(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V` with safe `instanceof IAnimatedPlayer` / `AbstractClientPlayer` guards.
- `mixin/BipedEntityModelMixin.java`: replaced removed `copyPropertiesTo` hook with `@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("RETURN"))`, applying `IPlayerAnimationState` emote transforms to non-`PlayerModel` `HumanoidModel` armor models.
