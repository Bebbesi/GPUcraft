# Wave 15 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 13/14 Suites + Occultism/Bronze/Biolith + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1` (equivalente con drain completo stdout/stderr per tick) `-JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w15-jdk26" -World w15_final_world -MaxMemGB 6 -Port 25583`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w15-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **131 jar** (**168 `modId` unici** top-level):
  - **14 / 14** master suite da `_build/port-26-merged/`: `EnderIO-Suite` (2 mod, **nuova 14ª suite**), `Mekanism-Suite` (6 mod), `AE2-Suite` (7 mod), `McJty-Suite` (5 mod), `Cucumber-Suite` (3 mod), `Immersive-Suite` (4 mod), `Moogs-Suite` (4 mod), `Sophisticated-Suite` (3 mod), `Fuzs-Suite` (6 mod), `Darkhax-Suite` (4 mod), `FTB-Core-Suite` (2 mod), `Compass-Suite` (2 mod), `Puffish-Suite` (2 mod), `Xaero-Suite` (2 mod)
  - **38** jar da `_build/port-26-jars/` (35 verdi W14 esclusi `endercore`/`enderio` + 3 nuovi sbloccati W15: `artifacts`, `bronze`, `biolith`)
  - **17** jar da `_build/port-26-extra-bump/` (15 verdi W14 + swap `modonomicon-26.4-neoforge-2.28.1.jar` + nuovo W15 `occultism-26.4-neoforge-1.272.1.jar`)
  - **62** jar `BUMP` server-side da `_build/port-26-bump-jars/` (escluso `modonomicon-26.4-neoforge-2.28.0.jar`, sostituito dalla `2.28.1`)
- **Set verde finale (`PASS`, `rc=0`):** **131 jar** (**167 `modId` unici** top-level, **13 / 14 master suite attive**, **+4 mod effettivi rispetto a W14!**):
  - **Suite verdi (13 / 14):**
    - `Mekanism-Suite-26.4.jar` (6 mod), `AE2-Suite-26.4.jar` (7 mod), `McJty-Suite-26.4.jar` (5 mod), `Cucumber-Suite-26.4.jar` (3 mod), `Immersive-Suite-26.4.jar` (4 mod), `Moogs-Suite-26.4.jar` (4 mod), `Sophisticated-Suite-26.4.jar` (3 mod), `Fuzs-Suite-26.4.jar` (6 mod), `Darkhax-Suite-26.4.jar` (4 mod), `FTB-Core-Suite-26.4.jar` (2 mod), `Compass-Suite-26.4.jar` (2 mod), `Puffish-Suite-26.4.jar` (2 mod), `Xaero-Suite-26.4.jar` (2 mod)
  - **14ª suite splittata (1 / 14):**
    - `EnderIO-Suite-26.4.jar` (2 mod: `endercore`, `enderio`): crash su `RegisterDataMapTypesEvent` per doppia registrazione di `enderio:engine_soul` (`IllegalArgumentException: Tried to register data map type with ID enderio:engine_soul to registry minecraft:entity_type twice`). Sostituita con i 2 sub-jar verdi di W14 (`endercore` + `enderio`).
  - **Nuovi mod verificati verdi in W15 (+4 mod vs W14):**
    - **`modonomicon` `2.28.1`** (swap da `2.28.0`)
    - **`occultism` `1.272.1`** (inclusi Jar-in-Jar `codedefinedgui` e `magicparticleslib` + plugin Jade `OccultismPlugin`!)
    - **`bronze` `2.3.0+26.4`** (`- Bronze Loaded -`, `Loaded 15 trowel conversions`!)
    - **`biolith` `3.8.0-beta.2+26.3.99cccd3`** (`Enabling Biolith's TerraBlender compatibility layer.`)
- **AOT Cache JDK 26 (`w15_jdk26.aot`, `215,482,368` byte / `205.5 MB`):**
  - **No AOT (Attempt 3, fresh world):** Wall-to-`Done` **`88.170 s`**, MC `Done` **`13.023 s`**, Total Wall **`91.347 s`**, RSS/Peak/Private **`3483.5 / 3637.4 / 3573.9 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`98.047 s`**, MC `Done` **`3.834 s`**, Total Wall **`127.249 s`**, RSS/Peak/Private **`3057.3 / 3562.0 / 3104.8 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`85.769 s`**, MC `Done` **`1.755 s`**, Total Wall **`88.858 s`**, RSS/Peak/Private **`3671.7 / 4332.5 / 3870.2 MB`**
  - *Nota metodologica:* Attempt 3 ha creato `w15_final_world` da zero (`mc=13.023s`), mentre `w15_aot_train` (`mc=3.834s`) e `w15_aot_run` (`mc=1.755s`) hanno caricato lo stesso mondo già generato.

---

