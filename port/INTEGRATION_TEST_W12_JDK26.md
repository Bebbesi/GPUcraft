# Wave 12 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 10/13 Suites + Promoted AE2-Suite + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w12-jdk26" -World w12_final_world -MaxMemGB 6 -Port 25580`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w12-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **127 jar** (**162 `modId` unici** top-level):
  - **13** master suite da `_build/port-26-merged/`: `Mekanism-Suite` (6 mod), `AE2-Suite.candidate` (7 mod), `McJty-Suite` (5 mod), `Cucumber-Suite` (3 mod), `Immersive-Suite` (4 mod, **NUOVA**), `Sophisticated-Suite` (3 mod), `Fuzs-Suite` (6 mod), `Darkhax-Suite`, `FTB-Core-Suite`, `Compass-Suite`, `Puffish-Suite`, `Moogs-Suite` (4 mod, espansa con `mns`), `Xaero-Suite`
  - **36** jar da `_build/port-26-jars/` (24 W8 verdi esclusi `immersive_*`, 8 W9/W10/W11 verdi, + 4 fix W12: `biolith`, `comforts`, `mcw-paths`, `bronze`)
  - **15** jar da `_build/port-26-extra-bump/` (escluso `MoogsNetherStructures`, ora dentro `Moogs-Suite-26.4.jar`)
  - **63** jar `BUMP` server-side da `_build/port-26-bump-jars/`
