# Wave 8 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 10 Suites + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w8-jdk26" -World w8_bundle_world -MaxMemGB 6 -Port 25578`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w8-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati tra suite e jar singoli):** **112 jar** (**133 `modId` unici** verificati via `stage_w8.py` su `META-INF/neoforge.mods.toml`):
  - **10** suite merged da `_build/port-26-merged/`: `Mekanism-Suite-26.4.jar`, `AE2-Suite-26.4.jar` (ricompilata con `ae2wtlib` fixato), `Darkhax-Suite-26.4.jar`, `FTB-Core-Suite-26.4.jar`, `Fuzs-Suite-26.4.jar` (6 mod), `Compass-Suite-26.4.jar` (ricompilata), `Puffish-Suite-26.4.jar`, `Sophisticated-Suite-26.4.jar` (3 mod), `Moogs-Suite-26.4.jar`, `Xaero-Suite-26.4.jar`
  - **29** jar server-compatible da `_build/port-26-jars/` non inclusi nelle suite (`oalgocraft-core`, `torchmaster`, `noisium`, `almostunified`, `hapi`, `rhino`, `justenoughbreeding`, `armoroftheages`, `charmofundying`, `player-animation-lib`, `Aquaculture`, `immersive_aircraft`, `battle-towers`, `alternate_current`, `modular-routers`, `carryon`, `Powah`, `StorageDrawers`, `SimpleBackups-26.4.1.jar`, `immersive_optimization`, `repurposed_structures`, `immersive_armors`, `immersive_machinery`, `AI-Improvements`, `getittogetherdrops`, `CerbonsAPI`, `Atlas-Lib`, `ritchiesprojectilelib`, `appleskin`)
  - **10** jar server-side da `_build/port-26-extra-bump/`: `baguettelib`, `deuf`, `easy_mob_farm`, `forgeendertech`, `lios_seafaring_dungeons`, `lmft`, `redirected`, `servercore`, `skinrestorer`, `txnilib` (esclusi `pipez` ed `easy-villagers` per `IContainerFactory` su `.32-beta`)
  - **63** jar `BUMP` server-side funzionanti da `_build/port-26-bump-jars/` (saltati i 23 client-only, i 16 non funzionanti da `port/BUMP_REPORT.md` e i 6 già contenuti in `Moogs-Suite`/`Xaero-Suite`/`Darkhax-Suite`)
