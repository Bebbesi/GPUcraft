# Wave 25 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (14.83 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (orchestrato da `run_w25_bench.py` / `run_w25_161.py` / `run_w25_160.py` / `run_w25_160t.py`)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-seed=2026`, `level-name=w25_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (163 → 161 → 160 → 160 con `Titanium-Suite` attiva e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **163 jar** (**229 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), **18 / 18 master suite** (`EnderIO-Suite-26.4.jar` esclusa; `endercore` + `enderio` separati).
- **Jar aggiornati in Wave 25:**
  - `Titanium-Suite-26.4.jar` (`9,477,652` B, da `port-26-merged/`) — **PROMOSSA A VERDE (`PASS`)!**
  - `Yungs-Suite-26.4.jar` (`6,496,288` B, da `port-26-merged/`) — superati **tutti e 10** gli errori JSON advancement in `RegistryDataLoader`! Nuovo micro-fix residuo: 1 `BoolArgumentType` in `EndIslandCommand.class`.
  - `kubejs-neoforge-26.4-8.0.6.jar` (`2,211,149` B, da `port-26-jars/`) + `rhino-2101.2.8-local.1797283071.jar` (`981,795` B, ripristinato da `quarantine_w24/`) — superato `ReloadableServerResourcesMixin` e caricamento `startup_scripts` (`0 errors, 0 warnings`)! Nuovo errore: `NoClassDefFoundError: dev/latvian/mods/betteradvancedtooltips/BATIcons`.
- **Set verde finale (`PASS`, `rc=0`):** **160 / 163 jar** (**215 `modId` unici** + 2 library jar, `0` duplicati), **17 / 18 master suite attive** (**+1 suite, +3 `modId` unici** vs Wave 24!).
  - **Suite verdi (17 / 18):** `Titanium-Suite` (**NEW**, `titanium` + `industrialforegoing` + `functionalstorage`), `Mystical-Suite` (2), `AE2-Suite` (8), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
  - **Quarantenati in `C:\oalgocraft-boot\quarantine_w25\` (3 jar su 163):** `kubejs-neoforge-26.4-8.0.6.jar`, `rhino-2101.2.8-local.1797283071.jar`, `Yungs-Suite-26.4.jar`.
- **Contenuti verificati:**
  - `Loaded 12085 advancements` (**+260** vs W24 `11825`)
  - `Gathered 135 compression chains, with 12 overrides` (**+1** vs W24 `134`)
  - `Found 2 early service jars (out of 227) in 19ms`
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `160` jar, `17/18` suite):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`60.960 s`**, MC `Done` **`3.532 s`**, Total Wall **`63.731 s`**, RSS/Peak/Private @`Done` **`3347.3 / 4074.4 / 3415.2 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`61.589 s`**, MC `Done` **`1.085 s`**, Total Wall **`76.461 s`**, RSS/Peak/Private @`Done` **`3328.1 / 4088.5 / 3367.1 MB`**
  - **Warm AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`54.862 s`** (**`-6.098 s` / `-10.0%`** vs Cold, **`-6.727 s` / `-10.9%`** vs AOT Train), MC `Done` **`0.573 s`** (**`-83.8%`** vs Cold), Total Wall **`57.531 s`**, RSS/Peak/Private @`Done` **`3221.4 / 4063.1 / 3291.6 MB`**
  - **Archivio AOT generato:** `w25_jdk26.aot` = **`237,961,216` byte (`226.9 MB`)** (vs `236,257,280` B in W24).

---

## 2. Sequenza tentativi di isolamento (163 → 160 jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w25_drake_cold`) | 163 | FAIL (`rc=1`) | `9.668s` | **`kubejs`**: `ReloadableServerResourcesMixin` **superato**, `Loaded 1/1 KubeJS startup scripts in 0.504 s with 0 errors and 0 warnings`! Nuovo crash in `RegisterEvent` (`minecraft:creative_mode_tab`): `NoClassDefFoundError: dev/latvian/mods/betteradvancedtooltips/BATIcons` (`TextIcons.<clinit>`). Quarantenati `kubejs` + `rhino`. |
| 2 (`w25_drake_161_cold`) | 161 | FAIL (`rc=1`) | `45.144s` | **`Yungs-Suite-26.4.jar`**: **tutti e 10 gli errori advancement JSON in `RegistryDataLoader` SUPERATI!** Nuovo crash in `Commands.<init>`: `UnsupportedOperationException: Invalid argument type: com.mojang.brigadier.arguments.BoolArgumentType`. Quarantenata prima `Titanium-Suite` per verifica. |
| 3 (`w25_drake_160_cold`) | 160 (senza Titanium) | FAIL (`rc=1`) | `45.613s` | Stesso identico errore `BoolArgumentType` anche senza `Titanium-Suite` → scansione bytecode ha confermato **`EndIslandCommand.class` in `Yungs-Suite-26.4.jar`** (`0` hit in `Titanium-Suite-26.4.jar`!). |
| **4 (`w25_drake_160t_cold`)** | **160 (con Titanium)** | **PASS (`rc=0`)** | **`Done (3.532s)!` (wall `60.960s`)** | **Ripristinata `Titanium-Suite-26.4.jar`, quarantenata `Yungs-Suite-26.4.jar`. Boot completo con 160 jar (`17/18` suite, `level-seed=2026`), 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 160 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w25_drake_160t_cold` | `0` | `60.960` | `3.532` | `63.731` | `3347.3` | `4074.4` | `3415.2` | `4351.4` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w25_drake_160t_aot_train` | `0` | `61.589` | `1.085` | `76.461` | `3328.1` | `4088.5` | `3367.1` | `4379.5` |
| **Warm AOT Run (`-XX:AOTCache`, warm)** | **`w25_drake_160t_aot_run`** | **`0`** | **`54.862`** | **`0.573`** | **`57.531`** | **`3221.4`** | **`4063.1`** | **`3291.6`** | **`4400.7`** |

