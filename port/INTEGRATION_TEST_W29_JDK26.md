# Wave 29 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (12.77 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (orchestrato da `run_w29_bench.py`)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-seed=2026`, `level-name=w29_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (`178 → 176 → 175 → 174 → 173 → 172 → 169 → 168` e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **MILESTONE `18 / 18` MASTER SUITES VERDI MANTENUTO + `Mekanism-Suite` 8-mod, `ftb-quests` e `Immersive-Vehicles` PROMOSSI A VERDE (`PASS`, `rc=0`)!**
  - **`Mekanism-Suite-26.4.jar` (8/8 mod, incl. `mekanism_unleashed` + `mekagenjei`)** — **PROMOSSA A VERDE (`PASS`)!** Nessun errore `MixinDigiMiner`. Backup 6-mod preservato in `C:\oalgocraft-boot\quarantine_w29\Mekanism-Suite-26.4-6mod-baseline.jar`.
  - **`ftb-quests-neoforge-2604.0.10.jar` (`ftbquests`)** — **PROMOSSA A VERDE (`PASS`)!** Tutti i 13 fix `.requires(...)` superano `Commands.<init>` senza errori.
  - **`Immersive-Vehicles-26.4-24.0.0.jar` (`mts`)** — **PROMOSSA A VERDE (`PASS`)!** Tutti i 47 fix `data/mts/**/*.json` superano `RegistryDataLoader` (`+22` advancements, `+27` item in fallback age 16).
- **Set iniziale staged (166 baseline + 13 W28/29 jar, `Mekanism-Suite` sostituito):** **178 jar** (`246` `modId` unici letti + `1` errore TOML su `FarmersDelight`, `0` duplicati `modId`, `2` library jar senza `[[mods]]`), `EnderIO-Suite` esclusa.
- **Set verde finale (`PASS`, `rc=0`):** **168 / 178 jar** (**237 `modId` unici** + 2 library jar, `0` duplicati, `ERRORS=0`), **`18 / 18` master suite attive** (**`+2` jar, `+4` `modId` unici** vs Wave 28 `166` jar / `233` `modId`!).
  - **Suite verdi (`18 / 18`):** `Titanium-Suite` (3), `Mystical-Suite` (2), `AE2-Suite` (9, incl. `ae2netanalyser` sorgente), `Macaws-Suite` (11), `Iceberg-Suite` (6), **`Mekanism-Suite` (8/8 mod!)**, `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2), `Yungs-Suite` (12).
- **Contenuti verificati (`w29_drake_168_aot_run.out.log`):**
  - `Loaded 12229 advancements` (**`+22`** vs W28 `12207`!)
  - `Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.` (== W28 `135`)
  - `Found 2 early service jars (out of 235) in 19ms` (vs W28 `233` in `22ms`)
  - 4/4 comandi OK (`oalgocraft age get`, `list`, `torchmaster torchdump`, `stop`, `rc=0`)
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `168` jar, `18/18` suite):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`66.297 s`**, MC `Done` **`4.912 s`**, Total Wall **`69.127 s`**, RSS/Peak/Private @`Done` **`3396.2 / 4092.4 / 3461.9 MB`**, Max Private **`4418.7 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm):** Wall-to-`Done` **`65.128 s`**, MC `Done` **`1.066 s`**, Total Wall **`82.414 s`**, RSS/Peak/Private @`Done` **`3356.3 / 4365.0 / 3397.5 MB`**, Max Private **`4431.0 MB`**
  - **Warm AOT Run (`-XX:AOTCache`, warm):** Wall-to-`Done` **`61.328 s`** (**`-4.969 s` / `-7.5%`** vs Cold, **`-3.800 s` / `-5.8%`** vs AOT Train), MC `Done` **`0.836 s`** (**`-83.0%`** vs Cold!), Total Wall **`64.009 s`**, RSS/Peak/Private @`Done` **`3574.7 / 4685.7 / 3796.2 MB`**, Max Private **`4952.5 MB`**
  - **Archivio AOT generato:** `w29_jdk26.aot` = **`251,265,024` byte (`239.6 MB`)** (vs `248,709,120` B / `237.2 MB` in W28).

---

