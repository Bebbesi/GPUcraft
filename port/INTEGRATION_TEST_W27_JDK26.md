# Wave 27 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (13.64 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (orchestrato da `run_w27_bench.py`)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-seed=2026`, `level-name=w27_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (168 → 167 → 167b → 166 → 165 e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **168 jar** (**235 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), `EnderIO-Suite-26.4.jar` esclusa, `bettercombat` in quarantena (richiede `player_animation_library`).
- **Jar nuovi / aggiornati testati in Wave 27:**
  - `kubejs-neoforge-26.4-8.0.6.jar` (`2,210,976` B) + `rhino-2101.2.8-local.1797283071.jar` (`981,795` B) — **PROMOSSE A VERDE (`PASS`)!** `KubeJSCommands` / `PermissionProviderCheck` / `SuggestionProviders.serverOnly` superati al 100%.
  - `refinedstorage-neoforge-3.2.1-26.4.jar` (`4,510,992` B) — **PROMOSSA A VERDE (`PASS`)!** Tutti i 111 advancement JSON e il tag `#refinedstorage:controller` passano `RegistryDataLoader`.
  - `AE2-Suite-26.4.jar` (**9 mod**, incl. `ae2netanalyser`!) — **PROMOSSA A VERDE (`PASS`)!** Il fix `AEAnalyserClient` (`Dist.CLIENT`) risolve completamente `NoClassDefFoundError: ClientRegistries` su server dedicato. **Nota trasparente:** su `drake666` è stato applicato un patch da 1 riga a `data/ae2netanalyser/advancement/recipes/misc/analyser.json` (`"recipe"` → `"recipes": [...]`) lasciando intatto il jar nel repo (backup originale in `C:\oalgocraft-boot\quarantine_w27\AE2-Suite-26.4-unpatched-ae2netanalyser-adv.jar`, `25,930,441` B).
  - `tectonic-3.0.1-neoforge-26.4.jar` (`279,664` B) — `WorldCarverMixin` risolto; nuovo residuo in `AddPackFindersEvent`: `NoSuchElementException` in `TectonicNeoforge.registerEnabledPacks(TectonicNeoforge.java:55)`.
  - `ftb-quests-neoforge-2604.0.10.jar` (`1,693,173` B) — mismatch versione con `oalgocraft` **risolto** (`2604.0.10`); nuovo residuo in `Commands.<init>`: 4 classi usano ancora `com.mojang.brigadier.arguments.BoolArgumentType` (`BlockRewardsCommand`, `EditModeCommand`, `LockedCommand`, `PauseProgressionCommand`).
  - `Yungs-Suite-26.4.jar` (`6,495,971` B, 12 mod) — `EndIslandCommand` (`BoolArgumentType`) **risolto**; supera `FMLLoader`, `RegisterEvent`, `RegistryDataLoader` e `Commands.<init>`. Nuovo residuo durante chunk gen (`Worker-Main-*`): `yungsapi.mixins.json:accessor.NoiseChunkAccessor` non trova `cellHeight:I` in `net.minecraft.world.level.levelgen.NoiseChunk` (causando deadlock/timeout a `240s`).
- **Set verde finale (`PASS`, `rc=0`):** **165 / 168 jar** (**221 `modId` unici** + 2 library jar, `0` duplicati), **17 / 18 master suite attive** (**+3 jar, +4 `modId` unici** vs Wave 26 `162` jar / `217` `modId`!).
  - **Suite verdi (17 / 18):** `Titanium-Suite` (3), `Mystical-Suite` (2), **`AE2-Suite` (9 mod, incl. `ae2netanalyser`!)**, `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
  - **Quarantenati:**
    - `C:\oalgocraft-boot\quarantine_w25\` (1 jar): `Yungs-Suite-26.4.jar` (vecchia build W25).
    - `C:\oalgocraft-boot\quarantine_w26\` (7 jar): backup precedenti (`AE2-Suite-26.4-9mod-with-ae2netanalyser.jar`, `bettercombat-neoforge-3.2.2+26.4.jar`, `ftb-quests-neoforge-26.4.0.10.jar`, `kubejs-neoforge-26.4-8.0.6.jar`, `refinedstorage-neoforge-3.2.1-26.4.jar`, `rhino-2101.2.8-local.1797283071.jar`, `tectonic-3.0.1-neoforge-26.4.jar`).
    - `C:\oalgocraft-boot\quarantine_w27\` (4 file): `AE2-Suite-26.4-unpatched-ae2netanalyser-adv.jar` (backup pre-patch 1 riga JSON), `ftb-quests-neoforge-2604.0.10.jar`, `tectonic-3.0.1-neoforge-26.4.jar`, `Yungs-Suite-26.4.jar` (build W27).
- **Contenuti verificati:**
  - `Loaded 12197 advancements` (**`+112`** vs W26 `12085`!)
  - `Gathered 135 compression chains, with 12 overrides` (== W26 `135`)
  - `Found 2 early service jars (out of 232) in 15ms` (vs W26 `229`)
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `165` jar, `17/18` suite):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`64.623 s`**, MC `Done` **`3.733 s`**, Total Wall **`67.391 s`**, RSS/Peak/Private @`Done` **`3246.6 / 4073.8 / 3305.0 MB`**, Max Private **`4389.7 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`64.106 s`**, MC `Done` **`1.130 s`**, Total Wall **`81.686 s`**, RSS/Peak/Private @`Done` **`3121.2 / 3350.1 / 3183.4 MB`**, Max Private **`3547.6 MB`**
  - **Warm AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`56.780 s`** (**`-7.843 s` / `-12.1%`** vs Cold, **`-7.326 s` / `-11.4%`** vs AOT Train), MC `Done` **`0.622 s`** (**`-83.3%`** vs Cold), Total Wall **`59.517 s`**, RSS/Peak/Private @`Done` **`3285.6 / 4104.3 / 3345.8 MB`**, Max Private **`4413.7 MB`**
  - **Archivio AOT generato:** `w27_jdk26.aot` = **`246,546,432` byte (`235.1 MB`)** (vs `237,633,536` B in W26).

