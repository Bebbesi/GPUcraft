# Wave 13 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 12/13 Suites + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w13-jdk26" -World w13_final_world -MaxMemGB 6 -Port 25581`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w13-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **127 jar** (**163 `modId` unici** top-level):
  - **13 / 13** master suite da `_build/port-26-merged/`: `Mekanism-Suite` (6 mod, ricostruita W13), `AE2-Suite` (7 mod, promossa W12), `McJty-Suite` (5 mod, ricostruita W13), `Cucumber-Suite` (3 mod, ricostruita W13), `Immersive-Suite` (4 mod), `Moogs-Suite` (4 mod), `Sophisticated-Suite` (3 mod), `Fuzs-Suite` (6 mod), `Darkhax-Suite` (4 mod), `FTB-Core-Suite` (2 mod), `Compass-Suite` (2 mod), `Puffish-Suite` (2 mod), `Xaero-Suite` (2 mod)
  - **36** jar da `_build/port-26-jars/` (21 W8 verdi esclusi `immersive_*`, 3 fix W9/W10, 8 W9/W10/W11 verdi, 2 fix W12 verdi, + 2 fix W13: `biolith`, `bronze`)
  - **15** jar da `_build/port-26-extra-bump/` (escluso `MoogsNetherStructures`, dentro `Moogs-Suite-26.4.jar`)
  - **63** jar `BUMP` server-side da `_build/port-26-bump-jars/`
