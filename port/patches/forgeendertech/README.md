# ForgeEndertech (`26.4.0.0-neoforge-build.0094`) — MC 26.4 RenderPearl/Vulkan Port

- **License:** `CC-BY-ND-4.0` (source decompiled into `port-src-lan/` via Vineflower for private LAN pack compliance; no patch/source committed)
- **Output Jar:** `forgeendertech-26.4.0.0-neoforge-build.0094.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Root Cause & Source Changes
1. **`com/endertech/minecraft/forge/client/GameRendering.java`**:
   - Caller audit across `forgeendertech` and all 182 W22 pack jars confirmed `GlassMeterIndicatorsRenderer` only reads `GameRendering.EMPTY_TEXTURE` (using `RenderTypes.entityTranslucent(...)` + `VertexConsumer`), while the legacy immediate-mode `GL11` helpers (`begin`, `vertex`, `vertex3f`, `end`, `enable`, `disable`) had no active callers.
   - Removed `org.lwjgl.opengl.GL11` and migrated `GameRendering` onto MC `26.4` `ByteBufferBuilder`, `BufferBuilder`, `DefaultVertexFormat.POSITION`, `PrimitiveTopology`, `MeshData`, and `RenderSystem.assertOnRenderThread()`.
2. **Decompile Rebuild (`port-src-lan/projects/forgeendertech/`)**:
   - Rebuilt cleanly under ModDevGradle `2.0.150` / NeoForge `26.4.0.32-beta` / JDK 25 with `META-INF/accesstransformer.cfg`, `forgeendertech.mixins.json`, `forgeendertech.neoforge.mixins.json`, and original manifest attributes preserved, resolving Vineflower anonymous-enclosure/generics/event-lambda decompile artifacts.
