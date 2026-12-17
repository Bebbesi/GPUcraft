# Wave 21 — MC 26.4 Final Mega Integration Test Report (JDK 26 + 18/18 Suites + 7 Fixed W21 Jars + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** equivalente Python di `port/platform/run-server.ps1` (drain completo stdout/stderr per riga su thread dedicati) `-JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w21-jdk26" -World w21_mega_world -MaxMemGB 6 -Port 25586`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w21-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (verificato con `tomllib`, 0 duplicati `modId`):** **166 jar** (**232 `modId` unici** dichiarati in `[[mods]]` + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`):
  - **18 / 18** master suite da `_build/port-26-merged/` (`AE2-Suite-26.4.candidate.jar` 8 mod, `Macaws-Suite-26.4.jar` 11 mod, `Yungs-Suite-26.4.jar` 12 mod, `Titanium-Suite-26.4.jar` 3 mod, `Mystical-Suite-26.4.jar` 2 mod + le 13 suite stabili)
  - **51** jar da `_build/port-26-jars/` (inclusi tutti e 7 i jar fixati in W21 + `rhino`; esclusi tutti i sub-jar nelle 18 suite, client-only e `InventoryProfilesNext`/`libIPN`)
  - **22** jar da `_build/port-26-extra-bump/` (esclusi client-only e `pipez`/`easy-villagers`)
  - **75** jar da `_build/port-26-bump-jars/` (esclusi client-only e `modonomicon 2.28.0` duplicato)
  - *(Non inclusa la `EnderIO-Suite-26.4.jar` nota come rotta; mantenuti `endercore` + `enderio` separati.)*
- **Set verde finale (`PASS`, `rc=0`):** **148 jar** (**200 `modId` unici** + 2 library jar, **+19 jar** rispetto a W18!) — **15 / 18 master suite attive** (vs `14 / 18` in W18):
  - **Suite verdi (15 / 18):**
    - **`AE2-Suite-26.4.jar`** (**8 mod — PROMOSSA da `.candidate.jar`!**)
    - **`Macaws-Suite-26.4.jar`** (**11 mod — NUOVA VERDE in W21!**)
    - `Iceberg-Suite-26.4.jar` (6 mod)
    - `Mekanism-Suite-26.4.jar` (6 mod)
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
  - **Nuovo jar individuale W21 verificato verde (`PASS`):**
    - **`valhelsia_core-neoforge-26.4-1.1.7.jar`** (`valhelsia_core`)
  - **Promozione `AE2-Suite-26.4.candidate.jar` → `AE2-Suite-26.4.jar`:** **ESEGUITA.** Tutti i 47 advancement `extendedae:recipes/misc/*` di W18 sono risolti! Live boot verde (`Done (7.660s)!`, `rc=0`), AOT Train e AOT Run verdi (`rc=0`). `AE2-Suite-26.4.candidate.jar` (`16,785,936` byte) ha sostituito `AE2-Suite-26.4.jar` (`10,447,632` byte); `.candidate.jar` eliminato.
- **AOT Cache JDK 26 (`w21_jdk26.aot`, `219,938,816` byte / `209.7 MB`):**
  - **No AOT (Attempt 11, fresh world):** Wall-to-`Done` **`114.346 s`**, MC `Done` **`7.660 s`**, Total Wall **`120.972 s`**, RSS/Peak/Private a `Done` **`3892.8 / 4801.8 / 4018.3 MB`** (max: `4801.7 / 4801.8 / 4973.4 MB`)
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`126.634 s`**, MC `Done` **`3.010 s`**, Total Wall **`153.918 s`**, RSS/Peak/Private a `Done` **`3797.2 / 4265.0 / 3857.7 MB`** (max: `4276.9 / 4278.1 / 4367.2 MB`)
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`102.774 s`** (**-11.572 s / -10.1%** vs Attempt 11, **-23.860 s / -18.8%** vs AOT Train), MC `Done` **`1.482 s`**, Total Wall **`109.125 s`**, RSS/Peak/Private a `Done` **`3488.8 / 4347.7 / 3697.6 MB`** (max: `4346.5 / 4347.7 / 4980.3 MB`)

