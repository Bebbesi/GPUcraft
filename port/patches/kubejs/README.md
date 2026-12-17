# kubejs

- **Upstream**: https://github.com/KubeJS-Mods/KubeJS
- **Branch/Base**: `2603` @ `ada579b` -> MC `26.4` / NeoForge `26.4.0.32-beta` / JDK 25
- **License**: `LGPL-3.0-only`
- **Status**: `PASS` (`jar` succeeded with 0 errors; built `kubejs-neoforge-26.4-8.0.6.jar`, `1294/1294` entries, `scan_gl.py` = `0/0/0/0/0 GL11=0` outer + JiJ `animated-gif-lib-1.7.jar` & `tiny-java-server-1.0.0-build.45.jar`)
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, `CR=0`, `NUL=0`, relative paths)

## Client Mixin Fixes (MC `26.4` / Native Vulkan `T3.3`)
- `MinecraftClientMixin.java`:
  - `kjs$startAttack`: updated `@At` target from `LocalPlayer;swing(InteractionHand)V` to `LocalPlayer;swing(InteractionHand;SwingAnimation;Z)Z`.
  - `kjs$loadPacks`: updated `reloadResourcePacks(Z, Minecraft$GameLoadCookie)` to `reloadResourcePacks(Z, GameLoadCookie)`.
- `GameRendererMixin.java`: updated removed `@Shadow postEffectId` and `setPostEffect(Identifier)` to MC `26.4` `spectatedEntityPostEffect` and `setSpectatedEntityPostEffect(Identifier)`.
- `WindowMixin.java`: updated `IconSet.getStandardIcons(PackResources)` and handler param to `PackMetadataResources`.
- `DebugScreenOverlayMixin.java`: migrated removed `DebugScreenOverlay;extractLines(...)` injection to inject after `DebugColumn;newFrame()V` (`ordinal = 1`) capturing `@Local` `leftPriority` / `rightPriority` `DebugGroupContents` so `ClientEvents.DEBUG_LEFT` and `DEBUG_RIGHT` remain functional.
