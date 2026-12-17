# Wave 6 — MC 26.4 Dedicated Server Integration Test Report (JDK 26)

**Data:** 2026-12-14  
**Piattaforma:** NeoForge `26.4.0.32-beta`, MC `26.4`, Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Launcher:** `port/platform/run-server.ps1 -JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -World wave6_test_world -MaxMemGB 6 -Port 25569`  
**World test:** `wave6_test_world` (pulito a fine test)

## 1. Fix applicati e ricostruiti (2 jar Wave 4 quarantenati)

Entrambi i jar quarantenati in Wave 5 sono stati corretti, ricostruiti con Temurin JDK 25 / NeoForge `26.4.0.32-beta`, copiati in `_build/port-26-jars/`, e verificati a runtime in Attempt 7 (**0 errori**).

### A. `attributes` (`puffish_attributes`, `_build/port-src/attributes/`)
- `Common/src/main/java/net/puffish/attributesmod/mixin/AnvilMenuMixin.java`:
  - MC `26.4` ha sostituito `Mth.clamp(JJJ)J` con `java.lang.Math.clamp(JII)I` in `AnvilMenu.createResultInternal()`.
  - Target aggiornato a `Ljava/lang/Math;clamp(JII)I` e firma adattata a `int modifyExpressionValueAtClamp(int value)` con `Math.clamp(Math.round(...), 1, Integer.MAX_VALUE)`.
- `Common/src/main/java/net/puffish/attributesmod/mixin/FoodDataMixin.java`:
  - MC `26.4` ha rinominato `ServerPlayer.heal(F)V` in `ServerPlayer.healNaturally(F)V` in `FoodData.tick(ServerPlayer)`.
  - Target di `wrapOperationAtHeal` aggiornato a `Lnet/minecraft/server/level/ServerPlayer;healNaturally(F)V`.
- Rebuild: `:NeoForge:build` `BUILD SUCCESSFUL` (`checkstyleMain` ok), jar `_build/port-26-jars/puffish_attributes-0.8.3-26.4-neoforge.jar` (`49,098` byte).
- Patch esportata via `git diff --output=...`: `port/patches/attributes/changes.patch.txt` (`6,092` byte, `166` righe, UTF-8, `bom=False`, `nul=False`, `abs_hdr=0`).

### B. `justenoughbreeding` (`_build/port-src/justenoughbreeding/`)
- Le ricette JSON bundled in `neoforge/src/main/resources/data/justenoughbreeding/recipe/` (985 file su 987) usavano ancora la sintassi 1.21 (`[{"item": "..."}]`, `[{"tag": "..."}]`) anziché il formato `Ingredient.CODEC` / `CompoundIngredient` di MC `26.4` (già adottato in `common/`).
- Convertiti **985 + 70** file JSON (inclusi `input_spawn_eggs`, `output_spawn_eggs`, e sostituzione dei tag rinominati in `Ecologics-NeoFab-26.4-2.8.1.jar`: `ecologics:penguin_tempt_items` → `ecologics:penguin_food`, `ecologics:squirrel_tempt_items` → `ecologics:squirrel_food`). Le liste miste item+tag sono state convertite in `{"neoforge:ingredient_type": "neoforge:compound", "children": [...]}`.
- Rebuild: `:neoforge:build` `BUILD SUCCESSFUL in 3m 48s`, jar `_build/port-26-jars/justenoughbreeding-neoforge-26.4-3.4.1.jar` (`623,081` byte).
- Patch esportata via `git diff --output=...`: `port/patches/justenoughbreeding/changes.patch.txt` (`864,664` byte, `24,032` righe, UTF-8, `bom=False`, `nul=False`, `abs_hdr=0`).

## 2. Riepilogo tentativi boot su JDK 26 (96 → 92 jar)

Set iniziale (**96 jar**):
- **69** jar `BUMP` server-side funzionanti (`port/modlist.26.4.lock.json` − 23 client-only − 16 isolati in `port/BUMP_REPORT.md`)
- **19** jar portati già verificati (Wave 1–5)
- **2** fix Wave 4 (`puffish_attributes`, `justenoughbreeding`)
- **6** jar Wave 5 (`ftb-library`, `ftb-teams`, `puffish_skills`, `almostunified`, `hapi`, `rhino`)

