# titanium (`InnovativeOnlineIndustries/Titanium`) — MC 26.4 / NeoForge Port (Blocked)

- **Source:** `https://github.com/InnovativeOnlineIndustries/Titanium` (`26.1.2` branch)
- **Modrinth 26.4:** None (latest NeoForge: `26.1.2-4.0.19`)
- **Status:** `BLOCKED_API_REWRITE` (**139 compiler errors** after build migration + mechanical MC 26.4 codemod)
- **Key blockers:**
  - Direct `org.lwjgl.glfw` imports (6 errors)
  - `net.minecraft.advancements.criterion` / `InventoryChangeTrigger` removed/relocated
  - `KeyEvent` constructor signature changed
  - `SavedDataType<>` generics changed
  - `IdentifierArgument()` constructor is now private
  - `Commands.argument(...)`, `AbstractWidget.extractRenderState`, `Screen.extractBackground`, `ResourceHandlerSlot` (`Slot.Section`)
- **Downstream impact:** Blocks `industrial-foregoing` (`26.1` branch).
