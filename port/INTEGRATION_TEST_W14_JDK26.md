# Wave 14 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 13/13 Suites + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w14-jdk26" -World w14_final_world -MaxMemGB 6 -Port 25582`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w14-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **132 jar** (**167 `modId` unici** top-level):
  - **13 / 13** master suite da `_build/port-26-merged/`: `Mekanism-Suite` (6 mod, ricostruita W14 con `mekanismcurios` fixato), `AE2-Suite` (7 mod), `McJty-Suite` (5 mod), `Cucumber-Suite` (3 mod), `Immersive-Suite` (4 mod), `Moogs-Suite` (4 mod), `Sophisticated-Suite` (3 mod), `Fuzs-Suite` (6 mod), `Darkhax-Suite` (4 mod), `FTB-Core-Suite` (2 mod), `Compass-Suite` (2 mod), `Puffish-Suite` (2 mod), `Xaero-Suite` (2 mod)
  - **40** jar da `_build/port-26-jars/` (21 W8 verdi esclusi `immersive_*`, 3 fix W9/W10, 8 W9/W10/W11 verdi, 2 fix W12 verdi, 2 fix W14: `biolith`, `bronze`, + 4 nuovi W14: `primity`, `endercore`, `enderio`, `artifacts`)
  - **16** jar da `_build/port-26-extra-bump/` (15 W13 verdi + nuovo W14 `occultism-26.4-neoforge-1.272.1.jar`; escluso `MoogsNetherStructures`, dentro `Moogs-Suite-26.4.jar`)
  - **63** jar `BUMP` server-side da `_build/port-26-bump-jars/`
- **Set verde finale (`PASS`, `rc=0`):** **128 jar** (**163 `modId` unici** top-level, **13 / 13 master suite attive — TUTTE!**):
  - **Suite verdi (13 / 13):**
    - **`Mekanism-Suite-26.4.jar` (RICONQUISTATA W14! 6 mod: `mekanism`, `mekanismadditions`, `mekanismcurios`, `mekanismgenerators`, `mekanismtools`, `morenucleosynthesizerrecipes`)**
    - `AE2-Suite-26.4.jar` (7 mod)
    - `McJty-Suite-26.4.jar` (5 mod)
    - `Cucumber-Suite-26.4.jar` (3 mod)
    - `Immersive-Suite-26.4.jar` (4 mod)
    - `Moogs-Suite-26.4.jar` (4 mod)
    - `Sophisticated-Suite-26.4.jar` (3 mod)
    - `Fuzs-Suite-26.4.jar` (6 mod)
    - `Darkhax-Suite-26.4.jar` (4 mod)
    - `FTB-Core-Suite-26.4.jar` (2 mod)
    - `Compass-Suite-26.4.jar` (2 mod)
    - `Puffish-Suite-26.4.jar` (2 mod)
    - `Xaero-Suite-26.4.jar` (2 mod)
  - **Nuovi mod verificati verdi in W14 (+4 mod):**
    - Da `Mekanism-Suite-26.4.jar`: **`mekanismcurios`** (`Mekanism Curios initialized successfully.`)
    - Da `_build/port-26-jars/`: **`primity`**, **`endercore`**, **`enderio`** (incluso plugin Jade `EIOJadePlugin`!)
- **AOT Cache JDK 26 (`w14_jdk26.aot`, `213,123,072` byte / `203.3 MB`):**
  - **No AOT (Attempt 4, fresh world):** Wall-to-`Done` **`90.684 s`**, MC `Done` **`11.302 s`**, Total Wall **`95.038 s`**, RSS/Peak/Private **`3577.1 / 3682.8 / 3648.7 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`93.485 s`**, MC `Done` **`2.491 s`**, Total Wall **`120.667 s`**, RSS/Peak/Private **`3085.4 / 3173.0 / 3142.4 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`73.634 s`** (**-17.05 s / -18.8%** vs Attempt 4!), MC `Done` **`1.430 s`**, Total Wall **`77.913 s`**, RSS/Peak/Private **`3175.8 / 3451.6 / 3256.7 MB`** (**-401.3 / -231.2 / -392.0 MB** vs Attempt 4!)
  - *Nota metodologica:* Attempt 4 ha creato `w14_final_world` da zero (`mc=11.302s`), mentre `w14_aot_train` (`mc=2.491s`) e `w14_aot_run` (`mc=1.430s`) hanno caricato lo stesso mondo già generato.

---