- **Set verde finale (`PASS`, `rc=0`):** **130 jar** (142 mod/container nel classloader FML incl. `minecraft`, `neoforge`, JarInJar; **10 / 13 master suite attive**, **+4 jar / +11 mod effettivi** rispetto a Wave 11!):
  - **Suite verdi (10):**
    - **`AE2-Suite-26.4.jar` (PROMOSSA! 7 mod: `ae2`, `ae2wtlib`, `megacells`, `appflux`, `merequester`, `aeinfinitybooster`, `glodium`)**
    - **`Immersive-Suite-26.4.jar` (NUOVA! 4 mod: `immersive_aircraft`, `immersive_armors`, `immersive_machinery`, `immersive_optimization`)**
    - **`Moogs-Suite-26.4.jar` (ESPANSA! 4 mod: `moogs_structures`, `mes`, `mvs`, `mns`)**
    - `Sophisticated-Suite-26.4.jar` (3 mod)
    - `Fuzs-Suite-26.4.jar` (6 mod)
    - `Darkhax-Suite-26.4.jar` (4 mod)
    - `FTB-Core-Suite-26.4.jar`
    - `Compass-Suite-26.4.jar`
    - `Puffish-Suite-26.4.jar`
    - `Xaero-Suite-26.4.jar`
  - **Suite splittate / non verdi come bundle unico (3, tenute intatte in `_build/port-26-merged/`):**
    - `Mekanism-Suite-26.4.jar` (6 mod): `mekanismcurios` crasha su mixin `ContainerTypeRegistryObjectMixin` → splittata nei **5 sub-jar verdi** (`Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, **`morenucleosynthesizerrecipes`**!)
    - `McJty-Suite-26.4.jar` (5 mod): `rftoolsutility` (`CommandSetBuffs`) e `xnet` (`TestSetupCommand`) falliscono validazione comandi MC 26.4 → splittata nei **3 sub-jar verdi** (`mcjtylib`, **`rftoolsbase`**, **`rftoolsbuilder`**!)
    - `Cucumber-Suite-26.4.jar` (3 mod): `ironjetpacks` manca del tag `ironjetpacks:none` e `cucumber` (`ModCommands`) usa predicato lambda invece di `PermissionProviderCheck` → quarantenati tutti e 3 (`extendedcrafting` dipende da `cucumber`)
  - **Nuovi jar W12 verificati verdi:**
    - Da `AE2-Suite` promossa: `megacells`, `appflux`, `merequester`, `aeinfinitybooster`, `glodium`
    - Da `Mekanism-Suite` splittata: `morenucleosynthesizerrecipes`
    - Da `McJty-Suite` splittata: `rftoolsbase`, `rftoolsbuilder`
    - Fix individuali W12 verdi (2/4): **`comforts`**, **`mcw-paths`**
- **PROMOZIONE `AE2-Suite-26.4.candidate.jar` → `AE2-Suite-26.4.jar`:**
  - **ESEGUITA** dopo boot live `PASS` (`rc=0`, `Done (7.738s)!`, `[CompressionService] Gathered 63 compression chains, with 12 overrides.`)
  - Dimensione: **`10,447,632` byte**
  - SHA-256: `357bdca10b18e206e60cd3fd7b2660d57ac2972a6675ec8e309a2a1b842cc71c` (vecchio `46c25b88678eac62737aeb1fa262c5d1d36309aa5d2a257c1902dcbb88aa2cc8` sovrascritto)
  - `AE2-Suite-26.4.candidate.jar` eliminato.
- **AOT Cache JDK 26 (`w12_jdk26.aot`, `208,011,264` byte / `198.4 MB`):**
  - **No AOT (Attempt 8, fresh world):** Wall-to-`Done` **`57.068 s`**, MC `Done` **`7.738 s`**, Total Wall **`61.608 s`**, RSS/Peak/Private **`4657.3 / 4690.7 / 4861.5 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`67.554 s`**, MC `Done` **`2.952 s`**, Total Wall **`89.832 s`**, RSS/Peak/Private **`3680.3 / 3689.9 / 3743.2 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`46.891 s`** (**-10.18 s / -17.8%** vs Attempt 8; **-4.27 s** vs W11 126-jar AOT Run!), MC `Done` **`1.168 s`**, Total Wall **`51.293 s`**, RSS/Peak/Private **`4613.1 / 4711.2 / 4807.3 MB`**
  - *Nota metodologica:* Attempt 8 ha creato `w12_final_world` da zero (`mc=7.738s`), mentre `w12_aot_train` (`mc=2.952s`) e `w12_aot_run` (`mc=1.168s`) hanno caricato lo stesso mondo già generato.

---

## 2. Sequenza tentativi di isolamento (127 → 130 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 127 | FAIL (`rc=0`) | `14.926s` | `biolith.mixins.json:MixinMinecraftServer`: `@WrapOperation` di `biolith$prependMaterialRules` ha firma obsoleta (parametri `boolean, long` rimossi da `ServerLevel.<init>` in MC 26.4). Quarantenato `biolith`. |
| 2 | 126 | FAIL (`rc=0`) | `20.103s` | `Mekanism-Suite-26.4.jar`: `mekanismcurios.mixins.json:ContainerTypeRegistryObjectMixin` non trova il target `lambda$tryOpenGui$0` in `Mekanism-26.4-10.8.0.homebaked.jar`. Sostituita con i 5 sub-jar (`Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, `morenucleosynthesizerrecipes`), escluso `mekanismcurios`. |
| 3 | 130 | FAIL (`rc=0`) | `37.509s` | `RegistryDataLoader`: unico errore residuo `Unbound values in registry minecraft:worldgen/feature: [bronze:ore_tin, bronze:ore_tin_small, bronze:tin_vein]`. Quarantenato `bronze`. |
| 4 | 129 | FAIL (`rc=0`) | `39.613s` | `ReloadableServerResources.loadResources` → `DataComponentInitializers.build`: `ironjetpacks` dentro `Cucumber-Suite-26.4.jar` lancia `Missing tag TagKey[minecraft:item / ironjetpacks:none]`. Sostituita con `Cucumber` + `ExtendedCrafting`, escluso `ironjetpacks`. |
| 5 | 130 | FAIL (`rc=0`) | `40.102s` | `Commands.<init>` → `SuggestionBox.fromFullTree`: `Cucumber` lancia `UnsupportedOperationException: Unsupported predicate: com.blakebr0.cucumber.command.ModCommands$$Lambda, use PermissionProviderCheck instead` (superato invece il crash `RecipeManagerMixin` di W11). Quarantenati `Cucumber` ed `ExtendedCrafting`. |
| 6 | 128 | FAIL (`rc=0`) | `39.868s` | `Commands.<init>` → `SerializableArgument.castOrThrow`: `Invalid argument type: integer()`. Scan bytecode: `mcjty/rftoolsutility/commands/CommandSetBuffs.class` (`IntegerArgumentType`, `StringArgumentType`) dentro `McJty-Suite-26.4.jar`. Sostituita con `mcjtylib`, `rftoolsbase`, `rftoolsbuilder`, `xnet`, escluso `rftoolsutility`. |
| 7 | 131 | FAIL (`rc=0`) | `41.140s` | `Commands.<init>` → `SuggestionBox.fromFullTree`: `mcjty.xnet.commands.TestSetupCommand$$Lambda` richiede `PermissionProviderCheck`. Quarantenato `xnet`. |
| **8** | **130** | **PASS (`rc=0`)** | **`Done (7.738s)!` (wall `57.068s`)** | **Boot completo in solitaria su mondo pulito, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (130 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 8 (no AOT, fresh world) | `0` | `57.068` | `7.738` | `61.608` | `4657.3` | `4690.7` | `4861.5` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `67.554` | `2.952` | `89.832` | `3680.3` | `3689.9` | `3743.2` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`46.891`** | **`1.168`** | **`51.293`** | **`4613.1`** | **`4711.2`** | **`4807.3`** |

- **Archivio AOT generato:** `w12_jdk26.aot` = **`208,011,264` byte (`198.4 MB`)** (vs `197.1 MB` in W11 e `185.3 MB` in W8).

### Comandi verificati (sia in Attempt 8 sia in AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w12_aot_run.out.log`)
- `Found 2 early service jars (out of 197) in 179ms`
- `Loaded 8746 advancements` (vs `8462` in W11: **+284**, vs `7739` in W8: **+1007**)
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 63 compression chains, with 12 overrides.`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `313 items in 7 namespaces fall back to fallback_age=16: megacells=110, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, xpbook=2`.

---

## 4. Elementi quarantenati / follow-up

1. **`biolith`:** `MixinMinecraftServer` (`@WrapOperation` firma `ServerLevel.<init>` pre-26.4 con parametri `boolean, long`).
2. **`mekanismcurios` (in `Mekanism-Suite-26.4.jar`):** `ContainerTypeRegistryObjectMixin` non trova `lambda$tryOpenGui$0`. Rimuoverlo dalla suite (o fixare il mixin) sbloccherà `Mekanism-Suite-26.4.jar` da 5/6 mod.
3. **`bronze`:** `Unbound values in registry minecraft:worldgen/feature: [bronze:ore_tin, bronze:ore_tin_small, bronze:tin_vein]`.
4. **`ironjetpacks` (in `Cucumber-Suite-26.4.jar`):** `Missing tag TagKey[minecraft:item / ironjetpacks:none]`.
5. **`cucumber` + `extendedcrafting` (in `Cucumber-Suite-26.4.jar`):** `com.blakebr0.cucumber.command.ModCommands$$Lambda` → usare `PermissionProviderCheck`.
6. **`rftoolsutility` (in `McJty-Suite-26.4.jar`):** `CommandSetBuffs` usa `IntegerArgumentType` / `StringArgumentType` non accettati da `SerializableArgument.castOrThrow`.
7. **`xnet` (in `McJty-Suite-26.4.jar`):** `TestSetupCommand$$Lambda` → usare `PermissionProviderCheck`.

---

## 5. Pulizia finale
- Giunzione `server-w12-jdk26\libraries` smontata in sicurezza.
- Directory temporanea `_build/port-26-runtime/server-w12-jdk26/` (incl. `mods/`, `w12_final_world/`, `config/`, `w12_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
