# Wave 24 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (15.26 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py`  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-name=w24_mega_world` (`level-seed=2026` sul Cold run passato)  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666`.

> **Nota di esecuzione:** tutti i boot MC 26.4 (isolamento 163 → 161 → 160 → 159 e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **163 jar** (**229 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), **18 / 18 master suite** (`EnderIO-Suite-26.4.jar` esclusa; `endercore` + `enderio` separati).
- **Jar aggiornati in Wave 24:**
  - `Titanium-Suite-26.4.jar` (`9,476,548` B)
  - `Yungs-Suite-26.4.jar` (`6,496,365` B)
  - `kubejs-neoforge-26.4-8.0.6.jar` (`2,211,219` B) + `rhino-2101.2.8-local.1797283071.jar` (`981,795` B)
- **Progressi verificati sui 3 target residui:** tutti e 3 i crash di Wave 23 sono stati **superati** (`FallingBlockEntityMixin`, 62 `Unbound values in registry minecraft:worldgen/feature`, `RewardCommand` raw `StringArgumentType`). In ciascuno dei 3 pacchetti è emerso un **singolo errore successivo e puntuale** (elencato in Sezione 4).
- **Set verde finale (`PASS`, `rc=0`):** **159 / 163 jar** (**212 `modId` unici** + 2 library jar), **16 / 18 master suite attive**.
  - **Suite verdi (16 / 18):** `Mystical-Suite` (2), `AE2-Suite` (8), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
  - **Quarantenati per W25 (4 jar su 163):** `kubejs` + `rhino`, `Yungs-Suite-26.4.jar`, `Titanium-Suite-26.4.jar`.
- **Contenuti verificati:**
  - `Loaded 11825 advancements`
  - `Gathered 134 compression chains, with 12 overrides`
  - `Found 2 early service jars (out of 226) in 16ms`
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `159` jar):**
  - **Cold (no AOT, fresh world, `level-seed=2026`):** Wall-to-`Done` **`60.370 s`**, MC `Done` **`3.330 s`**, Total Wall **`63.040 s`**, RSS/Peak/Private @`Done` **`3078.6 / 4029.3 / 3158.6 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`60.980 s`**, MC `Done` **`1.013 s`**, Total Wall **`77.147 s`**, RSS/Peak/Private @`Done` **`3121.6 / 3389.0 / 3162.2 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`55.555 s`** (**`-4.815 s` / `-8.0%`** vs Cold, **`-5.425 s` / `-8.9%`** vs AOT Train), MC `Done` **`0.867 s`** (**`-74.0%`** vs Cold), Total Wall **`58.316 s`**, RSS/Peak/Private @`Done` **`3583.7 / 4571.7 / 3845.5 MB`**
  - **Archivio AOT generato:** `w24_jdk26.aot` = **`236,257,280` byte (`225.3 MB`)**.

---

## 2. Sequenza tentativi di isolamento (163 → 159 jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 (`w24_drake_cold`) | 163 | FAIL (`rc=1`) | `7.774s` | **`kubejs`**: `FallingBlockEntityMixin` **superato**! Nuovo crash Mixin: `kubejs.mixins.json:ReloadableServerResourcesMixin` → `@Inject::kjs$init` descrittore obsoleto (`Expected (Lnet/minecraft/server/ReloadableServerRegistries$LoadResult;...)` vs `Found (Lnet/minecraft/core/LayeredRegistryAccess;Lnet/minecraft/core/HolderLookup$Provider;...)`). (Gli errori Balm/Waystones/ecc. erano a cascata su `modloading-worker-3`.) Quarantenati `kubejs` + `rhino`. |
| 2 (`w24_drake_161`) | 161 | FAIL (`rc=1`) | `45.875s` | **`Yungs-Suite-26.4.jar`**: **tutti e 62 i `worldgen/feature` e tutti e 52 i vecchi errori schema SUPERATI!** Unico errore in `RegistryDataLoader`: **10 advancement JSON** con `"player": [{...}]` / `"entity": [{...}]` (array anziché singolo oggetto JSON). Quarantenata `Yungs-Suite-26.4.jar`. |
| 3 (`w24_drake_cold` 160) | 160 | FAIL (`rc=1`) | `44.716s` | **`Titanium-Suite-26.4.jar`**: **`RegistryDataLoader` 100% VERDE!** `StringArgument.word()` **superato**! Crash in `Commands.<init>` → `CustomSuggestion.castOrThrow`: `UnsupportedOperationException: Invalid suggestion type: com.hrznstudio.titanium.command.RewardCommand$$Lambda/...`. Quarantenata `Titanium-Suite-26.4.jar`. |
| **4 (`w24_drake_cold_t4`)** | **159** | **PASS (`rc=0`)** | **`Done (3.330s)!` (wall `60.370s`)** | **Boot completo con 159 jar (`level-seed=2026`), 4/4 comandi OK su `drake666`!** |

