# MC 26.4 port wave 2

- **`noisiumforked` (`LGPL-3.0-only`)**: ported to MC 26.4 / NeoForge `26.4.0.32-beta` / Java 25 (`noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` in git-ignored `_build/port-26-jars/`, patch in `port/patches/noisiumforked/changes.patch.txt`). Smoke-tested on dedicated MC 26.4 server (`Preparing spawn area: 100% -> Done (3.278s)!`, 0 mixin errors).
- **`farmers-delight` (`MIT`)**: partial migration saved in `port/patches/farmers-delight/changes.patch.txt` (16 files: `advancements` split, `MathUtils`, `BasketInvWrapper`, `CookingPotItemHandler` on `ResourceHandler<ItemResource>`). Upstream `26.1` branch remains an unfinished WIP with 1,000+ remaining compile errors.
- **`nourished` (`MIT`)**: toolchain + `ResourceLocation` -> `Identifier` migration (92 files) saved in `port/patches/nourished/changes.patch.txt`. Hard blocker identified: required dependency `MariesLib` (`LGPL-3.0`, 1.21.1-only, 708 Java files across 7 modules, imported by 264/415 files in `nourished`).
- The 1.21.1 pack is unchanged.
