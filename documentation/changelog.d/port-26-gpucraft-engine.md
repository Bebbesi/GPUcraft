## GPUCraft first implementation milestone

- Added a separate Minecraft 26.4 / NeoForge server mod source module under port/mods-src/gpucraft.
- Added a memory-bounded, round-robin multi-dimension pre-generation scheduler using ServerChunkCache.getChunkFuture(..., ChunkStatus.FULL, true).
- Added operator commands to start one dimension or all loaded dimensions, stop jobs, inspect progress, and probe CUDA availability.
- Added a conservative tick-time governor and unit tests for the outward-spiral coordinate cursor.
- Added a Windows x64 CUDA Driver API device probe. It does not yet offload terrain generation; exact CPU/GPU parity and a measured speedup remain mandatory.
- Full Gradle build, CUDA native build, live server test, durable progress checkpoints, and production packaging are still pending.