## 2. Sequenza tentativi di isolamento (`178 → 168` jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w29_drake_178_cold`) | 178 | FAIL (`rc=1`) | `0.870s` | **`FMLLoader`:** (a) **`FarmersDelight-26.4-1.3.0.jar`**: `File ... is not a valid mod file` (`META-INF/neoforge.mods.toml` ha placeholder non espansi `${mod_id}` / `${mod_version}` alla riga 24 col 16); (b) **`alexsmobs-2.2.3-neoforge+26.4-SNAPSHOT.jar`**: `Mod alexsmobs requires codxlib 1.6.0 or above` (dipendenza mancante). Quarantenati entrambi. |
| 2 (`w29_drake_176_cold`) | 176 | FAIL (`rc=1`) | `9.467s` | **`modelfix-neoforge-26.4-26.4-1.12.jar`:** `ConfigSpec$ConfigLoadingException: Failed to load config file modelfix-client.toml of type CLIENT` at `ConfigSpecWrapper.forceLoad(ConfigSpecWrapper.java:80)` ← `ModelFix.init(ModelFix.java:64)` ← `ModelFixForge.<init>(ModelFixForge.java:13)`. Quarantenato `modelfix`. |
| 3 (`w29_drake_175_cold`) | 175 | FAIL (`rc=1`) | `9.660s` | **`Applied-Mekanistics-1.6.0+26.4.jar` (`appmek`):** `RegisterEvent` → `IllegalStateException: Adding duplicate key 'ResourceKey[minecraft:menu / appmek:portable_chemical_cell]' to registry` at `me.ramidzkh.mekae2.AMMenus.lambda$initialize$0(AMMenus.java:21)`. Quarantenato `Applied-Mekanistics`. |
| 4 (`w29_drake_174_cold`) | 174 | FAIL (`rc=1`) | `27.483s` | **`Super Factory Manager (SFM)-MC26.4-4.34.0-slim.jar` (`sfm`):** `SFMDist.CLIENT` fix OK! Nuovo errore in `RegisterCapabilitiesEvent`: `IllegalStateException: Failed to acquire registry ResourceKey[minecraft:root / sfm:resource_type] - not present in the registry registry, and we aren't on the client` at `SFMRegistryWrapper.getInnerRegistry(SFMRegistryWrapper.java:129)` ← `SFMBlockCapabilities.registerCapabilities(SFMBlockCapabilities.java:88)`. Quarantenato `SFM`. |
| 5 (`w29_drake_173_cold`) | 173 | FAIL (`rc=1`) | `46.553s` | **`tectonic-3.0.1-neoforge-26.4.jar` (`tectonic`):** `pack.mcmeta` fix OK (nessun NPE)! `RegistryDataLoader`: **110 errori**, 100% da `mod/tectonic:resourcepacks/tectonic` (`worldgen/density_function`: `argument1`/`argument2` → `left`/`right`, `chunk_surface_level`; `worldgen/noise`: `firstOctave` → `base_octave`). Quarantenato `tectonic`. |
| 6 (`w29_drake_172_cold`) | 172 | FAIL (`rc=1`) | `50.545s` | `RegistryDataLoader`: 3 pack residui — **`MoreMekanismProcessing-26.4-6.8.jar`** (`346` errori, es. `No key ingredient in MapLike[...]`), **`FluxNetworks-26.4-8.1.0-SNAPSHOT.jar`** (`.setId(...)` OK! `15` errori recipe JSON 1.21.1 `{"item":...}`), **`mekanisticrouters-1.2.0.jar`** (`10` errori: 5 advancement `"recipe"`→`"recipes"` + 5 recipe JSON 1.21.1). Quarantenati tutti e 3. |
| 7 (`w29_drake_169_cold`) | 169 | FAIL (`rc=1`) | `48.300s` | **`RegistryDataLoader` 100% PASS!** `Commands.<init>` → `UnsupportedOperationException: Invalid argument type: com.mojang.brigadier.arguments.BoolArgumentType` at `SerializableArgument.castOrThrow(SerializableArgument.java:40)`. Scan bytecode: `ftb-quests` = `0` hit, **`JustEnoughResources-NeoForge-26.4-1.10.1.local.jar`** = `jeresources/profiling/ProfileCommand.class`. Quarantenato `JER`. |
| **8 (`w29_drake_168_cold`)** | **168** | **PASS (`rc=0`)** | **`Done (4.912s)!` (wall `66.297s`)** | **Boot completo con 168 jar (`18/18` suite, `237` `modId` unici, 8-mod `Mekanism-Suite` + `ftb-quests` + `Immersive-Vehicles`!), 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 168 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w29_drake_168_cold` | `0` | `66.297` | `4.912` | `69.127` | `3396.2` | `4092.4` | `3461.9` | `4418.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w29_drake_168_aot_train` | `0` | `65.128` | `1.066` | `82.414` | `3356.3` | `4365.0` | `3397.5` | `4431.0` |
| **Warm AOT Run (`-XX:AOTCache`, warm)** | **`w29_drake_168_aot_run`** | **`0`** | **`61.328`** | **`0.836`** | **`64.009`** | **`3574.7`** | **`4685.7`** | **`3796.2`** | **`4952.5`** |

- **Archivio AOT generato:** `w29_jdk26.aot` = **`251,265,024` byte (`239.6 MB`)**.
- **Confronto vs W28 (`166` jar, `233` modId):** Cold `+0.0%` (`66.364s → 66.297s`), AOT Train `-1.8%` (`66.355s → 65.128s`), Warm AOT `+4.0%` (`58.981s → 61.328s`) con `+4` mod attivi incl. `mekanism_unleashed`, `mekagenjei`, `ftbquests`, `mts`.

### Comandi verificati (Cold, AOT Train e Warm AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w29_drake_168_aot_run.out.log`)
- `Found 2 early service jars (out of 235) in 19ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `Scanning classes for titanium`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 12229 advancements`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] 415 items in 11 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, mts=27, ae2netanalyser=2, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `Done (0.836s)! For help, type "help"`
- `Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.`

