# GPUCraft (Minecraft 26.4 / NeoForge)

GPUCraft is a server-side, multi-dimension chunk pre-generation mod. Its first milestone is conservative: it schedules
asynchronous requests through Minecraft's own ServerChunkCache pipeline and never writes chunk data directly. That
keeps modded generators, structures, features, lighting, and region-file persistence authoritative.

## Commands

All commands require permission level 2.

- /gpucraft pregen start-all <radiusBlocks> starts one job for every loaded server dimension.
- /gpucraft pregen start <namespace:dimension> <radiusBlocks> starts one dimension.
- /gpucraft pregen stop <namespace:dimension> stops scheduling new requests for one dimension.
- /gpucraft pregen stop-all stops all jobs.
- /gpucraft status reports completed, failed, and in-flight requests.
- /gpucraft gpu probes the optional NVIDIA driver bridge.

The radius is a square half-width in blocks, from 16 to 32768. The scheduler uses an outward spiral and allocates no
large coordinate queue.

## Safety governor

- One in-flight request per dimension.
- Four requests globally under normal tick load.
- At most two new requests per server tick.
- At average tick time >= 30 ms, reduce to one in-flight request and one dispatch per tick.
- At average tick time >= 40 ms, pause new requests.
- Also pause dispatch when NeoForge reports that the server tick has no spare time.

These are initial conservative constants, not claimed optimal settings. They will be tuned using real 26.4 server
benchmarks.

## CUDA status

native/cuda contains a Windows x64 CUDA Driver API probe. Build it with CUDA Toolkit 12.x, CMake, Visual Studio
2022 C++ tools, and JDK 25 by running native/cuda/build-windows.ps1.

The script places the DLL in the mod resources so CudaNative can extract and load it. The bridge currently detects
the device only. It does not claim to accelerate chunk generation yet.

The GTX 1080 Ti is Pascal (compute capability 6.1). Do not use CUDA 13 for this target; build with a CUDA 12.x
toolkit that still supports Pascal. A future kernel is enabled for world generation only after it is both bit-exact
against the CPU generator and faster on the target machine. No FP32 approximation may write terrain.

## Build and tests

Use JDK 25 and Gradle with NeoForge 26.4.0.32-beta. Run gradle test and gradle build from this module folder.

The pure-Java cursor tests cover uniqueness, bounds, and the number of coordinates. The full mod build and a live
server test are still required before installation in the production world.
