# Wave 18 — MC 26.4 Final Mega Integration Test Report (JDK 26 + 18/18 Suites + W17–20 Jars + AOT Cache)

**Data:** 2026-12-15  
**Piattaforma:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  
**Condizioni di esecuzione:** server avviato **in solitaria** (zero processi `java.exe` concorrenti, zero CPU contention)  
**JVM Flags:** `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC -Dfile.encoding=UTF-8 -Dneoforge.readTimeout=300`  
**Launcher:** equivalente Python di `port/platform/run-server.ps1` (drain completo stdout/stderr per riga su thread dedicati) `-JdkDir "C:\Users\SHC\Desktop\bebbe\_build\jdk26" -ServerDir "...\server-w18-jdk26" -World w18_mega_world -MaxMemGB 6 -Port 25585`  
**Directory isolata:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\server-w18-jdk26\` (giunzione verso `..\server\libraries`, rimossa integralmente a fine test; `_build/port-26-runtime/server/` mai toccata)

---

## 1. Riepilogo esecutivo

- **Set iniziale (0 duplicati `modId`):** **144 jar** (**210 `modId` unici** dichiarati in `[[mods]]` + 2 library jar senza `[[mods]]`):
  - **18 / 18** master suite da `_build/port-26-merged/` (incluse `AE2-Suite-26.4.candidate.jar` 8 mod, `Yungs-Suite-26.4.jar` 12 mod, `Titanium-Suite-26.4.jar` 3 mod, `Mystical-Suite-26.4.jar` 2 mod, `Macaws-Suite-26.4.jar` 11 mod, `Iceberg-Suite-26.4.jar` 6 mod + le 12 suite stabili W15)
  - **48** jar da `_build/port-26-jars/` (inclusi i nuovi/fixati W17–20 + `rhino` richiesto da `kubejs`; esclusi tutti i sub-jar presenti nelle 18 suite)
  - **15** jar da `_build/port-26-extra-bump/`
  - **63** jar `BUMP` server-side da `_build/port-26-bump-jars/` (inclusi `kotlinforforge-6.6.0-all.jar` e `mezz_config-26.4-neoforge-0.7.4-standalone.jar`)
  - *(Non inclusa la `EnderIO-Suite-26.4.jar` nota come rotta; mantenuti i sub-jar separati `endercore` + `enderio`.)*
- **Set verde finale (`PASS`, `rc=0`):** **129 jar** (**14 / 18 master suite attive**):
  - **Suite verdi (14 / 18):**
    - `AE2-Suite-26.4.jar` (7 mod, versione stabile W15; `.candidate.jar` **non** promossa)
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
  - **Nuovi mod W17–20 verificati verdi (`PASS`):**
    - **`guardvillagers-5.0.2-26.4.jar`** (`guardvillagers`)
    - **`codecui-26.4-1.4.12-neoforge.jar`** (`codecui`)
    - **`naturalist-neoforge-26.4-2.0.7.jar`** (`naturalist`)
    - **`mcw-paths-neoforge-26.4-1.1.1.jar`** (ripristinato dopo quarantena di `Macaws-Suite-26.4.jar`)
    - **`journeymap-neoforge-26.4-6.0.12.jar`** (da `extra-bump`, incl. `commonnetworking` e `journeymap_api`)
  - **Promozione `AE2-Suite-26.4.candidate.jar` → `AE2-Suite-26.4.jar`:** **NON eseguita.** Il crash `EAEConfig.tapeWhitelist` di W16 è **superato** (passa `FMLCommonSetupEvent`!), ma `RegistryDataLoader` fallisce su **47 advancement di ricette pre-26.4** in `extendedae:recipes/misc/*` (`No key recipes in MapLike[{"recipe":"..."}]`). Entrambi i jar lasciati invariati in `_build/port-26-merged/`.
- **AOT Cache JDK 26 (`w18_jdk26.aot`, `217,710,592` byte / `207.6 MB`):**
  - **No AOT (Attempt 15, fresh world):** Wall-to-`Done` **`109.426 s`**, MC `Done` **`8.076 s`**, Total Wall **`114.695 s`**, RSS/Peak/Private a `Done` **`3375.8 / 3739.4 / 3451.8 MB`**
  - **AOT Train (`-XX:AOTCacheOutput`, warm world):** Wall-to-`Done` **`108.126 s`**, MC `Done` **`2.649 s`**, Total Wall **`132.498 s`**, RSS/Peak/Private a `Done` **`3123.0 / 3536.0 / 3177.0 MB`** (max: `3589.3 / 3599.5 / 3653.3 MB`)
  - **AOT Run (`-XX:AOTCache`, warm world):** Wall-to-`Done` **`86.302 s`** (**-23.124 s / -21.1%** vs Attempt 15), MC `Done` **`1.504 s`**, Total Wall **`91.469 s`**, RSS/Peak/Private a `Done` **`3095.6 / 3533.9 / 3168.2 MB`** (max: `3523.3 / 3533.9 / 3687.5 MB`)

---

## 2. Sequenza tentativi di isolamento (144 → 129 jar verdi)

| Attempt | Jar | Esito | Durata / `Done` | Causa / Azione |
|---:|---:|---|---:|---|
| 1 | 144 | FAIL (`rc=1`) | `2.617s` | Dipendenze FML: tutte le **18/18 suite superano FML!** Unico errore: `inventoryprofilesnext` richiede `libipn [6.10.0,6.11)`, presente `6.10.0-SNAPSHOT`. Quarantenati `InventoryProfilesNext` e `libIPN`. |
| 2 | 142 | FAIL (`rc=1`) | `8.855s` | `SubtleEffects-neoforge-26.4-1.15.3.jar`: `subtle_effects.mixins.json:common.entity.EntityAccessor` (`No candidates were found matching wasTouchingWater:Z in Entity`). Quarantenato `SubtleEffects`. |
| 3 | 141 | FAIL (`rc=1`) | `8.835s` | `artifacts-neoforge-15.1.3.jar`: `expandability` **superato**, resta `artifacts.neoforge.mixins.json:ability.sinking.PlayerMixin` (`isDestroySpeedAffectedByWater(Z)Z`, `0/1` succeeded). Quarantenato `artifacts`. |
| 4 | 140 | FAIL (`rc=1`) | `9.049s` | `Yungs-Suite-26.4.jar`: `betterdeserttemples` **superato**, resta `betterendisland.mixins.json:ServerLevelMixin` (descrittore pre-26.4 `ZJLjava/util/List;Z` invece di `Ljava/util/List;Z`). Quarantenata `Yungs-Suite`. |
| 5 | 139 | FAIL (`rc=1`) | `10.270s` | `kubejs-neoforge-26.4-8.0.6.jar`: `kubejs.mixins.json:DyeColorMixin` (`@Shadow field textColor` non trovato in `DyeColor`). Quarantenati `kubejs` e `rhino`. |
| 6 | 137 | FAIL (`rc=1`) | `14.863s` | `valhelsia_core-neoforge-26.4-1.1.7.jar`: `valhelsia_core-common.mixins.json:ThrownPotionMixin` (`dowseFire` non trovato in `AbstractThrownPotion`). Quarantenato `valhelsia_core`. |
| 7 | 136 | FAIL (`rc=1`) | `21.373s` | `pipez-neoforge-1.2.33+26.4.jar`: `NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory` in `PipezMod.<init>`. Quarantenato `pipez`. |
| 8 | 135 | FAIL (`rc=1`) | `23.526s` | `Macaws-Suite-26.4.jar` (`mcwfurnitures`): `NoClassDefFoundError: net/minecraft/client/core/registries/ClientRegistries` in `MacawsFurnitures.registerClientRegistries` su server dedicato. Quarantenata `Macaws-Suite` e ripristinato `mcw-paths-neoforge-26.4-1.1.1.jar`. |
| 9 | 135 | FAIL (`rc=1`) | `24.125s` | `Titanium-Suite-26.4.jar` (`industrialforegoing`): `IllegalArgumentException: [unregistered] has duplicate property: level` in `RegisterEvent`. Quarantenata `Titanium-Suite`. |
| 10 | 134 | FAIL (`rc=1`) | `25.921s` | `easy-villagers-neoforge-1.1.49+26.4.jar`: `NoClassDefFoundError: net/neoforged/neoforge/network/IContainerFactory` in `Containers.<clinit>`. Quarantenato `easy-villagers`. |
| 11 | 133 | FAIL (`rc=1`) | `70.766s` | Superati FML, mixin, `constructMods`, `RegisterEvent` e `FMLCommonSetupEvent`! Unico errore `RegistryDataLoader`: `Mystical-Suite-26.4.jar` (`Unbound values in registry minecraft:worldgen/feature` per ore `mysticalagriculture`/`mysticalagradditions`). Quarantenata `Mystical-Suite`. |
| 12 | 132 | FAIL (`rc=1`) | `75.087s` | Unici 2 mod in errore su `RegistryDataLoader`: `AE2-Suite-26.4.candidate.jar` (47 advancement `extendedae:recipes/misc/*` con `"recipe"` invece di `"recipes"`) e `Re-Avaritia` (7 ricette `avaritia:*_creative_*` con `neoforge:compound`). `.candidate.jar` **non** promossa (ripristinata `AE2-Suite-26.4.jar` stabile) e quarantenata `Re-Avaritia`. |
| 13 | 131 | FAIL (`rc=1`) | `75.026s` | Tutti i check `RegistryDataLoader` **superati**! In `Commands.<init>`: `cc-tweaked` (`computercraft`) lancia `UnsupportedOperationException: Unsupported predicate: ...PermissionRegistryImpl$$Lambda, use PermissionProviderCheck instead`. Quarantenato `cc-tweaked`. |
| 14 | 130 | FAIL (`rc=1`) | `70.349s` | In `Commands.<init>`: `open-parties-and-claims` lancia `UnsupportedOperationException: Unsupported predicate: ...CommandRequirementHelper$$Lambda, use PermissionProviderCheck instead`. Quarantenato `open-parties-and-claims`. |
| **15** | **129** | **PASS (`rc=0`)** | **`Done (8.076s)!` (wall `109.426s`)** | **Boot completo in solitaria su mondo pulito, 14/18 master suite attive + `guardvillagers` + `codecui` + `naturalist` + `journeymap` + `mcw-paths`, tutti e 4 i comandi verificati e `stop` pulito!** |

---

## 3. Benchmark runtime & AOT Cache (129 jar, JDK 26, solo)

| Config | `rc` | Wall-to-`Done` (s) | MC `Done` (s) | Total Wall (s) | RSS @`Done` (MB) | Peak RSS (MB) | Private @`Done` (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Attempt 15 (no AOT, fresh world) | `0` | `109.426` | `8.076` | `114.695` | `3375.8` | `3739.4` | `3451.8` |
| AOT Train (`-XX:AOTCacheOutput`, warm world) | `0` | `108.126` | `2.649` | `132.498` | `3123.0` | `3599.5` | `3177.0` |
| **AOT Run (`-XX:AOTCache`, warm world)** | **`0`** | **`86.302`** | **`1.504`** | **`91.469`** | **`3095.6`** | **`3533.9`** | **`3168.2`** |

- **Archivio AOT generato:** `w18_jdk26.aot` = **`217,710,592` byte (`207.6 MB`)** (vs `206.6 MB` in W16, `205.5 MB` in W15, `203.3 MB` in W14).

### Comandi verificati (Attempt 15, AOT Train e AOT Run)
- `oalgocraft age get` → `System chat: Run this command as a player or specify a target.`
- `list` → `System chat: There are 0 of a max of 20 players online:`
- `torchmaster torchdump` → `System chat: torchmaster.command.torch_dump.completed`
- `stop` → `System chat: Stopping the server` / `Stopping server` (**exit code 0**)

### Evidenze dai log (`w18_aot_run.out.log`)
- `Found 2 early service jars (out of 196) in 44ms`
- `[CodecUI/]: Codec construction mixins inactive ... using reflective schema inference`
- `[ServerCore] Loaded V1.6.0+26.4!`
- `[Effortless Building] [AE2] Applied Energistics 2 detected - integration enabled.`
- `[YetAnotherConfigLib/]: Deserializing PrimityConfig`
- `[de.to.me.MekanismCurios/]: Mekanism Curios initialized successfully.`
- Jade plugin `com.enderio.enderio.compat.jade.EIOJadePlugin`
- `Loaded 10854 advancements` (vs `10818` in W16: **+36**)
- `[puffish_skills] Mod configuration loaded successfully!`
- `[CompressionService] Initialised bulk compression. Gathered 92 compression chains, with 12 overrides.`
- `[oalgocraft] loaded 15 FTB quest Age unlocks`, `16 ages, fallback_age=16, 2 exempt, 534 items`, warning non bloccante: `386 items in 9 namespaces fall back to fallback_age=16: megacells=110, extendedcrafting=71, easy_mob_farm=65, modularrouters=52, appflux=44, rftoolsbuilder=38, aeinfinitybooster=2, codedefinedgui=2, xpbook=2`.

---

## 4. Elementi quarantenati / follow-up mirati (17 jar)

### Suite non ancora verdi (4 / 18 + 1 storica)
1. **`AE2-Suite-26.4.candidate.jar` (NON promossa):** `EAEConfig.tapeWhitelist` fixato! Restano **47 advancement** `extendedae:recipes/misc/*` con formato pre-26.4 (`"recipe"` invece di `"recipes": [...]`).
2. **`Macaws-Suite-26.4.jar`:** `mcwfurnitures` chiama `ClientRegistries` durante `RegisterEvent` su server dedicato (`NoClassDefFoundError`). Serve guard `FMLEnvironment.dist.isClient()` / rimozione listener client-side.
3. **`Titanium-Suite-26.4.jar`:** FML dipendenze **superate** (`titanium 4.0.19`)! Crash in `RegisterEvent`: `industrialforegoing` ha un blocco con proprietà duplicata `level`.
4. **`Mystical-Suite-26.4.jar`:** FML dipendenze **superate**! Crash in `RegistryDataLoader`: `Unbound values` in `minecraft:worldgen/feature` per 7 ore `mysticalagriculture`/`mysticalagradditions`.
5. **`Yungs-Suite-26.4.jar`:** `betterdeserttemples` **superato**! Resta `betterendisland.mixins.json:ServerLevelMixin` (descrittore pre-26.4 `ZJLjava/util/List;Z` invece di `Ljava/util/List;Z`).

### Mod individuali quarantenati (12 jar)
- `artifacts-neoforge-15.1.3.jar` (`expandability` superato; resta `PlayerMixin.isDestroySpeedAffectedByWater(Z)Z`)
- `cc-tweaked-26.4-forge-1.122.0.jar` (`Commands.<init>`: predicato lambda → `PermissionProviderCheck`)
- `open-parties-and-claims-neoforge-26.4-0.34.1.jar` (`Commands.<init>`: predicato lambda → `PermissionProviderCheck`)
- `Re-Avaritia-neoforge-26.4-1.4.4-release.jar` (7 ricette `avaritia:*_creative_*` usano `neoforge:compound`)
- `kubejs-neoforge-26.4-8.0.6.jar` + `rhino-2101.2.8-local.1797283071.jar` (`DyeColorMixin`: `@Shadow textColor` mancante)
- `SubtleEffects-neoforge-26.4-1.15.3.jar` (`EntityAccessor`: `wasTouchingWater:Z` mancante)
- `valhelsia_core-neoforge-26.4-1.1.7.jar` (`ThrownPotionMixin`: `dowseFire` mancante)
- `pipez-neoforge-1.2.33+26.4.jar` (`IContainerFactory` rimossa in NeoForge 26.4)
- `easy-villagers-neoforge-1.1.49+26.4.jar` (`IContainerFactory` rimossa in NeoForge 26.4)
- `InventoryProfilesNext-neoforge-26.4-2.3.9-SNAPSHOT.jar` + `libIPN-neoforge-26.4-6.10.0-SNAPSHOT.jar` (`libipn` version range mismatch `6.10.0-SNAPSHOT` vs `[6.10.0,6.11)`)

---

## 5. Pulizia finale
- Giunzione `server-w18-jdk26\libraries` smontata in sicurezza (`cmd /c rmdir`).
- Directory temporanea `_build/port-26-runtime/server-w18-jdk26/` (incl. `mods/`, `quarantine/`, `w18_mega_world/`, `config/`, `w18_jdk26.aot`) rimossa integralmente.
- `_build/port-26-runtime/server/libraries` verificata intatta.
- Zero processi `java.exe` rimasti attivi.
- Nessun file `1.21.1` modificato, nessun jar committato, nessun `git push`.
