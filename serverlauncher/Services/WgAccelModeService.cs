using System.Text.RegularExpressions;

namespace NeoForgeServerManager.Services;

public enum AccelerationMode
{
    CpuOnly,
    Hybrid,
    GpuAccelerated
}

public sealed record AccelerationModeResult(AccelerationMode Requested, AccelerationMode Applied, bool WgAccelFound, bool GpuReady, string Backend, string Message);

/// <summary>Applies documented Worldgen Accelerator switches while keeping ordinary Minecraft server work on the CPU.</summary>
public static class WgAccelModeService
{
    private static readonly HashSet<string> ManagedOverrideKeys = new(StringComparer.OrdinalIgnoreCase)
    {
        "cpuImprovements", "gpuImprovements", "gpuBackend", "gpuMode", "gpuTileNoise", "gpuErosionFilter",
        "gpuNoiseFill", "gpuLookAhead", "gpuBiomes", "gpuBiomeDecoration", "gpuSurface",
        "gpuNoiseFillVanilla", "gpuBiomesVanilla", "gpuBiomesAhead", "gpuSurfaceAhead"
    };

    public static bool IsInstalled(string serverDirectory)
    {
        var mods = Path.Combine(serverDirectory, "mods");
        if (!Directory.Exists(mods)) return false;
        var module = Directory.GetFiles(mods, "wgaccel-neoforge-*+mc1.21.1.jar", SearchOption.TopDirectoryOnly).Length > 0;
        var serverLibrary = Directory.GetFiles(mods, "wgaccel-lwjgl-server-3.3.*.jar", SearchOption.TopDirectoryOnly).Length > 0;
        return module && serverLibrary;
    }

