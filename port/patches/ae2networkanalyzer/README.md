# ae2networkanalyzer (AE2NetworkAnalyzer)

- **Upstream**: https://github.com/GlodBlock/ExtendedAE (branch `analyser/26.1-neoforge`)
- **Status**: `BLOCKED_API_REWRITE` — Core mod is built around custom in-world Blaze3D 26.1 rendering (`GpuBuffer`, `RenderPass`, `RenderPipelines`, `MultiBufferSource`, `BlendFunction`/`DepthStencilState`/`ColorTargetState`) across `CachedRender`, `NetworkPipelines`, `NetworkRender`, and `ProfileRender`, plus `RegisterMenuScreensEvent` and `BlockPos.getCenter()`.
- **Note**: Hard deps (`Glodium-26.4-1.2-neoforge.jar`, `appliedenergistics2-26.4.0-homebaked.jar`, `guideme-26.4.1-alpha.jar`) are available on MC 26.4.