- **Set verde finale (`PASS`, `rc=0`):** **129 jar** (**160 `modId` unici** top-level, **12 / 13 master suite attive**, **+5 mod effettivi** rispetto a Wave 12!):
  - **Suite verdi (12 / 13):**
    - **`McJty-Suite-26.4.jar` (RICONQUISTATA W13! 5 mod: `mcjtylib`, `rftoolsbase`, `rftoolsbuilder`, `rftoolsutility`, `xnet`)**
    - **`Cucumber-Suite-26.4.jar` (RICONQUISTATA W13! 3 mod: `cucumber`, `extendedcrafting`, `ironjetpacks`)**
    - `AE2-Suite-26.4.jar` (7 mod)
    - `Immersive-Suite-26.4.jar` (4 mod)
    - `Moogs-Suite-26.4.jar` (4 mod)
    - `Sophisticated-Suite-26.4.jar` (3 mod)
    - `Fuzs-Suite-26.4.jar` (6 mod)
    - `Darkhax-Suite-26.4.jar` (4 mod)
    - `FTB-Core-Suite-26.4.jar` (2 mod)
    - `Compass-Suite-26.4.jar` (2 mod)
    - `Puffish-Suite-26.4.jar` (2 mod)
    - `Xaero-Suite-26.4.jar` (2 mod)
  - **Unica suite ancora splittata (1 / 13):**
    - `Mekanism-Suite-26.4.jar` (6 mod): `mekanismcurios` fallisce ancora su mixin `MekanismItemContainerMixin` (`@Shadow field stack` assente in `MekanismItemContainer`) → splittata nei **5 sub-jar verdi** (`Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, `morenucleosynthesizerrecipes`).
  - **Nuovi mod verificati verdi in W13 (+5 vs W12):**
    - Da `McJty-Suite-26.4.jar`: **`rftoolsutility`**, **`xnet`**
    - Da `Cucumber-Suite-26.4.jar`: **`cucumber`**, **`extendedcrafting`**, **`ironjetpacks`**
- **AOT Cache JDK 26 (`w13_jdk26.aot`, `209,780,736` byte / `200.1 MB`):**
  - **No AOT (Attempt 4, fresh world):** Wall-to-`Done` **`49.486 s`**, MC `Done` **`8.585 s`**, Total Wall **`52.521 s`**, RSS/Peak/Private **`3993.6 / 4096.0 / 4171.9 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`58.956 s`**, MC `Done` **`2.602 s`**, Total Wall **`80.749 s`**, RSS/Peak/Private **`3296.7 / 3406.9 / 3366.7 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`46.377 s`** (**-3.11 s / -6.3%** vs Attempt 4; **-0.51 s** vs W12 AOT Run nonostante **+5 mod**!), MC `Done` **`1.682 s`**, Total Wall **`49.405 s`** (**-1.89 s** vs W12), RSS/Peak/Private **`3951.7 / 3965.4 / 4340.1 MB`**
  - *Nota metodologica:* Attempt 4 ha creato `w13_final_world` da zero (`mc=8.585s`), mentre `w13_aot_train` (`mc=2.602s`) e `w13_aot_run` (`mc=1.682s`) hanno caricato lo stesso mondo già generato.

---

## 2. Sequenza tentativi di isolamento (127 → 129 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 127 | FAIL (`rc=0`) | `17.590s` | `Mekanism-Suite-26.4.jar`: `dev.tonimatas.mekanismcurios.mixins.MekanismItemContainerMixin` → `@Shadow field stack was not located in mekanism.common.inventory.container.item.MekanismItemContainer. No refMap loaded.` Sostituita con i 5 sub-jar (`Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, `morenucleosynthesizerrecipes`), escluso `mekanismcurios`. |
| 2 | 131 | FAIL (`rc=0`) | `35.232s` | `RegistryDataLoader`: **zero** errori da mod diversi da `bronze`. `bronze` supera `worldgen/feature` ma fallisce su `bronze:trowel/*` (`No key items in MapLike[{"type":"minecraft:tag",...}]`) e advancement `bronze:recipes/*` (incl. `minecraft:adventure/lighten_up`, `minecraft:husbandry/wax_off`). Quarantenato `bronze`. |
| 3 | 130 | FAIL (`rc=0`) | `34.198s` | `Commands.<init>` → `SerializableArgument.castOrThrow`: `Invalid argument type: string()`. Scan bytecode: `biolith` (`BiolithCommands.class`, `BiolithHelpCommand.class` usano `StringArgumentType`). Zero occorrenze raw brigadier in `McJty-Suite` e `Cucumber-Suite`. Quarantenato `biolith`. |
| **4** | **129** | **PASS (`rc=0`)** | **`Done (8.585s)!` (wall `49.486s`)** | **Boot completo in solitaria su mondo pulito, 12/13 suite attive, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (129 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 4 (no AOT, fresh world) | `0` | `49.486` | `8.585` | `52.521` | `3993.6` | `4096.0` | `4171.9` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `58.956` | `2.602` | `80.749` | `3296.7` | `3406.9` | `3366.7` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`46.377`** | **`1.682`** | **`49.405`** | **`3951.7`** | **`3965.4`** | **`4340.1`** |

- **Archivio AOT generato:** `w13_jdk26.aot` = **`209,780,736` byte (`200.1 MB`)** (vs `198.4 MB` in W12, `197.1 MB` in W11, `185.3 MB` in W8).

### Comandi verificati (Attempt 4, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w13_aot_run.out.log`)
- `Found 2 early service jars (out of 196) in 45ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[Cucumber Library/]: Registered 13 recipes in 35 ms`
- `Loaded 8850 advancements` (vs `8746` in W12: **+104**, vs `8462` in W11: **+388**, vs `7739` in W8: **+1111**)
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 74 compression chains, with 12 overrides.` (vs `63` in W12: **+11**)
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `384 items in 8 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, xpbook=2`.

---

## 4. Elementi residui quarantenati / follow-up

1. **`mekanismcurios` (in `Mekanism-Suite-26.4.jar`):** `MekanismItemContainerMixin` → `@Shadow field stack` non trovato in `MekanismItemContainer` (superato invece il vecchio errore `ContainerTypeRegistryObjectMixin`).
2. **`bronze`:** supera `worldgen/feature`, ma fallisce in `RegistryDataLoader` su loot table `bronze:trowel/*` (`No key items` per entry `minecraft:tag`) e advancement `bronze:recipes/*` (incl. `minecraft:adventure/lighten_up`, `minecraft:husbandry/wax_off`).
3. **`biolith`:** supera `MixinMinecraftServer`, ma fallisce in `Commands.<init>` (`Invalid argument type: string()` in `BiolithCommands` / `BiolithHelpCommand`).
4. **Warning non bloccante `ironjetpacks` (in `Cucumber-Suite-26.4.jar`):** `DynamicRecipeManager.makeCellRecipe` logga `Cannot get config value before config is loaded.` durante `RecipeManagerLoadingEvent`, gestito/catturato da `Cucumber Library` (nessun crash).

---

## 5. Pulizia finale
- Giunzione `server-w13-jdk26\libraries` smontata in sicurezza.
- Directory temporanea `_build/port-26-runtime/server-w13-jdk26/` (incl. `mods/`, `w13_final_world/`, `config/`, `w13_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
