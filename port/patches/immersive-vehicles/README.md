# immersive-vehicles (Immersive Vehicles / MTS)

- **Upstream**: https://github.com/DonBruce64/MinecraftTransportSimulator
- **Mod ID**: `mts` (`Immersive Vehicles (formerly MTS)`, version `24.0.0`)
- **License**: `All rights reserved` (`README.md` only; NO ARR source or patch committed)
- **Status**: `PASS` (`BUILD SUCCESSFUL`, GL scan `0/0/0/0/0 GL11=0`)
- **Built jar**: `Immersive-Vehicles-26.4-24.0.0.jar`
- **Toolchain**: JDK 25, Gradle `9.4.1`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`

## MC 26.4 Fixes (summary only)
- `client.OptionInstanceMixin`: updated `@Shadow` field `onValueUpdate` to `OptionInstance.ValueUpdateListener<? super T>` and updated call site to `valueChanged(...)`.
- `client.CameraExtractStateMixin`: updated `extractRenderState` target descriptor and callback parameter from `float` to `net.minecraft.client.DeltaTracker`.
- `client.WeatherEffectRendererMixin` + `client.ClientLevelMixin` (registered in `mts.mixins.json`): updated `WeatherEffectRenderer.extractRenderState` redirect owner to `ClientLevel;getHeight(...)` and moved `tickRainParticles` redirect to `ClientLevel.tickWeatherEffects()` (`ordinal = 0`, `ClientLevel;getHeightmapPos(...)`).
- `InterfaceRender`: avoided duplicate `ALPHA_CUTOUT` shader define collision in `ShaderDefines$Builder.build` by basing custom `0.01F` alpha-cutout pipelines on non-cutout variants (`EntityRenderPipelineVariant.SOLID` and a custom `EntityRenderPipelineVariant` with `hasAlphaCutout=false` and `Lighting.NONE` for translucent noshadows).
