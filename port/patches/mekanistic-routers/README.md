# mekanistic-routers (Mekanistic Routers)

- **Upstream**: https://github.com/MatyrobbrtMods/MekanisticRouters
- **Branch/Base**: `main` (15 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.79`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (**100 errors** hit javac cap; no jar emitted)

## Blocking API changes
- Modular Routers `26.4.0.1` refactored GUI base classes (`me.desht.modularrouters.client.gui.module.ModuleScreen` removed/renamed).
- MC 26.4 renames (`ResourceLocation` -> `Identifier`, `GuiGraphics` -> `GuiGraphicsExtractor`, `net.minecraft.Util` -> `net.minecraft.util.Util`, `AbstractWidget.visible` protected).
- Mekanism 10.8 chemical handler migration (`IChemicalHandler` -> NeoForge Transfer API `ResourceHandler<ChemicalResource>`).

## Next steps
Wait for upstream 26.x update or rewrite the chemical module GUI/transfer layer against Modular Routers 26.4 + Mekanism 10.8.
