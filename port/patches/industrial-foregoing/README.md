# industrial-foregoing (`InnovativeOnlineIndustries/Industrial-Foregoing`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing` (`26.1` branch @ `3457c569`)
- **Modrinth 26.4:** None (latest NeoForge: `26.1.2-3.7.3`)
- **License:** MIT
- **Status:** `BUILT` (`industrialforegoing-26.4-3.7.jar`, bundled into `Titanium-Suite-26.4.jar`, `9,484,748` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`)

## Port Summary
- Built against `com.hrznstudio:titanium:26.4-4.0` from `mavenLocal()`, MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JEI `32.4.0.8`.
- **T3.3 client `MappedRegistry` duplicate-provider & multi-mod bus fixes:**
  - `ClientProxy.registerClientRegistries` previously passed loop-invariant `WorkingAreaTESR::new` across 20 `BlockWithTile` entries; replaced with a per-iteration anonymous `BlockEntityRendererProvider` instance (`ClientProxy$3`).
  - Added `modid = Reference.MOD_ID` to `@EventBusSubscriber(modid = Reference.MOD_ID, value = Dist.CLIENT)` on `ClientProxy` so `RegisterEvent` does not fire 3 times across all `@Mod` containers in `Titanium-Suite-26.4.jar`.