- **Archivio AOT generato:** `w25_jdk26.aot` = **`237,961,216` byte (`226.9 MB`)** (vs `236,257,280` B in W24).

### Comandi verificati (Cold, AOT Train e Warm AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w25_drake_160t_aot_run.out.log`)
- `[17:25:20] [main/INFO] [ne.ne.fm.lo.EarlyServiceDiscovery/]: Found 2 early service jars (out of 227) in 19ms`
- `[17:25:24] [modloading-worker-3/INFO] [me.we.se.co.ServerCore/]: [ServerCore] Loaded V1.6.0+26.4!`
- `[17:25:24] [modloading-worker-14/INFO] [PluginManager/]: Scanning classes for titanium`
- `[17:25:24] [modloading-worker-8/INFO] [PluginManager/]: Scanning classes for industrialforegoing`
- `[17:25:24] [modloading-worker-13/INFO] [PluginManager/]: Scanning classes for functionalstorage`
- `[17:25:28] [modloading-sync-worker/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `[17:26:01] [Worker-Main-4/INFO] [minecraft/AdvancementTree]: Loaded 12085 advancements`
- `[17:26:15] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded 15 FTB quest Age unlocks`
- `[17:26:15] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[17:26:15] [Server thread/WARN] [co.oa.co.OalgoCraft/]: [oalgocraft] 386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `[17:26:15] [Server thread/INFO] [minecraft/DedicatedServer]: Done (0.573s)! For help, type "help"`
- `[17:26:16] [Server thread/INFO] [gr._9.me.mi.CompressionService/]: Initialised bulk compression. Gathered 135 compression chains, with 12 overrides.`

---

## 4. Ultimi 2 micro-fix residui verso 163/163 jar & 18/18 suite

1. **`kubejs-neoforge-26.4-8.0.6.jar` (+ `rhino`):**
   - `ReloadableServerResourcesMixin` e `startup_scripts` **100% superati**!
   - Crash in `RegisterEvent` (`minecraft:creative_mode_tab`):
     ```
     java.lang.NoClassDefFoundError: dev/latvian/mods/betteradvancedtooltips/BATIcons
         at dev.latvian.mods.kubejs.plugin.builtin.wrapper.TextIcons.<clinit>(TextIcons.java:19)
         at dev.latvian.mods.kubejs.CommonProperties.getCreativeModeTabName(CommonProperties.java:82)
         at dev.latvian.mods.kubejs.item.creativetab.KubeJSCreativeTabs.lambda$static$0(KubeJSCreativeTabs.java:19)
     ```
   - Fix: includere `betteradvancedtooltips` (Jar-in-Jar / dipendenza) oppure rimuovere/guardare il riferimento statico a `BATIcons` in `TextIcons.<clinit>`.
2. **`Yungs-Suite-26.4.jar` (1 singola classe!):**
   - Tutti e 10 i vecchi advancement JSON in `RegistryDataLoader` **100% superati**!
   - Crash in `Commands.<init>` → `SerializableArgument.castOrThrow`:
     `java.lang.UnsupportedOperationException: Invalid argument type: com.mojang.brigadier.arguments.BoolArgumentType`
   - Classe esatta trovata via bytecode scan: `com/yungnickyoung/minecraft/betterendisland/command/EndIslandCommand.class` → sostituire `BoolArgumentType` con `BoolArgument`.

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0`, `LOCK_EXISTS=False` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- I 3 jar quarantenati si trovano in `C:\oalgocraft-boot\quarantine_w25\`.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