---

## 2. Sequenza tentativi di isolamento (168 → 165 jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w27_drake_168_cold`) | 168 | FAIL (`rc=1`) | `28.813s` | **`tectonic`**: `AddPackFindersEvent` → `java.util.NoSuchElementException: No value present` at `TectonicNeoforge.registerEnabledPacks(TectonicNeoforge.java:55)`. Quarantenato `tectonic`. |
| 2 (`w27_drake_167_cold`) | 167 | FAIL (`rc=1`) | `46.915s` | **`ae2netanalyser`** (in `AE2-Suite-26.4.jar`): `RegistryDataLoader` — `ae2netanalyser:recipes/misc/analyser` usa `"recipe"` invece di `"recipes"`. Applicato patch 1 riga JSON solo su `drake666` (backup originale in `quarantine_w27\`). |
| 3 (`w27_drake_167_cold` b) | 167 | FAIL (`rc=1`) | `46.316s` | **`RegistryDataLoader` 100% PASS!** **`ftb-quests`**: `Commands.<init>` → `UnsupportedOperationException: Invalid argument type: BoolArgumentType` (4 classi: `BlockRewardsCommand`, `EditModeCommand`, `LockedCommand`, `PauseProgressionCommand`). Verificato `0` hit negli altri 5 jar nuovi. `oalgocraft` dichiara `ftbquests` come `optional`. Quarantenato `ftb-quests`. |
| 4 (`w27_drake_166_cold`) | 166 | TIMEOUT (`rc=1`) | `240.024s` | **`Commands.<init>` 100% PASS!** In chunk gen (`Worker-Main-*`): **`yungsapi`** (`Yungs-Suite-26.4.jar`) — `InvalidAccessorException: No candidates were found matching cellHeight:I in net/minecraft/world/level/levelgen/NoiseChunk` (`yungsapi.mixins.json:accessor.NoiseChunkAccessor`). Quarantenato `Yungs-Suite`. |
| **5 (`w27_drake_165_cold`)** | **165** | **PASS (`rc=0`)** | **`Done (3.733s)!` (wall `64.623s`)** | **Boot completo con 165 jar (`17/18` suite, `221` `modId` unici, `kubejs` + `rhino` + `refinedstorage` + `AE2-Suite` 9-mod VERDI, `level-seed=2026`), 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 165 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w27_drake_165_cold` | `0` | `64.623` | `3.733` | `67.391` | `3246.6` | `4073.8` | `3305.0` | `4389.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w27_drake_165_aot_train` | `0` | `64.106` | `1.130` | `81.686` | `3121.2` | `3350.1` | `3183.4` | `3547.6` |
| **Warm AOT Run (`-XX:AOTCache`, warm)** | **`w27_drake_165_aot_run`** | **`0`** | **`56.780`** | **`0.622`** | **`59.517`** | **`3285.6`** | **`4104.3`** | **`3345.8`** | **`4413.7`** |

- **Archivio AOT generato:** `w27_jdk26.aot` = **`246,546,432` byte (`235.1 MB`)** (vs `237,633,536` B in W26).

### Comandi verificati (Cold, AOT Train e Warm AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w27_drake_165_aot_run.out.log`)
- `Found 2 early service jars (out of 232) in 15ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `Scanning classes for titanium`
- `Scanning classes for industrialforegoing`
- `Scanning classes for functionalstorage`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 12197 advancements`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] 388 items in 10 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, ae2netanalyser=2, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `Done (0.622s)! For help, type "help"`
- `Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.`

---

## 4. Fix residui emersi in Wave 27 (per portare a 168/168, **18/18 suite**)

1. **`ae2networkanalyzer` (1 riga JSON!):** aggiornare `data/ae2netanalyser/advancement/recipes/misc/analyser.json` da `"recipe": "ae2netanalyser:analyser"` a `"recipes": ["ae2netanalyser:analyser"]` nel sorgente e re-mergere `AE2-Suite-26.4.jar`. (Il codice Java `AEAnalyserClient` è già 100% verde!)
2. **`ftb-quests-nf26.4` (4 classi command):** sostituire `BoolArgumentType` con `BooleanArgument` in `BlockRewardsCommand`, `EditModeCommand`, `LockedCommand`, `PauseProgressionCommand`. (Versione `2604.0.10` già 100% verde!)
3. **`tectonic` (1 riga):** in `TectonicNeoforge.registerEnabledPacks(TectonicNeoforge.java:55)`, gestire l'`Optional` vuoto invece di chiamare `.orElseThrow()` in `AddPackFindersEvent`.
4. **`yungs-api` (`Yungs-Suite-26.4.jar`, 1 mixin accessor):** aggiornare `yungsapi.mixins.json:accessor.NoiseChunkAccessor` perché il campo `cellHeight:I` non esiste più con quel nome in MC 26.4 `NoiseChunk`. (Tutto il resto della suite 12-mod — incl. `EndIslandCommand` — passa `FMLLoader`, `RegisterEvent`, `RegistryDataLoader` e `Commands.<init>`!)

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0`, `LOCK_EXISTS=False` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
