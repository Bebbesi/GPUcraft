# the-undergarden — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/quek04/The-Undergarden` (`26.1`)
- **Size:** `462` Java files (`414` in `src/main/java`), `29` `RenderPipelines`/GL/GLFW/GSM references
- **Status:** **Deferred (`100+` javac error cap on `26.1.2 -> 26.4`)**
- **Prep applied locally in `_build/port-src/the-undergarden`:**
  - Bumped `minecraft_version=26.4`, `neo_version=26.4.0.32-beta`, `moddev 2.0.150`, disabled `-Werror` and `validateAccessTransformers`.
  - Stubbed `IrisCompat` (`areShadersLoaded() -> false`), excluded `quek/undergarden/compat/{jade,jei}/**`.
- **Top non-compat error clusters (`100` errors, javac cap):**
  - `net.minecraft.advancements.criterion.*` (`17` package errors + `44` errors across `UthericInfectionTrigger`, `SlingshotFireTrigger`, `StonebornTradeTrigger`, `DenizenCampfireDestroyedTrigger`)
  - `UGClientRegistrationEvents` (`8`), `UGRenderTypes` (`5`), `UGOverlayEvents` (`4`) — `RenderPipelines` / `ClientRegistries` / HUD events
  - `StonebornTrade` (`5`), `StonebornTradeSet` (`4`)
  - `ForgottenGuardian` (`4`), `InfectionConsumeEffectPredicate` (`4`), `BasicDeepturfBlock` / `SpreadingDeepturfBlock` (`TreeConfiguration`)
- **Next step:** Wait for upstream `26.3`/`26.4` branch or run a dedicated worldgen/advancements migration wave.
