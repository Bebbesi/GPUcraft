# the-undergarden — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/quek04/The-Undergarden` (`26.1` @ `a8ab434`)
- **Size:** `414` Java files in `src/main/java`
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` (src):** `0/0/0/0/0`
- **Status:** **Partial (`1,356 → 502` unique errors across `140 → 121` files with `-Xmaxerrs 2000`, `-854` errors / `-63%` in Wave 28; 0 jars built yet)**
- **Patch:** `port/patches/the-undergarden/changes.patch.txt` (`303,897` B, `3,960` lines, `66` modified files, UTF-8 no-BOM, LF, `BOM=False`, `CR=0`, `NUL=0`)
- **Generated resources:** `src/generated/resources` already contains `3,004` files (incl. `180` worldgen JSONs: `20` biomes, `1` carver, `63` configured_features, `67` placed_features, `1` noise_settings, `5` processor_lists, `4` structures, `4` structure_sets, `15` template_pools). `src/data/` is excluded from `main`.
- **Ported in Wave 28 (+30 files, 66 total modified, `-854` unique errors):**
  - **Datagen-only `bootstrap(...)` stripped (preserving all `ResourceKey`s updated to MC 26.4 types):**
    - `UGConfiguredFeatures.java` (`284 → 0`, `ResourceKey<Feature>` / `Registries.FEATURE`)
    - `UGBiomes.java` (`189 → 0`), `UGDimensions.java` (`165 → 0`), `UGPlacedFeatures.java` (`26 → 0`)
    - `UGConfiguredCarvers.java` (`4 → 0`, `ResourceKey<WorldCarver>` / `Registries.CARVER`)
    - `UGTrimMaterials.java` (kept 6 `ResourceKey<TrimMaterial>`), `UGMaterialAssetGroups.java` (`13 → 0`)
  - **Dispenser behaviors:** `UGDispenserBehaviors.java` (`register()` no-op — MC 26.4 moved dispenser behaviors to data-driven `Registries.DISPENSE_BEHAVIOR`).
  - **Items (`UGItems.java` `29 → 0`):** 9 `AxeItem`/`ShovelItem`/`HoeItem` → `Item.Properties.{axe,shovel,hoe}(...)`; 8 `SignItem` → `StandingAndWallBlockItem(..., Direction.DOWN, properties)` + `.signText()`; 8 `BoatItem` → `BoatItem::new` + `.spawns(...)`; removed `DataComponents.SWING_ANIMATION` from `CLOGGRUM_BATTLEAXE` and `JAVELIN`.
  - **Blocks & Wood (`UGWoodStuff.java` `8 → 0`, `UGBlocks.java` `58 → 16`, mechanical):** `BlockSetType` / `WoodType` record updates; `UntintedParticleLeavesBlock` 4-arg ctor (`Optional.empty()`); `PushReaction.DESTROY` → `PushReaction.POPPED` (`17` refs); `PushReaction.BLOCK` → `PushReaction.IMMOVEABLE` (`UGBlocks.java:40`, applied after `compile4`); added `import java.util.Optional;` in `UGBlocks.java`.
  - **Mechanical across `src/main/java`:** `PoseStack.mulPose(Quaternionfc)` → `.rotate(...)` (`17` refs across `11` renderers); `Mth.clamp(` → `Math.clamp(` (`12` refs).
- **Top remaining blockers (`502` errors across `121` files in `compile4.log`):**
  - **Features & Carvers (`~170` errors):** `UGFeatures.java` (`41`, migrate to `Registries.FEATURE_TYPE` + `MapCodec<? extends Feature>`), `UGCaveWorldCarver.java` (`21`) + `UGCarvers.java` (`6`, `Registries.CARVER_TYPE` + `MapCodec<? extends WorldCarver>`), `UtheriumCrystalFeature` (`14`), `SmogVentFeature` (`12`), `VeilMushroomFeature` (`11`), `UGBlockBlobFeature` (`10`), `UGDeltaFeature` (`10`), `DepthsHoleFeature` (`9`), `DroopvineFeature` (`9`), `GlitterkelpFeature` (`9`), `IcePillarFeature` (`9`), `UndergardenBonusChestFeature` (`9`), `UtheriumCrystalConfiguration` (`8`), `AncientRootFeature` (`6`).
  - **Events / Client / UI:** `UndergardenCommonEvents.java` (`18`), `UGClientRegistrationEvents.java` (`14`, `RegisterEvent` / `ClientRegistries`), `UGOverlayEvents.java` (`10`), `UGRenderTypes.java` (`6`, `RenderSetup` `Function<OitStage, RenderPipeline>`), `UGCreativeModeTabs.java` (`6`).
  - **Blocks / Misc:** `UGBlocks.java` (`16` pre-last-edit), `BucketDispenseBehavior.java` (`11`, unused), `SpreadingDeepturfBlock` (`9`), `UnderbeanBushBlock` (`8`), `UGStructures` (`7`).
- **Next step:** Migrate the 10 custom `*Feature` classes + `UGFeatures` (`Feature` interface / `MapCodec`) and `UGCaveWorldCarver` + `UGCarvers`, then `UndergardenCommonEvents`, `UGClientRegistrationEvents`, `UGOverlayEvents`, `UGRenderTypes`, and remaining block/plant overrides.

## Wave 31 `NoiseColumn.SOLID`, `GuiMixin` (`Hud`), & `enumextensions.json` (`Hud$HeartType`) Fixes (`The_Undergarden-26.4-0.9.9.jar`)

- **Origin**: Decompiled from W30 `The_Undergarden-26.4-0.9.9.jar` (`MIT`, upstream `quek04/The-Undergarden` only goes up to `26.1`) into `port-src-lan/projects/the-undergarden` (`409` Java files, `4088` resources).
- **Worldgen Fix**: Updated `quek.undergarden.world.gen.structure.BiggerJigsawStructure` to route both `NoiseColumn.getBlock(...)` calls through `getBlock(NoiseColumn, int)` returning `Blocks.STONE.defaultBlockState()` when `state == NoiseColumn.SOLID` (`null`), resolved Vineflower decompile artifacts, and rebuilt cleanly with NeoForge `26.4.0.32-beta` (MDG `2.0.150`).
- **Client Mixin Fix**: Updated `quek.undergarden.mixin.GuiMixin` from `@Mixin({Gui.class})` to `@Mixin({Hud.class})` (`net.minecraft.client.gui.Hud`), matching MC `26.4` where `nextContextualInfoState()` and `LocalPlayer.jumpableVehicle()` moved from `Gui` to `Hud`.
- **Client EnumExtension Fix**: Updated `META-INF/enumextensions.json` `UNDERGARDEN_VIRULENT` target enum from removed `net/minecraft/client/gui/Gui$HeartType` to `net/minecraft/client/gui/Hud$HeartType` (8 `Identifier` constructor params verified against MC `26.4` `Hud$HeartType`; `UGOverlayEvents.renderVirulentHearts` already dispatches `Hud.HeartType.valueOf("UNDERGARDEN_VIRULENT")` on `PlayerHeartTypeEvent`, and all `virulence_hearts/*` sprites are present).
- **Verification**: Rebuilt cleanly (`0` errors), verified all 8 `enumextensions.json` entries against MC `26.4` `javap`, verified `META-INF/enumextensions.json` inside `The_Undergarden-26.4-0.9.9.jar`, and `scan_gl.py` passed (`GL_SCAN=0/0/0/0/0 GL11=0`).
