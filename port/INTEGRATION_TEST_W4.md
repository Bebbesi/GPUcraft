# Wave 4 — MC 26.4 Dedicated Server Integration Test Report

**Data:** 2026-12-14  
**Piattaforma:** NeoForge `26.4.0.32-beta`, MC `26.4`, Temurin JDK `25.0.5.1+2-LTS`, Gradle `9.9.4`  
**Launcher:** `port/platform/run-server.ps1 -World wave4_test_world -MaxMemGB 6`  
**World test:** `wave4_test_world` (pulito a fine test)  

## 1. JVM Flags Java 25 verificati a runtime

Confermati direttamente nel crash report di Attempt 1 (emessi dalla JVM):
```
JVM Flags: 7 total; -Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC
```
Nessun warning/rifiuto flag da parte di Temurin `25.0.5.1+2-LTS`.

## 2. Fix applicati e ricostruiti

### A. `torchmaster` (`_build/port-src/torchmaster-nf26.4/`, Gradle `9.9.4`)
- `CommandTorchmaster.java`: sostituito lambda predicate con `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))` (risolve `UnsupportedOperationException: Unsupported predicate: CommandTorchmaster$$Lambda, use PermissionProviderCheck instead`).
- `MixinTitleScreen.java`: verificato che `Minecraft.getVersionType()` non esiste più in MC `26.4` (solo `getLaunchedVersion()` esiste su `Minecraft`); sostituito con `SharedConstants.getCurrentVersion().name()` per allineamento semantico con il log `"MC Version: {}"`.
- Rebuild: `BUILD SUCCESSFUL in 18s`. Jar copiato in `_build/port-26-jars/torchmaster-neoforge-26.4-26.4.0-port.jar`.
- Patch salvata: `port/patches/torchmaster/changes.patch.txt` (UTF-8, `NUL=False`, 17 file, **0** path assoluti) + `port/patches/torchmaster/README.md` aggiornato.
- Nota cosmetica minore osservata a runtime: `/torchmaster torchdump` stampa `level.dimension().registry()` (`minecraft:dimension`) invece di `level.dimension().identifier()`.

### B. `oalgocraft-core` (`port/mods-src/oalgocraft-core/`, Gradle `9.9.4`)
Durante il test di integrazione sono emersi due crash runtime in `AgeCommands.java`, entrambi risolti e verificati con rebuild + 20/20 unit test verdi:
1. 9 occorrenze di `.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))` -> costante condivisa `PermissionProviderCheck<CommandSourceStack> GAMEMASTER = Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))`.
2. 4 occorrenze di `IntegerArgumentType.integer(1, 16)` / `IntegerArgumentType.getInteger` (rifiutate da `SerializableArgument.castOrThrow` in MC `26.4`) -> `net.minecraft.commands.arguments.IntegerArgument.integer(1, 16)` / `IntegerArgument.getInteger`.
- Rebuild: `BUILD SUCCESSFUL in 21s` (**20/20 unit test PASSED**). Jar copiato in `_build/port-26-jars/oalgocraft-core-1.0.0-mc26.4.jar`.

## 3. Riepilogo tentativi boot (84 -> 81 jar)

Set iniziale: **84 jar** (`69` `BUMP` server-side funzionanti + `15` jar portati da `_build/port-26-jars/`, escluso `oalgocraft-client-1.0.0-mc26.4.jar` client-only).

| Attempt | Jar | Esito | Causa / Nota |
|---:|---:|---|---|
| 1 | 84 | FAIL (30.0s) | 2 crash in modloading su jar Wave 3: **`Atlas-Lib-26.4-1.1.14.jar`** (`FuelHandler has no @SubscribeEvent methods`) e **`ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar`** (`InjectionError` in `ServerEntityMixin.ritchiesprojectilelib$sendChanges$1`). |
| 2 | 82 | FAIL (52.8s) | Modloading OK (`torchmaster` e `oalgocraft-core` OK). Crash command load: **`Bookshelf-neoforge-MC26.4-26.4.0.0.jar`** (`UnsupportedOperationException: Unsupported predicate: ADMIN, use PermissionProviderCheck instead` via `PermissionLevel`). |
| 3 | 81 | FAIL (49.3s) | Crash command load: `oalgocraft-core` `AgeCommands$$Lambda` (`PermissionProviderCheck`) -> **risolto** e ricostruito. |
| 4 | 81 | FAIL (42.4s) | Crash command load: `oalgocraft-core` `IntegerArgumentType.integer(1, 16)` (`SerializableArgument.castOrThrow`) -> **risolto** e ricostruito. |
| 5 | 81 | **DONE** (`9.700s`) | Mondo nuovo creato. `oalgocraft-core` ha interrotto l'avvio solo perché mancava `config/oalgocraft/ages.json` nella dir server temporanea. |
| 6 | **81** | **PASS** (`Done (1.724s)!`, 59.1s, `rc=0`) | Boot completo con `ages.json` + `age_unlock_quests.json` copiati temporaneamente. Comandi live verificati e `stop` pulito. |

## 4. Verifiche runtime Attempt 6 (81 jar: 69 `BUMP` + 12 portati)

Portati attivi e verificati a runtime (**12**):
`torchmaster`, `oalgocraft-core`, `Mekanism`, `MekanismAdditions`, `MekanismGenerators`, `MekanismTools`, `noisium`, `appliedenergistics2`, `AttributeFix`, `EnchantmentDescriptions`, `getittogetherdrops`, `CerbonsAPI`.

Output chiave verificato:
- `Done (1.724s)! For help, type "help"`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded ...\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] every item is mapped explicitly (no fallback_age items)`
- `torchmaster torchdump` -> eseguito senza errori (`# Torchmaster Torch Dump Start` / `End`)
- `oalgocraft age get` -> `System chat: Run this command as a player or specify a target.`
- `list` -> `System chat: There are 0 of a max of 4 players online:`
- `stop` -> `Stopping server` (**exit code 0**)

## 5. Jar Wave 3 isolati per fix (3)

1. `Atlas-Lib-26.4-1.1.14.jar` — `IllegalArgumentException: class net.smileycorp.atlas.api.FuelHandler has no @SubscribeEvent methods, but register was called anyway.`
2. `ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` — `InjectionError: Callback method ritchiesprojectilelib$sendChanges$1 in ritchiesprojectilelib.mixins.json:ServerEntityMixin failed injection check, (0/1) succeeded.`
3. `Bookshelf-neoforge-MC26.4-26.4.0.0.jar` — `UnsupportedOperationException: Unsupported predicate: ADMIN, use PermissionProviderCheck instead` (`net.darkhax.bookshelf.common.api.commands.PermissionLevel` implementa `Predicate<CommandSourceStack>`).

## 6. Warning non bloccanti osservati
- `spark-java-sampler-3-thread-*` logga `NullPointerException` ripetute in background (mod `BUMP` `spark`).
- Mixin opzionali cross-mod saltati (`sfm`, `tfmg`, `species`, `copycats`, `explorerscompass`, `magistuarmory`, `propulsionsimulated`, `create` `SchematicPrinter`).

## 7. Pulizia finale
- `_build/port-26-runtime/server/mods/`: **0 jar** (svuotata).
- `_build/port-26-runtime/server/wave4_test_world/`: **rimossa**.
- `_build/port-26-runtime/server/config/oalgocraft/`: **rimossa**.
- Nessun file 1.21.1 modificato, nessun jar committato, nessun `git push`.
