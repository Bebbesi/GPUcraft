# rpl (Ritchie's Projectile Library)

- **Upstream**: https://github.com/Wagers-of-Industrial-Warfare/RitchiesProjectileLib
- **Branch/Base**: `multiversion` (commit `ff6c278`, common + neoforge merged into standalone ModDevGradle project, 30 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `PASS` (`BUILT`, `GL_SCAN=0/0/0/0/0 GL11=0`)

## Build
- Standalone project: `port-src/rpl-nf26.4/`
- Toolchain: JDK 25, Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 5s` (`0` errors)
- Output jar: `port-26-jars/ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` (77,434 bytes)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no-BOM, LF `CR=0`, relative paths, 16 modified files)

## Patches applied (1.21.1 -> MC 26.4 / NeoForge 26.4)
- Dropped Architectury `@ExpectPlatform` in `EnvExecute` and `RPLNetwork`, delegating directly to `EnvExecuteImpl` and `RPLNetworkImpl`.
- `EnvExecuteImpl`: `FMLEnvironment.dist` -> `FMLEnvironment.getDist()`.
- Replaced `ResourceLocation` -> `Identifier`, `readResourceLocation`/`writeResourceLocation` -> `readIdentifier`/`writeIdentifier`.
- `RPLNetworkImpl`: `registrar.commonBidirectional(TYPE, STREAM_CODEC, NeoForgePacket::handle)` plus client-only `@EventBusSubscriber(value = Dist.CLIENT)` handler for `RegisterClientPayloadHandlersEvent` (`event.register(NeoForgePacket.TYPE, NeoForgePacket::handle)`); `sendToServer` sends `ServerboundCustomPayloadPacket` via `EnvExecute.executeOnClient`.
- `ChunkManager`: migrated `SavedData.Factory` to `SavedDataType<ChunkManager>` with `Codec<ChunkManager>`, `ChunkPos.unpack(long)` / `pos.x()` / `pos.z()` / `pos.pack()`, `level.getForceLoadedChunks()`, and `source.removeTicketWithRadius(...)`.
- `RPLConfigs`: `ModConfig.Type.SERVER` -> `ModConfig.Type.SYNCED`.
- `ServerEntityMixin`: `this.entity.hasImpulse = false` -> `this.entity.needsSync = false`; `getType().is(...)` -> `getType().builtInRegistryHolder().is(...)`; Wave 5 fix: retargeted `@WrapOperation` on `sendChanges` ordinals 2 & 3 from `Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V` to `Lnet/minecraft/server/level/ServerEntity$Synchronizer;sendToTrackingPlayers(Lnet/minecraft/network/protocol/Packet;)V` (`ServerEntity.Synchronizer`, `Packet<?>`), matching MC 26.4 bytecode (`ClientboundBundlePacket` + `ClientboundSetEntityMotionPacket`).
- `ProjectileBurst`: `addAdditionalSaveData(ValueOutput)` / `readAdditionalSaveData(ValueInput)` using `SubProjectile.CODEC`; `isClientSide()`.
- `ProjectileBurstCollisionContext`: implemented `getCollisionShape(...)` and `alwaysCollideWithFluid()`.
- `ProjectileBurstRenderer`: migrated to `EntityRenderer<T, SubProjectileRenderState>` with `createRenderState`, `extractRenderState`, and `submit(..., SubmitNodeCollector, CameraRenderState)`.
- `RPLClientHandlers`: `entity.lerpTo(...)` -> `entity.moveOrInterpolateTo(...)`.
- Metadata & build: `neoforge.mods.toml` (`loaderVersion = "[13,)"`, `neoforge [26.4.0,)`, `minecraft [26.4,26.5)`), `build.gradle` `processResources` (`filesMatching('META-INF/neoforge.mods.toml') { expand([version: project.version]) }` -> `version = "2.1.2+mc26.4-neoforge"`), `ritchiesprojectilelib.mixins.json` (`JAVA_25`).
