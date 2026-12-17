# Report compatibilità Java 26+ — MC 26.4 / NeoForge `26.4.0.32-beta`

**Data:** 2026-12-14  
**Piattaforma:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, `asm-9.11`, `sponge-mixin-0.17.5+mixin.0.8.7`  
**JDK 25 baseline:** Eclipse Temurin `25.0.5.1+2-LTS` (`C:\Users\SHC\Desktop\bebbe\_build\jdk25`)  
**JDK 26 portatile:** Eclipse Temurin `26.0.2.1+1` (`C:\Users\SHC\Desktop\bebbe\_build\jdk26`)  

## 1. Disponibilità e installazione portatile JDK 26+

Interrogazione API ufficiale `api.adoptium.net/v3/info/available_releases` riuscita:
- **Release disponibili su Adoptium:** `8, 11, 16..25 (LTS), 26, 27` (`most_recent_lts: 25`, `most_recent_feature_release: 27`).
- **Pacchetto scaricato (nessuna installazione di sistema):**
  - File: `OpenJDK26U-jdk_x64_windows_hotspot_26.0.2.1_1.zip` (`144,393,579 B`)
  - URL: `https://github.com/adoptium/temurin26-binaries/releases/download/jdk-26.0.2.1%2B1/OpenJDK26U-jdk_x64_windows_hotspot_26.0.2.1_1.zip`
  - SHA-256 atteso: `cf914bf4cc6bf9cedcabec216165bafd10331c5b4d4f2e424b55f6a2e68a1cf5`
  - SHA-256 verificato: `cf914bf4cc6bf9cedcabec216165bafd10331c5b4d4f2e424b55f6a2e68a1cf5` (**PASS**)
  - Percorso portatile: `C:\Users\SHC\Desktop\bebbe\_build\jdk26`
  - Output `java -version`: `openjdk version "26.0.2.1" 2026-08-18` / `Temurin-26.0.2.1+1`
  - Output `javac -version`: `javac 26.0.2.1`

## 2. Confronto flag JVM (JDK 25 vs JDK 26)

| Flag | JDK 25 (`25.0.5.1+2-LTS`) | JDK 26 (`26.0.2.1+1`) | Note |
|---|---|---|---|
| `-XX:+UseCompactObjectHeaders` | OK (`product`, default `false`) | OK (`product`, default `false`) | Raccomandato su entrambi |
| `-XX:+UseG1GC` | OK (`product`, default `true` ergo) | OK (`product`, default `true` ergo) | Default consigliato per server |
| `-XX:+UseZGC` | OK (`product`, default `false`) | OK (`product`, default `false`) | Generazionale di default da JDK 24+ |
| `-XX:+ZGenerational` | WARN (ignorato, rimosso in 24.0) | **FAIL** (`Unrecognized VM option`) | **Non passare mai su JDK 26+** |
| `-XX:+UseStringDeduplication` | OK (`product`, default `false`) | OK (`product`, default `false`) | Supportato su entrambi |
| `-XX:+DisableExplicitGC` | OK (`product`, default `false`) | OK (`product`, default `false`) | Supportato su entrambi |
| `-XX:AOTCacheOutput` / `-XX:AOTCache` | OK (`product`) | OK (`product`) | Verificato end-to-end su JDK 26 |
| `-XX:+AOTClassLinking` | OK (`product`, default `false`) | OK (`product`, default `false`) | Supportato su entrambi |
| `-XX:+AOTCacheParallelRelocation` | — | **Nuovo** (`diagnostic`, default `true`) | Solo JDK 26+ |
| `-XX:+AOTInvokeDynamicLinking` | — | **Nuovo** (`diagnostic`, default `false` ergo) | Richiede `-XX:+UnlockDiagnosticVMOptions` |
| `--enable-native-access=ALL-UNNAMED` | OK | OK | Elimina warning FFM di `oshi-core-ffm` |

## 3. Compatibilità bytecode ASM / Mixin (target 25 vs target 26 / major 70)

Ispezione diretta delle librerie server in `_build/port-26-runtime/server/libraries/`:
- **`asm-9.11` (`org.objectweb.asm.Opcodes`)**: definisce già `V24`, `V25`, **`V26` (70)**, `V27` (71) e `V28` (72).
- **`sponge-mixin-0.17.5+mixin.0.8.7` (`MixinEnvironment$CompatibilityLevel`)**: arriva solo fino a **`JAVA_25` (classVersion `69`)**; **non** contiene `JAVA_26` né `JAVA_27`.

**Conclusione pratica:**
- **Runtime JDK 26 con jar target-25:** **pienamente compatibile** (81/81 jar avviati, `rc=0`).
- **Compilazione mod con `--release 26` (major 70):** sconsigliata finché SpongeMixin non aggiunge `JAVA_26` in `MixinEnvironment.CompatibilityLevel`.

## 4. Benchmark dedicato MC 26.4 (81 jar: 69 `BUMP` + 12 portati)

Ambiente isolato (`_build/port-26-runtime/server_java26_bench`, porta `25576`, `-Xms1G -Xmx6G`, mondo riusato dopo `jdk25_warmup`, stessi 81 jar di `INTEGRATION_TEST_W4.md` Attempt 6).

> *Nota metodologica:* durante la suite erano attivi in background altri build Gradle dello swarm; i tempi wall-clock includono quindi variabilità da carico CPU concorrente.

