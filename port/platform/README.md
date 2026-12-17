# OalgoCraft MC 26.4 Platform

Isolated platform setup for Minecraft **26.4**, NeoForge **26.4.0.32-beta**, Java **25** (portable Temurin), and native Vulkan renderer.

> Never modifies the 1.21.1 pack (`modsrc/`, `mods/`, `config/`). All downloads, JDK, and runtime state live under `C:\Users\SHC\Desktop\bebbe\_build\` (git-ignored).

## Pinned Coordinates

- **Minecraft**: `26.4`
- **NeoForge**: `net.neoforged:neoforge:26.4.0.32-beta`
- **NeoForm**: `net.neoforged:neoform:26.4-1`
- **FML Loader / EarlyDisplay**: `13.0.0`
- **ModDevGradle**: `net.neoforged:moddev-gradle:2.0.150`
- **Sponge Mixin**: `0.17.5+mixin.0.8.7`
- **MixinExtras**: `io.github.llamalad7:mixinextras-neoforge:0.5.5`
- **ASM**: `9.11`
- **EventBus**: `8.0.5`
- **AccessTransformers**: `11.0.2`
- **JDK**: Eclipse Adoptium Temurin `jdk-25.0.5.1+2` (portable Windows x64 zip) at `C:\Users\SHC\Desktop\bebbe\_build\jdk25`
- **Gradle**: `9.9.4` (required for JDK 25; Gradle `8.14.3` fails with `Unsupported class file major version 69`)

See [platform.json](file:///C:/Users/SHC/Desktop/bebbe/.claude/worktrees/port-26/port/platform/platform.json) for URLs and SHA-256 checksums.

## Verification Results (2026-12-14)

- **Portable JDK 25**: SHA-256 verified (`849d380ab0a64d9098e7d3a2de28beb73841c3b255c8284f019ccd8748c5eb5b`), `openjdk version "25.0.5.1" 2026-11-17 LTS`.
- **Empty NeoForge 26.4 dedicated server (0 mods)**: **PASS** — installed and booted to `Done (4.180s)!` on port `25569` (PID cleanly stopped after test).
- **Empty NeoForge 26.4 client (0 mods)**: **PASS** — `prepareClientRun createClientLaunchScript` built cleanly (7m 26s, NFRT cache warm); client launched with `runClient.cmd` args, started `SoundEngine`, loaded all texture atlases (`2048x2048x4 blocks.png-atlas`), and **confirmed native Vulkan backend** in logs:
  - `Backend library: LWJGL version 3.4.3+4`
  - `Using graphics backend Vulkan, using drivers: 1.4.357 NVIDIA 621.47`
  - `Using graphics device: NVIDIA GeForce RTX 3070 (NVIDIA)`
  - `Created window using SDL video driver: windows` (`lwjgl-sdl` replaces GLFW; `EARLYDISPLAY` still initializes a transient GL 3.3 context before MC switches to `com.mojang.renderpearl.backend.vulkan.VulkanBackend`).
  - Note: Runtime logs and world data are isolated under `C:\Users\SHC\Desktop\bebbe\_build\port-26-runtime\`.

## Files

- `platform.json` — machine-readable version pins and paths.
- `bootstrap.ps1` — downloads/verifies portable JDK 25, NeoForge 26.4 installer, and installs the empty dedicated server into `_build\port-26-runtime\server\`.
- `run-server.ps1` — launches the empty MC 26.4 dedicated server on port `25569` with JDK 25 (`-Background` supported).
- `run-client.ps1` — launches the empty MC 26.4 client via `client-harness` (ModDevGradle `2.0.150`).
- `client-harness/` — minimal Gradle/MDG 26.4 project for empty client testing.
- `../modlist.26.4.lock.json` — initial 26.4 mod lockfile (0 mods).

## Usage

```powershell
# Bootstrap JDK 25 + NeoForge 26.4 dedicated server
.\bootstrap.ps1

# Run empty dedicated server (0 mods) on port 25569
.\run-server.ps1

# Run empty client (Vulkan backend probe)
.\run-client.ps1
```
