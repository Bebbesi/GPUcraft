# Wave 7 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + Merged Bundles + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w7-jdk26" -World w7_bundle_world -MaxMemGB 6 -Port 25577`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w7-jdk26\` (giunzione verso `..\server\libraries`, pulita integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati tra bundle e jar singoli):** **111 jar** (**125 `modId` unici**, verificati via script `stage_w7.py` con zero collisioni):
  - **9** suite merged da `_build/port-26-merged/`: `Mekanism-Suite-26.4.jar`, `AE2-Suite-26.4.jar`, `Darkhax-Suite-26.4.jar`, `FTB-Core-Suite-26.4.jar`, `Fuzs-Suite-26.4.jar`, `Compass-Suite-26.4.jar`, `Puffish-Suite-26.4.jar`, `Moogs-Suite-26.4.jar`, `Xaero-Suite-26.4.jar`
  - **63** jar `BUMP` server-side funzionanti da `_build/port-26-bump-jars/` (69 da `port/BUMP_REPORT.md` esclusi i 6 già fusi in `Moogs-Suite`, `Xaero-Suite`, `Darkhax-Suite`, e saltati i 23 client-only + 16 isolati in `port/BUMP_REPORT.md`)
  - **12** jar server-side da `_build/port-26-extra-bump/`: `baguettelib`, `deuf`, `easy-villagers`, `easy_mob_farm`, `forgeendertech`, `lios_seafaring_dungeons`, `lmft`, `pipez`, `redirected`, `servercore`, `skinrestorer`, `txnilib`
  - **27** jar server-compatible da `_build/port-26-jars/` non inclusi nei bundle