## 2. Sequenza tentativi di isolamento (132 → 128 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 132 | FAIL (`rc=0`) | `2.941s` | Mismatch dipendenze FML: `occultism` richiede `modonomicon >= 2.28.1` (presente `2.28.0`); `expandability` (Jar-in-Jar dentro `artifacts-neoforge-15.1.3.jar`) richiede `minecraft [26.3,26.4)` (presente `26.4`). Quarantenati `occultism` e `artifacts`. |
| 2 | 130 | FAIL (`rc=0`) | `60.661s` | `Mekanism-Suite-26.4.jar` **supera** FML/mixin/costruzione! Unici **2 errori** nell'intero `RegistryDataLoader`, entrambi da `bronze`: `minecraft:adventure/lighten_up` e `minecraft:husbandry/wax_off` (`Not a JSON object: [...]` per `location`). Superati invece `bronze:trowel/*` e `bronze:recipes/*`! Quarantenato `bronze`. |
| 3 | 129 | TIMEOUT (`rc=1`) | `180.188s` | `biolith` **supera** `Commands.<init>` (fix W14 confermato!), ma crasha in `DedicatedServer.initServer` su mixin `biolith.mixins.json:MixinMaterialSystem`: `@WrapOperation biolith$injectSurfaceBuilders` non trova `buildSurface` in `net/minecraft/world/level/levelgen/material/MaterialSystem`. Il thread non-daemon di `spark` ha mantenuto viva la JVM fino al timeout. Quarantenato `biolith` e resettato `w14_final_world`. |
| **4** | **128** | **PASS (`rc=0`)** | **`Done (11.302s)!` (wall `90.684s`)** | **Boot completo in solitaria su mondo pulito, 13/13 master suite attive, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (128 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 4 (no AOT, fresh world) | `0` | `90.684` | `11.302` | `95.038` | `3577.1` | `3682.8` | `3648.7` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `93.485` | `2.491` | `120.667` | `3085.4` | `3173.0` | `3142.4` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`73.634`** | **`1.430`** | **`77.913`** | **`3175.8`** | **`3451.6`** | **`3256.7`** |

- **Archivio AOT generato:** `w14_jdk26.aot` = **`213,123,072` byte (`203.3 MB`)** (vs `200.1 MB` in W13, `198.4 MB` in W12, `197.1 MB` in W11).

### Comandi verificati (Attempt 4, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w14_aot_run.out.log`)
- `Found 2 early service jars (out of 195) in 119ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[de.to.me.MekanismCurios/]: Mekanism Curios initialized successfully.`
- `[YetAnotherConfigLib/]: Deserializing PrimityConfig`
- `Ender IO 1.0.0.0-port-26.4+51b5c4ad37 (enderio)` + Jade plugin `com.enderio.enderio.compat.jade.EIOJadePlugin`
- `Loaded 9858 advancements` (vs `8850` in W13: **+1008**, vs `8746` in W12: **+1112**, vs `7739` in W8: **+2119**)
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 83 compression chains, with 12 overrides.` (vs `74` in W13: **+9**)
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `384 items in 8 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, xpbook=2`.

---

## 4. Elementi residui quarantenati / follow-up

1. **`occultism-26.4-neoforge-1.272.1.jar`:** richiede `modonomicon >= 2.28.1` (nel bundle `bump-jars` è presente `2.28.0`).
2. **`artifacts-neoforge-15.1.3.jar`:** il Jar-in-Jar `META-INF/jarjar/expandability-neoforge-16.0.0.jar` dichiara `minecraft [26.3,26.4)`.
3. **`bronze-neoforge-2.3.0+26.4.jar`:** fixati `bronze:trowel/*` e `bronze:recipes/*`; restano solo i 2 override advancement vanilla `minecraft:adventure/lighten_up` e `minecraft:husbandry/wax_off` (`location` come array JSON invece di oggetto).
4. **`biolith-neoforge-3.8.0-beta.2+26.3.99cccd3.jar`:** fixato `Commands.<init>`; resta `MixinMaterialSystem` (`@WrapOperation biolith$injectSurfaceBuilders` non trova `buildSurface` in `net/minecraft/world/level/levelgen/material/MaterialSystem`).
5. **Warning non bloccanti:**
   - `JarSelector`: `Attempted to select a dependency jar for JarJar which was passed in as source: endercore` (`enderio` include `endercore` via JarJar mentre `endercore` è anche passato in `mods/`).
   - `ironjetpacks` (in `Cucumber-Suite-26.4.jar`): `Cannot get config value before config is loaded.` durante `RecipeManagerLoadingEvent`, catturato da `Cucumber Library` (nessun crash).

---

## 5. Pulizia finale
- Giunzione `server-w14-jdk26\libraries` smontata in sicurezza (`cmd /c rmdir`).
- Directory temporanea `_build/port-26-runtime/server-w14-jdk26/` (incl. `mods/`, `quarantine/`, `w14_final_world/`, `config/`, `w14_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
