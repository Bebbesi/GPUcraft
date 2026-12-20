# GPUCraft: design and implementation plan

Target hardware: Ryzen 7 9700X, NVIDIA GTX 1080 Ti 11 GB, Windows 11.
Target runtime: Minecraft 26.4, NeoForge 26.4.0.32-beta, Java 25.

## Goal

Pre-generate chunks across all loaded dimensions before players explore them, so exploration reads already-generated
chunks instead of forcing expensive terrain generation during play. The pack has dimensions supplied by different
mods; their original ChunkGenerator implementations must remain authoritative.

## Non-negotiable correctness boundary

GPUCraft does not create LevelChunk, ProtoChunk, block palettes, structure starts, biome containers, or region files
itself. It requests ChunkStatus.FULL through the target ServerLevel's ServerChunkCache. The existing Minecraft and
NeoForge pipeline therefore continues to run each dimension's own generator, mod hooks, carvers, structures, features,
lighting, and save path.

The GPU is not allowed to return approximate density values to the live world. Any future GPU world-generation pass
must match the CPU result bit-for-bit on deterministic test samples and show a measured throughput improvement on the
actual 1080 Ti before it can be enabled.

## Why this is not CUDA-generates-chunks yet

The repository baseline measured roughly 15 generated chunks/s on the 9700X, with a large share of samples in vanilla
double-precision Perlin noise. Pascal GP102 has weak FP64 throughput relative to FP32, while terrain generation must
preserve the CPU generator's exact output. Chunk loading is mainly region I/O, decompression, and NBT decoding;
CUDA cannot accelerate those steps merely by moving bytes to the GPU.

Therefore GPUCraft is being built in layers:
1. A safe multi-dimension scheduler using the native asynchronous chunk pipeline.
2. A CUDA Driver API probe and repeatable GPU/CPU microbenchmarks.
3. A compiler for a restricted subset of vanilla density-function graphs, with exact parity tests.
4. Per-generator capability detection and conservative CPU fallback for unsupported modded nodes.
5. Adaptive scheduling tuned from server MSPT, queue depth, and measured chunk throughput.

The GPU probe in this first milestone is device detection only. It is not represented as a terrain accelerator.

## Scheduler policy (initial defaults)

- Round-robin fairness across dimensions.
- Outward spiral order, beginning at chunk (0, 0).
- No in-memory list of all chunk coordinates.
- One in-flight generation request per dimension.
- Four in-flight requests globally under normal load.
- Up to two new requests dispatched per server tick.
- At >= 30 ms average tick time, reduce to one in-flight request and one dispatch per tick.
- At >= 40 ms average tick time, pause new requests.
- Pause whenever the server tick reports no spare time.
- Every request targets ChunkStatus.FULL, so the pipeline reaches the fully generated chunk state.

The thresholds are deliberately conservative starting points. They are not performance claims and must be tuned with a
live 26.4 server benchmark. A request completing successfully means the chunk pipeline reached FULL; it does not mean
the chunk was newly generated rather than loaded from disk.

## Current implementation boundary

The first module is port/mods-src/gpucraft. It is independent of the legacy 1.21.1 modsrc/oalgocraft-core module.
It adds operator commands for one dimension or all loaded dimensions, status output, an optional native CUDA device
probe, and unit tests for the spiral cursor.

Not yet implemented in this milestone:
- durable checkpoint/restart of in-progress jobs;
- automatic discovery of the owner's exact 15 intended dimensions versus every loaded level;
- player-direction predictive priority;
- a working CUDA terrain kernel or density-function compiler;
- automated inclusion of the new jar in the production server pack;
- full mod build and live-world validation.

Those are follow-up tasks, not silently assumed capabilities.
