## Launcher: choose the game folder, faster mod downloads

- OalgoCraft Launcher: **Change** under the memory slider picks where the game is installed (another folder or
  drive). An installed game can be moved there with its worlds and settings, or left where it is. The choice is kept
  in the launcher settings; uninstalling offers to delete the chosen folder.
- Mod jars from R2 download 8 at a time instead of one after another, with one progress line (`n/total`, MB).
- While the game runs the launcher no longer stays locked: the memory slider, the account and the game folder stay
  usable (Play shows "Running…"; Repair and Change wait for the game to close). A timer also notices a game that
  closed without the exit event, so the launcher never stays stuck in "running".
- Launcher update: after **Update now** the old launcher now always exits (it shut only its window before, and a
  dialog or pending task could keep it alive), and the update helper ends an old launcher that is still open after
  20 s, so the new version always replaces it and starts.
