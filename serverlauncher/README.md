# OalgoCraft Server

The OalgoCraft dedicated-server manager: [GPUcraft](https://github.com/Bebbesi/GPUcraft) (commit `9a30726`) with an
OalgoCraft layer. It installs and updates the pack in a server folder, runs the server with a console, and keeps
GPUcraft's dashboard (host CPU/RAM, server CPU/RAM, players, NVIDIA GPU telemetry), mods list, world selection and
backups.

## Run it

Run `Start OalgoCraft Server.bat` in the OalgoCraft clone. It opens the compiled app, or builds and runs it with the
.NET 8 SDK the first time. It needs the .NET 8 Desktop Runtime, Java 25 (a full JDK: it builds `oalgocraft-core`) and
Python 3.9+. The app must run from the clone: it reads `scripts/modlist.lock.json` and the pack folders from there.

1. **Server** page: keep the default folder (`_dedicated/` in the clone) or choose another one, then click
   **Install / update OalgoCraft**. Tick *Get the latest pack from GitHub first* to `git pull` the clone before.
2. Open the Minecraft EULA, check the box and record your acceptance (the app never accepts it for you).
3. **Settings**: Java 25 and the heap (8 GB minimum for OalgoCraft).
4. **Start server**. The first start takes 2-3 minutes; type commands in the console, **Graceful stop** sends `stop`.

## What differs from GPUcraft

- **Install / update OalgoCraft** replaces GPUcraft's NeoForge version picker and server-pack ZIP import. It runs
  `scripts/server_loader.py --no-start`: NeoForge at the version the pack is locked to, the lock's server-side mods
  (sha-checked, downloaded from Modrinth and maven.ftb.dev), `oalgocraft-core` (rebuilt when its sources changed) and
  the pack's `config/`, `defaultconfigs/` and `kubejs/` (files the pack changed; the server's old copy is backed up). The world,
  `server.properties`, ops, whitelist, bans and mods you added yourself are never touched.
- The server is started with `java @user_jvm_args.txt @libraries/.../win_args.txt nogui`, not `cmd /c run.bat`:
  `run.bat` ends with `pause`, which would wait on the redirected console after the server stops.
- Minecraft, NeoForge and Java come from `scripts/platform.json` (Minecraft 26.4, NeoForge 26.4.x, Java 25 or newer). WGAccel has no 26.4 build, so it cannot be installed on 26.4.
- The WGAccel installer and compute-mode controls are hidden and the mode defaults to CPU-only. WGAccel has not
  been trialled with OalgoCraft's world-generation mods (`documentation/GPU_EVALUATION.md`). The GPU diagnostics stay.
- Default heap 8 GB, with a warning below that; default server folder `_dedicated/` in the clone.
- Settings and crash log live in `%LOCALAPPDATA%\OalgoCraftServer`, apart from GPUcraft's.

## Build

```powershell
dotnet build .\NeoForgeServerManager.csproj -c Release
.\Build.ps1   # packages release-OalgoCraftServer\ and OalgoCraftServer-win-x64.zip
```

---

The original GPUcraft README follows. Its WGAccel parts don't apply to this build (see above).

## GPUcraft

A Windows desktop app for setting up and managing a Minecraft Java Edition 26.4 NeoForge server, with optional NVIDIA GPU world-generation acceleration through WGAccel.

## Run it

The packaged executable is `release-GPUcraft/GPUcraft.exe` after building. It requires the **.NET 8 Desktop Runtime** and **Java 25**. The app does not require administrator access.

1. Open the app and choose a server folder.
2. Load a NeoForge 26.4 build from the official Maven list, or enter a known build manually.
3. Choose Java 25 in Settings and install the server files.
4. Open the official Minecraft EULA from the Server page. If `eula.txt` does not exist, use **Prepare eula.txt**; it creates the file with `eula=false`.
5. After reviewing the EULA, check the acceptance box and record your acceptance. The app never accepts the EULA automatically.
6. Set the heap size and start the server.

The app does not open firewall ports. Configure your Windows firewall and router yourself if you want players outside your local network to connect.

## Included features

