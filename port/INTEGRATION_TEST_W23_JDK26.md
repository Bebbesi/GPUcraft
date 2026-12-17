# Wave 23 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host (isolamento + benchmark finale):** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (15.13–15.65 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (equivalente Python di `port/platform/run-server.ps1` con drain completo stdout/stderr per riga su thread dedicati)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-name=w23_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666` per le wave successive.

> **Nota di esecuzione:** come richiesto (`#237`), **tutti** i boot MC 26.4 (isolamento Tentativi 1–4 e benchmark finale Cold + AOT Train + Warm AOT Run) sono stati eseguiti **esclusivamente su `drake666`** (`-Xmx5G`). Zero boot eseguiti su NERV. `POSTCHECK_JAVA_PIDS=0` verificato al termine.

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **163 jar** (**229 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`), **18 / 18 master suite** (`EnderIO-Suite-26.4.jar` esclusa; `endercore` + `enderio` separati).
- **Set verde finale (`PASS`, `rc=0`):** **159 jar** (**212 `modId` unici** + 2 library jar, **+6 jar / +7 `modId` unici rispetto a W22**), **16 / 18 master suite attive**:
  - **6 nuovi jar promossi a GREEN in W23:**
    1. **`Mystical-Suite-26.4.jar`** (2 mod — **16/18 master suite verdi!**)
    2. **`artifacts-neoforge-15.1.3.jar`**
    3. **`SubtleEffects-neoforge-26.4-1.15.3.jar`**
    4. **`Re-Avaritia-neoforge-26.4-1.4.4-release.jar`**
    5. **`cc-tweaked-26.4-forge-1.122.0.jar`**
    6. **`open-parties-and-claims-neoforge-26.4-0.34.1.jar`**
  - **Suite verdi (16 / 18):** `Mystical-Suite` (2), `AE2-Suite` (8), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
  - **Quarantenati per W24 (4 jar su 163):** `kubejs` + `rhino`, `Yungs-Suite-26.4.jar`, `Titanium-Suite-26.4.jar` (dettagli esatti nella Sezione 4).
- **Progressione contenuti vs W22:**
  - `Loaded 11825 advancements` (**+267** vs `11558` in W22)
  - `Gathered 134 compression chains, with 12 overrides` (**+41** vs `93` in W22)
  - `Found 2 early service jars (out of 226) in 15ms` (vs `220` in W22)
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `159` jar):**
  - **Cold (no AOT, fresh world):** Wall-to-`Done` **`58.924 s`**, MC `Done` **`3.857 s`**, Total Wall **`61.756 s`**, RSS/Peak/Private @`Done` **`3140.3 / 4030.7 / 3198.7 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`64.291 s`**, MC `Done` **`1.602 s`**, Total Wall **`79.509 s`**, RSS/Peak/Private @`Done` **`3452.5 / 3759.1 / 3505.2 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`55.265 s`** (**`-3.659 s` / `-6.2%`** vs Cold, **`-9.026 s` / `-14.0%`** vs AOT Train), MC `Done` **`0.574 s`** (**`-85.1%`** vs Cold!), Total Wall **`57.884 s`**, RSS/Peak/Private @`Done` **`3807.0 / 4945.1 / 4133.5 MB`**
  - **Archivio AOT generato:** `w23_jdk26.aot` = **`236,060,672` byte (`225.1 MB`)**.

---

## 2. Sequenza tentativi di isolamento (163 → 159 jar verdi, `drake666`)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 163 | FAIL (`rc=1`) | `5.119s` | `kubejs`: `ChatFormattingMixin` **superato**! `artifacts` (`expandability`) **superato**! Nuovo crash Mixin `kubejs.mixins.json:FallingBlockEntityMixin` (`kjs$fallStart`, 0/1 succeeded, scanned 0 target(s)). Quarantenati `kubejs` + `rhino`. |
| 2 | 161 | FAIL (`rc=1`) | `43.333s` | **`Yungs-Suite` supera tutti e 52 i vecchi errori `RegistryDataLoader`!** **Zero** errori `RegistryDataLoader` per `Titanium-Suite`, `Mystical-Suite`, `Re-Avaritia`. Unico errore rimasto in `RegistryDataLoader`: `Unbound values in registry ResourceKey[minecraft:root / minecraft:worldgen/feature]: [yungsbridges:bridge_list, yungsextras:desert/*, yungsextras:swamp/*]` (62 elementi). Quarantenata `Yungs-Suite-26.4.jar`. |
| 3 | 160 | FAIL (`rc=1`) | `44.041s` | `RegistryDataLoader` **100% VERDE**! Crash in `Commands.<init>` → `SuggestionBox.fromFullTree` → `SerializableArgument.castOrThrow`: `UnsupportedOperationException: Invalid argument type: string()`. Scansione bytecode sui 7 jar candidati: `cc-tweaked` (`0`), `open-parties-and-claims` (`0`), `Mystical-Suite` (`0`), `Re-Avaritia` (`0`), `SubtleEffects` (`0`), `artifacts` (`0`), **`Titanium-Suite-26.4.jar` → `com/hrznstudio/titanium/command/RewardCommand.class` (`1`: `StringArgumentType`)**. Quarantenata `Titanium-Suite-26.4.jar`. |
| **4** | **159** | **PASS (`rc=0`)** | **`Done (6.967s)!` (wall `63.203s`)** | **Boot completo con 159 jar, 4/4 comandi OK su `drake666`!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 159 jar)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `0` | `58.924` | `3.857` | `61.756` | `3140.3` | `4030.7` | `3198.7` | `4356.1` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `64.291` | `1.602` | `79.509` | `3452.5` | `3759.1` | `3505.2` | `3814.7` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`55.265`** | **`0.574`** | **`57.884`** | **`3807.0`** | **`4945.1`** | **`4133.5`** | **`5278.2`** |

> **Nota sul primo run del benchmark:** il primissimo tentativo Cold ha incontrato il noto deadlock seed-dipendente `IllegalStateException: Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences` (kill a 240s che aveva corrotto `world_gen_settings.dat`). Riavviando la sequenza con check esplicito su `meta.json` `rc == 0` (e retry su mondo fresco se necessario), tutti e 3 i phase hanno completato al primo tentativo con `rc=0`.

- **Archivio AOT generato:** `w23_jdk26.aot` = **`236,060,672` byte (`225.1 MB`)** (vs `226,689,024` B / `216.2 MB` in W22 con 153 jar).

### Comandi verificati (Cold, AOT Train e AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w23_drake_aot_run.out.log`)
- `[15:41:49] [main/INFO] [ne.ne.fm.lo.EarlyServiceDiscovery/]: Found 2 early service jars (out of 226) in 15ms`
- `[15:41:52] [modloading-worker-5/INFO] [me.we.se.co.ServerCore/]: [ServerCore] Loaded V1.6.0+26.4!`
- `[15:41:56] [modloading-sync-worker/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `[15:42:30] [Worker-Main-1/INFO] [minecraft/AdvancementTree]: Loaded 11825 advancements`
- `[15:42:44] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded 15 FTB quest Age unlocks`
- `[15:42:44] [Server thread/INFO] [co.oa.co.OalgoCraft/]: [oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[15:42:44] [Server thread/WARN] [co.oa.co.OalgoCraft/]: [oalgocraft] 386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`
- `[15:42:44] [Server thread/INFO] [gr._9.me.mi.CompressionService/]: Initialised bulk compression. Gathered 134 compression chains, with 12 overrides.`

---

## 4. Ultimi 3 target residui per Wave 24 (verso 163/163 jar & 18/18 suite!)

1. **`Titanium-Suite-26.4.jar` (1 singola classe!):**
   - `com/hrznstudio/titanium/command/RewardCommand.class`: usa ancora `com.mojang.brigadier.arguments.StringArgumentType` → sostituire con `net.minecraft.commands.arguments.StringArgument.string()` (`SerializableArgument`). Nessun altro tipo Brigadier grezzo trovato in tutta la suite (`Integer`/`Bool`/`Double`/`Float`/`LongArgumentType` = `0`).
2. **`Yungs-Suite-26.4.jar` (2 sub-mod):**
   - Tutti e 52 i vecchi errori schema JSON (`Name`/`Properties`/`minCount`/`maxCount`/processor/placement) **superati**!
   - Resta `Unbound values in registry ResourceKey[minecraft:root / minecraft:worldgen/feature]` per **62 elementi**:
     - `yungsbridges:bridge_list` (1)
     - `yungsextras:desert/misc/*` (3), `yungsextras:desert/obelisks/*` (4), `yungsextras:desert/wells/*` (9)
     - `yungsextras:swamp/arches/*` (11), `yungsextras:swamp/cubbies/*` (8), `yungsextras:swamp/double_arches/*` (22), `yungsextras:swamp/misc/*` (2), `yungsextras:swamp/pillars/*` (3)
   - Probabile stessa causa `NeoForgeAutoRegisterHelper.routeMapCodecField` estesa a `Feature<?>` / `worldgen/feature` oppure JSON pre-26.4 in `yungsbridges` e `yungsextras`.
3. **`kubejs-neoforge-26.4-8.0.6.jar` (+ `rhino`):**
   - `RecipeManagerMixin` e `ChatFormattingMixin` **superati**!
   - Nuovo crash Mixin: `kubejs.mixins.json:FallingBlockEntityMixin` → `kjs$fallStart(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;Lnet/minecraft/world/entity/item/FallingBlockEntity;)V` (`0/1 succeeded, Scanned 0 target(s)`).

---

## 5. Pulizia finale
- **`drake666`:** `POSTCHECK_JAVA_PIDS=0` (nessun processo `java.exe` attivo).
- Cache remota `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciata intatta per Wave 24.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
