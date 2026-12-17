# Create: Garnished (`create-garnished`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **License / Source Policy:** Decompiled LAN source (`port-src-lan/projects/create-garnished`). `README.md` only (no redistributable diff / `changes.patch.txt` emitted).
- **Toolchain & Deps:** Gradle `9.4.1`, NeoForge MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JDK `25`, `com.simibubi.create:create-26.4:6.0.11` (`mavenLocal()`)
- **Staged Jar:** `_build/port-26-jars/garnished-2.1.9.2+26.4.jar` (3,714,436 bytes)
- **Bytecode Scan (`scan_gl.py`):** `GL_SCAN=0/0/0/0/0 GL11=0`

## Port Notes
- Ported to MC 26.4 / NeoForge `26.4.0.32-beta` / Create `6.0.11` without stubbing.
- Updated `META-INF/neoforge.mods.toml` (including bundled `atmosphere-26.4-neoforge-1.0.18+26.4.jar` in `sliceanddice`), migrated worldgen (`projected_random_patchy_square`, BlockState `id`/`properties`) & `minecraft:iron_chain` & 26.4 `Ingredient`/`SizedFluidIngredient` recipe schemas.
