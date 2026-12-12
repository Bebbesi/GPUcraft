# Performance: measurements and settings

**Test machine:** "DRAKE666"
- Ryzen 7 9700X, 8 cores / 16 threads
- 32 GB DDR5
- GTX 1080 Ti
- NVMe
- Windows 10, Temurin 21.0.10

**Pack:** 381 server jars.

**Method:** every server number below comes from `scripts/bench_server.py` on a fresh world (seed `oalgocraft`). The
benchmark pre-generates the same 1,681 chunks (radius 320 around 0,0) with Chunky and records:
- **MSPT**: milliseconds per server tick, from `neoforge tps`;
- **GC pauses**: from a JFR recording;
- **heap and RSS**: `jcmd`, and the process working set.

The raw results are `_build/profile/bench_*.json`. The GPU, CUDA-database and DeltaNet questions are answered in
[GPU_EVALUATION.md](GPU_EVALUATION.md).

## Where the time goes

During generation, 58.6 % of CPU samples are in vanilla `PerlinNoise.getValue`, and a further ~20 % is other noise,
biome lookup and aquifers (see GPU_EVALUATION.md). The server tick itself stays under 1 ms (median MSPT
0.51–0.60, maximum 0.67–1.18 in every run). The 50 ms budget of a tick is never close; generation runs on the worker
threads. In practice, the server's speed is the speed at which it can generate terrain: about **15 chunks per second**.

## JVM and garbage collector

| Profile (Xms/Xmx) | Chunks/s | MSPT max | GC total | GC count | Longest pause | Peak heap | Peak RSS |
|---|---|---|---|---|---|---|---|
| default G1, 2/4 GB (`plain`) | 14.88 | 0.78 | 1,130 ms | 129 | 29.5 ms | 3,788 MB | 5,583 MB |
| tuned G1, 2/4 GB | 15.56 | 0.67 | 1,260 ms | 169 | 26.5 ms | 3,667 MB | 5,654 MB |
| tuned G1, 2/6 GB (two runs) | 14.88 / 15.28 | 0.67 / 0.78 | 752 / 800 ms | 77 / 83 | 25.2 / 33.0 ms | 4,488 / 4,517 MB | 7,023 / 6,979 MB |
| tuned G1, 6/6 GB, pre-touched | 16.01 | 0.76 | 535 ms | 53 | 24.5 ms | 5,283 MB | 7,678 MB |
| generational ZGC, 6/6 GB | 15.01 | 1.18 | 3.9 ms | 469 | 0.016 ms | 6,144 MB | 7,885 MB |

"Tuned G1" is Aikar's well-known flag set plus `G1PeriodicGCInterval` and string deduplication
(`scripts/jvm_flags.py`).

What the numbers say:
- The same profile measured twice moved by 3 % (14.88 and 15.28 chunks/s). Chunk throughput is the same within
  noise for every profile.
- At the same 4 GB heap, the tuned G1 flags were **not** better than default G1. Heap size is what matters: at 6 GB
  there is about 30 % less collection time than at 4 GB.
- No G1 pause reached 35 ms, less than one tick. GC does not cause lag spikes on this server.
- ZGC removes pauses entirely, but takes all of its heap up front, has the highest RSS and had the highest tick
  maximum. Use it only on a host with RAM to spare and many players.

**Shipped:** `user_jvm_args.txt` uses the tuned G1 flags with `-Xms2G -Xmx8G`. The heap starts small and grows only
when needed. `-Xmx8G` is the minimum (pass 5, 446 mods): a 6 GB test server ran out of heap
(`OutOfMemoryError` while saving a chunk) when four clients joined at once next to a 35,000-block force-loaded area.
Six live-heap samples after full GCs (`GC.class_histogram`), 78 s apart, with one player in that area, read 2.43,
2.74, 2.41, 2.42, 2.40 and 2.40 GB: flat, so it was load, not a leak (a longer soak was not run).

## Storage (region files)