| Attempt | Jar | Esito | Durata | Causa / Nota |
|---:|---:|---|---:|---|
| 1 | 96 | FAIL | 140.0s | `AnvilMenuMixin` OK; secondo target mancante in `puffish_attributes`: `FoodDataMixin.wrapOperationAtHeal` (`ServerPlayer;heal(F)V` → `healNaturally(F)V`). Fixato e ricostruito. |
| 2 | 96 | FAIL | 114.7s | `puffish_attributes` **100% OK**; in `justenoughbreeding` restavano 2 tag rinominati di `ecologics` (`penguin_tempt_items`, `squirrel_tempt_items`) + 70 file con `input_spawn_eggs`/`output_spawn_eggs`. Fixati e ricostruiti. |
| 3 | 96 | FAIL | 135.6s | `puffish_attributes` e `justenoughbreeding` **100% OK**. Crash mixin sul jar Wave 5 **`almostunified-neoforge-26.4-0.0.0.jar`**: `@Shadow field registries was not located in RecipeManager`. Quarantenato. |
| 4 | 95 | FAIL | 118.2s | Crash comandi sul jar Wave 5 **`ftb-library-neoforge-26.4.0.1.jar`**: `UnsupportedOperationException: Unsupported predicate: FTBLibraryCommands$$Lambda..., use PermissionProviderCheck instead`. Quarantenati `ftb-library` + dipendente `ftb-teams`. |
| 5 | 93 | FAIL | 122.3s | Crash comandi sul jar Wave 5 **`puffish_skills-0.19.2-26.4-neoforge.jar`**: `Invalid argument type: integer()` (`ExperienceCommand`, `LevelCommand`, `PointsCommand` usano `IntegerArgumentType` invece di `IntegerArgument`). Quarantenato. |
| 6 | 92 | TIMEOUT | 180.8s | Modloading, mixin, comandi e ricette OK; timeout 180s su `Selecting global world spawn...` per contesa CPU (26 JVM Gradle parallele dello swarm attive). |
| 7 | **92** | **PASS** | 142.8s (`Done (26.155s)!`, `rc=0`) | Boot completo su **JDK 26 (`26.0.2.1+1`)**, verifica comandi live e `stop` pulito! |

## 3. Verifiche runtime Attempt 7 (**92 / 96 jar LIVE su JDK 26**)

Jar portati attivi (**23** + **69** `BUMP` = **92 jar**):
- **19** già verificati (Wave 1–5): `ae2`, `armoroftheages`, `atlaslib`, `attributefix`, `betteradvancedtooltips`, `bookshelf`, `cerbons_api`, `charmofundying`, `enchdesc`, `getittogetherdrops`, `mekanism`, `mekanismadditions`, `mekanismgenerators`, `mekanismtools`, `noisium`, `oalgocraft`, `playeranimator`, `ritchiesprojectilelib`, `torchmaster`
- **2 / 2** fix Wave 4: `puffish_attributes`, `justenoughbreeding`
- **2 / 6** Wave 5: `hapi`, `rhino`

Output verificato:
- `Done (26.155s)! For help, type "help"`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] every item is mapped explicitly (no fallback_age items)`
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 4 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `Stopping server` (**exit code 0**)

## 4. Jar Wave 5 quarantenati per follow-up (4) e warning non bloccanti

### Quarantenati (4)
1. `almostunified-neoforge-26.4-0.0.0.jar` — `InvalidMixinException: @Shadow field registries was not located in RecipeManager`.
2. `ftb-library-neoforge-26.4.0.1.jar` — `UnsupportedOperationException: Unsupported predicate: FTBLibraryCommands$$Lambda...` (migrare a `PermissionProviderCheck`).
3. `ftb-teams-neoforge-26.4.0.5.jar` — dipende da `ftb-library`.
4. `puffish_skills-0.19.2-26.4-neoforge.jar` — `Invalid argument type: integer()` (`ExperienceCommand`, `LevelCommand`, `PointsCommand`: migrare `IntegerArgumentType` → `IntegerArgument`).

### Warning / ERROR non bloccanti osservati
- `armoroftheages`: 1 `ERROR` noto su `neoforge:loot_modifiers/global_loot_modifiers.json` (`No key type`).
- `io.netty.channel.kqueue.Native` / `epoll.Native`: stacktrace debug `Log4j` innocui su Windows (fallback NIO).
- Mixin opzionali cross-mod saltati (assenti dal set): `copycats`, `explorerscompass`, `magistuarmory`, `propulsionsimulated`, `sfm`, `tfmg`, `species`, `create` `SchematicPrinter`.

## 5. Pulizia finale
- `_build/port-26-runtime/server/mods/`: **0 jar** (svuotata).
- `_build/port-26-runtime/server/wave6_test_world/`: **rimossa**.
- `_build/port-26-runtime/server/config/oalgocraft/`: **rimossa**.
- Nessun processo Java del server rimasto attivo (solo gli altri builder Gradle dello swarm, non toccati).
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
