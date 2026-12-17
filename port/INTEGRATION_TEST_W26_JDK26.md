# Wave 26 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (16.53 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (orchestrato da `run_w26_cold.py` / `run_w26_168b.py` / `run_w26_166.py` / `run_w26_165.py` / `run_w26_165b.py` / `run_w26_164.py` / `run_w26_bench.py`)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-seed=2026`, `level-name=w26_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (168 → 167 → 166 → 165 → 165b → 164 → 162 e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **168 jar** (**224 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), `EnderIO-Suite-26.4.jar` esclusa.
- **Jar nuovi / aggiornati testati in Wave 26:**
  - `better-advanced-tooltips-2604.1.1-local.1797281639.jar` (`37,617` B) — **PROMOSSA A VERDE (`PASS`)!** Sblocca `BATIcons` per `kubejs`!
  - `ToastControl-26.4-10.0.0.jar` (`21,039` B) — **PROMOSSA A VERDE (`PASS`)!**
  - `kubejs-neoforge-26.4-8.0.6.jar` (`2,211,149` B) + `rhino-2101.2.8-local.1797283071.jar` (`981,795` B) — **superati `BATIcons`, `RegisterEvent`, `ReloadableServerResourcesMixin` e tutti i datapack!** Nuovo micro-fix residuo: 1 lambda in `KubeJSCommands` (`PermissionProviderCheck` in `CommandBox.convertNodePermissionCheck`).
  - `AE2-Suite-26.4.jar` (9 mod, `25,928,931` B) — `ae2netanalyser` crasha in `RegisterEvent` (`NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` in `AEAnalyser.guiRegister(AEAnalyser.java:63)`). Ripristinata su `drake666` la variante **8-mod** (`16,785,931` B, build temporaneo senza modificare `_build/port-26-merged/AE2-Suite-26.4.jar`) per mantenere `AE2-Suite` attiva e isolare il solo modulo `ae2netanalyser`.
  - `ftb-quests-neoforge-26.4.0.10.jar` (`1,693,171` B) — mismatch versione con `oalgocraft` (`requires ftbquests >= 2604.0`, jar è `26.4.0.10`).
  - `bettercombat-neoforge-3.2.2+26.4.jar` (`1,044,696` B) — richiede `player_animation_library >= 1.2.10` (non presente; `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` espone `modId = "playeranimator"`, non `player_animation_library`).
  - `tectonic-3.0.1-neoforge-26.4.jar` (`280,159` B) — mixin prepare error: `WorldCarverMixin` target `net.minecraft.world.level.levelgen.carver.WorldCarver` è un'interfaccia in MC 26.4.
  - `refinedstorage-neoforge-3.2.1-26.4.jar` (`4,511,094` B) — supera `RegisterEvent` ma fallisce in `RegistryDataLoader`: advancement recipe unlock usano `"recipe"` (1.21) invece di `"recipes"` (26.4), più recipe `avaritia:rs_creative_controller` con tag mancante `#refinedstorage:controller`.
- **Set verde finale (`PASS`, `rc=0`):** **162 / 168 jar** (**217 `modId` unici** + 2 library jar, `0` duplicati), **17 / 18 master suite attive** (**+2 jar, +2 `modId` unici** vs Wave 25 `160` jar / `215` `modId`!).
  - **Suite verdi (17 / 18):** `Titanium-Suite` (3), `Mystical-Suite` (2), `AE2-Suite` (8 mod, senza `ae2netanalyser`), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
  - **Quarantenati:**
    - `C:\oalgocraft-boot\quarantine_w25\` (1 jar): `Yungs-Suite-26.4.jar` (`EndIslandCommand.class`, `BoolArgumentType`).
    - `C:\oalgocraft-boot\quarantine_w26\` (7 jar): `AE2-Suite-26.4-9mod-with-ae2netanalyser.jar` (backup della 9-mod), `bettercombat-neoforge-3.2.2+26.4.jar`, `ftb-quests-neoforge-26.4.0.10.jar`, `kubejs-neoforge-26.4-8.0.6.jar`, `refinedstorage-neoforge-3.2.1-26.4.jar`, `rhino-2101.2.8-local.1797283071.jar`, `tectonic-3.0.1-neoforge-26.4.jar`.
- **Contenuti verificati:**
  - `Loaded 12085 advancements` (== W25 `12085`)
  - `Gathered 135 compression chains, with 12 overrides` (== W25 `135`)
  - `Found 2 early service jars (out of 229) in 15ms` (vs W25 `227` in `19ms`)
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `162` jar, `17/18` suite):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`58.926 s`** (**`-2.034 s`** vs W25 `60.960 s`), MC `Done` **`3.487 s`**, Total Wall **`61.596 s`**, RSS/Peak/Private @`Done` **`3730.8 / 4520.6 / 3867.4 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`62.494 s`**, MC `Done` **`0.986 s`**, Total Wall **`76.656 s`**, RSS/Peak/Private @`Done` **`3133.5 / 3395.8 / 3176.3 MB`**
  - **Warm AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`55.833 s`** (**`-3.093 s` / `-5.2%`** vs Cold, **`-6.661 s` / `-10.7%`** vs AOT Train), MC `Done` **`0.655 s`** (**`-81.2%`** vs Cold), Total Wall **`58.417 s`**, RSS/Peak/Private @`Done` **`3719.2 / 4777.9 / 4032.0 MB`**
  - **Archivio AOT generato:** `w26_jdk26.aot` = **`237,633,536` byte (`226.6 MB`)** (vs `237,961,216` B in W25).

---

