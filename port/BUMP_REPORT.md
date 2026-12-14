# Report mod `BUMP` — OalgoCraft MC 26.4 / NeoForge `26.4.0.32-beta` / Java 25

**Data:** 2026-12-14  
**Fonte lockfile 1.21.1 (sola lettura):** `scripts/modlist.lock.json` (571 voci, 567 con hash SHA-512)  
**Lockfile 26.4 generato:** `port/modlist.26.4.lock.json`  
**Cartella jar (git-ignored):** `C:\Users\SHC\Desktop\bebbe\_build\port-26-bump-jars\`  
**JDK:** Temurin `25.0.5.1+2-LTS` (`C:\Users\SHC\Desktop\bebbe\_build\jdk25`)  
**Server test:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server\` (`--world bump_test_world`, pulito a fine test)

## 1. Download e verifica SHA-512 da Modrinth

Query eseguita su `https://api.modrinth.com/v2/version_files/update` con `loaders: ["neoforge"]`, `game_versions: ["26.4"]`, `algorithm: "sha512"`:

- **Mod trovati per NeoForge 26.4:** **108** (**+4** rispetto ai 104 di `documentation/PORT_26_4.md`)
- **Nuovi mod `BUMP` (tutti client-only):**
  - `immediatelyfast` (`ImmediatelyFast-NeoForge-1.18.0+26.4.jar`)
  - `reeses-sodium-options` (`reeses-sodium-options-neoforge-2.2.9+mc26.4.jar`)
  - `sodium` (`sodium-neoforge-0.9.4+mc26.4.jar`)
  - `sodium-extra` (`sodium-extra-neoforge-0.9.9+mc26.4.jar`)
- **Download/verifica SHA-512:** **108 / 108 OK**, **0 errori**
- **Suddivisione lato:** **85** server-side (`required` / `optional` / `unknown`), **23** client-only (`server_side: "unsupported"`)

Client-only (23, esclusi dal boot test dedicato):
`3dskinlayers`, `ambientsounds`, `athena-ctm`, `badoptimizations`, `chat-heads`, `controlling`, `crash-assistant`, `default-options`, `durability-tooltip`, `dynamic-fps`, `entity-model-features`, `entityculling`, `entitytexturefeatures`, `fusion-connected-textures`, `immediatelyfast`, `moreculling`, `mouse-tweaks`, `not-enough-animations`, `particle-core`, `reeses-sodium-options`, `searchables`, `sodium`, `sodium-extra`.

## 2. Scan bytecode OpenGL / GLFW / `RenderSystem` (108 jar)

> **Nota:** `scripts/scan_gl_calls.py` **non esiste** nel repository (`port-26/scripts/` e checkout principale). È stata eseguita una scansione bytecode Python equivalente sul constant pool di tutti i file `.class` (inclusi jar annidati in `META-INF/jars/`).

### Riferimenti OpenGL diretti (`org/lwjgl/opengl/*`, `org/lwjgl/opengles/*`, `GlStateManager*`, `blaze3d/opengl/*`): **4 / 108 jar**

| Jar | Chiamate | Distinte | Dettaglio |
|---|---:|---:|---|
| `ResourcefulLib-7.0.0.jar` | 1 | 1 | `org/lwjgl/opengl/GL11.glGetString` (1) |
| `sodium-neoforge-0.9.4+mc26.4.jar` | 3 | 3 | `GL11C.glGetString` (1), `GL.getCapabilities` (1), `GL32C.glEnable` (1) |
| `xaerominimap-neoforge-26.4-26.6.5.jar` | 8 | 6 | `GL15.glMapBuffer` (2), `glDeleteBuffers` (2), `glGenBuffers` (1), `glBindBuffer` (1), `glBufferData` (1), `glUnmapBuffer` (1) |
| `xaeroworldmap-neoforge-26.4-1.47.6.jar` | 1 | 1 | `org/lwjgl/opengl/GL15.glBindBuffer` (1) |

### Riferimenti GLFW diretti (`org/lwjgl/glfw/*`): **0 / 108 jar**

### Riferimenti solo `com/mojang/blaze3d/systems/RenderSystem` (astrazione Blaze3D, non OpenGL diretto): **16 jar**

`BuildingWands_3.3.5_release_neoforge_26.4.jar` (1), `CreativeCore_NEOFORGE_v2.14.26_mc26.4.jar` (2), `ImmediatelyFast-NeoForge-1.18.0+26.4.jar` (16), `azurelib-neo-26.4-4.1.12.jar` (7), `balm-neoforge-26.4-26.4.0.3.jar` (6), `chat_heads-1.3.4-neoforge-26.4.jar` (2), `chunkloaders-1.2.9-neoforge-mc26.4.jar` (1), `cloth-config-neoforge-26.4.173.jar` (1), `entity_texture_features-7.2.9-26.4-neoforge.jar` (8), `fusion-1.3.17-neoforge-mc26.4.jar` (1), `geckolib-neoforge-26.4-5.6-alpha-1.jar` (7), `guideme-26.4.1-alpha.jar` (35), `sodium-extra-neoforge-0.9.9+mc26.4.jar` (6), `supermartijn642corelib-1.1.28-neoforge-mc26.4.jar` (5), `toms_storage-26.4-2.13.0.jar` (1), `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar` (2).

