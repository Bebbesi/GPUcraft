# Wave 28 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (21.81 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (orchestrato da `run_w28_bench.py` / `run_w28_aot_only.py`)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-seed=2026`, `level-name=w28_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (`171 → 171b → 170 → 169 → 168 → 167 → 166` e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **MILESTONE RAGGIUNTO: `18 / 18` MASTER SUITES VERDI (`PASS`, `rc=0`)!**
  - **`Yungs-Suite-26.4.jar` (12/12 mod)** — **PROMOSSA A VERDE (`PASS`)!** Il fix di `yungsapi` (`NoiseChunkAccessor` sostituito con `noiseChunk.volume()`) supera `FMLLoader`, `RegisterEvent`, `RegistryDataLoader`, `Commands.<init>` e chunk gen (`level-seed=2026`) senza errori né timeout.
  - **`AE2-Suite-26.4.jar` (9/9 mod, incl. `ae2netanalyser`)** — **PROMOSSA A VERDE (`PASS`) dal jar sorgente non patchato!** Il fix sorgente di `data/ae2netanalyser/advancement/recipes/misc/analyser.json` (`"recipes": ["ae2netanalyser:analyser"]`) supera `RegistryDataLoader` al 100% senza alcun patch manuale su `drake666`.
  - **`Mekanism-Suite-26.4.jar` (6-mod baseline verde preservata)** — la build **8-mod** ha fallito al bootstrap su `MixinDigiMiner` (`mekanism_unleashed`); ripristinata la baseline 6-mod (`split_packages=0`, `3,610` classi, `28,680,776` B, sha256 `4b0474836fb3bfe2e7041ea5fabc462c42c6b3aeabf538d9b53c45dcb35c62f4`). Backup 8-mod conservato in `C:\oalgocraft-boot\quarantine_w28\Mekanism-Suite-26.4-8mod-unleashed-fail.jar`.
- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`, `ERRORS=0`):** **171 jar** (**240 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), `EnderIO-Suite-26.4.jar` esclusa.
- **Set verde finale (`PASS`, `rc=0`):** **166 / 171 jar** (**233 `modId` unici** + 2 library jar, `0` duplicati), **`18 / 18` master suite attive** (**`+1` jar, `+12` `modId` unici, `+1` suite** vs Wave 27 `165` jar / `221` `modId` / `17/18` suite!).
  - **Suite verdi (`18 / 18`):** `Titanium-Suite` (3), `Mystical-Suite` (2), `AE2-Suite` (**9 mod**, incl. `ae2netanalyser` sorgente), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6-mod baseline), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2), **`Yungs-Suite` (12 mod!)**.
- **Contenuti verificati (`w28_drake_166_aot_run_r2.out.log`):**
  - `Loaded 12207 advancements` (**`+10`** vs W27 `12197`!)
  - `Gathered 135 compression chains, with 12 overrides` (== W27 `135`)
  - `Found 2 early service jars (out of 233) in 22ms` (vs W27 `232`)
  - 4/4 comandi OK (`oalgocraft age get`, `list`, `torchmaster torchdump`, `stop`, `rc=0`)
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `166` jar, `18/18` suite):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`66.364 s`**, MC `Done` **`4.127 s`**, Total Wall **`69.033 s`**, RSS/Peak/Private @`Done` **`3228.8 / 4064.6 / 3301.2 MB`**, Max Private **`4385.7 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm):** Wall-to-`Done` **`66.355 s`**, MC `Done` **`1.098 s`**, Total Wall **`84.150 s`**, RSS/Peak/Private @`Done` **`3341.0 / 4134.9 / 3382.7 MB`**, Max Private **`4176.5 MB`**
  - **Warm AOT Run (`-XX:AOTCache`, warm, `r2`):** Wall-to-`Done` **`58.981 s`** (**`-7.383 s` / `-11.1%`** vs Cold, **`-7.374 s` / `-11.1%`** vs AOT Train), MC `Done` **`0.604 s`** (**`-85.4%`** vs Cold!), Total Wall **`61.664 s`**, RSS/Peak/Private @`Done` **`3109.9 / 4121.4 / 3167.1 MB`**, Max Private **`4424.0 MB`**
  - **Archivio AOT generato:** `w28_jdk26.aot` = **`248,709,120` byte (`237.2 MB`)** (vs `246,546,432` B / `235.1 MB` in W27).

---

