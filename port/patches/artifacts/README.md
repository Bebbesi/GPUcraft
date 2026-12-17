# artifacts (Artifacts)

- **Upstream**: https://github.com/ochotonida/artifacts
- **Branch/Base**: `26.3` (commit `14802e8`)
- **License**: `MIT`
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`, embedded JiJ `expandability-neoforge-16.0.0.jar` SHA-256 verified)
- **Built jar**: `artifacts-neoforge-15.1.3.jar`
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, LF, relative paths)

## Patches applied (26.3 -> MC 26.4 / NeoForge 26.4)
- `gradle.properties`, `build.gradle`, `settings.gradle`: updated to MC `26.4`, NeoForm `26.4-1`, NeoForge `26.4.0.32-beta`, Curios `18.0.0-beta.2+26.4`, ModDevGradle `2.0.150`, `-Xmx1536m`, NeoForge-only module inclusion.
- `buildSrc/src/main/groovy/multiloader-common.gradle`: prioritized local `expandability-neoforge:16.0.0` Maven repository so `neoforge:jarJar` embeds the updated MC `26.4` `expandability-neoforge-16.0.0.jar`.
- `neoforge/.../mixin/ability/sinking/PlayerMixin.java`: updated `getDestroySpeed` target from `EntityFluidInteraction;isEyeInFluidMatching` to `Player;isEyeInFluidMatching(Entity, InFluidPredicate)Z`.
- `common/.../mixin/accessors/client/HudAccessor.java`: updated `@Accessor("healthExtractionRandom") RandomSource getRandom()` matching renamed field in MC `26.4` `net.minecraft.client.gui.Hud`.
- Applied MC `26.4` NeoForge API updates across common and neoforge sources (`changes.patch.txt`).