---

## 2. Sequenza tentativi di isolamento (166 → 148 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 166 | FAIL (`rc=1`) | `2.769s` | FML: `expandability` (JiJ dentro `artifacts-neoforge-15.1.3.jar`) richiede `minecraft [26.3,26.4)` (attuale `26.4`); `justhammers` (`bump-jars`) richiede `nanitelibrary` mancante. Quarantenati `just-hammers` e `artifacts`. |
| 2 | 164 | FAIL (`rc=1`) | `8.539s` | Mixin: `kubejs.mixins.json:RecipeManagerMixin` (`Super class ContextAwareReloadListener not found in RecipeManager` — `DyeColorMixin` fixato!) e `subtle_effects.mixins.json:common.entity.CommonLivingEntityMixin` (`cancelFlyIntoWallClientSound` 0/1 succeeded — `EntityAccessor` fixato!). Quarantenati `kubejs`, `rhino`, `SubtleEffects`. |
| 3 | 161 | FAIL (`rc=1`) | `15.801s` | `Yungs-Suite-26.4.jar`: `betterdeserttemples.mixins.json:DisableVanillaPyramidsMixin` (`tryGenerateStructure` non trovato in `ChunkGenerator`). Quarantenata `Yungs-Suite`. |
| 4 | 160 | FAIL (`rc=1`) | `22.835s` | `constructMods`: `simplemagnets`, `trashcans`, `rechiseled` (`bump-jars`) lanciano `NoClassDefFoundError: IContainerFactory`. Quarantenati tutti e 3. |
| 5 | 157 | FAIL (`rc=1`) | `27.831s` | `RegisterEvent`: `BuildingWands` (`wands`, `bump-jars`) lancia `NoClassDefFoundError: IContainerFactory`. Quarantenato `BuildingWands`. *(Nota: `Macaws-Suite` e `Titanium-Suite` superano `constructMods` e `RegisterEvent`!)* |
| 6 | 156 | FAIL (`rc=1`) | `26.178s` | `RegisterEvent`: `itemcollectors` (`bump-jars`) lancia `NoClassDefFoundError: IContainerFactory` via `supermartijn642corelib`. Quarantenato `itemcollectors`. |
| 7 | 155 | FAIL (`rc=1`) | `75.955s` | `RegistryDataLoader`: `Unbound values` in `minecraft:worldgen/density_function` per `Incendium_26.3` e `Nullscape_26.3` (`minecraft:interpolated` rimosso in 26.4). Quarantenati `Incendium` e `Nullscape`. |
| 8 | 153 | FAIL (`rc=1`) | `79.997s` | `RegistryDataLoader`: **`AE2-Suite.candidate` e `Macaws-Suite` 100% verdi!** Restano 3 mod: `Titanium-Suite` (269 advancement `industrialforegoing:*` con `"recipe"` invece di `"recipes"`), `Mystical-Suite` (5 ricette: `enderio:copper_alloy_ingot` + `RegistryDataLoader$3 cannot be cast to HolderLookup$Provider`), `Re-Avaritia` (2 ricette `avaritia:eio_creative_*` verso `enderio:creative_power`). Quarantenati `Titanium-Suite`, `Mystical-Suite`, `Re-Avaritia`. |
| 9 | 150 | FAIL (`rc=1`) | `82.563s` | `Commands.<init>`: `cc-tweaked` supera `PermissionProviderCheck`! Resta `SuggestionBox`: `UnsupportedOperationException: Invalid suggestion type: CommandComputerCraft$$Lambda`. Quarantenato `cc-tweaked`. |
| 10 | 149 | FAIL (`rc=1`) | `82.573s` | `Commands.<init>`: `open-parties-and-claims` supera `PermissionProviderCheck`! Resta `SuggestionBox`: `UnsupportedOperationException: Invalid suggestion type: InvitePartyCommand$$Lambda`. Quarantenato `open-parties-and-claims`. |
| **11** | **148** | **PASS (`rc=0`)** | **`Done (7.660s)!` (wall `114.346s`)** | **Boot completo in solitaria su mondo pulito: 15/18 master suite attive (incluse `AE2-Suite.candidate` 8 mod e `Macaws-Suite` 11 mod!) + `valhelsia_core` + 200 `modId` unici, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (148 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 11 (no AOT, fresh world) | `0` | `114.346` | `7.660` | `120.972` | `3892.8` | `4801.8` | `4018.3` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `126.634` | `3.010` | `153.918` | `3797.2` | `4278.1` | `3857.7` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`102.774`** | **`1.482`** | **`109.125`** | **`3488.8`** | **`4347.7`** | **`3697.6`** |

- **Archivio AOT generato:** `w21_jdk26.aot` = **`219,938,816` byte (`209.7 MB`)** (vs `207.6 MB` in W18, `206.6 MB` in W16, `205.5 MB` in W15, `203.3 MB` in W14).

### Comandi verificati (Attempt 11, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w21_attempt11.out.log` / `w21_aot_run.out.log`)
- `Found 2 early service jars (out of 215) in 80ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 11558 advancements` (vs `10854` in W18: **+704**)
- `[CompressionService] Initialised bulk compression. Gathered 93 compression chains, with 12 overrides.` (vs `92` in W18)
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions`
- Warning non bloccante invariato: `386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`.

---

## 4. Stato follow-up residui dopo W21

### Suite ancora quarantenate (3 / 18 + `EnderIO-Suite` storica)
1. **`Yungs-Suite-26.4.jar`:** `betterdeserttemples.mixins.json:DisableVanillaPyramidsMixin` (`tryGenerateStructure` non trovato in `ChunkGenerator`).
2. **`Titanium-Suite-26.4.jar`:** `constructMods` e `RegisterEvent` **superati**! Restano 269 advancement `industrialforegoing:*` con formato pre-26.4 (`"recipe"` invece di `"recipes": [...]`).
3. **`Mystical-Suite-26.4.jar`:** `worldgen/feature` **superato**! Restano 5 ricette: `enderio:copper_alloy_ingot` mancante + `ClassCastException: RegistryDataLoader$3 cannot be cast to HolderLookup$Provider`.

### Mod individuali W21 quarantenati (6 / 7)
- **`artifacts-neoforge-15.1.3.jar`:** `META-INF/jarjar/expandability-neoforge-16.0.0.jar` dichiara `minecraft [26.3,26.4)` invece di `>=26.3`.
- **`kubejs-neoforge-26.4-8.0.6.jar`** (+ `rhino`): `DyeColorMixin` **superato**! Resta `RecipeManagerMixin` (`ContextAwareReloadListener` non è superclasse di `RecipeManager`).
- **`SubtleEffects-neoforge-26.4-1.15.3.jar`:** `EntityAccessor` **superato**! Resta `CommonLivingEntityMixin.cancelFlyIntoWallClientSound` (0/1 succeeded).
- **`Re-Avaritia-neoforge-26.4-1.4.4-release.jar`:** `neoforge:compound` **superato**! Restano 2 ricette `avaritia:eio_creative_*` che referenziano `enderio:creative_power` inesistente.
- **`cc-tweaked-26.4-forge-1.122.0.jar`:** `PermissionProviderCheck` **superato**! Resta `SuggestionBox` (`CustomSuggestion` wrapper richiesto per `CommandComputerCraft$$Lambda`).
- **`open-parties-and-claims-neoforge-26.4-0.34.1.jar`:** `PermissionProviderCheck` **superato**! Resta `SuggestionBox` (`CustomSuggestion` wrapper richiesto per `InvitePartyCommand$$Lambda`).

---

## 5. Pulizia finale
- Giunzione `server-w21-jdk26\libraries` smontata in sicurezza (`cmd /c rmdir`).
- Directory temporanea `_build/port-26-runtime/server-w21-jdk26/` (incl. `mods/`, `quarantine/`, `w21_mega_world/`, `config/`, `w21_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
