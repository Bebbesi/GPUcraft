# rpl (Ritchie's Projectile Library)

- **Upstream**: https://github.com/Wagers-of-Industrial-Warfare/RitchiesProjectileLib
- **Branch/Base**: `multiversion` (commit `ff6c278`, common + neoforge merged into standalone ModDevGradle project, 30 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `PASS` (compiled cleanly, 0 errors; runtime boot test pending)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\rpl-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 32s` (0 errors, deprecation note only)
- Output jar: `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` (76,270 bytes)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8, relative paths, 16 modified files)

## Patches applied (1.21.1 -> MC 26.4 / NeoForge 26.4)
- Dropped Architectury `@ExpectPlatform` in `EnvExecute` and `RPLNetwork`, delegating directly to `EnvExecuteImpl` and `RPLNetworkImpl`.
- `EnvExecuteImpl`: `FMLEnvironment.dist` -> `FMLEnvironment.getDist()`.
- Replaced `ResourceLocation` -> `Identifier`, `readResourceLocation`/`writeResourceLocation` -> `readIdentifier`/`writeIdentifier`.
- `RPLNetworkImpl`: `registrar.commonBidirectional(TYPE, STREAM_CODEC, NeoForgePacket::handle)` (no `DirectionalPayloadHandler`); `sendToServer` sends `ServerboundCustomPayloadPacket` via `EnvExecute.executeOnClient`.
- `ChunkManager`: migrated `SavedData.Factory` to `SavedDataType<ChunkManager>` with `Codec<ChunkManager>`, `ChunkPos.unpack(long)` / `pos.x()` / `pos.z()` / `pos.pack()`, `level.getForceLoadedChunks()`, and `source.removeTicketWithRadius(...)`.
- `RPLConfigs`: `ModConfig.Type.SERVER` -> `ModConfig.Type.SYNCED`.
- `ServerEntityMixin`: `this.entity.hasImpulse = false` -> `this.entity.needsSync = false`; `getType().is(...)` -> `getType().builtInRegistryHolder().is(...)`; Wave 5 fix: retargeted `@WrapOperation` on `sendChanges` ordinals 2 & 3 from `Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V` to `Lnet/minecraft/server/level/ServerEntity$Synchronizer;sendToTrackingPlayers(Lnet/minecraft/network/protocol/Packet;)V` (`ServerEntity.Synchronizer`, `Packet<?>`), matching MC 26.4 bytecode (`ClientboundBundlePacket` + `ClientboundSetEntityMotionPacket`).
- `ProjectileBurst`: `addAdditionalSaveData(ValueOutput)` / `readAdditionalSaveData(ValueInput)` using `SubProjectile.CODEC`; `isClientSide()`.
- `ProjectileBurstCollisionContext`: implemented `getCollisionShape(...)` and `alwaysCollideWithFluid()`.
- `ProjectileBurstRenderer`: migrated to `EntityRenderer<T, SubProjectileRenderState>` with `createRenderState`, `extractRenderState`, and `submit(..., SubmitNodeCollector, CameraRenderState)`.
- `RPLClientHandlers`: `entity.lerpTo(...)` -> `entity.moveOrInterpolateTo(...)`.
- Metadata: `neoforge.mods.toml` (`loaderVersion = "[13,)"`, `neoforge [26.4.0,)`, `minecraft [26.4,26.5)`), `ritchiesprojectilelib.mixins.json` (`JAVA_25`).
