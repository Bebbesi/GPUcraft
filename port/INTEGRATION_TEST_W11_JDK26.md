# Wave 11 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 10/12 Suites + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w11-jdk26" -World w11_bundle_world -MaxMemGB 6 -Port 25579`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w11-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Nuove suite mergeate in `_build/port-26-merged/` (0 split packages, 0 collisioni risorse, 0 warning):**
  - `McJty-Suite-26.4.jar` (5 mod: `mcjtylib`, `rftoolsbase`, `rftoolsbuilder`, `rftoolsutility`, `xnet`; 1363 classi, 4 regole AT, 3 JSON uniti, `4,413,073` byte, SHA-256 `2b90b64379875455bb39a257d8f76e83150d611ef8262c16c98acc7af1ba883f`)
  - `Cucumber-Suite-26.4.jar` (3 mod: `cucumber`, `extendedcrafting`, `ironjetpacks`; 359 classi, 11 regole AT, `1,080,510` byte, SHA-256 `742b797ff271165f5f179aaaf2728737c31e97565d436f76f847c93815db42b6`)
- **Set iniziale (0 duplicati `modId`):** **135 jar** (**165 `modId` unici**):
  - **12** suite merged (`Mekanism-Suite`, `AE2-Suite.candidate`, `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, `Compass-Suite`, `Puffish-Suite`, `Sophisticated-Suite`, `Moogs-Suite`, `Xaero-Suite`, `McJty-Suite`, `Cucumber-Suite`)
  - **42** jar da `_build/port-26-jars/` (24 W8 verdi + 4 W8 fixati + 14 nuovi W9/W10)
  - **18** jar da `_build/port-26-extra-bump/` (10 W8 verdi + 8 nuovi W9/W10)
  - **63** jar `BUMP` server-side da `_build/port-26-bump-jars/` (saltati i 23 client-only, i 16 non funzionanti e i 6 già contenuti in `Moogs-Suite`/`Xaero-Suite`/`Darkhax-Suite`)
- **Set verde finale (`PASS`, `rc=0`):** **126 jar** (**145 `modId` unici**, **10 / 12 suite attive**, **+20 jar rispetto ai 106 di Wave 8!**):
  - **Suite verdi (10):** `Mekanism-Suite`, `AE2-Suite` (W8), `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, `Compass-Suite`, `Puffish-Suite`, **`Sophisticated-Suite`** (W10 fix confermato!), `Moogs-Suite`, `Xaero-Suite`
  - **Suite NON promossa:** `AE2-Suite-26.4.candidate.jar` (4 nuovi addon falliscono `RegistryDataLoader` per `minecraft:recipe_unlocked` con `"recipe"` invece di `"recipes"`; tenuta `AE2-Suite-26.4.jar` W8 e `.candidate.jar` **non** promossa)
  - **Nuovi jar W11 verificati verdi (+20 vs W8):**
    - Suite W10 fixata: `Sophisticated-Suite-26.4.jar` (3 mod)
    - Fix W8 verificati verdi (4/4): `immersive_optimization`, `alternate_current`, `Aquaculture`, `battle-towers`
    - Nuovi W9/W10 da `port-26-jars` (7): `sit`, `xptome`, `FramedBlocks`, `apollib`, `lithostitched`, `khazodacore`, `improved-village-placement`, `[neoforge]ctov-26-4-4.2.2b-dev-shadow.jar` (8 jar!)
    - Nuovi W9/W10 da `port-26-extra-bump` (6): `Structory`, `Explorify`, `HopoBetterMineshaft`, `HopoBetterRuinedPortals`, `HopoBetterUnderwaterRuins`, `MoogsNetherStructures`
    - Da `McJty-Suite` splittata (1): `mcjtylib`
- **AOT Cache JDK 26 (`w11_jdk26.aot`, `206,700,544` byte / `197.1 MB`):**
  - **No AOT (Attempt 7, fresh world):** Wall-to-`Done` **`65.025 s`**, MC `Done` **`9.510 s`**, Total Wall **`68.118 s`**, RSS/Peak/Private **`3498.9 / 3504.7 / 3611.3 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`71.313 s`**, MC `Done` **`2.466 s`**, Total Wall **`94.828 s`**, RSS/Peak/Private **`3266.4 / 3688.5 / 3340.6 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`51.162 s`** (**-13.86 s / -21.3%** vs Attempt 7), MC `Done` **`1.172 s`**, Total Wall **`54.302 s`**, RSS/Peak/Private **`3963.0 / 3968.6 / 4376.4 MB`**
  - *Nota metodologica:* `w11_attempt7` ha creato `w11_bundle_world` da zero (`mc=9.510s`), mentre `w11_aot_train` (`mc=2.466s`) e `w11_aot_run` (`mc=1.172s`) hanno caricato lo stesso mondo già generato; il risparmio pre-`Done` riflette l'effetto combinato di AOT cache e filesystem cache a caldo.

---

## 2. Sequenza tentativi di isolamento (135 → 126 jar)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 135 | FAIL (`rc=0`) | `8.766s` | Mismatch range `neoforge.mods.toml`: `biolith` (`minecraft [26.3,26.4)`), `ironjetpacks` (`minecraft [26.1.2,26.2)`), `rftoolsbuilder` (`minecraft [26.3,26.3]`), `mekanismcurios` (`curios [18,)` vs `18.0.0-beta.2+26.4`). Quarantenati `biolith`, `mekanismcurios`, e sostituite `McJty-Suite` / `Cucumber-Suite` con i 6 sub-jar compatibili. |
| 2 | 137 | FAIL (`rc=0`) | `45.862s` | `RegisterEvent`: `rftoolsbase` lancia `NoClassDefFoundError: net/minecraft/client/gui/screens/inventory/AbstractContainerScreen`. Quarantenati `rftoolsbase`, `rftoolsutility` e `xnet` (dipendono da `rftoolsbase`; tenuto `mcjtylib`). |
| 3 | 134 | FAIL (`rc=0`) | `63.227s` | `RegistryDataLoader`: `Incendium` (`density_function` pre-26.4: `final_density`, `huge_tunnel`, `tunnels`, `web1`, `web2`), `Nullscape` (`density_function` pre-26.4: `brittleness/shatter`, `minecraft:end/map_simple_terrain`, `noise_settings/final_density`, `porosity/cheese`, `sharpness/points`, `special/hollow`), `bronze` (`bronze:tin_vein`: `minecraft:random_offset` sconosciuto). Quarantenati tutti e 3. |
| 4 | 131 | TIMEOUT (harness) | `180.193s` | Bug nell'harness `run_w11.ps1` (drenava 1 sola riga stdout per tick da 25ms, saturando la pipe sui log verbosi di `RegistryDataLoader`). Corretto l'harness con loop `while ($IsCompleted)`. |
| 4b | 131 | FAIL (`rc=0`) | `44.118s` | `RegistryDataLoader`: `No key recipes in MapLike[{"recipe":"..."}]` su 4 nuovi addon in `AE2-Suite.candidate` (`megacells` 68, `appflux` 50, `merequester` 3, `aeinfinitybooster` 2), `comforts` (65) e `mcwpaths` (26); `morenucleosynthesizerrecipes` (36): `No key ingredient` in nucleosynthesizing. Ripristinata `AE2-Suite-26.4.jar` W8 (`.candidate.jar` **non** promossa) e quarantenati `comforts`, `mcw-paths`, `morenucleosynthesizerrecipes`. |
| 5 | 128 | FAIL (`rc=0`) | `43.440s` | `ReloadableServerResources.<init>`: `Cucumber` (`cucumber.mixins.json:RecipeManagerMixin`: `@Shadow field registries` non trovato in `RecipeManager`). Quarantenati `Cucumber` ed `ExtendedCrafting` (dipende da `Cucumber`). |
| 6 | 126 | FAIL post-`Done` | `Done (9.880s)!` | Tutti i 126 jar caricati fino a `Done`, poi `oalgocraft-core` ha richiesto `config/oalgocraft/ages.json` assente nella directory isolata. Copiati `ages.json` e `age_unlock_quests.json` dal worktree e resettato `w11_bundle_world`. |
| **7** | **126** | **PASS (`rc=0`)** | **`Done (9.510s)!` (wall `65.025s`)** | Boot completo in solitaria su mondo pulito, tutti i comandi verificati e `stop` pulito! |

---

## 3. Benchmark runtime & AOT Cache (126 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 7 (no AOT, fresh world) | `0` | `65.025` | `9.510` | `68.118` | `3498.9` | `3504.7` | `3611.3` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `71.313` | `2.466` | `94.828` | `3266.4` | `3688.5` | `3340.6` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`51.162`** | **`1.172`** | **`54.302`** | **`3963.0`** | **`3968.6`** | **`4376.4`** |

- **Archivio AOT generato:** `w11_jdk26.aot` = **`206,700,544` byte (`197.1 MB`)** (vs `185.3 MB` in Wave 8).

### Comandi verificati (sia in Attempt 7 sia in AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w11_aot_run.log`)
- `Found 2 early service jars (out of 193) in 46ms`
- `Loaded 8462 advancements` (vs `7739` in Wave 8: **+723 advancement**)
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[puffish_skills] Mod configuration loaded successfully!`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `119 items in 3 namespaces fall back to fallback_age=16: easy_mob_farm=65, modularrouters=52, xpbook=2`.

---

## 4. Elementi quarantenati / follow-up (non promossi)

1. **`AE2-Suite-26.4.candidate.jar` (NON promossa):** i 4 nuovi addon (`megacells` 68, `appflux` 50, `merequester` 3, `aeinfinitybooster` 2) hanno ancora `"recipe"` invece di `"recipes"` nel trigger `minecraft:recipe_unlocked`. Fix meccanico nei JSON di advancement sbloccherà l'intera suite da 7 mod.
2. **Version-range `neoforge.mods.toml` (4):** `biolith` (`minecraft [26.3,26.4)`), `ironjetpacks` (`minecraft [26.1.2,26.2)`), `rftoolsbuilder` (`minecraft [26.3,26.3]`), `mekanismcurios` (`curios [18,)` vs `18.0.0-beta.2+26.4`).
3. **Client class leak server-side (1 + 2 dipendenti):** `rftoolsbase` (`NoClassDefFoundError: AbstractContainerScreen` in `RegisterEvent`) + `rftoolsutility`, `xnet`.
4. **Mixin rotto in MC 26.4 (1 + 1 dipendente):** `Cucumber` (`RecipeManagerMixin` `@Shadow registries`) + `ExtendedCrafting`.
5. **Datapack schema pre-26.4 (6):**
   - `recipe_unlocked` (`"recipe"` → `"recipes"`): `comforts` (65), `mcw-paths` (26).
   - Nucleosynthesizer (`No key ingredient`): `morenucleosynthesizerrecipes` (36).
   - Density function pre-26.4: `Incendium`, `Nullscape`.
   - Placed feature (`minecraft:random_offset`): `bronze` (`bronze:tin_vein`).

---

## 5. Warning non bloccanti osservati
- `Explorify`, `HopoBetterMineshaft`, `Structory`, `HopoBetterUnderwaterRuins`, `HopoBetterRuinedPortals`: warning `lowcodefml` deprecato (non bloccante).
- `mr_battle_towers`, `improved_village_placement`: warning `pack.mcmeta` (`min_format` / `max_format` mancanti), fallback automatico.
- `lithostitched`: warning overlay `apollib:config` condition codec non registrato, fallback a overlay vuoti.

---

## 6. Pulizia finale
- `_build/port-26-runtime/server-w11-jdk26/` rimossa integralmente (giunzione `libraries` smontata in sicurezza, rimossi `mods/`, `w11_bundle_world/`, `config/`, `w11_jdk26.aot`).
- `_build/port-26-runtime/server/libraries` intatta.
- Nessun processo Java rimasto attivo tra quelli avviati dal test.
- `AE2-Suite-26.4.jar` W8 e `AE2-Suite-26.4.candidate.jar` lasciate invariate (nessuna promozione).
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