*(Anche `xaerominimap` ha 30 ref e `xaeroworldmap` 29 ref `RenderSystem`, già elencati tra gli hit GL diretti sopra.)*

## 3. Boot test server dedicato (Java 25, NeoForge `26.4.0.32-beta`)

Insieme iniziale testato: **92 jar** (85 `BUMP` server-side + 7 portati da `_build/port-26-jars/`: `Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, `noisium`, `oalgocraft-core`, `torchmaster`).

### Risultato verde (tentativo 13)

- **Stato:** **PASS** — `Done (9.377s)! For help, type "help"` (**exit code 0**, **54.3s** totali)
- **Mod attivi:** **74 / 92 jar** (69 `BUMP` server-side + 5 portati: `Mekanism*` ×4, `noisium`), inclusi `lithium`, `TerraBlender`, `BiomesOPlenty`, `Curios`, `JEI`, `Jade`, `Lootr`, `Waystones`, `Xaero*`, `Tom's Storage`, `Spark`, `MoogsStructureLib`, `mes`, `mvs`, `structure_layout_optimizer`.
- **Risultato intermedio tentativo 11:** **PASS** — `Done (7.020s)!` (**71 jar**, senza `Moogs*` / `structure_layout_optimizer` / `formations*` / `dungeons-and-taverns*` / `trek`).

### Mod isolati / in quarantena (18 / 92 jar)

#### A. Dipendenza mancante (1)
- `just-hammers-neoforge-26.4.0.1.jar` — richiede `nanitelibrary` (any), non presente nei `BUMP`.

#### B. Incompatibilità di metadati/API nei jar portati (2)
- `oalgocraft-core-1.0.0-mc26.4.jar` — richiede `curios` `[18.0,)`, ma la build 26.4 su Modrinth è `18.0.0-beta.2+26.4` (pre-release < `18.0.0` secondo Maven version range). Fix: allargare il range a `[18.0.0-beta,)`.
- `torchmaster-neoforge-26.4-26.4.0-port.jar` — crash al caricamento datapack/comandi: `UnsupportedOperationException: Unsupported predicate: CommandTorchmaster$$Lambda, use PermissionProviderCheck instead`.

#### C. `NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory` su NeoForge `26.4.0.32-beta` (5)
- `rechiseled-1.3.0-neoforge-mc26.4.jar` (via `supermartijn642corelib-1.1.28` `BaseContainerType.<init>`)
- `simplemagnets-1.1.12.2-neoforge-mc26.4.jar` (idem)
- `trashcans-1.1.2-neoforge-mc26.4.jar` (idem)
- `itemcollectors-1.1.12-neoforge-mc26.4.jar` (idem)
- `BuildingWands_3.3.5_release_neoforge_26.4.jar` (`NeoforgeEntrypoint` in `RegisterEvent`)

*(Nota statica: anche `ResourcefulLib-7.0.0.jar`, `gravestone-neoforge-1.0.42+26.4.jar` e `supermartijn642corelib-1.1.28-neoforge-mc26.4.jar` contengono riferimenti a `IContainerFactory` nel bytecode, ma non li hanno eseguiti durante il boot dedicato.)*

#### D. Deadlock in worldgen su `Selecting global world spawn...` (10)
Con `jstack` (tentativo 9) il `Server thread` resta bloccato in `ServerChunkCache.getChunkBlocking` → `PlayerSpawnFinder.getSpawnPosInChunk`, con tutti i `Worker-Main-*` inattivi perché un worker lancia:
`java.lang.IllegalStateException: Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences(ChunkGenerator.java:588)` (con mixin di `terrablender`).

Gruppi che riproducono il timeout separatamente:
- `formations-1.0.4-neoforge-mc26.4.jar`, `formationsoverworld-1.0.5c-mc1.21+.jar`, `formationsnether-1.0.5b-mc1.21+.jar` (tentativo 12: timeout 90s su `createReferences`)
- `dungeons-and-taverns-6.2.0.jar`, `dungeons-and-taverns-ancient-city-overhaul-4.1.jar`, `dungeons-and-taverns-ocean-monument-overhaul-2.3.jar`, `dungeons-and-taverns-pillager-outpost-overhaul-3.4.2.jar`, `dungeons-and-taverns-stronghold-overhaul-3.1.jar`, `dungeons-and-taverns-woodland-mansion-overhaul-2.2.1.jar`, `trek-B0.6.2.2.jar` (tentativo 14: timeout 120s su `Selecting global world spawn...`)

### Avvisi secondari osservati (non bloccanti)
- `io.netty.channel.epoll.Native` / `kqueue.Native`: `Log4j` debug stacktrace innocuo su Windows (fallback automatico a NIO).
- `MoogsStructuresCommon`: avvisa che `mes` e `mvs` spediscono dati in formato pre-26.3 convertiti al volo.
- Un mixin opzionale di `create` (`SchematicPrinter`) logga warning e viene saltato.

## 4. Stato finale pulizia e file toccati

- `_build/port-26-bump-jars/`: **108 jar** verificati (git-ignored).
- `_build/port-26-runtime/server/mods/`: svuotata (0 jar).
- `_build/port-26-runtime/server/bump_test_world/`: rimossa.
- Nessun file 1.21.1 modificato, nessun jar committato, nessun `git push`.