- **Set verde finale (`PASS`, `rc=0`):** **106 jar** (**9 / 10** suite merged attive, **+5 jar** rispetto ai 101 di Wave 7!):
  - **Suite verdi (9):** `Mekanism-Suite`, **`AE2-Suite`** (incl. `ae2wtlib` fixato!), `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, **`Compass-Suite`**, `Puffish-Suite`, `Moogs-Suite`, `Xaero-Suite`
  - **Suite quarantenata (1):** `Sophisticated-Suite-26.4.jar` (`BackpackPlayerArgumentType` chiama `StringArgumentType.string()`, rifiutato da `SerializableArgument.castOrThrow` in MC 26.4)
  - **Nuovi jar W8 verificati verdi:** `AE2-Suite` (`ae2wtlib`), `Compass-Suite`, `carryon`, `immersive_aircraft`, `SimpleBackups`, `immersive_armors`, `immersive_machinery`, `CerbonsAPI`, `Atlas-Lib`, `AI-Improvements`, `getittogetherdrops`, `ritchiesprojectilelib`, `appleskin`
- **AOT Cache JDK 26 (`w8_jdk26.aot`, `194,314,240` byte / `185.3 MB`):**
  - Training pulito con `rc=0` in `79.774 s` totali (nessun troncamento allo shutdown!)
  - **No AOT (fresh world, Attempt 6):** Wall-to-`Done` **`48.010 s`**, MC `Done` **`6.518 s`**, RSS/Private **`4547.2 / 4867.7 MB`**
  - **AOT Run (existing world):** Wall-to-`Done` **`39.282 s`** (**-8.73 s / -18.2%**), MC `Done` **`0.885 s`**, Total Wall **`46.193 s`**, RSS/Private **`4511.7 / 4845.0 MB`** (**-35.5 / -22.7 MB**)
  - *Nota onesta di metodologia:* `w8_attempt6` ha creato `w8_bundle_world` da zero (`mc=6.518s`), mentre `w8_aot_train` (`mc=2.046s`) e `w8_aot_run` (`mc=0.885s`) hanno caricato lo stesso mondo già generato; la differenza di ~7.5s pre-`Done` riflette l'effetto combinato di AOT cache e cache filesystem a caldo.

---

## 2. Sequenza tentativi di isolamento (112 → 106 jar)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 112 | FAIL (`rc=0`) | `38.213s` | `RegistryDataLoader`: `Aquaculture-26.4-2.10.2.jar` (`aquaculture:box/neptunes_bounty_junk`: `{"min":6,"max":13}` senza `type` + ricette unbound) e `battle-towers-1.3.0+26.4-neoforge.jar` (`battle_towers:treasure` `{"min":5,"max":7}` senza `type` + `battle_towers:baller_test` `all_of` senza `type`). Quarantenati entrambi. |
| 2 | 110 | FAIL (`rc=0`) | `36.856s` | Command registration: `UnsupportedOperationException: Invalid argument type: string()` in `SerializableArgument.castOrThrow`. Scan bytecode `javap -c`: `Sophisticated-Suite-26.4.jar` (`BackpackPlayerArgumentType` → `StringArgumentType.string()`). Quarantenata `Sophisticated-Suite-26.4.jar`. |
| 3 | 109 | FAIL (`rc=0`) | `38.816s` | Command registration: `UnsupportedOperationException: Invalid argument type: com.mojang.brigadier.arguments.BoolArgumentType`. Scan bytecode: `immersive_optimization-neoforge-26.4-0.0.0-SNAPSHOT.jar` (`Commands.class`). Quarantenata. |
| 4 | 108 | FAIL (`rc=0`) | `38.183s` | Command registration: `UnsupportedOperationException: Invalid argument type: string()`. Unico jar nuovo residuo con `StringArgumentType`: `alternate_current-mc26.4-1.9.0.jar` (`AlternateCurrentCommand` → `StringArgumentType.word()`). Quarantenata. |
| 5 | 107 | TIMEOUT | `180.305s` | Deadlock worldgen su `Selecting global world spawn...`: `IllegalStateException: Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences(ChunkGenerator.java:588)` con `repurposed_structures-common.mixins.json:level.WorldGenRegionMixin`. Quarantenata `repurposed_structures-7.8.5+26.4-neoforge.jar` e resettato `w8_bundle_world`. |
| **6** | **106** | **PASS (`rc=0`)** | **`Done (6.518s)!` (wall `48.010s`)** | Boot completo in solitaria, tutti i comandi verificati e `stop` pulito! |

---

## 3. Benchmark runtime & AOT Cache (106 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 6 (no AOT, fresh world) | `0` | `48.010` | `6.518` | `54.797` | `4547.2` | `4553.8` | `4867.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `59.427` | `2.046` | `79.774` | `4607.7` | `4658.7` | `4863.0` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`39.282`** | **`0.885`** | **`46.193`** | **`4511.7`** | **`4569.7`** | **`4845.0`** |

- **Archivio AOT generato:** `w8_jdk26.aot` = **`194,314,240` byte (`185.3 MB`)** (assemblato direttamente dallo shutdown di `w8_aot_train`, `rc=0`).

