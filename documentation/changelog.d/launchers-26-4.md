## The launchers run Minecraft 26.4

- `scripts/platform.json` names the Minecraft, NeoForge and Java the launchers install and start: Minecraft 26.4,
  NeoForge 26.4.0.32-beta, Java 25. The mod lock is unchanged.
- OalgoCraft Launcher: starts the NeoForge client named there, finds a Java 25 even when `JAVA_HOME` is Java 21, always
  adds compact object headers, starts with an empty mods folder, and no longer applies the 32-bit `-Xss1M` arguments
  on 64-bit Windows. Tested: NeoForge 26.4.0.32-beta, no mods, reaches the title screen (Vulkan).
- OalgoCraft Server: requires Java 25 or newer, lists and installs NeoForge 26.4 builds (all beta), recognises 26.4
  server folders. WGAccel cannot be installed: it has no 26.4 build.
- `server_loader.py` installs NeoForge 26.4 and skips the mods while the lock pins 1.21.1 mods. Tested: install, then
  start and stop through the server manager's own code, no mods: `Done` in 18 s.
