# macaws-paths-and-pavings — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Source:** `https://github.com/sketchmacaw/Paths-Pavings` (`neoforge/main`, mod version `1.1.1`)
- **License:** `MIT`
- **Output jar:** `mcw-paths-neoforge-26.4-1.1.1.jar` (768 KB, 11 classes)
- **Bytecode scan:** 0 `org/lwjgl/opengl/`, 0 `org/lwjgl/opengles/`, 0 `org/lwjgl/glfw/`, 0 `GlStateManager`, 0 `blaze3d/opengl`
- **Status:** `COMPILED`
- **Changes:** Added minimal MDG `2.0.150` / NeoForge `26.4.0.32-beta` wrapper (`_build/port-src/macaws-paths-and-pavings-nf26.4`); `ResourceLocation` -> `Identifier`; `javax.annotation.Nullable` -> `org.jspecify.annotations.Nullable`; `LivingEntity.getSlotForHand(hand)` -> `hand` in `EngravedBlock` & `FlattenedBlock`.
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, LF)
