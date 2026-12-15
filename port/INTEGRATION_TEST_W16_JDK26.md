# Wave 16 — MC 26.4 Dedicated Server Integration Test Report (JDK 26 + 14/17 Suites + Iceberg/CristelLib/EffortlessBuilding + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`  
**Launcher:** `port/platform/run-server.ps1` (equivalente con drain completo stdout/stderr per tick) `-JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w16-jdk26" -World w16_final_world -MaxMemGB 6 -Port 25584`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w16-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **139 jar** (**189 `modId` unici** dichiarati in `[[mods]]`):
  - **17 / 17** master suite da `_build/port-26-merged/`:
    - Candidate: `AE2-Suite-26.4.candidate.jar` (8 mod incl. `extendedae` e `megacells`)
    - Nuove W16 (4): `Yungs-Suite-26.4.jar` (7 mod), `Titanium-Suite-26.4.jar` (3 mod), `Iceberg-Suite-26.4.jar` (6 mod), `Mystical-Suite-26.4.jar` (2 mod)
    - Confermate W15 (12): `Mekanism-Suite` (6 mod), `McJty-Suite` (5 mod), `Cucumber-Suite` (3 mod), `Immersive-Suite` (4 mod), `Moogs-Suite` (4 mod), `Sophisticated-Suite` (3 mod), `Fuzs-Suite` (6 mod), `Darkhax-Suite` (4 mod), `FTB-Core-Suite` (2 mod), `Compass-Suite` (2 mod), `Puffish-Suite` (2 mod), `Xaero-Suite` (2 mod)
    - *(Non inclusa la `EnderIO-Suite-26.4.jar` nota come rotta; mantenuti i 2 sub-jar separati `endercore` + `enderio`.)*
  - **42** jar da `_build/port-26-jars/` (39 verdi W15 incl. `endercore`/`enderio`/`bronze`/`biolith`/`primity` + 3 nuovi/fixati W16: `cristellib`, `effortlessbuilding`, `artifacts`)
  - **18** jar da `_build/port-26-extra-bump/` (17 verdi W15 incl. `modonomicon 2.28.1` e `occultism 1.272.1` + nuovo W16 `t_and_t-fabric-neoforge-1.13.13.jar`)
  - **62** jar `BUMP` server-side da `_build/port-26-bump-jars/` (escluso `modonomicon-26.4-neoforge-2.28.0.jar`, sostituito dalla `2.28.1`)
- **Set verde finale (`PASS`, `rc=0`):** **134 jar** (**14 / 17 master suite attive**, **+3 jar / +8 mod effettivi rispetto a W15!**):
  - **Suite verdi (14 / 17):**
    - **`Iceberg-Suite-26.4.jar` (NUOVA W16! 6 mod: `iceberg`, `prism`, `advancementplaques`, `itemborders`, `highlighter`, `legendarytooltips`)**
    - `AE2-Suite-26.4.jar` (7 mod, versione stabile W15; `.candidate.jar` **non** promossa)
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
  - **Nuovi mod individuali verificati verdi in W16 (+2 mod):**
    - **`cristellib` `3.1.13`**
    - **`effortlessbuilding` `4.3`** (con integrazione AE2 rilevata e abilitata: `[AE2] Applied Energistics 2 detected - integration enabled.`)
  - **Promozione `AE2-Suite-26.4.candidate.jar` → `AE2-Suite-26.4.jar`:** **NON eseguita** (`extendedae` lancia `NullPointerException: EAEConfig.tapeWhitelist is null` in `FMLCommonSetupEvent`). Entrambi i jar lasciati invariati in `_build/port-26-merged/`.
