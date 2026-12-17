# cerbons-api (CERBON's API)

- **Upstream**: https://github.com/CERBON-MODS/CERBONs-API
- **Branch/Base**: `1.21.6` (commit `bb95152`, `Common` + `NeoForge` merged via standalone ModDevGradle `2.0.150` project)
- **License**: `LGPL-3.0-only`
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`)
- **Built jar**: `CerbonsAPI-NeoForge-26.4-1.5.0+mc26.4-neoforge.jar`
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Diff patch**: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, LF, relative paths)

## Patches applied (1.21.6 -> MC 26.4 / NeoForge 26.4)
- Standalone ModDevGradle `2.0.150` root build merging `Common/src/main` and `NeoForge/src/main`.
- Applied MC `26.4` API updates (`Identifier`, `SingleQuadParticle`, `FMLEnvironment`, `NeoForgeMenuTypeHelper`, `JAVA_25` mixin configs).
- `mixin/multipart_entities/client/MultiplayerGameModeMixin.java`: added missing `EntityHitResult` parameter to `interactHook` matching MC `26.4` `MultiPlayerGameMode.interact(Player, Entity, EntityHitResult, InteractionHand)`.
- `mixin/multipart_entities/client/EntityRendererMixin.java`: retargeted `@Mixin(EntityHitboxDebugRenderer.class)` -> `@Inject(method = "showHitboxes", at = @At("TAIL"))` using `Gizmos.cuboid(subBox.move(offset), GizmoStyle.stroke(ARGB.colorFromFloat(...)))`.
- `neoforge/network/NeoForgeNetworkHandler.java`, `NeoForgeClientNetworkHandler.java`, `CerbonsAPINeoForge.java`: added `RegisterClientPayloadHandlersEvent` registration on the client mod event bus so all `commonBidirectional` payloads (including `cerbons_api:multipart_entity_interaction`) register client-side handlers cleanly.
