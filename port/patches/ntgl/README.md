# NTGL (NukaTeam's Gun Lib) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Mod:** `ntgl` (`NTGL` 3.1.8, OSS LGPL-2.1, includes `chassis_core` & `example`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, JDK `25`, Gradle `9.4.1`, ModDevGradle `2.0.150`, GeckoLib `5.6-alpha-1`, JEI `32.4.0.8`
- **Build Command:** `run_gradle_throttled.ps1` -> `:jar` (`BUILD SUCCESSFUL`)
- **Staged Output Jar:** `ntgl-26.4-3.1.8.jar`
- **GL Scan (`scan_gl.py`):**
  - `ntgl-26.4-3.1.8.jar`: `GL_SCAN=0/0/0/0/0 GL11=0`
  - Nested JiJ (`META-INF/jarjar/sable-companion-common-1.21.1-1.6.0.jar`): `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Ported Changes
1. **Build & Dependencies (`build.gradle`, `gradle.properties`, `settings.gradle`):**
   - Upgraded ModDevGradle to `2.0.150`, NeoForge to `26.4.0.32-beta`, NeoForm to `26.4-1`, GeckoLib to `5.6-alpha-1`, JEI to `32.4.0.8`, and `fzzy_config-0.7.7+26.4+neoforge.jar` compileOnly for `SubtleEffectsHelper`.
2. **Rendering, GeckoLib 5.6, & RenderPearl (`DynamicWeaponRenderer`, `ArmedModelRenderer`, `CustomHandRenderer`, `FlyingGibsRenderer`, `LaserProjectileRenderer`, `TeslaProjectileRenderer`, `GunRenderType`, `GeoRenderUtils`, HUDs, Screens):**
   - Migrated all `RenderType` -> `RenderTypes` / `RenderSetup.nonOitBuilder`, `MultiBufferSource` -> `SubmitNodeMultiBufferSource` / `SubmitNodeCollector`, `Screen`/`AbstractContainerScreen` -> `extractRenderState` / `extractBackground` / `GuiGraphicsExtractor` / `Button.Plain`, and `HudLayer.render(GuiGraphicsExtractor)` via `RegisterHudLayersEvent`.
   - Ported `DynamicWeaponRenderer` to GeckoLib 5.6 `adjustBonesForPass` / `preRenderPass` (`GeoBone[]` muzzle attachment hiding/bone visibility and `WeaponModifierHelper.getNonHandOffset`), `CuboidGeoBone` / `GeoCube(..., false)`, `GeoRenderUtils.renderArm` (`PlayerModelType.SLIM` layer support and nested `armPart.getChild(sleeve)` hierarchy in MC `26.4`), and `LivingEntityRenderState` + `NtglDataTickets` (`DEATH_TYPE`, etc.) for entity/chassis rendering.
   - Generated `assets/ntgl/items/*.json` client item definitions (`minecraft:special` with `geckolib:geckolib` for `builtin/entity` firearms/melee/grenades and `minecraft:model` for standard items/blocks/armor).
3. **MC 26.4 Gameplay, Entities, Items, Networking, & Datagen:**
   - Migrated `ResourceLocation` -> `Identifier`, `Mth.clamp` -> `Math.clamp`, `EntityType.*` -> `EntityTypes.*`, `ModConfig.Type.LOCAL/SYNCED`, `DataComponents.COOKING_FUEL` (`AmmoHolders` burnables via `ResolvableInt`), `ClientPacketDistributor.sendToServer`, `Registry.getOptional`, `ValueInput`/`ValueOutput` & `NbtUtils.getDoubleOr`, `Entity.hurtServer`/`kill`/`causeFallDamage`/`needsSync`, `BlockStateBase.spawnAfterBreak`, `BlockTagsProvider`/`ItemTagsProvider`/`DamageTypeTagsProvider`/`BlockLootSubProvider`, `Recipe<T>`/`WorkbenchRecipe.consumeMaterials`, `Pack.ResourcesSupplier` (`openMetadata`/`openResources`), and JEI `IRecipeCategory.getWidth/getHeight`.
4. **Mixins (`ntgl.mixin.json` & mixin classes):**
   - Updated targets & descriptors for MC 26.4 (`LivingEntityMixin.dealDefaultKnockback`, `PlayerMixin.hurtServer`, `MouseHandlerMixin.turnPlayer(D)V`, `ClientPacketListenerMixin.ensureRunningOnSameThread`/`gui.hud.setOverlayMessage`, `chassis/client/GameRendererMixin.bobView`/`renderItemInHand`/`renderLevel`, `chassis/client/AbstractRecipeBookScreenMixin.mouseClicked` + `InventoryScreenMixin`, `MultiPlayerGameModeMixin.getSelectedSlot`), isolated client-only classes (`NtglClient`, `ClientWeaponBridge`, `NtglClientPayloadHandler`), made `ConfigUtils.getConfigMap` O(1) resource pass, migrated `WorkbenchRecipe` to `ItemStackTemplate`, deferred `AimingHandler`'s fallback `WeaponData`/`ItemStack` initialization lazily past `DefaultDataComponentsBoundEvent`, registered `NtglKeyBinds` categories on `RegisterKeyMappingsEvent`, targeted `ClientShootingHandler.renderTickLow` onto concrete `RenderLevelStageEvent.AfterLevel`, and moved the `BLINDED` flashbang overlay to a native `RegisterHudLayersEvent` HUD layer (`BlindedOverlayHandler` outside `com.nukateam.ntgl.mixin.*`).

## Patch Application
```sh
git apply --binary changes.patch.txt
```
