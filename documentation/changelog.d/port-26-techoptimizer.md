# MC 26.4 TechOptimizer client optimization mod

- **New client optimization mod (`port/mods-src/techoptimizer/`)**: added **TechOptimizer** (`techoptimizer-1.0.0-mc26.4.jar`, MC 26.4 / NeoForge, Java 25), a strictly client-side visual optimization mod (`LOGIC TICK != VISUAL UPDATE`) with **0** direct OpenGL/GLFW/`GlStateManager` calls and **31/31** passing unit tests.
  - **Subsystems**: `TechOptimizerCore`, `TechOptimizerClient`, `ConfigManager`, `ModDetectionManager` (14 built-in `TechModAdapter` implementations + heuristic fallback), `BlockEntityTracker`, `LODManager` (`LOD0`–`LOD3`, `SUSPENDED` with hysteresis), `AdaptiveUpdateManager`, `OcclusionCullingManager`, `AnimationManager`, `RenderingCompatibility` (Vulkan/Sodium/Embeddium/Oculus/Iris/Flywheel/VulkanMod), `PerformanceMonitor`, `DebugOverlay`, and `/techoptimizer` client commands.
  - **Client-only visual hooks**: throttles/culls only client-side `BlockEntityRenderDispatcher.tryExtractRenderState`, animation `partialTick` progression, and non-essential machine particles (`ParticleEngine.createParticle`), without touching server-side `BlockEntityTicker` or simulation state.
- The 1.21.1 pack is unchanged.