| Run | JDK | Configurazione | Wall a `Done` | MC `Done` | Totale | WS a `Done` | Peak WS | Private Mem | AOT Cache | Exit |
|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `jdk25_warmup` | 25.0.5.1 | G1GC + COH (world gen) | 113.79 s | 30.846 s | 129.39 s | 2,054.4 MB | 2,053.9 MB | 2,171.7 MB | — | 0 |
| `jdk25_g1_coh` | 25.0.5.1 | G1GC + COH | 117.67 s | 5.944 s | 121.47 s | 2,110.3 MB | 2,638.2 MB | 2,263.9 MB | — | 0 |
| `jdk26_g1_coh` | 26.0.2.1 | G1GC + COH | **84.88 s** | **1.863 s** | 88.78 s | 3,183.9 MB | 3,219.1 MB | 3,535.9 MB | — | 0 |
| `jdk26_g1_coh_aot_train` | 26.0.2.1 | G1GC + COH + `-XX:AOTCacheOutput` | 123.04 s | 7.950 s | 150.60 s | 3,157.6 MB | 3,197.7 MB | 3,485.5 MB | **171.6 MB** | 0 |
| `jdk26_g1_coh_aot_run` | 26.0.2.1 | G1GC + COH + `-XX:AOTCache` | **67.05 s** | **1.478 s** | 70.97 s | 3,250.4 MB | 3,295.8 MB | 3,560.6 MB | **171.6 MB** | 0 |
| `jdk26_zgc_coh` | 26.0.2.1 | ZGC (Gen) + COH | **66.90 s** | **1.747 s** | 71.00 s | 6,041.5 MB | 6,094.6 MB | 486.3 MB\* | — | 0 |

*\*Su Windows, ZGC mappa l'heap (`-Xmx6G`) tramite memoria virtuale condivisa: `WorkingSet64` mostra ~6.0 GB mentre `PrivateMemorySize64` riporta solo la quota non-heap/metadata.*

### Highlights principali
1. **JDK 26 + AOT Cache funziona end-to-end su NeoForge `26.4.0.32-beta`:** archivio `server-jdk26.aot` da **171.6 MB** generato e caricato con **0 errori** (`rc=0`).
2. **Guadagno AOT su JDK 26:** wall-to-`Done` da `84.88 s` a **`67.05 s` (-21.0%)**, MC `Done` da `1.863 s` a **`1.478 s` (-20.7%)**.
3. **Confronto memoria:** G1GC + COH su JDK 25 usa meno WS a boot (~2.1 GB vs ~3.2 GB su JDK 26), mentre ZGC impegna subito quasi l'intero `-Xmx6G` (~6.0 GB WS) offrendo però latenze GC minime.
4. **Warning runtime osservati (identici su JDK 25 e JDK 26, non bloccanti):**
   - `java.lang.foreign.SymbolLookup::libraryLookup` chiamato da `oshi.ffm.ForeignFunctions` (`oshi-core-ffm-7.7.2.jar`) → eliminabile con `--enable-native-access=ALL-UNNAMED` (esposto come `-EnableNativeAccess` in `run-server.ps1`).
   - `sun.misc.Unsafe::objectFieldOffset` chiamato da `org.joml.MemUtil$MemUtilUnsafe` (`joml-1.10.9.jar`) → deprecato a livello upstream.
   - `io.netty.channel.epoll.Native` / `kqueue.Native` su Windows (stacktrace debug innocuo, fallback automatico a NIO).
5. **Verifica funzionale su ogni run:** `oalgocraft` ha caricato regolarmente `ages.json` (16 ages, 534 items, 27 dimensions) e `15 FTB quest Age unlocks`; comando `list` e `stop` puliti (`rc=0`).

## 5. Aggiornamento `port/platform/run-server.ps1`

Aggiornato [run-server.ps1](file:///C:/Users/SHC/Desktop/bebbe/.claude/worktrees/port-26/port/platform/run-server.ps1) mantenendo piena retrocompatibilità con tutte le chiamate esistenti (`-MaxMemGB`, `-Port`, `-World`, `-AotCache`, `-Background`):
- Aggiunto **`-JdkDir`** (opzionale; default `$Cfg.jdk.install_dir`) per avviare facilmente su JDK 25 o JDK 26+.
- Aggiunto **`-ServerDir`** (opzionale; default `<runtime_dir>/server`) per test/benchmark isolati.
- Aggiunto **`-AotTrain`**: con `-AotCache <path>` usa `-XX:AOTCacheOutput=<path>` (creando la cartella padre); senza `-AotTrain` usa `-XX:AOTCache=<path>` se il file esiste.
- Aggiunto **`-UseZGC`**: seleziona `-XX:+UseZGC` (senza il flag rimosso `-XX:+ZGenerational`).
- Aggiunto **`-EnableNativeAccess`**: aggiunge `--enable-native-access=ALL-UNNAMED` (per `oshi-core-ffm`, `lwjgl-sdl`, `vulkan`).
- Sintassi verificata con `System.Management.Automation.Language.Parser` (**0 errori**).

## 6. Pulizia finale

- Rimossa giunzione NTFS `libraries` e directory temporanea `_build/port-26-runtime/server_java26_bench`.
- Verificati tutti i 6 PID di benchmark terminati (`0` processi residui avviati da questo task).
- `_build/port-26-runtime/server/mods/` non toccata; `_build/jdk26` mantenuto pronto all'uso (git-ignored).
- Nessun file 1.21.1 modificato, nessun jar committato, nessun `git push`.
