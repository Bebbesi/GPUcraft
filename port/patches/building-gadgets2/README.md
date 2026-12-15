# building-gadgets2 (`Direwolf20-MC/BuildingGadgets2`) — MC 26.4 / NeoForge Port (Scaffolded)

- **Source:** `https://github.com/Direwolf20-MC/BuildingGadgets2` (`1.21.1` branch; cloned to `_build/port-src/building-gadgets2`, 142 Java files)
- **Modrinth 26.4:** HTTP 404 on slug `building-gadgets`
- **Status:** `SCAFFOLDED_BLOCKED_API` (MDG `2.0.150` / NeoForge `26.4.0.32-beta` / JDK 25 `createMinecraftArtifacts` **succeeded**; baseline **1,000+ javac errors** capped at `-Xmaxerrs 1000`, **49 GL/RenderSystem/GLFW matches** across 9 files)
- **Diff patch:** [changes.patch.txt](changes.patch.txt)

## Wave 29 scaffold changes
- `settings.gradle`: NeoForged plugin repo, `rootProject.name = 'buildinggadgets2'`, removed legacy Forge/Parchment/foojay config.
- `gradle.properties`: `minecraft_version=26.4`, `minecraft_version_range=[26.4,27)`, `neo_version=26.4.0.32-beta`, `neo_version_range=[26.4,)`, `loader_version_range=[4,)`, `org.gradle.jvmargs=-Xmx1536m`, `org.gradle.daemon=false`.
- `build.gradle`: migrated from NeoGradle userdev `7.0.165` / Java 21 to `net.neoforged.moddev:2.0.150` / Java 25 (`options.release = 25`, `-Xmaxerrs 1000`), removed 1.21.1 `mod-publish-plugin` and optional 1.21.1 deps (`AE2`, `Curios`, `JEI`, `Patchouli`). Optional integrations are isolated to `AE2Methods.java` and `CuriosMethods.java` (1 file each).

## Confirmed MC 26.4 migration categories
- `ResourceLocation` → `Identifier`: 119 hits (plus 2 `.location()` hits).
- Rendering pipeline (`RenderType`: 197, `PoseStack`: 46, `BufferBuilder`: 35, `BakedModel`: 30, `VertexBuffer`: 29, `ModelBlockRenderer`: 28, `GlStateManager` errors: 24, `MultiBufferSource` errors: 12; 49 GL/RenderSystem/GLFW matches total, only 2 in `client/renderer/`).
- GUI/input (`GuiGraphics`: 120, `Screen.keyPressed`, `AbstractWidget.visible` protected access).
- NeoForge transfer API (`net.neoforged.neoforge.items`, `IFluidHandler`).
- `CompoundTag.getCompound` / `getList` returning `Optional`.
