# Zeta — MC 26.4 Port Notes

- **Slug:** `zeta`
- **Upstream Source:** `VazkiiMods/Zeta` (`1.1-41` / MC `1.21.1`)
- **License:** `CC-BY-NC-SA-3.0` (non-commercial; source and patch files are kept out of the public `port/` repository tree; local build workspace lives in `_build/port-src-lan/projects/zeta/`)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / ModDevGradle `2.0.150` / JDK `25`
- **Published Maven Artifact:** `org.violetmoon.zeta:Zeta:1.1-41-SNAPSHOT` (published to `mavenLocal()`)
- **Output Artifact:** `Zeta-26.4-1.1-41.jar` (`757,603` bytes, `604` classes)

## Port Summary
- Updated Gradle build and `META-INF/neoforge.mods.toml` (including explicit `minecraft` dependency range `[26.4,27.0)`) for ModDevGradle `2.0.150`, Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JEI `32.4.0.8`, and Java `25`.
- Migrated all core registries, blocks, items, entities, client event bridges (`ZAddBlockColorHandlers`, `ZRenderGuiOverlay`, `ZScreen`, `ZClientTick`, `ZInput`, etc.), rendering/GUI extraction APIs, and `zeta.mixins.json` + `zeta_forge.mixins.json` targets to MC 26.4 / NeoForge 26.4 APIs without stubbing modules or render paths.
- Added `ForgeZFurnaceFuelBurnTime` (`extends Event implements ZFurnaceFuelBurnTime`) + `ZFurnaceFuelBurnTime.Simple` and registered it in `ZetaModCommonProxy.addKnownZetaPlayEvents`, with `AbstractFurnaceBlockEntityMixin` and `AbstractFurnaceMenuMixin` dispatching `ZFurnaceFuelBurnTime` on `playBus` so `FuelHandler` and module fuel hooks (such as Quark torches) register and burn cleanly on MC 26.4.
- Updated `ForgeZAddReloadListener` to supply `e.getServerResources().fullRegistries().lookup()` and updated `AdvancementModifierRegistry` to defer applying queued advancement patches until `ZTagsUpdated` on the server so item/block tags (e.g., `ItemTags.AXES`) are bound before modifiers run.
- Verified clean build (`:jar` and `:publishToMavenLocal`), `GL_SCAN=0/0/0/0/0 GL11=0` via `scan_gl.py`, and clean dedicated server boot in Quark's MDG `:runServer`.