- Installs NeoForge server files using the official NeoForged Maven installer.
- Checks that the selected Java executable is Java 25.
- Starts the server with `run.bat nogui`, displays console output, and sends server commands.
- Requests a graceful stop first and offers a separately confirmed force stop.
- Imports local Windows server-pack ZIP files containing a `run.bat`; archives are path-checked and any bundled EULA acceptance is reset to `eula=false` for owner review.
- Reads player count through the local Minecraft server status protocol.
- Shows host CPU/RAM, server process CPU/RAM, NVIDIA GPU utilization, temperature, graphics clock, VRAM and power when available. Device-wide GPU use is not attributed to the Minecraft process.
- Detects NVIDIA GPU details through the driver API and can run a real CUDA or OpenCL diagnostic kernel.
- Optionally downloads the current WGAccel NeoForge 1.21.1 release and its dedicated-server LWJGL jar after a safety backup.
- Provides CPU-only, Hybrid, and GPU-accelerated modes for WGAccel. Hybrid runs supported GPU passes with periodic parity checks; GPU-accelerated mode also enables look-ahead.
- Runs a real GPU kernel before applying a GPU mode. It prefers CUDA when NVRTC and a CUDA kernel pass; otherwise it tests NVIDIA OpenCL through the driver. WGAccel's GPU passes are disabled if neither backend passes.
- Writes managed mode choices to both the `[gpu]` values and WGAccel's `general.overrides`, so server presets cannot silently ignore the selected mode while preserving unrelated overrides.
- Inspects WGAccel logs; it reports a world-generation GPU workload only when a recognized backend, bit-identical self-test, and completed supported workload are all present.
- Adds/removes local `.jar` mods, changes `level-name`, and creates/restores stopped-server backups.
- Creates a safety backup before running the installer again in an existing server folder.

## NVIDIA GPU and Minecraft world generation

This build does not move ordinary server ticks to the GPU. Its optional integration uses the upstream [WGAccel project](https://github.com/Arona74/wgaccel), which supports selected NeoForge 1.21.1 world-generation paths. Depending on the installed terrain mods, WGAccel can run tile noise and erosion, 3D noise fill (including aquifers and ore veins), biome climate and decoration, surface rules, and look-ahead work on the GPU. Features, carvers, networking, entities, redstone, most mod logic, and world saving remain on the CPU. The manager can download WGAccel and its required dedicated-server LWJGL jar after confirmation and a safety backup; it does not install companion world-generation mods or datapacks.

WGAccel currently defaults to OpenCL and documents newer OpenCL performance optimizations than CUDA. OpenCL uses the graphics driver and needs no CUDA Toolkit. This manager still prefers CUDA when NVRTC 12.x or 13.x and a real CUDA kernel pass; when unavailable, it tests NVIDIA OpenCL and selects it if its real kernel passes. The CUDA Toolkit is not bundled. Neither diagnostic kernel is a Minecraft workload.

CPU-only disables WGAccel GPU improvements. Hybrid runs supported tile noise, erosion, noise fill, biome, biome decoration, and surface passes on the GPU with periodic parity checks. GPU-accelerated also enables GPU look-ahead. The manager rechecks the selected backend before each launch and applies CPU fallback if neither GPU preflight passes. Vanilla noise fill and biome GPU switches are enabled in GPU modes to broaden coverage; WGAccel's published 1.21.1 vanilla benchmark reports those passes can be slower than CPU, so compare on your world. A server pack's existing settings are left alone until you apply a mode in Settings. Core ticks, entities, networking, redstone, feature placement, carvers, and unsupported mod workloads remain CPU work.

For actual Minecraft GPU use, the dashboard requires WGAccel to report CUDA or OpenCL, pass its bit-identical self-check, and log a completed GPU world-generation pass. Host GPU utilization is not attributed to Minecraft. A post-start GPU fault is handled by WGAccel's own fallback behavior; this manager cannot isolate faults inside a third-party mod.

TPS, MSPT, loaded chunks, entity counts, CPU temperature, and network rates are not reported by this build. The app displays TPS/MSPT as unavailable rather than estimating them. A separate server-side telemetry integration is needed for those metrics; WGAccel's verified log markers provide evidence for its selected GPU world-generation passes.

WGAccel is not a general accelerator for every modpack. Its tested mod versions and datapacks are specific, and its maintainers recommend backing up worlds before use. Review its compatibility list and license before enabling it.

Automated A/B server benchmarking is not included in this build. The app displays host and server CPU/RAM, GPU telemetry, player count, and verified WGAccel workload evidence; it does not invent TPS/MSPT or chunk-generation results.

## Build from source

Install the .NET 8 SDK and run:

```powershell
dotnet build .\NeoForgeServerManager.csproj -c Release
```

To package the Windows x64 executable and its runtime files:

```powershell
.\Build.ps1
```

The app uses only .NET framework libraries. Server installation downloads the chosen NeoForge installer from `maven.neoforged.net` when you click **Install server files**.

## Data locations

- App settings remain at `%LOCALAPPDATA%\NeoForgeServerManager\settings.json` so the GPUcraft rename preserves the existing server selection and preferences.
- Minecraft server files: the folder selected in the app
- Server backups: `<server folder>\backups\`