- **AOT Cache JDK 26 (`w16_jdk26.aot`, `216,596,480` byte / `206.6 MB`):**
  - **No AOT (Attempt 6, fresh world):** Wall-to-`Done` **`103.134 s`**, MC `Done` **`11.169 s`**, Total Wall **`106.904 s`**, RSS/Peak/Private **`3394.5 / 3559.5 / 3473.2 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`105.847 s`**, MC `Done` **`2.775 s`**, Total Wall **`132.843 s`**, RSS/Peak/Private **`3755.4 / 3765.7 / 3821.0 MB`** (a `Done`: `3297.2 / 3550.0 / 3357.0 MB`)
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`84.025 s`** (**-19.11 s / -18.5%** vs Attempt 6, **-1.74 s** vs W15 AOT Run!), MC `Done` **`1.435 s`**, Total Wall **`88.080 s`**, RSS/Peak/Private **`3224.9 / 3466.9 / 3309.5 MB`** (**-446.8 MB RSS / -865.6 MB Peak / -560.7 MB Private** vs W15 AOT Run!)
  - *Nota metodologica:* Attempt 6 ha creato `w16_final_world` da zero (`mc=11.169s`), mentre `w16_aot_train` (`mc=2.775s`) e `w16_aot_run` (`mc=1.435s`) hanno caricato lo stesso mondo già generato.

---

## 2. Sequenza tentativi di isolamento (139 → 134 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 139 | FAIL (`rc=1`) | `2.955s` | Mismatch dipendenze FML su 2 nuove suite: `Titanium-Suite-26.4.jar` (`functionalstorage` richiede `minecraft [26.1.2,26.1.2]`; `titanium` espone versione `4.0.null`, sotto `[4.0.12,)`/`[4.0.18,)`) e `Mystical-Suite-26.4.jar` (`mysticalagradditions` richiede `minecraft [26.1.2,26.2)`). Quarantenate entrambe. |
| 2 | 137 | FAIL (`rc=1`) | `9.467s` | `artifacts-neoforge-15.1.3.jar`: `FallLocationMixin` superato, ma `expandability.mixins.json:swimming.EntityMixin` fallisce l'injection check su `setInWater(Z)Z` (`0/1` succeeded, scanned `0` targets). Quarantenato `artifacts`. |
| 3 | 136 | FAIL (`rc=1`) | `9.158s` | `Yungs-Suite-26.4.jar`: `betterdeserttemples.mixins.json:ServerLevelMixin` usa il descrittore pre-26.4 di `ServerLevel.<init>` (`...LevelStem;ZJLjava/util/List;Z...` invece di `...LevelStem;Ljava/util/List;Z...`). Quarantenata `Yungs-Suite`. |
| 4 | 135 | FAIL (`rc=1`) | `48.154s` | Superati FML, mixin e costruzione mod; in `FMLCommonSetupEvent` (`ServerModLoader.load`) `AE2-Suite-26.4.candidate.jar` (`extendedae`) lancia `NullPointerException: Cannot invoke "java.util.List.forEach(Consumer)" because "com.glodblock.github.extendedae.config.EAEConfig.tapeWhitelist" is null`. `.candidate.jar` **non** promossa; ripristinata `AE2-Suite-26.4.jar` stabile (7 mod). |
| 5 | 135 | TIMEOUT (`rc=-1`) | `240.261s` | Superati FML, mixin, datapack, ricette e advancement; deadlock in worldgen su `Selecting global world spawn...` senza crash fatale nel log. Quarantenato `t_and_t-fabric-neoforge-1.13.13.jar` (mantenendo `cristellib`, `Iceberg-Suite` e `effortlessbuilding`) e resettato `w16_final_world`. |
| **6** | **134** | **PASS (`rc=0`)** | **`Done (11.169s)!` (wall `103.134s`)** | **Boot completo in solitaria su mondo pulito, 14/17 master suite attive + `cristellib` + `effortlessbuilding`, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (134 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS (MB) | Peak RSS (MB) | Private (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 6 (no AOT, fresh world) | `0` | `103.134` | `11.169` | `106.904` | `3394.5` | `3559.5` | `3473.2` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `105.847` | `2.775` | `132.843` | `3755.4` | `3765.7` | `3821.0` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`84.025`** | **`1.435`** | **`88.080`** | **`3224.9`** | **`3466.9`** | **`3309.5`** |

- **Archivio AOT generato:** `w16_jdk26.aot` = **`216,596,480` byte (`206.6 MB`)** (vs `205.5 MB` in W15, `203.3 MB` in W14, `200.1 MB` in W13).

### Comandi verificati (Attempt 6, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online: `
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w16_aot_run.out.log`)
- `Found 2 early service jars (out of 201) in 81ms`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[biolith] Biolith for NeoForge is initializing...` / `Enabling Biolith's TerraBlender compatibility layer.`
- `[Bronze] - Bronze Loaded -`
- `[Effortless Building] [AE2] Applied Energistics 2 detected - integration enabled.`
- `[YetAnotherConfigLib/]: Deserializing PrimityConfig`
- `[de.to.me.MekanismCurios/]: Mekanism Curios initialized successfully.`
- `[Occultism] Common setup complete.` / `Dedicated server setup complete.` / Jade plugin `OccultismPlugin`
- Jade plugin `EIOJadePlugin` (`enderio`)
- `Loaded 10818 advancements`
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 92 compression chains, with 12 overrides.`
- `[Almost Unified]` deduplicazione attiva su polveri `obsidian`, `gold`, `lapis`, `copper`, `emerald`, `netherite`, `iron`.
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`.

---

## 4. Elementi residui quarantenati / follow-up

1. **`AE2-Suite-26.4.candidate.jar` (NON promossa):** `extendedae` lancia `NullPointerException` perché `EAEConfig.tapeWhitelist` è `null` durante `FMLCommonSetupEvent`.
2. **`Titanium-Suite-26.4.jar`:** `functionalstorage` dichiara `minecraft [26.1.2,26.1.2]`; `titanium` espone versione `4.0.null` (sotto `[4.0.12,)` di `functionalstorage` e `[4.0.18,)` di `industrialforegoing`).
3. **`Mystical-Suite-26.4.jar`:** `mysticalagradditions` dichiara `minecraft [26.1.2,26.2)`.
4. **`Yungs-Suite-26.4.jar`:** `betterdeserttemples.mixins.json:ServerLevelMixin` usa la firma pre-26.4 di `ServerLevel.<init>` (`boolean, long` rimossi in MC 26.4).
5. **`artifacts-neoforge-15.1.3.jar`:** `FallLocationMixin` fixato; resta `expandability.mixins.json:swimming.EntityMixin` (`setInWater(Z)Z`, `0/1` succeeded).
6. **`t_and_t-fabric-neoforge-1.13.13.jar`:** deadlock in worldgen su `Selecting global world spawn...` (timeout 240s; stessa classe di bug di `formations*`, `dungeons-and-taverns*`, `trek`, `repurposed_structures`).
7. **Suite storica non inclusa:** `EnderIO-Suite-26.4.jar` (mantenuti `endercore` + `enderio` separati).

---

## 5. Pulizia finale
- Giunzione `server-w16-jdk26\libraries` smontata in sicurezza (`cmd /c rmdir`).
- Directory temporanea `_build/port-26-runtime/server-w16-jdk26/` (incl. `mods/`, `quarantine/`, `w16_final_world/`, `config/`, `w16_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
