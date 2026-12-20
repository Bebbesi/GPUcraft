# GPUCraft (Minecraft 26.4 / NeoForge)

GPUCraft is a server-side multi-dimension chunk pre-generation mod. Minecraft/NeoForge's native chunk pipeline remains
authoritative for chunk creation, structures, features, lighting and region-file persistence.

## Language boundary

The GPU compute engine is implemented in CUDA C++ in native/cuda/*.cu. The JNI bridge is native C++.
Java is limited to NeoForge integration, scheduling, commands and lifecycle management. CUDA is the required first
backend; no OpenCL backend is planned for this implementation.

## CUDA C++ build

The native target is compiled as CUDA C++ with CMake, Visual Studio 2022 C++ tools, JDK 25 and CUDA Toolkit 12.x.
For the GTX 1080 Ti (Pascal, compute capability 6.1), the build explicitly targets sm_61. Do not use CUDA 13 for this
target; use a CUDA 12.x toolkit that still supports Pascal compilation.

Run native/cuda/build-windows.ps1 from PowerShell. The resulting DLL is packaged into mod resources. The current .cu
kernel is an execution and result-validation smoke test only; it proves CUDA C++ kernel launch and result copy.
It does not generate terrain.

Future density/noise kernels must pass deterministic CPU/GPU equivalence tests before they can influence a chunk.
Unsupported modded density nodes always fall back to Minecraft's CPU generator. No approximate FP32 output may write
terrain. GPU acceleration must also beat the CPU baseline on the target GPU before it is enabled.

Use JDK 25 and Gradle with NeoForge 26.4.0.32-beta. Full Gradle, native CUDA and live server tests remain pending.
