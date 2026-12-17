# Magic Particles Lib (26.4-neoforge-1.11.2) — Vulkan SPIR-V Shader Fix

- Upstream: https://github.com/klikli-dev/magic-particles-lib
- Tag: `release/v26.4-1.11.2`
- License: MIT
- Bundled as Jar-in-Jar inside `occultism-26.4-neoforge-1.272.1.jar` (`META-INF/jarjar/magicparticleslib-26.4-neoforge-1.11.2.jar`).

## Changes

1. `src/main/resources/assets/magicparticleslib/shaders/core/essentia_stream.vsh` & `.fsh`:
   - Added `#extension GL_ARB_separate_shader_objects : require`.
   - Added explicit `layout(location = ...)` qualifiers to vertex inputs (`Position=0`, `Color=1`, `UV0=2`, matching `DefaultVertexFormat.ENTITY`), stage outputs/inputs (`0..3`), and fragment output (`fragColor=0`) required by MC 26.4 RenderPearl Vulkan SPIR-V compilation.

## Verification

- `scan_gl.py`: `0/0/0/0/0 GL11=0`
- Entry parity vs upstream `magicparticleslib-26.4-neoforge-1.11.2.jar`: 383/383 entries, 0 missing, 0 extra.
- Native Vulkan client (`NVIDIA GeForce GTX 1080 Ti`, NeoForge `26.4.0.32-beta`): 0 `PipelineBuilder` / `ShaderCompileException` errors.
