# Wave 22 — MC 26.4 Integration Test & AOT Benchmark Report (JDK 26, `drake666`)

**Data:** 2026-12-15  
**Host benchmark finale:** **`drake666`** — AMD Ryzen 7 9700X 8-Core Processor, 31.12 GB RAM (15.87 GB liberi pre-launch), `C:\kaira-lock` assente (`False`)  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\oalgocraft-boot\jdk26`)  
**JVM Flags:** `-Xms1G -Xmx5G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** `C:\oalgocraft-boot\run_drake_w22.py` (equivalente Python di `port/platform/run-server.ps1` con drain completo stdout/stderr per riga su thread dedicati)  
**`server.properties` chiave:** `online-mode=false`, `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`, `server-port=25586`, `level-name=w22_mega_world`  
**Cache riutilizzabile remota:** `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciate intatte su `drake666` per le wave successive.

> **Nota di esecuzione:** i tentativi di isolamento 1–8c sono stati eseguiti inizialmente su NERV (`-Xmx6G`, server isolato `_build/port-26-runtime/server-w22-jdk26/`). Su direttiva utente (`#229`), l'intero benchmark finale **Cold + AOT Train + Warm AOT Run** è stato eseguito in solitaria su **`drake666`** (`-Xmx5G`). Tutti i processi `java.exe` su entrambi gli host sono stati chiusi (`JAVA_PIDS=0`).

---

## 1. Riepilogo esecutivo

- **Set iniziale staged (verificato con `tomllib`, `0` duplicati `modId`):** **163 jar** (**229 `modId` unici** + 2 library jar senza `[[mods]]`: `kotlinforforge-6.6.0-all.jar`, `mezz_config-26.4-neoforge-0.7.4-standalone.jar`):
  - **18 / 18 master suite** da `_build/port-26-merged/` (incluse le 3 ricostruite in W22: `Yungs-Suite-26.4.jar` 12 mod, `Titanium-Suite-26.4.jar` 3 mod, `Mystical-Suite-26.4.jar` 2 mod; più tutte le 15 verdi W21 incl. `AE2-Suite-26.4.jar` 8 mod e `Macaws-Suite-26.4.jar` 11 mod)
  - **51** jar da `_build/port-26-jars/` (inclusi tutti i 6 fixati in W22 + `rhino`)
  - **19** jar da `_build/port-26-extra-bump/`
  - **75** jar da `_build/port-26-bump-jars/`
  - *(Esclusa la `EnderIO-Suite-26.4.jar` nota come rotta; mantenuti `endercore` + `enderio` separati.)*
- **Set verde finale (`PASS`, `rc=0`):** **153 jar** (**205 `modId` unici** + 2 library jar, **15 / 18 master suite attive**):
  - **Suite verdi (15 / 18):** `AE2-Suite` (8), `Macaws-Suite` (11), `Iceberg-Suite` (6), `Mekanism-Suite` (6), `McJty-Suite` (5), `Cucumber-Suite` (3), `Immersive-Suite` (4), `Moogs-Suite` (4), `Sophisticated-Suite` (3), `Fuzs-Suite` (6), `Darkhax-Suite` (4), `FTB-Core-Suite` (2), `Compass-Suite` (2), `Puffish-Suite` (2), `Xaero-Suite` (2).
