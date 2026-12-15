# Create (`create`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

## Wave 29 Status
- **Source:** `_build/port-src/create` (`2,016` Java files)
- **Toolchain:** Gradle `9.4.1`, MDG `2.0.150`, NeoForge `26.4.0.32-beta`, JDK `25` (`_build/jdk25`), `parchment_version = none`
- **Local `mavenLocal()` deps wired:**
  - `com.tterrag.registrate:Registrate:MC26.4-1.6.0+nknown`
  - `dev.engine-room.flywheel:flywheel-neoforge:1.0.7-mc26.4` (`:api` for `compileOnlyApi`, plain jar for `runtimeOnly`)
- **Disabled for Wave 29 core port (no 26.4 artifact published yet):**
  - `net.createmod.ponder:ponder-neoforge` (actively being ported in Wave 29 by `w29-ponder`)
  - Optional compat deps: `vanillin`, `jei`, `curios`, `sodium`, `cc_tweaked`, `farmers_delight`, `architectury`, `ftb-*`, `journeymap`, `xaero` (`cc_tweaked_enable = false`, `farmers_delight_enable = false`)
- **GL/GLFW/`GlStateManager` cleanup:** **`0` active code references remaining** (eliminated 54 pure GL/GLFW/`GlStateManager` hits across 16 active files + commented lines in `GlobalRailwayManager.java`; replaced with `InputConstants` / removed obsolete `RenderSystem.blendFunc`/`logicOp` calls; 4 `// TODO 26.4:` comments remain for cursor hiding/repositioning).
- **`createMinecraftArtifacts`:** **`BUILD SUCCESSFUL` in `5m 42s`** (AT `src/main/resources/META-INF/accesstransformer.cfg` applied cleanly in `transformSources`!).
- **`compileJava`:** Fails at `javac`'s default 100-error cap (193 logged `: error:` lines in `_build/logs/create_compile1.log`), dominated by missing `net.createmod.catnip.*` / `net.createmod.ponder.*` packages until `ponder`/`catnip` is published to `mavenLocal()`.

## Compile1 Top Error Categories (capped at 100 `javac` errors)
- `57` `cannot find symbol` (cascade from missing `catnip` + MC 26.4 renames like `entity.vehicle.AbstractMinecart`)
- `24` missing `net.createmod.catnip.math`
- `15` missing `net.createmod.catnip.data`
- `12` missing `net.createmod.catnip.lang`
- `12` missing `net.createmod.catnip.nbt`
- `11` missing `net.neoforged.neoforge.items` (NF 26.4 transfer API)
- `10` missing `net.createmod.catnip.animation`
- `10` `wrong number of type arguments; required 1`
- `8` missing `net.createmod.catnip.render`
- `6` missing `net.createmod.catnip.codecs`
- `6` missing `net.createmod.catnip.platform`
- `4` missing `net.createmod.catnip.lang.FontHelper`
- `4` missing `dan200.computercraft.api.peripheral`
- `2` missing `net.neoforged.neoforge.fluids.capability`
- `2` missing `net.neoforged.neoforge.client.model.data`
- `2` missing `net.createmod.ponder.api`
- `2` missing `net.neoforged.neoforge.items.wrapper`

## Static MC 26.4 API & Dependency Scan (`2,016` Java files)
| Hits | Files | Category |
| ---: | ---: | --- |
| `2,014` | `995` | `net.createmod.catnip` (pending `ponder` publish to `mavenLocal()`) |
| `390` | `77` | `net.createmod.ponder` (pending `ponder` publish to `mavenLocal()`) |
| `651` | `235` | `dev.engine_room.flywheel` (wired `1.0.7-mc26.4`) |
| `239` | `93` | `com.tterrag.registrate` (wired `MC26.4-1.6.0+nknown`) |
| `722` | `181` | `ResourceLocation` → `Identifier` |
| `742` | `221` | `PoseStack` |
| `441` | `106` | `RenderType` (MC 26.4 rename/move) |
| `366` | `112` | `GuiGraphics` → `GuiGraphicsExtractor` |
| `155` | `43` | `BakedModel` (MC 26.4 model API) |
| `97` | `28` | `RenderSystem` (MC 26.4 pipeline rewrite) |
| `31` | `21` | `AbstractMinecart` (moved to `entity.vehicle.minecart`) |
| `24` | `3` | `BufferBuilder` / `Tesselator` |
| `10` | `1` | `ModelResourceLocation` |
| `138` | `32` | `compat.jei` / `mezz.jei` |
| `81` | `45` | `compat.computercraft` / `dan200` |
| `12` | `3` | `compat.journeymap` |
| `7` | `4` | `compat.curios` |
| `5` | `1` | `compat.ftb` |
| `5` | `3` | `compat.xaero` |
| `1` | `1` | `compat.sodium` |
| **`0`** | **`0`** | **Active GL/GLFW/`GlStateManager` code references** |

## Wave 30 Next Steps
1. Wire `net.createmod.ponder:ponder-neoforge` (and `catnip`) once published to `mavenLocal()`.
2. Run bulk MC/NF 26.4 renames (`ResourceLocation` → `Identifier`, `GuiGraphics` → `GuiGraphicsExtractor`, `AbstractMinecart` package move, NF transfer API `net.neoforged.neoforge.items` / `fluids.capability`).
3. Re-run `compileJava` with `-Xmaxerrs 2000` to see real non-`catnip` error clusters after `ponder` is wired.
4. Port rendering (`RenderSystem` 28 files, `RenderType` 106 files, `BakedModel` 43 files) and re-enable available 26.4 compat modules (`jei`/`curios`/`ftb`/`farmersdelight`).
