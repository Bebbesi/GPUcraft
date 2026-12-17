# Create Ore Excavation (`create-ore-excavation`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Upstream Repo:** https://github.com/tom5454/Create-Ore-Excavation
- **Base Commit:** `724e18dd2c792440976c0ec469d56d9f2c5e8411`
- **Toolchain & Deps:** Gradle `9.4.1`, NeoForge MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JDK `25`, `com.simibubi.create:create-26.4:6.0.11` (`mavenLocal()`)
- **Staged Jar:** `_build/port-26-jars/createoreexcavation-26.4-1.6.8.jar` (432,448 bytes)
- **Bytecode Scan (`scan_gl.py`):** `GL_SCAN=0/0/0/0/0 GL11=0`
- **Patch File:** `changes.patch.txt` (274,620 bytes, UTF-8 no-BOM LF, `CR=0`, `NUL=0`)

## Port Notes
- Ported MC 1.21.1 / NeoForge 21.1 / Create 6.0.x APIs to MC 26.4 (`Identifier`, `GuiGraphicsExtractor`, RenderState/PiP rendering, `DataComponents`/`TypedEntityData`, `BlockSoundSet`, `affectNeighborsAfterRemoval`, `updateShape`, `LevelReader`, `Permissions`, `SerializableArgument` server commands).
- Migrated recipe JSON ingredients/fluids (`{"item":...}`/`{"tag":...}` -> string/tag strings, `SizedFluidIngredient`), datapack schemas (`advancement/`, `minecraft:iron_chain`), and `META-INF/neoforge.mods.toml` dependency ranges.
