# Wave 5 — MC 26.4 Dedicated Server Integration Test Report

**Data:** 2026-12-14  
**Piattaforma:** NeoForge `26.4.0.32-beta`, MC `26.4`, Temurin JDK `25.0.5.1+2-LTS`, Gradle `9.9.4`  
**Launcher:** `port/platform/run-server.ps1 -World wave5_test_world -MaxMemGB 6 -Port 25569`  
**World test:** `wave5_test_world` (pulito a fine test)

## 1. JVM Flags Java 25 verificati a runtime

Confermati direttamente dal report JVM in `_build/port-26-runtime/server/crash-reports/` (Temurin `25.0.5.1`, Eclipse Adoptium, Windows 10 build 19045):
```
JVM Flags: 7 total; -Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC
```
Nessun warning/rifiuto flag da parte di Temurin `25.0.5.1+2-LTS`.

## 2. Fix applicati e ricostruiti (3 jar Wave 3)

### A. `atlas-lib` (`_build/port-src/atlas-lib/`, Gradle `9.9.4`, JDK 25)
- `src/main/java/net/smileycorp/atlas/common/AtlasLib.java`: rimossa la registrazione residua `NeoForge.EVENT_BUS.register(FuelHandler.INSTANCE)` e gli import inutilizzati (`NeoForge`, `FuelHandler`), risolvendo `IllegalArgumentException: class net.smileycorp.atlas.api.FuelHandler has no @SubscribeEvent methods`.
- Rebuild: `BUILD SUCCESSFUL in 5m 22s` (0 errori, 1 warning deprecation su `DeferredRegister.create`).
- Jar copiato in `_build/port-26-jars/Atlas-Lib-26.4-1.1.14.jar` (`96,114` byte).
- Patch rigenerata: `port/patches/atlas-lib/changes.patch.txt` (`54,626` byte, UTF-8, `bom=False`, `nul=False`, `abs_hdr=0`) + `port/patches/atlas-lib/README.md` aggiornato.

### B. `rpl` (`ritchiesprojectilelib`, `_build/port-src/rpl-nf26.4/`, Gradle `9.9.4`, JDK 25)
- `src/main/java/rbasamoyai/ritchiesprojectilelib/mixin/ServerEntityMixin.java`: verificato il bytecode MC `26.4` di `ServerEntity.sendChanges()`; retargetati entrambi i `@WrapOperation` (ordinali `2` e `3`: `ClientboundBundlePacket` + `ClientboundSetEntityMotionPacket`) da `Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V` a `Lnet/minecraft/server/level/ServerEntity$Synchronizer;sendToTrackingPlayers(Lnet/minecraft/network/protocol/Packet;)V` con parametri `(ServerEntity.Synchronizer instance, Packet<?> packet, Operation<Void> original)` e rimosso l'import `Consumer`.
- Rebuild: `BUILD SUCCESSFUL in 2m 10s` (0 errori).
- Jar copiato in `_build/port-26-jars/ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` (`76,301` byte).
- Patch aggiornata: `port/patches/rpl/changes.patch.txt` (`34,635` byte, UTF-8, `bom=False`, `nul=False`, `abs_hdr=0`) + `port/patches/rpl/README.md` aggiornato.

### C. `bookshelf-lib` (`_build/port-src/bookshelf-lib/`, Gradle `9.9.4`, JDK 25)
- `PermissionLevel.java`: aggiunto campo e getter `providerCheck()` (`Commands.hasPermission(check)` → `PermissionProviderCheck<CommandSourceStack>`), mantenendo `implements Predicate<CommandSourceStack>` per retrocompatibilità.
- Aggiornati tutti i 7 call-site `.requires(...)` (`CommandHelper`, `EnchantCommand`, `FontCommand`, `RenameCommand`, `StructureCommand`, `TranslateCommand`, `BookshelfContent`) a `.providerCheck()`.
- Migrazione preventiva `SerializableArgument`: `EnchantCommand` (`IntegerArgumentType` → `IntegerArgument`) e `TranslateCommand` (`StringArgumentType` → `StringArgument`) per evitare crash `SerializableArgument.castOrThrow` al caricamento comandi.
- Nota build: il wrapper locale di `bookshelf-lib` era su Gradle `9.7.1`, insufficiente per `fabric-loom:1.19.7` (`>=9.8.0`); rebuild eseguito direttamente con Gradle `9.9.4` in cache.
- Rebuild: `:neoforge:build` `BUILD SUCCESSFUL in 13m 21s` (0 errori).
- Jar copiato in `_build/port-26-jars/Bookshelf-neoforge-MC26.4-26.4.0.0.jar` (`291,558` byte).
- Patch rigenerata: `port/patches/bookshelf-lib/changes.patch.txt` (`37,292` byte, UTF-8, `bom=False`, `nul=False`, `abs_hdr=0`) + `port/patches/bookshelf-lib/README.md` aggiornato.

## 3. Riepilogo tentativi boot (90 → 88 jar)