    public static AccelerationModeResult Apply(string serverDirectory, AccelerationMode requested, string backend, bool gpuReady)
    {
        if (!IsInstalled(serverDirectory))
            return new(requested, AccelerationMode.CpuOnly, false, false, "CPU", "WGAccel and its dedicated-server library are not installed; the server will use its normal CPU path.");

        var backendName = backend.Trim().ToUpperInvariant();
        var useGpu = requested != AccelerationMode.CpuOnly && gpuReady && (backendName is "CUDA" or "OPENCL");
        var applied = useGpu ? requested : AccelerationMode.CpuOnly;
        var appliedBackend = useGpu ? backendName : "CPU";
        var configBackend = appliedBackend == "CUDA" ? "CUDA" : "OPENCL";
        var configPath = Path.Combine(serverDirectory, "config", "wgaccel-common.toml");
        Directory.CreateDirectory(Path.GetDirectoryName(configPath)!);
        var lines = File.Exists(configPath) ? File.ReadAllLines(configPath).ToList() : new List<string>();

        SetTomlValue(lines, "cpu", "cpuImprovements", "true");
        SetTomlValue(lines, "gpu", "gpuImprovements", useGpu ? "true" : "false");
        SetTomlValue(lines, "gpu", "gpuBackend", $"\"{configBackend}\"");
        SetTomlValue(lines, "gpu", "gpuMode", applied == AccelerationMode.CpuOnly ? "\"OFF\"" : "\"CHECK\"");
        switch (applied)
        {
            case AccelerationMode.CpuOnly:
                SetTomlValue(lines, "gpu", "gpuTileNoise", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuErosionFilter", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFill", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuSurface", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuBiomes", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuBiomeDecoration", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFillVanilla", "false");
                SetTomlValue(lines, "gpu", "gpuBiomesVanilla", "false");
                SetTomlValue(lines, "gpu", "gpuLookAhead", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuBiomesAhead", "false");
                SetTomlValue(lines, "gpu", "gpuSurfaceAhead", "false");
                break;
            case AccelerationMode.Hybrid:
                SetTomlValue(lines, "gpu", "gpuTileNoise", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuErosionFilter", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFill", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuBiomes", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuBiomeDecoration", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuSurface", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFillVanilla", "true");
                SetTomlValue(lines, "gpu", "gpuBiomesVanilla", "true");
                SetTomlValue(lines, "gpu", "gpuLookAhead", "\"OFF\"");
                SetTomlValue(lines, "gpu", "gpuBiomesAhead", "false");
                SetTomlValue(lines, "gpu", "gpuSurfaceAhead", "false");
                break;
            case AccelerationMode.GpuAccelerated:
                SetTomlValue(lines, "gpu", "gpuTileNoise", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuErosionFilter", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFill", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuBiomes", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuBiomeDecoration", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuSurface", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuNoiseFillVanilla", "true");
                SetTomlValue(lines, "gpu", "gpuBiomesVanilla", "true");
                SetTomlValue(lines, "gpu", "gpuLookAhead", "\"ON\"");
                SetTomlValue(lines, "gpu", "gpuBiomesAhead", "true");
                SetTomlValue(lines, "gpu", "gpuSurfaceAhead", "true");
                break;
        }

        var desiredOverrides = BuildManagedOverrides(applied, configBackend);
        var userOverrides = ReadTomlStringArray(lines, "general", "overrides")
            .Where(item => !ManagedOverrideKeys.Contains(item.Split('=', 2)[0].Trim()))
            .ToList();
        SetTomlStringArray(lines, "general", "overrides", userOverrides.Concat(desiredOverrides).ToList());

        File.WriteAllLines(configPath, lines);
        ServerFilesService.ClearWgAccelBackendOverride(serverDirectory);
        if (requested == AccelerationMode.CpuOnly)
            return new(requested, applied, true, false, appliedBackend, "CPU-only mode is active. WGAccel GPU passes are disabled; normal game ticks and required generation work remain on the CPU.");
        if (!useGpu)
            return new(requested, applied, true, false, appliedBackend, "Neither the CUDA nor NVIDIA OpenCL GPU preflight passed. WGAccel GPU passes were disabled and the server will use its CPU fallback.");
        var description = applied == AccelerationMode.Hybrid
            ? $"Hybrid mode is active on {appliedBackend}. WGAccel runs supported tile-noise, erosion, noise-fill, biome, biome-decoration, and surface passes on the GPU with periodic parity checks. GPU look-ahead stays off; ticks and other required work stay on the CPU."
            : $"GPU-accelerated mode is active on {appliedBackend}. The manager enables supported tile-noise, erosion, noise-fill, biome, biome-decoration, surface, and look-ahead GPU passes with WGAccel's periodic parity checks. Ticks and other required work stay on the CPU.";
        return new(requested, applied, true, true, appliedBackend, description);
    }

    private static List<string> BuildManagedOverrides(AccelerationMode mode, string backend)
    {
        var useGpu = mode != AccelerationMode.CpuOnly;
        var passMode = mode switch
        {
            AccelerationMode.Hybrid => "ON",
            AccelerationMode.GpuAccelerated => "ON",
            _ => "OFF"
        };
        var entries = new List<string>
        {
            "cpuImprovements=true",
            $"gpuImprovements={useGpu.ToString().ToLowerInvariant()}",
            $"gpuBackend={backend}",
            $"gpuMode={(useGpu ? "CHECK" : "OFF")}",
            $"gpuTileNoise={passMode}",
            $"gpuErosionFilter={passMode}",
            $"gpuNoiseFill={passMode}",
            $"gpuLookAhead={(mode == AccelerationMode.GpuAccelerated ? "ON" : "OFF")}",
            $"gpuBiomes={passMode}",
            $"gpuBiomeDecoration={passMode}",
            $"gpuSurface={passMode}",
            $"gpuNoiseFillVanilla={useGpu.ToString().ToLowerInvariant()}",
            $"gpuBiomesVanilla={useGpu.ToString().ToLowerInvariant()}",
            $"gpuBiomesAhead={(mode == AccelerationMode.GpuAccelerated).ToString().ToLowerInvariant()}",
            $"gpuSurfaceAhead={(mode == AccelerationMode.GpuAccelerated).ToString().ToLowerInvariant()}"
        };
        return entries;
    }

    private static List<string> ReadTomlStringArray(List<string> lines, string section, string key)
    {
        var sectionStart = FindSectionStart(lines, section);
        if (sectionStart < 0) return new List<string>();
        var sectionEnd = FindSectionEnd(lines, sectionStart);
        var keyPattern = new Regex($@"^\s*{Regex.Escape(key)}\s*=", RegexOptions.IgnoreCase);
        for (var index = sectionStart + 1; index < sectionEnd; index++)
        {
            if (!keyPattern.IsMatch(lines[index])) continue;
            var value = lines[index][(lines[index].IndexOf('=') + 1)..];
            while (!value.Contains(']') && index + 1 < sectionEnd) value += "\n" + lines[++index];
            return Regex.Matches(value, "\"((?:\\\\.|[^\"\\\\])*)\"")
                .Select(match => Regex.Unescape(match.Groups[1].Value))
                .ToList();
        }
        return new List<string>();
    }

    private static void SetTomlStringArray(List<string> lines, string section, string key, List<string> values)
    {
        var rendered = $"[{string.Join(", ", values.Select(value => $"\"{value.Replace("\\", "\\\\").Replace("\"", "\\\"")}\""))}]";
        var sectionStart = FindSectionStart(lines, section);
        if (sectionStart < 0)
        {
            if (lines.Count > 0 && !string.IsNullOrWhiteSpace(lines[^1])) lines.Add(string.Empty);
            lines.Add($"[{section}]");
            lines.Add($"{key} = {rendered}");
            return;
        }
        var sectionEnd = FindSectionEnd(lines, sectionStart);
        var keyPattern = new Regex($@"^\s*{Regex.Escape(key)}\s*=", RegexOptions.IgnoreCase);
        for (var index = sectionStart + 1; index < sectionEnd; index++)
        {
            if (!keyPattern.IsMatch(lines[index])) continue;
            var end = index;
            while (!lines[end].Contains(']') && end + 1 < sectionEnd) end++;
            lines[index] = $"{key} = {rendered}";
            if (end > index) lines.RemoveRange(index + 1, end - index);
            return;
        }
        lines.Insert(sectionEnd, $"{key} = {rendered}");
    }

    private static int FindSectionStart(List<string> lines, string section)
    {
        for (var index = 0; index < lines.Count; index++)
            if (Regex.IsMatch(lines[index], $@"^\s*\[{Regex.Escape(section)}\]\s*(?:#.*)?$")) return index;
        return -1;
    }

    private static int FindSectionEnd(List<string> lines, int sectionStart)
    {
        for (var index = sectionStart + 1; index < lines.Count; index++)
            if (Regex.IsMatch(lines[index], @"^\s*\[[^\]]+\]\s*(?:#.*)?$")) return index;
        return lines.Count;
    }

    private static void SetTomlValue(List<string> lines, string section, string key, string value)
    {
        var header = Regex.Match(string.Join("\n", lines), $"(?m)^\\s*\\[{Regex.Escape(section)}\\]\\s*(?:#.*)?$");
        int sectionStart;
        if (!header.Success)
        {
            if (lines.Count > 0 && !string.IsNullOrWhiteSpace(lines[^1])) lines.Add(string.Empty);
            lines.Add($"[{section}]");
            sectionStart = lines.Count - 1;
        }
        else
        {
            sectionStart = -1;
            for (var index = 0; index < lines.Count; index++)
            {
                if (Regex.IsMatch(lines[index], $@"^\s*\[{Regex.Escape(section)}\]\s*(?:#.*)?$")) { sectionStart = index; break; }
            }
        }

        var sectionEnd = lines.Count;
        for (var index = sectionStart + 1; index < lines.Count; index++)
        {
            if (Regex.IsMatch(lines[index], @"^\s*\[[^\]]+\]\s*(?:#.*)?$")) { sectionEnd = index; break; }
        }

        var keyPattern = new Regex($@"^\s*{Regex.Escape(key)}\s*=", RegexOptions.IgnoreCase);
        for (var index = sectionStart + 1; index < sectionEnd; index++)
        {
            if (!keyPattern.IsMatch(lines[index])) continue;
            lines[index] = $"{key} = {value}";
            return;
        }
        lines.Insert(sectionEnd, $"{key} = {value}");
    }
}