## 2. Sequenza tentativi di isolamento (168 → 162 jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w26_drake_168_cold`) | 168 | FAIL (`rc=1`) | `0.910s` | `FMLLoader` dependency check: (1) `bettercombat requires player_animation_library 1.2.10 or above`; (2) `oalgocraft only supports ftbquests 2604.0 or above` (jar è `26.4.0.10`). Quarantenato `ftb-quests`. |
| 2 (`w26_drake_168b_cold`) | 167 | FAIL (`rc=1`) | `0.865s` | Verificato che `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` espone `modId="playeranimator"` (non `player_animation_library`). Quarantenato `bettercombat`. |
| 3 (`w26_drake_166_cold`) | 166 | FAIL (`rc=1`) | `1.944s` | **`tectonic`**: `InvalidMixinException` in `tectonic.mixins.json:WorldCarverMixin`: `net.minecraft.world.level.levelgen.carver.WorldCarver is an interface`. Quarantenato `tectonic`. |
| 4 (`w26_drake_165_cold`) | 165 (AE2 9-mod) | FAIL (`rc=1`) | `7.689s` | **`ae2netanalyser`** (in `AE2-Suite-26.4.jar` 9-mod): `RegisterEvent` → `NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` at `AEAnalyser.guiRegister(AEAnalyser.java:63)`. `kubejs`, `refinedstorage`, `ToastControl`, `better-advanced-tooltips` tutti OK in modloading! Sostituito su `drake666` con `AE2-Suite` 8-mod (salvando 9-mod in `quarantine_w26/`). |
| 5 (`w26_drake_165b_cold`) | 165 (AE2 8-mod) | FAIL (`rc=1`) | `45.782s` | **`refinedstorage`**: `RegistryDataLoader` — decine di advancement `minecraft:recipe_unlocked` con `"recipe"` invece di `"recipes"` + `avaritia:rs_creative_controller` con tag mancante `#refinedstorage:controller`. Quarantenato `refinedstorage`. |
| 6 (`w26_drake_164_cold`) | 164 | FAIL (`rc=1`) | `45.762s` | **`kubejs`**: `BATIcons` e `ReloadableServerResourcesMixin` **100% superati!** Nuovo crash in `Commands.<init>` → `CommandBox.convertNodePermissionCheck(CommandBox.java:55)`: `UnsupportedOperationException: Unsupported predicate: dev.latvian.mods.kubejs.command.KubeJSCommands$$Lambda/..., use PermissionProviderCheck instead`. Quarantenati `kubejs` + `rhino`. |
| **7 (`w26_drake_162_cold`)** | **162** | **PASS (`rc=0`)** | **`Done (3.487s)!` (wall `58.926s`)** | **Boot completo con 162 jar (`17/18` suite, `217` `modId` unici, `better-advanced-tooltips` + `ToastControl` VERDI, `level-seed=2026`), 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 162 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w26_drake_162_cold` | `0` | `58.926` | `3.487` | `61.596` | `3730.8` | `4520.6` | `3867.4` | `4820.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w26_drake_162_aot_train` | `0` | `62.494` | `0.986` | `76.656` | `3133.5` | `3395.8` | `3176.3` | `3567.5` |
| **Warm AOT Run (`-XX:AOTCache`, warm)** | **`w26_drake_162_aot_run`** | **`0`** | **`55.833`** | **`0.655`** | **`58.417`** | **`3719.2`** | **`4777.9`** | **`4032.0`** | **`5089.2`** |

- **Archivio AOT generato:** `w26_jdk26.aot` = **`237,633,536` byte (`226.6 MB`)** (vs `237,961,216` B in W25).

### Comandi verificati (Cold, AOT Train e Warm AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w26_drake_162_aot_run.out.log`)
- `Found 2 early service jars (out of 229) in 15ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `Scanning classes for industrialforegoing`
- `Scanning classes for titanium`
- `Scanning classes for functionalstorage`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 12085 advancements`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] 386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `Done (0.655s)! For help, type "help"`
- `Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.`

---

## 4. Fix residui emersi in Wave 26

1. **`kubejs-neoforge-26.4-8.0.6.jar` (1 riga!):** in `KubeJSCommands`, sostituire la lambda passata a `.requires(...)` con `PermissionProviderCheck` per `CommandBox.convertNodePermissionCheck` (`CommandBox.java:55`). `BATIcons` è 100% risolto grazie a `better-advanced-tooltips`!
2. **`AE2NetworkAnalyzer` (`ae2netanalyser` in `AE2-Suite-26.4.jar` 9-mod):** `AEAnalyser.guiRegister(AEAnalyser.java:63)` referenzia `net/minecraft/client/core/registries/ClientRegistries` su server dedicato (servono side-guard `FMLEnvironment.dist.isClient()` / split `Dist.CLIENT`).
3. **`refinedstorage-neoforge-3.2.1-26.4.jar`:** aggiornare gli advancement JSON di recipe unlock da `"recipe"` a `"recipes"` per MC 26.4 e verificare il tag item `refinedstorage:controller` richiesto da `avaritia:rs_creative_controller`.
4. **`tectonic-3.0.1-neoforge-26.4.jar`:** rimuovere/aggiornare `tectonic.mixins.json:WorldCarverMixin` perché `WorldCarver` è un'interfaccia in MC 26.4.
5. **`ftb-quests-neoforge-26.4.0.10.jar`:** allineare la versione nel `neoforge.mods.toml` oppure il range dipendenza di `oalgocraft` (`>= 2604.0`).
6. **`bettercombat-neoforge-3.2.2+26.4.jar`:** fornire il jar di `player_animation_library` `>= 1.2.10` (`playeranimator` è un `modId` distinto).
7. **`Yungs-Suite-26.4.jar` (da W25):** sostituire `BoolArgumentType` con `BoolArgument` in `EndIslandCommand.class`.

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0`, `LOCK_EXISTS=False` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
