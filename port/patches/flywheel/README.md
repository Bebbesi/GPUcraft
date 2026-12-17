# Flywheel (`flywheel`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

## Port Status (MC 26.4 Client Mixin Audit & Repair)
- **Toolchain:** Gradle `9.8.1` (`gradlew.bat` / Fabric Loom `1.19.7` + MDG `2.0.+`), NeoForge `26.4.0.32-beta`, JDK `25`.
- **Vulkan-Safe Packaging:** Only `flywheel.impl.mixins.json` (`12` mixins) and `flywheel.impl.neoforge.mixins.json` (`1` mixin) are active in `flywheel-neoforge-1.0.7-mc26.4.jar` (`flywheel.backend.mixins.json` GL state/backend hooks and `vanillin.mixins.json` are excluded).
- **Artifacts:**
  - Staged & `.m2` Jar: `_build/port-26-jars/flywheel-neoforge-1.0.7-mc26.4.jar` (`421,540` bytes, SHA-256 `2D36FB31243CA9DF035C50AA238D25752B78931B6DFECBB907904DC0F4FCA650`).
  - Bytecode GL/Vulkan Scan (`scan_gl.py`): **`GL_SCAN=0/0/0/0/0 GL11=0`**.
  - Embedded byte-for-byte in `create-26.4-6.0.11.jar` at `META-INF/jarjar/flywheel-neoforge-1.0.7-mc26.4.jar`.

## Client Mixin Fixes (`changes.patch.txt` — incremental delta on MC 26.4 off-backend base)
- **`neoforge/.../MinecraftMixin.java`:** Retargeted `flywheel$onEndInitialResourceReload` from `lambda$new$4` (`(GameLoadCookie, Throwable)` error-only branch in MC 26.4) to `lambda$new$3` (`(GameLoadCookie, Optional<Throwable>)` `LoadingOverlay` completion consumer).
- **`common/.../visualmanage/LevelRendererMixin.java`:** Retargeted `@Mixin(LevelRenderer.class)` to `@Mixin(LevelExtractor.class)` (`net.minecraft.client.renderer.extract.LevelExtractor`), where MC 26.4 moved `private ClientLevel level` and `setBlockDirty(BlockPos, BlockState, BlockState)`.
- **`common/.../EntityRendererAccessor.java` & `FlwLibLinkImpl.java`:** Updated `@Invoker("getBoundingBoxForCulling")` from 1-arg `(T)` to MC 26.4 2-arg `(T entity, float partialTick)`, passing `1.0f` from `FlwLibLinkImpl.getBoundingBoxForCulling`.
- **Remaining `10` active Mixins verified against MC `26.4` bytecode:** `BlockEntityTypeMixin`, `ClientChunkCacheMixin`, `EntityTypeMixin`, `LevelMixin`, `ModelPartAccessor`, `PoseStackMixin`, `visualmanage.BlockEntityMixin`, `visualmanage.LevelChunkMixin`, `visualmanage.SectionCompilerMixin`, and `neoforge.ModelBlockRendererMixin` (`@Local(name = "ao")`).