- **Risultato chiave dei fix W22:** tutti e 9 i candidati W22 (3 suite + 6 jar individuali) hanno **superato il blocker W21 esatto** e sono avanzati alla fase successiva (dettaglio nella Sezione 4). Nessuno dei 9 è ancora completamente verde end-to-end.
- **Benchmark JDK 26 + AOT Cache su `drake666` (Ryzen 7 9700X, `-Xmx5G`, `153` jar):**
  - **Cold (no AOT, fresh world):** Wall-to-`Done` **`62.675 s`**, MC `Done` **`3.945 s`**, Total Wall **`65.305 s`**, RSS/Peak/Private @`Done` **`2939.1 / 3242.1 / 3005.1 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`61.542 s`**, MC `Done` **`0.951 s`**, Total Wall **`74.836 s`**, RSS/Peak/Private @`Done` **`3557.7 / 3875.1 / 3607.6 MB`**
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`52.798 s`** (**`-9.877 s` / `-15.8%`** vs Cold, **`-8.744 s` / `-14.2%`** vs AOT Train), MC `Done` **`0.506 s`** (**`-87.2%`** vs Cold!), Total Wall **`55.422 s`**, RSS/Peak/Private @`Done` **`3744.0 / 4784.0 / 4047.6 MB`**
  - **Archivio AOT generato:** `w22_jdk26.aot` = **`226,689,024` byte (`216.2 MB`)**.

---

## 2. Sequenza tentativi di isolamento (163 → 153 jar verdi, NERV)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 163 | FAIL (`rc=1`) | `8.548s` | `artifacts` (JiJ `expandability`): superato check versione `minecraft [26.4,)`, nuovo crash Mixin `expandability-common.mixins.json:swimming.LivingEntityMixin` (`setFluidHeight(D)D`, 0/2 succeeded). Quarantenato `artifacts`. |
| 2 | 162 | FAIL (`rc=1`) | `7.772s` | `kubejs`: `RecipeManagerMixin` **superato**! Nuovo crash Mixin `kubejs.mixins.json:ChatFormattingMixin` (`@Shadow field color` non trovato in `net.minecraft.ChatFormatting`). Quarantenati `kubejs` + `rhino`. |
| 3 | 160 | FAIL (`rc=1`) | `17.212s` | `SubtleEffects`: `CommonLivingEntityMixin.cancelFlyIntoWallClientSound` **superato**! Nuovo crash Mixin `subtle_effects.mixins.json:common.StonecutterMenu$2Mixin` (`spawnParticles`, 0/1 succeeded). Quarantenato `SubtleEffects`. |
| 4 | 159 | FAIL (`rc=1`) | `91.459s` | `Yungs-Suite-26.4.jar`: **tutti e 7 i mixin `DisableVanilla*Mixin` superati!** In `RegistryDataLoader`: 52 errori datapack pre-26.4 (elementi `betterdungeons`: 15, `bettermineshafts`: 13, `betterstrongholds`: 10, `betterdeserttemples`: 3, `betterfortresses`: 3, `betterjungletemples`: 3, `betterwitchhuts`: 3, `betteroceanmonuments`: 2 — blocchi `{"Name":...}` invece di `id`/stringa, `minCount`/`maxCount` invece di `count`, `structure_processor`/`structure_placement` non registrati). Quarantenata `Yungs-Suite`. |
| 5 | 158 | FAIL (`rc=1`) | `85.956s` | `RegistryDataLoader` (`minecraft:recipe`): **tutti i 286 advancement `Titanium-Suite` superati!** Restano errori ricetta in `Titanium-Suite` (9× `industrialforegoing:fluid_extractor/*`), `Mystical-Suite` (2×: `enderio/copper_alloy_ingot` con `neoforge:item_exists` non registrato + `seed/infusion/neutronium` con tag `mysticalagradditions:neutronium_ingot` unbound), `Re-Avaritia` (2×: `eio_creative_power` con `neoforge:item_exists` non registrato + `mek_creative_energy_cube` component codec). Quarantenati tutti e 3. |
| 6 | 155 | FAIL (`rc=1`) | `84.081s` | `Commands.<init>`: `cc-tweaked` supera `CommandComputerCraft$$Lambda`, nuovo crash `UnsupportedOperationException: Unsupported predicate: HelpingArgumentBuilder$$Lambda, use PermissionProviderCheck instead`. Quarantenato `cc-tweaked`. |
| 7 | 154 | FAIL (`rc=1`) | `81.264s` | `Commands.<init>`: `open-parties-and-claims` supera `PermissionProviderCheck` e `InvitePartyCommand$$Lambda`, nuovo crash `UnsupportedOperationException: Invalid argument type: string()` in `SuggestionBox$SuggestionNodeConverter.convert` → `SerializableArgument.castOrThrow`. Quarantenato `open-parties-and-claims`. |
| 8 | 153 | HANG (>240s) | — | `Selecting global world spawn...`: deadlock `IllegalStateException: Requested chunk unavailable during world generation` in `ChunkGenerator.createReferences` (default `view-distance=10, simulation-distance=10`). |
| 8b | 153 | TIMEOUT (210s) | — | Riprodotto con seed fresco e default `server.properties`. |
| **8c** | **153** | **PASS (`rc=0`)** | **`Done (11.170s)!` (wall `120.391s`)** | **Configurato `server.properties` con `view-distance=6`, `simulation-distance=4`, `spawn-protection=0`, `use-native-transport=false`: deadlock scomparso, boot completo e 4/4 comandi OK su NERV!** |

---

## 3. Benchmark runtime & AOT Cache — `drake666` (Ryzen 7 9700X, JDK 26, `-Xmx5G`, 153 jar)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) | Max Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Cold (no AOT, fresh world) | `0` | `62.675` | `3.945` | `65.305` | `2939.1` | `3242.1` | `3005.1` | `3321.4` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `61.542` | `0.951` | `74.836` | `3557.7` | `3875.1` | `3607.6` | `4008.1` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`52.798`** | **`0.506`** | **`55.422`** | **`3744.0`** | **`4784.0`** | **`4047.6`** | **`5098.8`** |

- **Archivio AOT generato:** `w22_jdk26.aot` = **`226,689,024` byte (`216.2 MB`)**
- **Confronto vs W21 su NERV (`148` jar, `-Xmx6G`):** Warm AOT Run **`102.774 s` → `52.798 s`** (~**1.95× più veloce** su Ryzen 7 9700X).

### Comandi verificati (Cold, AOT Train e AOT Run su `drake666`)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w22_drake_aot_run.out.log`)
- `Found 2 early service jars (out of 220) in 14ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[oalgocraft] made 2 modded brushable blocks valid for minecraft:brushable_block: [lootr:suspicious_sand, lootr:suspicious_gravel]`
- `Loaded 11558 advancements`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`
- `[oalgocraft] loaded C:\oalgocraft-boot\server-w22-jdk26\config\oalgocraft\ages.json: 16 ages, fallback_age=16, 2 exempt, 534 items, 41 patterns, 8 tags, 303 namespaces, 27 dimensions; structures: 67 ids, 40 patterns, 0 tags, 77 namespaces, fallback_age=1`
- `[CompressionService] Initialised bulk compression. Gathered 93 compression chains, with 12 overrides.`
- Warning invariato non bloccante: `386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`.

---

## 4. Stato esatto dei 9 follow-up per Wave 23

### Master suite ancora quarantenate (3 / 18 + `EnderIO-Suite` storica)
1. **`Yungs-Suite-26.4.jar`:** tutti e 7 i mixin `DisableVanilla*Mixin` **superati**! Restano 52 errori `RegistryDataLoader` (datapack pre-26.4: `{"Name":...}` → `id`/stringa nei `processor_list`/`structure`, `minCount`/`maxCount` → `count` negli spawn override, e registri `structure_processor`/`structure_placement` mancanti).
2. **`Titanium-Suite-26.4.jar`:** tutti i 286 advancement (`industrialforegoing` 212 + `functionalstorage` 74) **superati**! Restano 9 ricette `industrialforegoing:fluid_extractor/*` (`Fluid industrialforegoing:latex does not have components yet` + `{"Name":...}` invece di `id`/stringa).
3. **`Mystical-Suite-26.4.jar`:** `CropHasMaterialCondition` CCE **superato**! Restano 2 ricette: `essence/enderio/copper_alloy_ingot` (`neoforge:item_exists` non registrato in `neoforge:condition_codecs` su 26.4) e `seed/infusion/neutronium` (tag `mysticalagradditions:neutronium_ingot` unbound).

### Jar individuali ancora quarantenati (6)
1. **`artifacts-neoforge-15.1.3.jar`:** versione `expandability` (`[26.4,)`) **superata**! Resta `expandability-common.mixins.json:swimming.LivingEntityMixin` (`setFluidHeight(D)D`, 0/2 succeeded).
2. **`kubejs-neoforge-26.4-8.0.6.jar` (+ `rhino`):** `RecipeManagerMixin` **superato**! Resta `kubejs.mixins.json:ChatFormattingMixin` (`@Shadow field color` assente in `net.minecraft.ChatFormatting`).
3. **`SubtleEffects-neoforge-26.4-1.15.3.jar`:** `cancelFlyIntoWallClientSound` **superato**! Resta `subtle_effects.mixins.json:common.StonecutterMenu$2Mixin` (`spawnParticles`, 0/1 succeeded).
4. **`Re-Avaritia-neoforge-26.4-1.4.4-release.jar`:** restano 2 ricette: `avaritia:eio_creative_power` (`neoforge:item_exists` non registrato in `neoforge:condition_codecs`) e `avaritia:mek_creative_energy_cube` (codec `mekanism:energy` si aspetta un numero, non `{"energy_containers":[...]}`).
5. **`cc-tweaked-26.4-forge-1.122.0.jar`:** `CommandComputerCraft$$Lambda` **superato**! Resta `HelpingArgumentBuilder$$Lambda` (richiede `PermissionProviderCheck`).
6. **`open-parties-and-claims-neoforge-26.4-0.34.1.jar`:** `PermissionProviderCheck` e `InvitePartyCommand$$Lambda` **superati**! Resta `Invalid argument type: string()` in `SuggestionBox$SuggestionNodeConverter.convert` → `SerializableArgument.castOrThrow`.

---

## 5. Pulizia finale
- **NERV:** giunzione `_build/port-26-runtime/server-w22-jdk26/libraries` smontata in sicurezza (`cmd /c rmdir`), directory temporanea `server-w22-jdk26/` rimossa integralmente (`_build/port-26-runtime/server/libraries` verificata intatta), `0` processi `java.exe`.
- **`drake666`:** `0` processi `java.exe`; `C:\oalgocraft-boot\jdk26` e `C:\oalgocraft-boot\server-w22-jdk26\libraries` lasciati in cache come richiesto per le wave successive.
- Nessun file `1.21.1` modificato, nessun jar o decompilato committato, nessun `git push`.
