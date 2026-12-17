# Create: Power Loader (`create-power-loader`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Upstream Repo:** https://github.com/hlysine/create_power_loader
- **Base Commit:** `4ceb8984fd13158c52d217c267cbe3df6b753127`
- **Toolchain & Deps:** Gradle `9.4.1`, NeoForge MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JDK `25`, `com.simibubi.create:create-26.4:6.0.11` (`mavenLocal()`)
- **Staged Jar:** `_build/port-26-jars/create_power_loader-2.0.5-mc1.21.1.jar` (442,510 bytes)
- **Bytecode Scan (`scan_gl.py`):** `GL_SCAN=0/0/0/0/0 GL11=0`
- **Patch File:** `changes.patch.txt` (110,545 bytes, UTF-8 no-BOM LF, `CR=0`, `NUL=0`)

## Port Notes
- Ported MC 1.21.1 / NeoForge 21.1 / Create 6.0.x APIs to MC 26.4 (`Identifier`, `GuiGraphicsExtractor`, RenderState/PiP rendering, `DataComponents`/`TypedEntityData`, `BlockSoundSet`, `affectNeighborsAfterRemoval`, `updateShape`, `LevelReader`, `Permissions`, `SerializableArgument` server commands).
- Migrated recipe JSON ingredients/fluids (`{"item":...}`/`{"tag":...}` -> string/tag strings, `SizedFluidIngredient`), datapack schemas (`advancement/`, `minecraft:iron_chain`), and `META-INF/neoforge.mods.toml` dependency ranges.
