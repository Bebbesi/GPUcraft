# Naturalist (`naturalist`)

- **Upstream MC:** `26.3` (decompiled via Vineflower into `_build/port-src-lan/projects/naturalist/`)
- **License:** `LicenseRef-Custom` (ARR — README only; do NOT emit `changes.patch.txt`)
- **Status:** `BUILD_GREEN` (`0/0/0/0/0` GL, `GL11=0`)
- **Artifact:** `_build/port-26-jars/naturalist-neoforge-26.4-2.0.7.jar` (`11,356,337` B, sha256 `e449d88fa2794a8506b4bc156ab72872a4986efb36476494f2ea6c033ecb5eff`)

## Summary of MC 26.4 / NF 26.4 Client Fix
- Wired `ClientRegistries.PARTICLE_PROVIDER` registration for `naturalist:capture_net_swing` in `NaturalistNeoForgeClient.registerClientRegistries` using `ParticleResources.instantiateSpriteParticleRegistration(NaturalistParticleTypes.CAPTURE_NET_SWING.get(), CaptureNetSwingParticle.Provider::new)`, resolving the `ParticleResources.buildProviderLookup` startup NPE.
