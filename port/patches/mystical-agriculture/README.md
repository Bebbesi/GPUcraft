# mystical-agriculture (`BlakeBr0/MysticalAgriculture`) — MC 26.4 / NeoForge Port (Partial / Blocked)

- **Source:** `https://github.com/BlakeBr0/MysticalAgriculture` (`26.1` branch)
- **Modrinth 26.4:** None (latest NeoForge: `9.0.12` for `26.1.2`)
- **Prerequisite met:** `Cucumber-26.4-9.0.8.jar` is built, verified (0 GL/GLFW), and published to `mavenLocal()`.
- **Status:** `BLOCKED_API_REWRITE` (still hits javac 100-error cap after build migration + BlakeBr0/`ExtendedCrafting` codemod)
- **Remaining error families:**
  - `Player.openMenu(provider, pos)` -> `MenuProvider.writeClientSideData` (16 errors; same helper pattern as `ExtendedCrafting`)
  - `InputConstants.isKeyDown` signature change (16 errors)
  - `Feature` / `levelgen.feature.configurations` removed/changed (12 errors)
  - `CropBlock.isValidBonemealTarget` / `performBonemeal` / `FarmlandBlock` ctor (8 errors)
  - `MultiBufferSource` & `RenderGuiEvent` (4 errors)
  - `LivingEntity.knockback` 5-arg (2 errors)
- **Note:** Ready to finish quickly in Wave 10 using the working `ExtendedCrafting` port pattern and already-published `Cucumber-26.4-9.0.8.jar`.
