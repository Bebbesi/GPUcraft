# functional-storage (`Buuz135/FunctionalStorage`) — MC 26.4 / NeoForge Port

- **Source:** `https://github.com/Buuz135/FunctionalStorage` (`26.1.2` branch @ `ed353f2`)
- **Modrinth 26.4:** None (latest NeoForge `26.1.2`)
- **License:** MIT
- **Status:** `BUILT` (`functionalstorage-26.4-1.6.6.jar`, bundled into `Titanium-Suite-26.4.jar`, `9,484,748` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`)

## Port Summary
- Built against `com.hrznstudio:titanium:26.4-4.0` from `mavenLocal()`, MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JEI `32.4.0.8`.
- **T3.3 client `MappedRegistry` duplicate-provider fix:** `FunctionalStorageClient.init` previously passed a non-capturing `context -> new DrawerRenderer()` lambda inside `DRAWER_TYPES.get(type).forEach(...)`; replaced with a per-iteration anonymous `BlockEntityRendererProvider` instance (`FunctionalStorageClient$1`).