## 2. Sequenza tentativi di isolamento (`171 → 166` jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w28_drake_171_cold`) | 171 | FAIL (`rc=1`) | `10.075s` | **`Mekanism-Suite` 8-mod (`mekanism_unleashed`):** `InvalidMixinException: @Shadow method getDelay()I in mekanism_unleashed.mixins.json:MixinDigiMiner from mod mekanism was not located in the target class mekanism.common.tile.machine.TileEntityDigitalMiner`. Salvata 8-mod in `quarantine_w28\Mekanism-Suite-26.4-8mod-unleashed-fail.jar`, ripristinata baseline 6-mod. |
| 2 (`w28_drake_171b_cold`) | 171 | FAIL (`rc=1`) | `8.017s` | **`SFM` (`Super Factory Manager (SFM)-MC26.4-4.34.0-slim.jar`):** `RegisterEvent` → `NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` at `ca.teamdman.sfm.client.registry.SFMMenuScreens.register(SFMMenuScreens.java:19)` (manca guard `Dist.CLIENT`). Quarantenato `SFM`. |
| 3 (`w28_drake_170_cold`) | 170 | FAIL (`rc=1`) | `9.367s` | **`FluxNetworks` (`FluxNetworks-26.4-8.1.0-SNAPSHOT.jar`):** `RegisterEvent` → `NullPointerException: Block id not set` (manca `setId(...)` in MC 26.4). Quarantenato `FluxNetworks`. |
| 4 (`w28_drake_169_cold`) | 169 | FAIL (`rc=1`) | `27.434s` | **`tectonic` (`tectonic-3.0.1-neoforge-26.4.jar`):** `AddPackFindersEvent` → `NullPointerException: Cannot invoke "Pack.streamSelfAndChildren()" because "pack" is null` (`PackRepository.java:46` via `TectonicNeoforge.registerEnabledPacks(TectonicNeoforge.java:48)`). Quarantenato `tectonic`. |
| 5 (`w28_drake_168_cold`) | 168 | FAIL (`rc=1`) | `46.786s` | **`Immersive-Vehicles` (`mts`):** `RegistryDataLoader` — advancement `mts:*` usano `"item"` invece di `"id"` e recipe `mts:enginebench` usa `"minecraft:chain"` (rinominato in 26.4). Quarantenato `Immersive-Vehicles`. |
| 6 (`w28_drake_167_cold`) | 167 | FAIL (`rc=1`) | `48.022s` | **`RegistryDataLoader` 100% PASS!** **`ftb-quests` (`ftb-quests-neoforge-2604.0.10.jar`):** `Commands.<init>` → `UnsupportedOperationException: Unsupported predicate: dev.ftb.mods.ftbquests.command.EditModeCommand$$Lambda..., use PermissionProviderCheck instead` (`CommandBox.convertNodePermissionCheck(CommandBox.java:55)`). Quarantenato `ftb-quests`. |
| **7 (`w28_drake_166_cold`)** | **166** | **PASS (`rc=0`)** | **`Done (3.407s)!` (wall `64.462s`)** | **Boot completo con 166 jar (`18/18` suite, `233` `modId` unici, `Yungs-Suite` 12-mod + `AE2-Suite` 9-mod sorgente + 6-mod `Mekanism-Suite`!), 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 166 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w28_drake_166_cold` | `0` | `66.364` | `4.127` | `69.033` | `3228.8` | `4064.6` | `3301.2` | `4385.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w28_drake_166_aot_train` | `0` | `66.355` | `1.098` | `84.150` | `3341.0` | `4134.9` | `3382.7` | `4176.5` |
| Warm AOT Run (attempt 1, race)* | `w28_drake_166_aot_run` | `1` | — | — | `44.352` | — | — | — | `4428.8` |
| **Warm AOT Run (`-XX:AOTCache`, warm)** | **`w28_drake_166_aot_run_r2`** | **`0`** | **`58.981`** | **`0.604`** | **`61.664`** | **`3109.9`** | **`4121.4`** | **`3167.1`** | **`4424.0`** |

- *Nota trasparenza sul primo Warm AOT Run (`w28_drake_166_aot_run`):* race condition pre-esistente in **`constructionstick` 6.0.0** durante il caricamento parallelo delle recipe (`RegistryDataLoader`):
  `ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 0` at `java.util.ArrayList.add` ← `mrbysco.constructionstick.basics.StickUtil.getAllUpgrades(StickUtil.java:289)` ← `SmithingApplyUpgradeRecipe.<init>(SmithingApplyUpgradeRecipe.java:81)`. La riesecuzione immediata (`w28_drake_166_aot_run_r2`) è passata con `rc=0`.
- **Archivio AOT generato:** `w28_jdk26.aot` = **`248,709,120` byte (`237.2 MB`)**.

### Comandi verificati (Cold, AOT Train e Warm AOT Run `r2` su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w28_drake_166_aot_run_r2.out.log`)
- `Found 2 early service jars (out of 233) in 22ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `Scanning classes for titanium`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 12207 advancements`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] 388 items in 10 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, ae2netanalyser=2, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `Done (0.604s)! For help, type "help"`
- `Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.`

---

## 4. Jar in `C:\oalgocraft-boot\quarantine_w28\` e fix residui (Wave 29)

| Jar | Dimensione (B) | Fix residuo esatto |
|---|---:|---|
| `Mekanism-Suite-26.4-8mod-unleashed-fail.jar` | `28,816,320` | `mekanism_unleashed`: aggiornare/rimuovere `@Shadow method getDelay()I` in `MixinDigiMiner` per `TileEntityDigitalMiner` (Mekanism 10.8). Nota: `mekagenjei` non è ancora stato isolato separatamente. |
| `Super Factory Manager (SFM)-MC26.4-4.34.0-slim.jar` | `2,499,042` | Guardare `SFMMenuScreens.register` (`SFMMenuScreens.java:19`) con `Dist.CLIENT` (`ClientRegistries` caricato su server dedicato). |
| `FluxNetworks-26.4-8.1.0-SNAPSHOT.jar` | `482,210` | Aggiungere `.setId(ResourceKey)` nella registrazione dei blocchi (`NullPointerException: Block id not set` in `RegisterEvent`). |
| `tectonic-3.0.1-neoforge-26.4.jar` | `278,949` | `TectonicNeoforge.registerEnabledPacks(TectonicNeoforge.java:48)`: `AddPackFindersEvent` restituisce `null` `Pack` (`pack.streamSelfAndChildren()` NPE in `PackRepository.java:46`). |
| `Immersive-Vehicles-26.4-24.0.0.jar` | `6,118,156` | Aggiornare JSON `mts` advancement (`"item"` → `"id"`) e recipe `mts:enginebench` (`"minecraft:chain"` → `"minecraft:iron_chain"`). |
| `ftb-quests-neoforge-2604.0.10.jar` | `1,693,093` | Sostituire `.requires(PermissionsHelper::hasEditorPermission)` con `PermissionProviderCheck` in `EditModeCommand` e negli altri comandi che usano predicate lambda (tutti gli `ArgumentType` sono già 100% verdi!). |

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0`, `LOCK_EXISTS=False` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
