# mekanism-weapons (Mekanism: Weapons)

- **Upstream**: https://github.com/omeranha/MekaWeapons
- **Branch/Base**: `main` (`minecraft_version=1.21.1`, `neo_version=21.1.220`, `mekanism_version=10.7.19.85`)
- **License**: `MIT` (verified locally)
- **Status**: `BUILT` (`MekaWeapons-26.4-4.4.jar`, `256235` bytes, `60` classes)
- **Target**: Minecraft `26.4`, NeoForge `26.4.0.32-beta`, FML `[13,)`, Mekanism `[10.8.0,)`, Curios `18.0.0-beta.2+26.4`, JDK `25`
- **Bytecode GL/Vulkan scan**: `GL_SCAN=0/0/0/0/0 GL11=0` (via `scan_gl.py`; no nested `META-INF/jars/`)

## Port summary
- **Toolchain & Dependencies (`build.gradle`, `gradle.properties`, `neoforge.mods.toml`)**:
  - Updated ModDevGradle to `2.0.150`, toolchain to JDK `25`, MC `26.4`, NeoForge `26.4.0.32-beta`, loader `[13,)`, Mekanism `[10.8.0,)`.
  - Rewired `compileOnly files(...)` to `Mekanism-Suite-26.4.jar` and `curios-neoforge-18.0.0-beta.2+26.4.jar`.
- **Mekanism 10.8 Modules, Transfer API & Containers**:
  - Migrated `WeaponsModules` to single `mekanism:module` component items with rarities; removed obsolete `ItemModule` items from `WeaponsItems` and switched energy attachment builders to `EnergyContainerBuilder.creator` + `ComponentBackedEnergyContainer`.
  - Replaced `mekanism.api.Action` and legacy `IStrictEnergyHandler`/`IChemicalHandler` calls with NeoForge Transfer API (`Transaction`, `TransactionContext`, `ItemAccess`, `EnergyHandler`, `ResourceHandler<ChemicalResource>`) across `MekaWeaponsUtils`, `ItemMekaTana`, `ItemMekaBow`, `ItemMekaGun`, `ItemMagnetizer`, `EnchantmentInfuserContainer`, `MagnetizerContainer`, `DrawSpeedUnit`, `ChemicalArrowUnit`, and `AdvancedAttackAmplificationUnit`.
  - Switched server config type from `Type.SERVER` to `ModConfig.Type.SYNCED` (`WeaponsConfig`), added `valueCount()` on `IIncrementalEnum` radial modes, updated chemical IDs to `ResourceKey<Chemical>` (`ChemicalIds`), and ported `MekaArrowEntity` to `ValueOutput`/`ValueInput` and MC 26.4 `AbstractArrow`/`CriteriaTriggers.KILLED_BY_ARROW`/`EntityTypes.ENDERMAN`.
- **MC 26.4 RenderPearl & Client Split**:
  - Split client-only registrations into `MekaWeaponsClient` (`@Mod(..., dist = Dist.CLIENT)`) using `MenuScreenDeferredRegister`, `MekanismDeferredDependentRegister` (`ClientRegistries.ENTITY_RENDERER`), `RegisterFeatureRenderersEvent`, `RegisterRenderStateModifiersEvent`, `RegisterItemDecorationsEvent`, and custom `MekaBowPullProperty` (`RangeSelectItemModelProperty`) for draw-speed-aware bow pull animation.
  - Rewrote Meka-Gun beam rendering (`BeamManager`/`BeamRenderer`) using `SubmitCustomGeometryEvent`, `RenderPhaseKeys.TRANSLUCENT_CUSTOM_GEOMETRY`, and `RenderTypeFeatureRenderer` (`RenderTypes.lightning()`).
  - Updated Curios `ICurioRenderer` (`WeaponsRenderer`) to extract stowed weapon `ItemStackRenderState`s in `RegisterRenderStateModifiersEvent` and submit them via `ItemStackRenderState#submit`.
  - Ported `MekaArrowRenderer` to `ArrowRenderState`, `WeaponsBarDecorator` to `GuiGraphicsExtractor`/`GuiUtils.fill`, and `GuiEnchantmentInfuser`/`GuiMagnetizer` to MC 26.4 `AbstractContainerScreen`, sprites (`button/close`, `switch/silk`), and `IClickable` signatures.
- **Data & Assets (`src/main/resources`)**:
  - Added MC 26.4 `assets/mekaweapons/items/*.json` item client definitions (`mekanism:color_modulation_unit` tints and `meka_bow` pull condition/range dispatch), copied module textures to `assets/mekaweapons/textures/item/module/*.png` and radial sprites to `assets/mekaweapons/textures/gui/sprites/radial/*.png`.
  - Added `data/mekaweapons/data_maps/item/supported_modules.json` replacing removed `MekanismIMC` module registration, and migrated all 22 active recipes to MC 26.4 string/component ingredients and `mekanism:module` outputs (removing stale `neoforge:item_exists` conditions and the disabled `module_arrowvelocity_unit` recipe).
