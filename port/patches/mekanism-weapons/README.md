# mekanism-weapons (Mekanism: Weapons)

- **Upstream**: https://github.com/omeranha/MekaWeapons
- **Branch/Base**: `main` (39 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.220`, `mekanism_version=10.7.19.85`)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_API_REWRITE` (**100 errors** hit javac cap; MC 26.4 renderer + Mekanism 10.8 energy/action rewrite required; no jar emitted)

## Blocking API changes
- MC 26.4 rendering rewrite: `MultiBufferSource`, `RenderType`, `LightTexture` removed in `BeamManager` / `BeamRenderer` (custom beam rendering needs Vulkan/RenderState rewrite).
- MC 26.4 API renames: `ResourceLocation` -> `Identifier`, `InteractionResultHolder` -> `InteractionResult`, `UseAnim` -> `ItemUseAnimation`, `net.minecraft.Util` -> `net.minecraft.util.Util`.
- Mekanism 10.8 removed `mekanism.api.Action` and `mekanism.api.annotations.*` (`NothingNullByDefault`, `ParametersAreNotNullByDefault`).

## Next steps
Wait for upstream 26.x branch or perform a dedicated MC 26.4 renderer + Mekanism 10.8 Transfer API rewrite.