`bench_server.py --load-pass`, tuned G1 2/6 GB, same 1,681 chunks.
- **Save** is `save-all flush` after generation.
- **Load** stops the generation, then force-loads four 16×16 blocks of chunks that are on disk and not in memory. It
  times until all 1,024 chunks are loaded, counted every 50 ms by a small benchmark datapack (Chunky can't do this,
  because it skips chunks that exist).

| `server.properties` | Generation | Save (flush) | Region files | Load from disk |
|---|---|---|---|---|
| defaults (`deflate`, `sync-chunk-writes=true`) | 14.88 c/s | 3.74 s | 33.7 MB | 52.9 c/s |
| `region-file-compression=lz4` | 14.88 c/s | 2.12 s | 46.5 MB | 53.4 c/s |
| `sync-chunk-writes=false` | 15.71 c/s | 3.32 s | 33.6 MB | 51.7 c/s |

What the numbers say:
- Loading from disk runs at ~52 chunks/s with every setting, three times faster than generating. Decompression and
  disk writes are not the bottleneck.
- **lz4** saves 43 % faster but uses 38 % more disk. It also makes worlds unreadable by older tools (vanilla
  reads lz4 since 1.20.5).
- **No sync** is within the noise of the default. It gives up the guarantee that a chunk is on disk when a save
  returns, so a power cut can lose recent chunks.

**Shipped:** the defaults (`deflate`, `sync-chunk-writes=true`). A host with fast backups and little disk pressure can
set `region-file-compression=lz4` for shorter saves and shutdowns.

These runs, and the JVM runs above, were made with The Hordes' `pauseEventServer = true`, the pack's setting at the
time. With no player online, that option cancels the whole `ServerLevel.tick` (not only the day cycle and hordes its
description names), so during the load pass the world clock stood still and force-loaded chunks never became
entity-ticking; that is why vanilla `execute if loaded` answered "Test failed" there. It is `false` now (see the
changelog). Generation and saving run on Chunky's and the storage threads and the timings compare settings run under
the same conditions, so the comparisons above hold, but absolute numbers on an empty server may differ slightly now
that its level ticks.

## Client

Fill-in pending: `scripts/bench_client.py`.

## What runs in the pack for performance

**Server and client:**
- ModernFix
- FerriteCore
- Lithium
- Noisium (forked)
- Structure Layout Optimizer
- Clumps
- AI Improvements
- FastSuite
- FastFurnace
- Packet Fixer
- Alternate Current (redstone, server side)
- Let Me Despawn (despawns mobs that picked up items)

**Client only:**
- Sodium and Sodium Extra
- Iris
- ImmediatelyFast
- Entity Culling
- More Culling
- Dynamic FPS
- BadOptimizations
- Particle Core
- Create Smart Bounds

**Start-up:** Ksyxis.

**Tools:** Spark and Chunky.

**Considered and rejected:**
- C2ME: hangs with AE2.
- Async Locator: an open watchdog-crash issue.
- ServerCore: Create desync reports.
- Carry On: duplication and a way around the Age lock.

## Oalgocraft-core

- **Faster Age lookups.** The core mod checks every inventory slot of every player against the Age rules. The Age
  of each item is now cached in a flat array indexed by the item's registry id. A lookup is one array read: no
  hashing, no allocation.
- **Less frequent inventory scan.** The scan for locked stacks runs every 4 ticks instead of every tick, staggered by
  player, so players are not all scanned on the same tick. Using, placing, attacking with, picking up and crafting
  locked items are still refused by their own events on the same tick. Players at the top Age skip the scan.

## Tools

| Script | What it does |
|---|---|
| `scripts/bench_server.py` | JVM and storage A/B on a fresh world, with an optional chunk-loading pass |
| `scripts/profile_server.py` | One profiled Chunky run: MSPT, GC pauses (JFR), heap and RSS |
| `scripts/bench_client.py` | Client start-up time and memory, per JVM / ModernFix variant |
| `scripts/jvm_flags.py` | The flag profiles used by the test server, the package and the benchmarks |
| `jfr view hot-methods <file>` | CPU hot spots of a recording; `profile_server.py --jfr profile` records one |
