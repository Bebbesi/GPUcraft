# flux-networks (`SonarSonic/Flux-Networks`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/SonarSonic/Flux-Networks` (`1.21` branch; cloned to `_build/port-src/flux-networks`)
- **Modrinth 26.4:** HTTP 404 on slug `flux-networks`
- **Status:** `BUILT` (`FluxNetworks-26.4-8.1.0-SNAPSHOT.jar`, `482,855` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`; T3.3 duplicate `BLOCK_ENTITY_RENDERER` provider + `RegisterClientPayloadHandlersEvent` fixes applied)
- **Build tool:** MDG `2.0.150`, Gradle `9.1.0`, JDK 25 (`_build/jdk25`), `--no-daemon -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.workers.max=2`

## Port Summary
- Completed all MC 26.4 / NeoForge `26.4.0.32-beta` migrations (`ClientRegistries`, JEI, GUI screen/widget input events, crafting serializers, loot/tags, `SavedDataType`, `ModContainer.registerConfig`, `CuriosIntegration`, `EnergyHandler`/`Transaction`, `ValueInput`/`ValueOutput`).
- **T3.3 client `MappedRegistry` & payload handler fixes:**
  - `ClientRegistration.registerClientRegistries` previously passed the shared static `FluxStorageEntityRenderer.PROVIDER` across `BASIC_FLUX_STORAGE`, `HERCULEAN_FLUX_STORAGE`, and `GARGANTUAN_FLUX_STORAGE`; added `public FluxStorageEntityRenderer(BlockEntityRendererProvider.Context)` and passed distinct per-call `ctx -> new FluxStorageEntityRenderer(ctx)` providers.
  - Added `ClientRegistration.registerClientPayloads(RegisterClientPayloadHandlersEvent)` registering `Channel.Message.TYPE` -> `Channel.Message::handle` (NeoForge 26.4 3-arg `playBidirectional` leaves the client handler null).
