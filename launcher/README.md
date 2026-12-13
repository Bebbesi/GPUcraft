# OalgoCraft Launcher

This Windows launcher starts the prepared Minecraft **1.21.1 / NeoForge 21.1.268** client in `../_client`. It uses the modpack files already in this project; it does not download the pack.

## Start it

Run `Start OalgoCraft Launcher.bat` from the project folder. If a compiled launcher is present, the batch file opens it. Otherwise it builds and runs the WPF app with the .NET 8 SDK. The compiled launcher needs the .NET 8 Desktop Runtime.

The computer needs Java 21 to run Minecraft. Microsoft login also needs an internet connection. The app opens Microsoft's one-time device sign-in page; passwords are entered in the browser. The saved refresh token is protected with Windows DPAPI for the signed-in Windows user.

The launcher starts Minecraft with `-Xms1G` and `-Xmx10G` when the computer has 20 GB of RAM or more, otherwise `-Xmx8G`. 8 GB is enough to join a server; singleplayer needs 10 GB ([INSTALL.md](../documentation/INSTALL.md)). Minecraft uses about 2 GB of RAM more than the heap.

## Accounts

The launcher stores one active account. Sign out before choosing another account. Offline login creates a local player name and works in singleplayer or on servers configured for offline accounts. It does not authenticate ownership or allow access to online-mode servers.

## Pack files

The launcher points Minecraft at `_client/game`; that client already contains 413 mod jars and links its `config`, `defaultconfigs`, and `kubejs` folders to the project. **Repair** restores missing or size-mismatched mod jars from the local `mods` folder and checks the installed client. **Files** opens the game directory.

## Future pack downloads

The launcher is currently wired to the local client folders. A future release can replace the fixed local paths with a versioned GitHub download and update flow.
