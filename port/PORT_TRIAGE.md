# OalgoCraft — Triage Mod MC 26.4 / NeoForge 26.4 / Java 25

**Data verifica:** 2026-12-14  
**Fonte base:** [`documentation/PORT_26_4.md`](file:///C:/Users/SHC/Desktop/bebbe/.claude/worktrees/port-26/documentation/PORT_26_4.md) (567 mod da `scripts/modlist.lock.json`)  
**Verifiche aggiuntive eseguite:** API Modrinth, Maven FTB (`maven.ftb.dev`), Maven Latvian (`maven.latvian.dev` / `maven.saps.dev`), `git ls-remote --heads` su 32 repo GitHub upstream, lettura diretta dei file `LICENSE` / `gradle.properties` raw.

> **Regola licenze (tassativa):** Qualsiasi mod con licenza `All-Rights-Reserved` (ARR), `MIT-NON-AI`, `CC-BY-NC-ND` o restrittiva analoga è classificata **NON-PORTABLE**. Non è consentito portarla o redistribuirne copie modificate; le uniche opzioni sono **attendere upstream**, **sostituire** o **rimuovere**. Per mod con **codice MIT + asset ARR** (`create`, `enderscape`) è indicato esplicitamente il vincolo sugli asset.

## Riepilogo stato pack (567 mod)

| Stato (`PORT_26_4.md`) | Mod | Espliciti |
|---|---|---|
| `BUMP` (NeoForge 26.4 su Modrinth) | 104 | 76 |
| `ATTESA (NeoForge 26.x)` | 165 | 137 |
| `PORT (ha 26.x)` | 7 | 5 |
| `PORT (ha 1.21.x)` | 26 | 21 |
| `PORT (fermo a 1.21.1)` | 257 | 235 |
| `MANUALE` (non su Modrinth) | 5 | 5 |
| `SOLO-FABRIC` | 1 | 1 |
| `RIMUOVERE` | 2 | 1 |

---

## (A) Già disponibili per 26.4 o con branch 26.4 upstream fuori da Modrinth

| Mod | Stato 26.4 reale | Fonte / Coordinate | Licenza verificata | Nota per `@porter-mods` / `@porter-core` |
|---|---|---|---|---|
| **Mekanism** (`mekanism`) | **Branch `26.4` attivo su GitHub** (`minecraft_version=26.4`, `java_version=25`) | `https://github.com/mekanism/Mekanism` (branch `26.4`) | `MIT` | Compilabile/verificabile direttamente dal branch `26.4` ufficiale (non ancora su Modrinth). 16 mod dipendenti, 0 GL nel scan 1.21.1. |
| **Enderscape** (`enderscape`) | **26.4 Fabric su Modrinth (`3.0.7+mc26.4`) + branch `26.4` su GitHub** | `https://github.com/Penumbra-MC/Enderscape` (branch `26.4`) | Codice `MIT` + asset `ARR` (`./src/main/resources/assets/`) | Non redistribuire asset modificati; eventuale port NeoForge solo del codice/loader shim usando gli asset originali invariati o attendere NeoForge upstream. |
| **Architectury API** (`architectury-api`) | **BUMP** (`23.2.3+neoforge`) | Modrinth | `LGPL-3.0-only` | Già pronto per 26.4. Usato da `oalgocraft-core`. |
| **Curios API** (`curios`) | **BUMP** (`18.0.0-beta.2+26.4`) | Modrinth | `LGPL-3.0-or-later` | Già pronto per 26.4. Usato da `oalgocraft-core` (capability). |
| **JEI** (`jei`) | **BUMP** (`32.4.0.8`) | Modrinth | `MIT` | Già pronto per 26.4. Usato da `oalgocraft-core`. |

### Maven esterni verificati (fermi a 26.1.2, **NON ancora 26.4**)

| Mod | Ultima versione Maven | Branch GitHub 26.x | Licenza verificata |
|---|---|---|---|
| **ftb-library** (`dev.ftb.mods:ftb-library-neoforge`) | `26.1.2.12` (`maven.ftb.dev`) | `feature/26.2`, `feature/26.3` | **ARR** (`All Rights Reserved`, `LICENSE.md` su `main`) |
| **ftb-teams** (`dev.ftb.mods:ftb-teams-neoforge`) | `26.1.2.5` (`maven.ftb.dev`) | `feature/26.3` | ARR (stesso ecosystem FTB; repo `FTBTeam/FTB-Teams`) |
| **ftb-quests** (`dev.ftb.mods:ftb-quests-neoforge`) | `26.1.2.10` (`maven.ftb.dev`) | nessuno 26.x (`main` / `ui-overhaul`) | ARR (stesso ecosystem FTB; repo `FTBTeam/FTB-Quests`) |
| **ftb-xmod-compat** (`dev.ftb.mods:ftb-xmod-compat-neoforge`) | `26.1.2.6` (`maven.ftb.dev`) | nessuno 26.x | ARR (stesso ecosystem FTB; repo `FTBTeam/FTB-XMod-Compat`) |
| **KubeJS** (`dev.latvian.mods:kubejs-neoforge`) | `26.1.2-8.0.9` (`maven.latvian.dev`) | `2601`, `2603` | **`LGPL-3.0-only`** (`LICENSE.txt` verificato su `2603`) |
| **Rhino** (`dev.latvian.mods:rhino`) | `2101.2.8-build.91` (`maven.latvian.dev` & `saps.dev`) | nessuno 26.x (`main`, `2004`) | **`MPL-2.0`** (`LICENSE` verificato su `main`) |

---

## (B) Mod open-source pronte al port (prioritizzate per `@porter-mods`)

Tutte hanno licenza open-source verificata. I dati `GL` derivano dallo scan 1.21.1 in `PORT_26_4.md` (indicatore per difetto rispetto a Vulkan nativo Mojang).

### Priorità 1 — Bloccanti del pack (open-source)

| Mod (`slug`) | Repo URL | Branch consigliato | Licenza | Dip. | GL | Difficoltà | Note |
|---|---|---|---|---:|---:|---|---|
| **Nourished** (`nourished`) | `https://github.com/kgbcupcake/nourished` | `main` / `dev` | `MIT` (raw verificato) | 0 | 0 | **S** | Bloccante nutrizione, repo piccolo, attivo fino a 2026-11-24. |
| **Accessories** (`accessories`) | `https://github.com/wisp-forest/accessories` | `1.21.x` | `MIT` (raw verificato) | 1 | 0 | **M** | Bloccante slot lock (`oalgocraft-core`). Ultima Modrinth 1.21.10; nessun branch 26.x. |
| **Rhino** (`rhino`) | `https://github.com/KubeJS-Mods/Rhino` | `main` | `MPL-2.0` (raw verificato) | 4 | 0 | **M** | Dipendenza motore di KubeJS; già su 26.1.2 su Modrinth/Maven. |
| **KubeJS** (`kubejs`) | `https://github.com/KubeJS-Mods/KubeJS` | `2603` | `LGPL-3.0-only` (raw verificato) | 3 | 0 | **L** | Port da branch `2603` -> `26.4` (molto più vicino di 1.21.1). Richiede Rhino 26.4. |

### Priorità 2 — `PORT (ha 26.x)` open-source (solo bump 26.1–26.3 -> 26.4)

| Mod (`slug`) | Repo URL | Branch consigliato | Licenza | Dip. | GL | Difficoltà | Note |
|---|---|---|---|---:|---:|---|---|
| **Rustic Delight** (`rustic-delight`) | `https://github.com/PhantomWing/RusticDelight` | `fabric/26.3` (multiloader/port) | `MIT` (Modrinth) / `CC0-1.0` (`LICENSE` su `fabric/26.3`) | 0 | 0 | **S** | Ultima Modrinth 26.3 (2026-09-17). |
| **NoisiumForked** (`noisiumforked`) | `https://github.com/coredex-source/noisium` | `dev/26.2` | `LGPL-3.0-only` (raw verificato) | 0 | 0 | **S** | Ottimizzazione worldgen; ultima 26.2. |
| **oωo (`owo-lib`)** (`owo-lib`) | `https://github.com/glisco03/owo-lib` | `26.2` (`26.1-Neo` per ref NeoForge) | `MIT` (raw verificato) | 2 | **1** | **M** | Libreria UI/config; 1 chiamata GL nello scan 1.21.1 da verificare per Vulkan. |
| **Create: Dragons Plus** (`create-dragons-plus`) | `https://github.com/DragonsPlusMinecraft/CreateDragonsPlus` | `1.21.1/6.0.0-dev` (Modrinth ha 26.1.2) | `LGPL-3.0-or-later` | 3 | **2** | **M** | Richiede Create 26.4; 2 chiamate GL nello scan 1.21.1. |
| **Create: Enchantment Industry** (`create-enchantment-industry`) | `https://github.com/DragonsPlusMinecraft/CreateEnchantmentIndustry` | `1.21.1/6.0.0-dev` (Modrinth ha 26.1.2) | `LGPL-3.0-or-later` | 0 | 0 | **M** | Dipende da Create + Dragons Plus. |
| **Chef's Delight** (`chefs-delight`) | *(nessun repo GitHub ufficiale trovato)* | — | `MIT` | 0 | 0 | **S (se source trovato)** | Autore `redstonegamesb`; già 26.3 su Modrinth (2026-11-09). Attendere 26.4 o verificare su CurseForge. |

### Priorità 3 — `PORT (ha 1.21.x)` e `PORT (fermo a 1.21.1)` con `Dip. >= 1` o licenza permissiva

| Mod (`slug`) | Repo URL | Branch più recente | Licenza | Dip. | GL | Difficoltà | Note |
|---|---|---|---|---:|---:|---|---|
| **MouseTweaks x Accessories Fix** (`mousetweaks-x-accessories-fix`) | `https://github.com/Stalemated/mousetweaks-x-accessories-fix` | `master` | `MIT` (raw verificato) | 0 | 0 | **S** | Piccolissimo; utile se si porta Accessories. |
| **Create: Direct Chute** (`direct-chute`) | `https://github.com/LIUKRAST/CreateDirectChute` | `master` | `MIT` (Modrinth) | 0 | 0 | **S** | Piccolo addon Create (richiede Create 26.4). |
| **Trimmed** (`trimmed`) | `https://github.com/dhyces/trimmed` | `1.21.3` / `dev/1.21.3` | `MIT` (raw verificato) | 1 | 0 | **S** | Libreria leggera, nessuna GL. |
| **TorchMaster** (`torchmaster`) | `https://github.com/Xalcon/TorchMaster` | `mc/1.21.9` | `MIT` (raw verificato) | 0 | 0 | **S** | Ultima Modrinth 1.21.10 (2026-09-22). |
| **Model Gap Fix** (`modelfix`) | `https://github.com/MehVahdJukaar/modefix-multi` | `1.21.10` | `GPL-3.0-only` | 0 | 0 | **S** | Fix pixel modelli item/blocco. |
| **Ritchie's Projectile Library** (`rpl`) | `https://github.com/Wagers-of-Industrial-Warfare/RitchiesProjectileLib` | `multiversion` | `MIT` | 3 | 0 | **S/M** | 3 dipendenti, nessuna GL. |
| **CERBON's API** (`cerbons-api`) | `https://github.com/CERBON-MODS/CERBONs-API` | `1.21.6` | `LGPL-3.0-only` | 1 | 0 | **S/M** | Libreria piccola. |
| **Farmer's Delight** (`farmers-delight`) | `https://github.com/vectorwing/FarmersDelight` | **`26.1`** | `MIT` | 11 | 0 | **M** | Branch `26.1` già presente! 11 dipendenti, 0 GL. |
| **playerAnimator** (`playeranimator`) | `https://github.com/KosmX/fabricPlayerAnimation` | `1.21.6/7` | `MIT` | 3 | 0 | **M** | Animazioni player, 3 dipendenti. |
| **Botany Pots** (`botany-pots`) | `https://github.com/Darkhax-Minecraft/BotanyPots` | `1.21.1` | `LGPL-2.1-only` | 2 | 0 | **M** | 2 dipendenti (Tiers/Trees). |
| **DragonLib** (`dragonlib`) | `https://github.com/MisterJulsen/MC-DragonLib2` | `mc/1.21.1-v3-dev` | `GPL-3.0-or-later` | 5 | 0 | **M** | 5 dipendenti (Create Railways Navigator ecc.). |
| **Mechanicals Lib** (`mechanicals-lib`) | `https://github.com/oierbravo/mechanicals-lib` | `1.21.1` | `LGPL-3.0-only` | 4 | **114** | **L** | Alto numero GL (ereditato da Create/Flywheel). Portabile solo dopo Create 26.4. |
| **CodeChicken Lib** (`codechicken-lib`) | `https://github.com/TheCBProject/CodeChickenLib` | `1.21.1` | `LGPL-2.1-or-later` | 2 | **49** | **L** | 49 chiamate GL dirette nello scan 1.21.1; grosso lavoro per Vulkan. |
| **Lodestone** (`lodestonelib`) | `https://github.com/LodestarMC/Lodestone` | `1.21-latest` | `LGPL-3.0-only` | 2 | **51** | **L** | 51 chiamate GL / shader custom nello scan 1.21.1; molto impegnativo su Vulkan. |
| **Strut Your Stuff** (`strut-your-stuff`) | *(nessun repo GitHub ufficiale pubblico)* | — | `MIT` (Modrinth) | 2 | 0 | **—** | Dipende da Create/Flywheel; attendere upstream o verificare fork. |
| **Mekanism** (`mekanism`) | `https://github.com/mekanism/Mekanism` | **`26.4`** | `MIT` | 16 | 0 | **S (già su 26.4!)** | Compilare dal branch `26.4` ufficiale. |

---

## (C) Bloccate da licenza (`NON-PORTABLE` — NON modificare né redistribuire)

| Mod (`slug`) | Licenza verificata | Ultima MC / Stato | Azione consigliata |
|---|---|---|---|
| **FTB Library** (`ftb-library`) | **ARR** (`All Rights Reserved`, verificato in `FTBTeam/FTB-Library/main/LICENSE.md`) | Maven `26.1.2.12`, branch `feature/26.3` | **Attendere upstream** su `maven.ftb.dev`. Nel frattempo `@porter-core` può compilare con guard/stub opzionale. |
| **FTB Teams** (`ftb-teams`) | **ARR** (ecosystem FTB) | Maven `26.1.2.5`, branch `feature/26.3` | **Attendere upstream** su `maven.ftb.dev`. |
| **FTB Quests** (`ftb-quests`) | **ARR** (ecosystem FTB) | Maven `26.1.2.10` | **Attendere upstream** su `maven.ftb.dev`. |
| **FTB XMod Compat** (`ftb-xmod-compat`) | **ARR** (ecosystem FTB) | Maven `26.1.2.6` | **Attendere upstream** su `maven.ftb.dev`. |
| **Pufferfish's Skills** (`skills`) | **ARR** (`All Rights Reserved` verificato in `pufmat/skillsmod/26.3/LICENSE.txt` — *attenzione: su web compare erroneamente come MIT*) | Modrinth `26.3` (`0.19.2`), branch `26.3` | **Attendere upstream** (molto attivo, probabilmente 26.4 a breve). |
| **Almost Unified** (`almostunified`) | **ARR** (`LicenseRef-All-Rights-Reserved`) | Modrinth `1.21.1`, branch `26.1` | **Attendere upstream** oppure sostituire temporaneamente con tag unification in KubeJS/datapack. |
| **Create: Ultimate Factory** (`create-ultimate-factory`) | **ARR** (`LicenseRef-All-Rights-Reserved`) | Modrinth `26.2` | **Attendere upstream** (o sostituire con ricette KubeJS). |
| **Create** (`create`) | **Misto: Codice `MIT` + Asset `ARR`** (`Creators-of-Create/Create/HEAD/LICENSE.md`) | Modrinth `1.21.1`, **114 GL** | **Attendere upstream** per dimensioni e 114 chiamate GL (Flywheel/Vulkan). Non redistribuire asset modificati. |
| **Enderscape** (`enderscape`) | **Misto: Codice `MIT` + Asset `ARR`** (`Penumbra-MC/Enderscape/26.2/LICENSE.md`) | Modrinth `26.4` **Fabric only**, branch `26.4` | Non redistribuire asset modificati; eventuale port NeoForge solo del codice/compatibilità o attendere release NeoForge ufficiale. |

### Altre note rapide sulle licenze nel resto del pack (`PORT_26_4.md`)
Nel pack 1.21.1 sono inoltre presenti mod con licenze **NON-PORTABLE** da NON includere nella coda di port manuale (attendere upstream / sostituire / rimuovere):
- **`MIT-NON-AI`**: `tfmg-community-edition` (Create: TFMG CE).
- **`CC-BY-NC-ND-4.0`**: `l_enders-cataclysm` (e in `ATTESA`: `iceberg`, `prism-lib`, `codxlib`, `cristel-lib`, `advancement-plaques`, `ct-overhaul-village`, `item-borders`, `item-highlighter`, `legendary-tooltips`).
- **`ARR` ad alte dipendenze**: `lets-do-foundation`, `ars-nouveau`, `copycats`, `irons-spells-n-spellbooks`, `borninchaos`, `chipped`, `miner's-delight`, `my-nethers-delight`, `productivebees`, `relics-mod`, ecc.
- **`Rimozione prevista`**: `vulkanmodneoforge` (26.4 ha Vulkan nativo), `forgified-fabric-api` (tenere solo se altri mod la richiedono).

---

## Coda consigliata per `@porter-mods` (immediata)

1. **`mekanism`** — verificare/compilare direttamente il branch ufficiale `26.4` (`MIT`, 16 dipendenti, 0 GL).
2. **`nourished`** — bloccante `MIT`, piccolo, 0 GL.
3. **`rustic-delight`** & **`noisiumforked`** — quick win da `26.3`/`26.2` -> `26.4`.
4. **`trimmed`**, **`mousetweaks-x-accessories-fix`**, **`torchmaster`**, **`modelfix`** — quick win `MIT`/`GPL-3.0`, 0 GL.
5. **`farmers-delight`** — branch `26.1` -> `26.4` (`MIT`, 11 dipendenti, 0 GL).
6. **`owo-lib`** — branch `26.2` -> `26.4` (`MIT`, 2 dipendenti, 1 GL da verificare).
7. **`accessories`** — bloccante `MIT`, da `1.21.x` -> `26.4`.
8. **`rhino`** (`MPL-2.0`) -> **`kubejs`** (branch `2603`, `LGPL-3.0-only`) — bloccanti scripting/contenuti.