> **Nota deadlock `ChunkGenerator.createReferences`:** sui fresh world casuali e sui seed `123456789`, `42`, `987654321`, `777`, la generazione dello spawn ha incontrato il noto deadlock seed-dipendente (`IllegalStateException: Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences` o hang silenzioso su `Selecting global world spawn...`). Con `level-seed=2026` su mondo fresco il boot Cold ha completato al primo colpo in `60.370 s` (`rc=0`).

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 159 jar)

| Config | Label | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `w24_drake_cold_t4` | `0` | `60.370` | `3.330` | `63.040` | `3078.6` | `4029.3` | `3158.6` | `4356.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm) | `w24_drake_aot_train` | `0` | `60.980` | `1.013` | `77.147` | `3121.6` | `3389.0` | `3162.2` | `3584.7` |
| **AOT Run (`-XX:AOTCache`, warm)** | **`w24_drake_aot_run`** | **`0`** | **`55.555`** | **`0.867`** | **`58.316`** | **`3583.7`** | **`4571.7`** | **`3845.5`** | **`4888.4`** |

- **Archivio AOT generato:** `w24_jdk26.aot` = **`236,257,280` byte (`225.3 MB`)** (vs `236,060,672` B in W23).

### Comandi verificati (Cold, AOT Train e AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w24_drake_aot_run.out.log`)
- `[16:27:14] [main/INFO] [ne.ne.fm.lo.EarlyServiceDiscovery/]: Found 2 early service jars (out of 226) in 16ms`
- `[16:27:18] [modloading-worker-1/INFO] [me.we.se.co.ServerCore/]: [ServerCore] Loaded V1.6.0+26.4!`
- `[16:27:21] [modloading-sync-worker/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `[16:27:54] [Worker-Main-10/INFO] [minecraft/AdvancementTree]: Loaded 11825 advancements`
- `[16:28:09] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded 15 FTB quest Age unlocks`
- `[16:28:09] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[16:28:09] [Server thread/WARN] [co.oa.co.OalgoCraft/]: [oalgocraft] 386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `[16:28:10] [Server thread/INFO] [gr._9.me.mi.CompressionService/]: Initialised bulk compression. Gathered 134 compression chains, with 12 overrides.`

---

## 4. Ultimi 3 micro-fix residui per Wave 25 (verso 163/163 jar & 18/18 suite!)

1. **`kubejs-neoforge-26.4-8.0.6.jar` (+ `rhino`):**
   - `kubejs.mixins.json:ReloadableServerResourcesMixin` → `@Inject::kjs$init` ha descrittore obsoleto:
     - **Expected:** `(Lnet/minecraft/server/ReloadableServerRegistries$LoadResult;Lnet/minecraft/world/flag/FeatureFlagSet;Lnet/minecraft/commands/Commands$CommandSelection;Ljava/util/List;Lnet/minecraft/server/permissions/PermissionSet;Ljava/util/List;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V`
     - **Found:** `(Lnet/minecraft/core/LayeredRegistryAccess;Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/world/flag/FeatureFlagSet;Lnet/minecraft/commands/Commands$CommandSelection;Ljava/util/List;Lnet/minecraft/server/permissions/PermissionSet;Ljava/util/List;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V`
2. **`Yungs-Suite-26.4.jar` (10 advancement JSON):**
   - Tutti e 62 i `worldgen/feature` **superati**! Restano 10 advancement JSON con `"player"`/`"entity"` come array `[{...}]` anziché oggetto JSON `{...}` (`Not a JSON object`):
     - `betterdungeons:all_dungeons`, `betterdungeons:skeleton_dungeon`, `betterdungeons:small_dungeon`, `betterdungeons:small_nether_dungeon`, `betterdungeons:spider_dungeon`, `betterdungeons:zombie_dungeon` (`"player": [...]`)
     - `minecraft:nether/find_fortress` (`betterfortresses`, `"player": [...]`)
     - `minecraft:story/follow_ender_eye` (`betterstrongholds`, `"player": [...]`)
     - `betterdeserttemples:temple_entry` (`"player": [...]`), `betterdeserttemples:temple_clear` (`"entity": [...]`)
3. **`Titanium-Suite-26.4.jar` (1 singola lambda!):**
   - `StringArgument.word()` **superato**! Resta solo `.suggests(...)` in `com/hrznstudio/titanium/command/RewardCommand.java`:
     - `java.lang.UnsupportedOperationException: Invalid suggestion type: com.hrznstudio.titanium.command.RewardCommand$$Lambda/...` at `CustomSuggestion.castOrThrow(CustomSuggestion.java:23)` → sostituire con `SuggestionContext.suggest(...)`.

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta.
- I 4 jar quarantenati si trovano in `C:\oalgocraft-boot\quarantine_w24\`.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
