# the-undergarden — MC 26.4 Port Assessment

- **Modrinth slug:** `the-undergarden`
- **Upstream repo:** `https://github.com/quek04/The-Undergarden`
- **Branch:** `26.1` (MC `26.1.2`, NeoForge `26.1.2.130`)
- **Outcome:** `BLOCKED_ERRORS_AND_WORLDGEN_REWRITE` (**100+ javac errors** — hits javac default 100-error cap — plus 8 stale AT targets)
- **Build environment:** Temurin JDK 25, Gradle `9.2.0`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`
- **Patch saved:** `changes.patch.txt` (UTF-8, LF, no BOM, relative paths)
- **No jar emitted.**

## Main Blockers
1. **8 missing access-transformer targets** in `META-INF/accesstransformer.cfg`:
   - `NoiseRouterData.getFunction(...)` (`DensityFunction` removed/rewritten in MC 26.4)
   - `DripstoneUtils.getDripstoneHeight` / `isCircleMostlyEmbeddedInStone`
   - `EntityFluidInteraction.trackerByFluid` / `EntityFluidInteraction$Tracker.<init>`
   - `Gui.random`, `Block.dropFromBlockInteractLootTable`, `VanillaItemTagsProvider$BlockToItemConverter`, `VanillaAdventureAdvancements.addBiomes`
2. **100+ compilation errors** across worldgen (`feature.configurations` package removed), entities (`ForgottenGuardian`, `Stoneborn`, `StonebornTradeSet`), screens (`InfuserScreen`, `UndergardenReceivingLevelScreen`), and registration events.

## Recommendation
Defer until upstream publishes a `26.4` branch or run a dedicated worldgen/entity migration pass.
