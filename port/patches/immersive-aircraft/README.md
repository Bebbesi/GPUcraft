# immersive-aircraft

- **Upstream**: https://github.com/Luke100000/ImmersiveAircraft
- **Branch/Base**: `26.2` @ `ca215f5`
- **License**: `GPL-3.0-only`
- **Status**: `PASS` (`:neoforge:jar` succeeded with 0 errors on MC 26.4 / NeoForge `26.4.0.32-beta` / Temurin JDK 25)

## Build
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, `cloth-config-neoforge:26.4.173`, JEI `32.4.0.8`
- Built jar: `_build/port-26-jars/immersive_aircraft-neoforge-26.4-SNAPSHOT.jar` (2,564,648 bytes, 236 classes incl. nested `META-INF/jars/`, **0 GL/GLFW hits**)
- Diff patch: [changes.patch.txt](changes.patch.txt) (72,251 bytes, UTF-8 no BOM, `NUL=False`, relative paths)

## Key MC 26.4 / NeoForge 26.4 migrations
- Disabled `:fabric` in `settings.gradle`, removed `foojay-resolver-convention` (uses local JDK 25), set `controller_mod=none`.
- Excluded optional Fabric-oriented `MidnightControlsInput.java` and `MidnightControlsHintsMixin.java` (depends on removed `GLFWGamepadState`), and removed `"client.MidnightControlsHintsMixin"` from `common/src/main/resources/immersive_aircraft.mixins.json` so Mixin client prepare succeeds when MidnightControls is absent.
- `MultiKeyMapping`, `KeyBindings`, `KeyboardHandlerMixin`: dropped `org.lwjgl.glfw.GLFW` → `InputConstants.KEY_*` / `InputConstants.MOUSE_BUTTON_RIGHT` / `InputConstants.MOD_CONTROL` / `InputConstants.Type.KEYBOARD` / `InputConstants.isKeyDown(key)`.
- `RenderPipelines.GUI_TEXTURED` / `CROSSHAIR` → `GuiPipeline.TEXTURED` / `CROSSHAIR` (`OverlayRenderer`, `MouseFlight`, `VehicleScreen`).
- `NeoForgeOverlayRenderer`: `RegisterGuiLayersEvent` / `VanillaGuiLayers` → `RegisterHudLayersEvent` / `VanillaHudLayers` with single-arg `HudLayer`.
- `RegistrationImpl`: queued entity renderers and registered via `RegisterEvent` on `ClientRegistries.ENTITY_RENDERER`.
- `Mth.clamp` → `Math.clamp`, `PoseStack.mulPose(Quaternionf)` → `rotate(Quaternionf)` (kept `mulPose(Matrix4f)` in `WeaponRenderer`), `wasTouchingWater` → `isInWater()`.
- `VehicleEntity`: replaced removed `InterpolationHandler` constructor with `InterpolationHandler.NO_OP` + `getInterpolation().target()`, 3-arg `checkFallDamage`.
- `VehicleEntityRenderer`: added `float partialTicks` to `shouldRender`.
- `InventoryVehicleRenderer` & `BBModelRenderer`: inlined vanilla 16-color `DyeColor` RGB palette (`getTextureDiffuseColor()` removed).
- `DeferredRenderBuffer`: added `setUv3(float, float)` override for `VertexConsumer`.
- `SlotDescription`, `VehicleScreenHandler`, `FuelSlot`, `IngredientSlot`, `TypedSlot`, `UpgradeSlot`: added `Slot.Section.{CONTAINER, INVENTORY, HOTBAR, FUEL}`.
- `VehicleScreen`: single-arg `extractRenderState`, `extractContents`, `extractCarriedItem`, `getHoveredSlot()`, `hasClickedOutside(double, double)`.
- `CobaltFuelRegistryImpl`: `FluidType.BUCKET_VOLUME` → `1000`, removed `FuelValues` / `setFuelValues` hooks (`ClientNeoForge`, `NeoForgeBusEvents`).
- `Utils`: `BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(...)` and `BuiltInRegistries.ITEM.getValue(fluid.getBucket())`.
- `FlowingText`: `line.visit(...)` → `line.visitWithoutResult(...)`.

## Verification (W31)
- Rebuilt all 4 suite mods (`immersive-aircraft`, `immersive-armors`, `immersive-machinery`, `immersive-optimization`) cleanly from upstream OSS + `changes.patch.txt` and merged via `port/tools/merge_mod_jars.py` into `Immersive-Suite-26.4.jar` (`1,338` entries, `0` missing mixin classes across all 4 mixin configs, `scan_gl.py` = `0/0/0/0/0 GL11=0` on both outer jar and embedded `META-INF/jarjar/MathParser.org-mXparser-5.2.1.jar`).
- Updated client mixins for MC `26.4` signatures (`T3.3` Vulkan boot audit):
  - `CameraMixin.java`: removed missing `@Shadow createProjectionMatrixForCulling()` and computed culling frustum projection from `fov`/`depthFar`/window aspect matching MC `26.4` `Camera.createCullFrustum()`.
  - `GameRendererMixin.java`: removed `DeltaTracker` arg from `renderLevel()` injection and read `Minecraft.getInstance().getDeltaTracker()`.
  - `GuiMixin.java`: removed `DeltaTracker` arg from `extractCrosshair` and `extractItemHotbar` (`Hud` methods take `GuiGraphicsExtractor` only in MC `26.4`).
- Note: `CobaltFuelRegistryImpl.get(ItemStack)` still returns `0` because `FuelValues` / `ItemStack.getBurnTime` were removed in MC 26.4.
