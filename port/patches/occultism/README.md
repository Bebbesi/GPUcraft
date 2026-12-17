# Occultism

- **Upstream**: https://github.com/klikli-dev/occultism
- **License**: MIT (source), CC-BY-4.0 (assets/docs)
- **Upstream Tag**: `release/v26.4-1.272.1`
- **Target Version**: `26.4-neoforge-1.272.1`
- **Required Dependencies**: `curios`, `geckolib`, `modonomicon` (bundles `codedefinedgui` 1.17.2 and `magicparticleslib` 1.11.2 via Jar-in-Jar)
- **Optional Dependencies**: `theurgy`, `jei`, `emi`

## Notes

- Rebuilt from upstream tag `release/v26.4-1.272.1` with patched Jar-in-Jar `magicparticleslib-26.4-neoforge-1.11.2.jar` (see `../magic-particles-lib/`).
- Audited `occultism` and embedded `codedefinedgui` + `magicparticleslib`: 0 references to `minecraft:core/rendertype_text`; `occultism`'s `OccultismRenderType` uses `core/position_color` + `BindGroupLayouts`.
- Verified `scan_gl.py`: `0/0/0/0/0 GL11=0` on outer jar and all embedded JiJ jars (`codedefinedgui`, `magicparticleslib`); 7659/7659 outer entry parity; 0 `PipelineBuilder` / `ShaderCompileException` errors on Native Vulkan client (`NVIDIA GeForce GTX 1080 Ti`).