### Comandi verificati (sia in Attempt 6 sia in AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w8_aot_run.log`)
- `Found 2 early service jars (out of 173) in 40ms`
- `Loaded 7739 advancements` (vs `7646` in Wave 7: **+93 advancement**)
- `Loaded 'Mekanism: Additions' / 'Mekanism: Generators' / 'Mekanism: Tools' module.`
- `Loaded plugins: almostunified:neoforge, almostunified:common`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[puffish_skills] Mod configuration loaded successfully!`
- `xaeroworldmap` & `xaerominimap`: `Registered synced player tracker system: ftb_teams`
- `[Mob Capture Card Resource Manager] Loaded 61 mob capture card definitions.` + `Loaded mob_farm_bonus.cfg with 144 bonus drop entries.`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`
- Version checker confermato su `ae2wtlib` (`260.0.0-SNAPSHOT`), caricati `carryon 2.12.2`, `immersive_aircraft 26.4-SNAPSHOT`, `immersive_armors 1.8.3+26.3`, `immersive_machinery 26.4-SNAPSHOT`, `simplebackups 26.4.1`, `naturescompass 26.4-3.3.0-neoforge`, `cerbons_api 1.5.0+mc26.4-neoforge`, `atlaslib 26.4-1.1.14`, `aiimprovements 0.5.5`, `getittogetherdrops 1.4`, `ritchiesprojectilelib 2.1.2+mc26.4-neoforge`, `appleskin 3.0.10+mc26.4`.

---

## 4. Jar quarantenati in Wave 8 (6 / 112) e follow-up

1. `Aquaculture-26.4-2.10.2.jar` — datapack `aquaculture:box/neptunes_bounty_junk` (`{"min":6,"max":13}` senza `type`) + 8 ricette unbound (`*_fish_mount`, `neptinium_ingot_blasting`, `red_mushroom_from_fish`).
2. `battle-towers-1.3.0+26.4-neoforge.jar` — datapack `battle_towers:treasure` (`{"min":5,"max":7}` senza `type`) + `battle_towers:baller_test` (`all_of` senza `type`).
3. `Sophisticated-Suite-26.4.jar` — `BackpackPlayerArgumentType` chiama `StringArgumentType.string()`, non supportato da `SerializableArgument.castOrThrow` in MC 26.4 (`sophisticatedcore` e `sophisticatedstorage` testabili separatamente se si fixasse o escludesse `BackpackPlayerArgumentType`).
4. `immersive_optimization-neoforge-26.4-0.0.0-SNAPSHOT.jar` — `Commands.class` registra `BoolArgumentType` non valido per `SerializableArgument.castOrThrow`.
5. `alternate_current-mc26.4-1.9.0.jar` — `AlternateCurrentCommand` registra `StringArgumentType.word()` non valido per `SerializableArgument.castOrThrow`.
6. `repurposed_structures-7.8.5+26.4-neoforge.jar` — deadlock worldgen `Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences` (stessa classe di bug di `formations*` e `dungeons-and-taverns*`).

### Warning non bloccanti
- `[oalgocraft] 117 items in 2 namespaces fall back to fallback_age=16: easy_mob_farm=65, modularrouters=52`.
- `armoroftheages`: 1 `ERROR` noto su `neoforge:loot_modifiers/global_loot_modifiers.json` (`No key type`).
- `Compass-Suite-26.4.jar`: warning mixin opzionale `Error loading class: com/chaosthedude/explorerscompass/items/ExplorersCompassItem` (assente dal runtime caricato, non bloccante; `naturescompass` caricato regolarmente).
- `io.netty.channel.epoll.Native` / `kqueue.Native`: fallback automatico a NIO su Windows.

---

## 5. Pulizia finale
- `_build/port-26-runtime/server-w8-jdk26/` rimossa integralmente (incl. `mods/`, `w8_bundle_world/`, `config/`, `w8_jdk26.aot` e giunzione `libraries` smontata in sicurezza).
- `_build/port-26-runtime/server/` non toccata.
- Nessun processo Java rimasto attivo tra quelli avviati dal test.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
