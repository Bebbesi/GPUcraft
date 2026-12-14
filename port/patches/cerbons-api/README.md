# cerbons-api (CERBON's API)

- **Upstream**: https://github.com/CERBON-MODS/CERBONs-API
- **Branch/Base**: `1.21.6` (commit `bb95152`, Common + NeoForge merged into standalone ModDevGradle project, 84 Java files, 0 GL/LWJGL calls)
- **License**: `LGPL-3.0-only` (verified locally from repo `LICENSE`)
- **Status**: `PASS` (compiled cleanly, 0 errors, 1 deprecation warning; runtime boot test pending)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\cerbons-api-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 52s` (0 errors, 1 deprecation warning in `NeoForgeAttachments.java`)
- Output jar: `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\CerbonsAPI-NeoForge-26.4-1.5.0+mc26.4-neoforge.jar` (242,949 bytes)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8, relative paths, 20 modified files)

## Patches applied (1.21.6 -> MC 26.4 / NeoForge 26.4)
- Replaced `ResourceLocation` -> `Identifier` across all Java files.
- `ItemRegistry`: `material.assetId().location()` -> `identifier()`.
- `INetworkHandler` / `Dispatcher`: `pos.x`/`pos.z` -> `pos.x()`/`pos.z()`; `new ChunkPos(BlockPos)` -> `ChunkPos.containing(pos)`.
- `Geometries`: `camera.getPosition()` -> `camera.position()`.
- `MathUtils`: `Mth.clamp(...)` -> `Math.clamp(...)`.
- `SoundUtils`: `level.random` -> `level.getRandom()`.
- `CerbonsAPINeoForge` / `NeoForgePlatformHelper`: `FMLLoader.getDist()` / `isProduction()` -> `FMLEnvironment.getDist()` / `isProduction()`.
- `MultiplayerGameModeMixin`: `client.cameraEntity` -> `client.getCameraEntity()`.
- `MultipartEntityInteractionC2SPacket`: `entity.interact(serverPlayer, packet.hand, entity.position())`.
- `SimpleParticle`: migrated from `TextureSheetParticle` to `SingleQuadParticle` (`getLayer()` -> `SingleQuadParticle.Layer.OPAQUE_TERRAIN`, `getLightCoords`, `extract(QuadParticleRenderState, Camera, float)`).
- `SimpleParticleProvider`: added `RandomSource` parameter to `createParticle(...)`.
- `ClientParticleBuilder`: `client.gameRenderer.mainCamera()` and `SingleQuadParticle` check for `setColor`.
- `NeoForgeMenuTypeHelper`: `openExtendedMenu` (**optimized / fixed**) now wraps `menuProvider` in a delegating `MenuProvider` overriding NeoForge 26.4's `IMenuProviderExtension#writeClientSideData(ServerPlayer, AbstractContainerMenu, RegistryFriendlyByteBuf)` to invoke `extraDataForge.accept(buffer)` instead of silently dropping extended menu data.
- Metadata: mixin `compatibilityLevel` bumped to `JAVA_25`.