- **Set verde finale (`PASS`, `rc=0`):** **101 jar** (**7 / 9** suite merged attive + `appliedenergistics2` standalone):
  - **Bundle verdi (7):** `Mekanism-Suite`, `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, `Puffish-Suite`, `Moogs-Suite`, `Xaero-Suite`
  - **Bundle sostituito (1):** `AE2-Suite-26.4.jar` → standalone `appliedenergistics2-26.4.0-homebaked.jar` (`ae2wtlib` crashava in `RegisterEvent` su `ClientRegistries`)
  - **Bundle quarantenato (1):** `Compass-Suite-26.4.jar` (`explorerscompass` + `naturescompass`: schema advancement pre-26.4 `"recipe"` vs `"recipes"`)
- **AOT Cache JDK 26 (`w7_jdk26.aot`, `199,819,264` byte / `190.6 MB`):**
  - **Wall-to-`Done`:** `99.625 s` → **`96.877 s`** (**-2.75 s**, **-2.8%**)
  - **MC internal `Done`:** `15.043 s` → **`11.699 s`** (**-3.34 s**, **-22.2%**)
  - **RSS / Private at `Done`:** `3314.7 / 3481.4 MB` → `3376.4 / 3527.1 MB` (+61.7 / +45.7 MB, overhead mapping archive AOT)

---

## 2. Sequenza tentativi di isolamento (111 → 101 jar)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 111 | FAIL | 5.6s | Dipendenze mancanti: `improved_village_placement` e `ctov` richiedono `lithostitched` (assente in build 26.4). Quarantenati entrambi. |
| 2 | 109 | FAIL | 10.9s | `alternate_current-mc26.4-1.9.0.jar`: `InvalidInjectionException` in `ServerLevelMixin::alternate_current$parseConfig` (signature `ServerLevel.<init>` cambiata in MC 26.4). Quarantenato. |
| 3 | 108 | FAIL | 55.7s | `pipez-neoforge-1.2.33+26.4.jar`: `NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory` in mod construction. Quarantenato. |
| 4 | 107 | FAIL | 50.2s | `immersive_aircraft-neoforge-26.4-SNAPSHOT.jar`: `NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` in `RegisterEvent` (`minecraft:attribute`). Quarantenato. |
| 5 | 106 | FAIL | 62.4s | `AE2-Suite-26.4.jar` (`ae2wtlib`): `NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` in `RegisterEvent` (`minecraft:attribute`). Sostituito con `appliedenergistics2-26.4.0-homebaked.jar` standalone. |
| 6 | 106 | FAIL | 71.1s | `easy-villagers-neoforge-1.1.49+26.4.jar`: `NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory` in `RegisterEvent` (`minecraft:menu`). Quarantenato. |
| 7 | 105 | FAIL | 89.9s | `RegistryDataLoader`: `Aquaculture-26.4-2.10.2.jar` (biome modifier `minCount`/`maxCount` vs `count`) e `battle-towers-1.3.0+26.4-neoforge.jar` (processor `{"Name":"minecraft:air"}` vs `{"id":...}`). Quarantenati entrambi. |
| 8 | 103 | FAIL | 67.2s | `RegistryDataLoader`: `Compass-Suite-26.4.jar` (`explorerscompass` + `naturescompass`: advancement `recipe_unlocked` usa `"recipe"` invece di `"recipes"`). Quarantenato. |
| 9 | 102 | FAIL | 68.1s | Command registration: `carryon-neoforge-26.4-2.12.2.jar`: `UnsupportedOperationException: Unsupported predicate: CommandCarryOn$$Lambda..., use PermissionProviderCheck instead`. Quarantenato. |
| 10 | 101 | TIMEOUT (post-`Done`) | `Done (10.103s)!` (wall `96.9s`) | Raggiunto `Done` con tutti i 101 jar; crash sul tick 1 solo perché mancava `config/oalgocraft/ages.json` nella dir isolata. |
| **11** | **101** | **PASS (`rc=0`)** | **`Done (15.043s)!` (wall `99.625s`)** | Copiato `config/oalgocraft/*`. Boot completo, tutti i comandi verificati e `stop` pulito! |

---

## 3. Verifiche runtime Attempt 11 (senza AOT) e AOT Run (101 jar, JDK 26)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 11 (no AOT) | `0` | `99.625` | `15.043` | `110.024` | `3314.7` | `3317.8` | `3481.4` |
| AOT Train (`-XX:AOTCacheOutput`) | —* | `180.056` | `23.623` | `229.107` | `2856.8` | `2972.1` | `3476.5` |
| **AOT Run (`-XX:AOTCache`)** | **`0`** | **`96.877`** | **`11.699`** | **`107.165`** | **`3376.4`** | **`3377.4`** | **`3527.1`** |

*\*Nota AOT Train:* il runner ha troncato la fase di shutdown a 45s mentre HotSpot assemblava `w7_jdk26.aot` da `w7_jdk26.aot.config` (`194,248,704` byte). L'assemblaggio è stato completato subito con lo stesso comando `JAVA_TOOL_OPTIONS` + `-XX:AOTMode=create` (`EXIT=0`, `14.4 s`, **`w7_jdk26.aot` = `199,819,264` byte**).

### Comandi verificati (sia in Attempt 11 sia in AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 4 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `Stopping server` (**exit code 0**)

### Evidenze dai log
- `Found 2 early service jars (out of 168) in 65ms` (vs `88ms` AOT Run)
- `Loaded 7646 advancements`
- `Loaded 'Mekanism: Additions' / 'Mekanism: Generators' / 'Mekanism: Tools' module.`
- `Loaded plugins: almostunified:common, almostunified:neoforge`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[puffish_skills] Mod configuration loaded successfully!`
- `xaeroworldmap` & `xaerominimap`: `Registered synced player tracker system: ftb_teams`
- `[Mob Capture Card Resource Manager] Loaded 61 mob capture card definitions.` + `Loaded mob_farm_bonus.cfg with 144 bonus drop entries.`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`

---

## 4. Jar quarantenati / note follow-up

### Quarantenati in W7 (9 jar singoli + 1 suite + 1 swap)
1. `improved-village-placement-1.1.0+26.4-neoforge.jar` — manca `lithostitched`
2. `[neoforge]ctov-26-4-4.2.2b-dev-shadow.jar` — manca `lithostitched` (`>=1.7`)
3. `alternate_current-mc26.4-1.9.0.jar` — `InvalidInjectionException` su `ServerLevel.<init>`
4. `pipez-neoforge-1.2.33+26.4.jar` — `NoClassDefFoundError: IContainerFactory`
5. `easy-villagers-neoforge-1.1.49+26.4.jar` — `NoClassDefFoundError: IContainerFactory`
6. `immersive_aircraft-neoforge-26.4-SNAPSHOT.jar` — `NoClassDefFoundError: ClientRegistries` in `RegisterEvent`
7. `AE2-Suite-26.4.jar` → sostituito da `appliedenergistics2-26.4.0-homebaked.jar` (`ae2wtlib`: `NoClassDefFoundError: ClientRegistries` in `RegisterEvent`)
8. `Aquaculture-26.4-2.10.2.jar` — schema biome modifier pre-26.4 (`minCount`/`maxCount`)
9. `battle-towers-1.3.0+26.4-neoforge.jar` — schema processor pre-26.4 (`{"Name":"minecraft:air"}`)
10. `Compass-Suite-26.4.jar` — schema advancement pre-26.4 (`"recipe"` vs `"recipes"`)
11. `carryon-neoforge-26.4-2.12.2.jar` — `CommandCarryOn` da migrare a `PermissionProviderCheck`

### Warning non bloccanti
- `[oalgocraft] 117 items in 2 namespaces fall back to fallback_age=16: easy_mob_farm=65, modularrouters=52` (da mappare in `ages.json` quando si integrano i due mod nel pack 26.4).
- `armoroftheages`: 1 `ERROR` noto su `neoforge:loot_modifiers/global_loot_modifiers.json` (`No key type`).
- `io.netty.channel.kqueue.Native` / `epoll.Native`: stacktrace debug `Log4j` innocui su Windows.
- Mixin opzionali cross-mod saltati (assenti dal set): `copycats`, `explorerscompass`, `magistuarmory`, `propulsionsimulated`, `sfm`, `tfmg`, `species`, `create` `SchematicPrinter`.

---

## 5. Pulizia finale
- `_build/port-26-runtime/server-w7-jdk26/` rimossa integralmente (incl. `mods/`, `w7_bundle_world/`, `config/oalgocraft/`, `w7_jdk26.aot`, `w7_jdk26.aot.config` e giunzione `libraries`).
- `_build/port-26-runtime/server/` non toccata.
- Nessun processo Java rimasto attivo tra quelli avviati dal test.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