---

## 4. Jar in `C:\oalgocraft-boot\quarantine_w29\` e fix residui (Wave 30)

| Jar | Dimensione (B) | Fix residuo esatto |
|---|---:|---|
| `FarmersDelight-26.4-1.3.0.jar` | `2,948,137` | Espandere i placeholder Gradle `${mod_id}`/`${mod_version}`/`${neo_version_range}` in `META-INF/neoforge.mods.toml` (`processResources`). |
| `alexsmobs-2.2.3-neoforge+26.4-SNAPSHOT.jar` | `27,607,655` | Aggiungere / portare la dipendenza obbligatoria `codxlib >= 1.6.0`. |
| `modelfix-neoforge-26.4-26.4-1.12.jar` | `42,451` | Guardare il load di `modelfix-client.toml` (`ConfigSpecWrapper.forceLoad:80`) con `Dist.CLIENT` (oppure classificarlo client-only). |
| `Applied-Mekanistics-1.6.0+26.4.jar` | `92,694` | Rimuovere la doppia registrazione di `appmek:portable_chemical_cell` in `AMMenus.java:21`. |
| `Super Factory Manager (SFM)-MC26.4-4.34.0-slim.jar` | `2,499,078` | Registrare il custom registry `sfm:resource_type` (mancante nel root registry durante `RegisterCapabilitiesEvent` in `SFMRegistryWrapper.getInnerRegistry:129` / `SFMBlockCapabilities.java:88`). |
| `tectonic-3.0.1-neoforge-26.4.jar` | `278,912` | Migrare i 110 JSON in `resourcepacks/tectonic` allo schema worldgen MC 26.4 (`argument1`/`argument2` → `left`/`right`, `firstOctave` → `base_octave`, `chunk_surface_level`). |
| `MoreMekanismProcessing-26.4-6.8.jar` | `701,289` | Migrare i 346 recipe JSON allo schema MC 26.4 (`No key ingredient in MapLike[...]`). |
| `FluxNetworks-26.4-8.1.0-SNAPSHOT.jar` | `482,542` | Migrare i 15 recipe JSON da `{"item":...}` allo schema string/26.4 (`.setId(...)` è già verde!). |
| `mekanisticrouters-1.2.0.jar` | `244,393` | Migrare 5 advancement JSON (`"recipe"` → `"recipes": [...]`) e 5 recipe JSON (`{"item":...}`/`{"tag":...}`). |
| `JustEnoughResources-NeoForge-26.4-1.10.1.local.jar` | `298,974` | Sostituire `BoolArgumentType` in `jeresources/profiling/ProfileCommand.class` con il tipo serializzabile MC 26.4. |
| `Mekanism-Suite-26.4-6mod-baseline.jar` | `28,680,776` | *(Solo backup di sicurezza della baseline W28 6-mod; NON è un fallimento — la 8-mod è verde!)* |

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0`, `LOCK_EXISTS=False` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