## 2. Sequenza tentativi di isolamento

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 131 | FAIL (`rc=1`) | `8.550s` | Tutti i check dipendenze FML **superati** (incl. `occultism` con `modonomicon 2.28.1`). Crash mixin da `expandability-neoforge-16.0.0.jar` (Jar-in-Jar in `artifacts-neoforge-15.1.3.jar`): `FallLocation` non trovato (`FallLocationMixin`) + `Critical injection failure: setInWater(Z)Z` (`EntityMixin`, 1/5 succeeded). Quarantenato `artifacts`. |
| 2 | 130 | FAIL (`rc=1`) | `35.491s` | `EnderIO-Suite-26.4.jar`: `RegisterDataMapTypesEvent` lancia `IllegalArgumentException: Tried to register data map type with ID enderio:engine_soul to registry minecraft:entity_type twice`. Quarantenata `EnderIO-Suite-26.4.jar` e ripristinati i 2 sub-jar verdi di W14 (`endercore` + `enderio`). |
| **3** | **131** | **PASS (`rc=0`)** | **`Done (13.023s)!` (wall `88.170s`)** | **Boot completo in solitaria su mondo pulito, 13/14 master suite attive + `occultism` + `modonomicon 2.28.1` + `bronze` + `biolith` + `endercore` + `enderio`, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (131 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 3 (no AOT, fresh world) | `0` | `88.170` | `13.023` | `91.347` | `3483.5` | `3637.4` | `3573.9` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `98.047` | `3.834` | `127.249` | `3057.3` | `3562.0` | `3104.8` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`85.769`** | **`1.755`** | **`88.858`** | **`3671.7`** | **`4332.5`** | **`3870.2`** |

- **Archivio AOT generato:** `w15_jdk26.aot` = **`215,482,368` byte (`205.5 MB`)** (vs `203.3 MB` in W14, `200.1 MB` in W13, `198.4 MB` in W12, `197.1 MB` in W11).

### Comandi verificati (Attempt 3, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w15_aot_run.out.log`)
- `Found 2 early service jars (out of 198) in 111ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[biolith] Biolith for NeoForge is initializing...` / `Enabling Biolith's TerraBlender compatibility layer.` / `Ignoring world 'ae2:spatial_storage'; unknown dimension type: ae2:spatial_storage`
- `[Bronze] - Bronze Loaded -` / `Loaded 15 trowel conversions`
- `[Occultism] Common setup complete.` / `Dedicated server setup complete.` / Jade plugin `com.klikli_dev.occultism.integration.jade.OccultismPlugin`
- `Ender IO 1.0.0.0-port-26.4+51b5c4ad37 (enderio)` + Jade plugin `com.enderio.enderio.compat.jade.EIOJadePlugin`
- `[de.to.me.MekanismCurios/]: Mekanism Curios initialized successfully.`
- `[YetAnotherConfigLib/]: Deserializing PrimityConfig`
- `Loaded 10818 advancements` (vs `9858` in W14: **+960**, vs `8850` in W13: **+1968**, vs `7739` in W8: **+3079**)
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 92 compression chains, with 12 overrides.` (vs `83` in W14: **+9**, vs `74` in W13: **+18**)
- `[Almost Unified]` ha deduplicato automaticamente polveri/blocchi tra `occultism`, `enderio`, `bronze`, `appflux` (`iron_dust`, `gold_dust`, `obsidian_dust`, `emerald_dust`, `netherite_dust`, `bronze_block`, `tin_block`).
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`.

---

## 4. Elementi residui quarantenati / follow-up

1. **`artifacts-neoforge-15.1.3.jar`:** supera il check dipendenze FML, ma il Jar-in-Jar `expandability-neoforge-16.0.0.jar` crasha sui mixin `FallLocationMixin` (`net.minecraft.world.damagesource.FallLocation` non trovato) e `EntityMixin` (`setInWater(Z)Z`, 1/5 injection check).
2. **`EnderIO-Suite-26.4.jar` (14ª suite):** doppia registrazione di `enderio:engine_soul` in `RegisterDataMapTypesEvent` quando `endercore` e `enderio` sono uniti in un unico jar. Necessario controllare il listener `@EventBusSubscriber` / duplicazione metadata nel merge di `EnderIO-Suite`.
3. **Warning non bloccanti:**
   - `JarSelector`: `endercore` selezionato da `mods/endercore-*.jar` (presente anche come JarJar dentro `enderio`).
   - `ironjetpacks` (in `Cucumber-Suite-26.4.jar`): `Cannot get config value before config is loaded.` durante `RecipeManagerLoadingEvent` e `ironjetpacks:curios/entities/entities.json` (catturato, nessun crash).
   - `extendedcrafting` (in `Cucumber-Suite-26.4.jar`): 6 log `ERROR` `invalid grid size 25/49/81` in `DataDrivenGridFactory`.
   - `armoroftheages`: `ERROR` `No key type` in `neoforge:loot_modifiers/global_loot_modifiers.json`.
   - `bronze`: 2 warning `Unreachable entry!` su `bronze:blocks/{deepslate_,}tin_ore_block`.

---

## 5. Pulizia finale
- Giunzione `server-w15-jdk26\libraries` smontata in sicurezza (`cmd /c rmdir`).
- Directory temporanea `_build/port-26-runtime/server-w15-jdk26/` (incl. `mods/`, `quarantine/`, `w15_final_world/`, `config/`, `w15_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