Set iniziale: **90 jar** (`69` `BUMP` server-side funzionanti da `port/BUMP_REPORT.md` + `12` portati verificati in Wave 4 + `3` Wave 3 appena fixati + `6` jar Wave 4; escluso `oalgocraft-client-1.0.0-mc26.4.jar` client-only).  
*(Nota: durante la sessione sono stati già usati anche i rebuild ottimizzati Wave 5 in `_build/port-26-jars/` per `torchmaster`, `cerbons-api` e `noisium`; `puffish_skills` e `rhino` appena aggiunti da altri worker Wave 5 sono stati lasciati fuori da questo baseline da 90 jar per isolamento pulito.)*

| Attempt | Jar | Esito | Durata | Causa / Nota |
|---:|---:|---|---:|---|
| 1 | 90 | FAIL | 17.5s | Crash mixin transform su **Wave 4** jar **`puffish_attributes-0.8.3-26.4-neoforge.jar`**: `InjectionError` in `puffish_attributes.mixins.json:AnvilMenuMixin` (`modifyExpressionValueAtClamp(J)J`, `0/1 succeeded`, `No refMap loaded`). `rpl` `ServerEntityMixin` ha superato il mixin transform senza errori. |
| 2 | 89 | FAIL | 64.2s | Modloading, mixin transform e command registration **OK per tutti i 3 fix Wave 3 (`Atlas-Lib`, `rpl`, `Bookshelf`)**. Fallimento datapack/recipe loading su **Wave 4** jar **`justenoughbreeding-neoforge-26.4-3.4.1.jar`**: ricette JSON interne ancora in formato 1.21 (`[{"item":"ecologics:prickly_pear"}]`, `[{"tag":"..."}]`, ecc.). |
| 3 | **88** | **PASS** | 93.5s (`Done (21.780s)!`, `rc=0`) | Boot completo con `config/oalgocraft/{ages.json,age_unlock_quests.json}` copiati temporaneamente. Comandi live verificati e `stop` pulito. |

## 4. Verifiche runtime Attempt 3 (88 jar: 69 `BUMP` + 19 portati)

Portati attivi e verificati a runtime (**19**):
- **12 verificati Wave 4:** `ae2`, `attributefix`, `cerbons_api`, `enchdesc`, `getittogetherdrops`, `mekanism`, `mekanismadditions`, `mekanismgenerators`, `mekanismtools`, `noisium`, `oalgocraft`, `torchmaster`
- **3 fix Wave 3:** `atlaslib` (`Atlas-Lib-26.4-1.1.14.jar`), `bookshelf` (`Bookshelf-neoforge-MC26.4-26.4.0.0.jar`), `ritchiesprojectilelib` (`ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar`)
- **4 / 6 Wave 4:** `armoroftheages` (`armoroftheages-neoforge-26.4-1.8.0.jar`), `betteradvancedtooltips` (`better-advanced-tooltips-2604.1.1-local.1797281639.jar`), `charmofundying` (`charmofundying-neoforge-9.1.0+26.4.jar`), `playeranimator` (`player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar`)

Output chiave verificato:
- `Done (21.780s)! For help, type "help"`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded ...\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[oalgocraft] every item is mapped explicitly (no fallback_age items)`
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 4 players online:`
- `torchmaster torchdump` → `minecraft:overworld`, `minecraft:the_end`, `minecraft:the_nether`, `ae2:spatial_storage` (fix dimension ID confermato a runtime!) → `torchmaster.command.torch_dump.completed`
- `stop` → `Stopping server` (**exit code 0**)

## 5. Jar Wave 4 isolati per fix (2) e warning non bloccanti

### Quarantenati (2)
1. `puffish_attributes-0.8.3-26.4-neoforge.jar` — `InjectionError` in `AnvilMenuMixin.modifyExpressionValueAtClamp(J)J (0/1 succeeded, No refMap loaded)`.
2. `justenoughbreeding-neoforge-26.4-3.4.1.jar` — errori parsing `minecraft:recipe` sui JSON di breeding bundled in formato 1.21 (`ecologics`, `friendsandfoes`).

### Warning / ERROR non bloccanti osservati in Attempt 3 (`ERROR lines: 1` su 491 righe)
- `armoroftheages`: `SimpleJsonResourceReloadListener` logga 1 `ERROR` su `neoforge:loot_modifiers/global_loot_modifiers.json` (`No key type in MapLike[...]`). Non blocca l'avvio ma i loot modifier dell'armatura non vengono caricati finché non si aggiorna il JSON al formato MC `26.4`.
- `spark-java-sampler`: `0` righe di NPE in questa run.
- Mixin opzionali cross-mod saltati (assenti dal set): `copycats`, `explorerscompass`, `magistuarmory`, `propulsionsimulated`, `sfm`, `tfmg`, `species`, `create` `SchematicPrinter`.

## 6. Pulizia finale e verifica processi
- `_build/port-26-runtime/server/mods/`: **0 jar** (svuotata).
- `_build/port-26-runtime/server/wave5_test_world/`: **rimossa**.
- `_build/port-26-runtime/server/config/oalgocraft/`: **rimossa**.
- Log temporanei `wave5_stdout.log` / `wave5_stderr.log`: **rimossi**.
- Nessun processo Java del server rimasto attivo.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
