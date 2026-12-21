using System.IO.Compression;
using System.Text;
using System.Text.RegularExpressions;

namespace NeoForgeServerManager.Services;

public sealed record WorldgenIntegrationStatus(
    bool ModInstalled,
    bool NativeDllBundled,
    bool ParityPassed,
    bool WorkloadObserved,
    string Summary);

/// <summary>Inspects and installs the custom GPUCraft NeoForge mod and its bundled CUDA C++ native DLL.</summary>
public static class WorldgenIntegrationMonitor
{
    private const int MaximumLogBytes = 4 * 1024 * 1024;
    private const string NativeDllEntryPath = "META-INF/native/windows-x86_64/gpucraft_cuda.dll";

    public static WorldgenIntegrationStatus Read(string serverDirectory)
    {
        try
        {
            var modsDirectory = Path.Combine(serverDirectory, "mods");
            var modJar = FindInstalledModJar(modsDirectory);
            if (modJar is null)
            {
                var built = TryFindBuiltGpuCraftJar();
                var hint = built is not null
                    ? "Built gpucraft mod jar is ready — click 'Install / update GPUCraft mod' to deploy it."
                    : "Build port/mods-src/gpucraft first, then install it into the server's mods folder.";
                return new(false, false, false, false, $"Custom GPUCraft mod not installed in mods\\. {hint}");
            }

            var dllBundled = JarContainsEntry(modJar, NativeDllEntryPath);
            var text = ReadTail(Path.Combine(serverDirectory, "logs", "latest.log"));
            var parityPassed = text.Contains("GPUCraft", StringComparison.OrdinalIgnoreCase) &&
                               (text.Contains("GPU dispatch CERTIFIED", StringComparison.OrdinalIgnoreCase) ||
                                text.Contains("CUDA GPU: PASS", StringComparison.OrdinalIgnoreCase) ||
                                ((text.Contains("parity", StringComparison.OrdinalIgnoreCase) || text.Contains("certified", StringComparison.OrdinalIgnoreCase)) &&
                                 (text.Contains("PASSED", StringComparison.OrdinalIgnoreCase) || text.Contains("verified", StringComparison.OrdinalIgnoreCase))));
            var workObserved = text.Contains("GPUCraft CUDA terrain acceleration ACTIVE", StringComparison.OrdinalIgnoreCase) ||
                               text.Contains("gpuDispatches=", StringComparison.OrdinalIgnoreCase);

            var dispatchStats = "";
            var matches = Regex.Matches(text, @"gpuDispatches=(\d+).*?gpuCells=(\d+)");
            if (matches.Count > 0)
            {
                var last = matches[^1];
                if (long.TryParse(last.Groups[1].Value, out var dispatches) && long.TryParse(last.Groups[2].Value, out var cells))
                {
                    dispatchStats = $" ({dispatches:N0} GPU dispatches / {cells:N0} cells)";
                }
            }

            if (!dllBundled)
                return new(true, false, parityPassed, workObserved,
                    $"{Path.GetFileName(modJar)} installed (CPU fallback mode — native gpucraft_cuda.dll not bundled yet; build native/cuda/build-windows.ps1 with CUDA 12.x).");

            if (parityPassed)
                return new(true, true, true, workObserved,
                    $"{Path.GetFileName(modJar)} + gpucraft_cuda.dll active; CUDA parity CERTIFIED{dispatchStats}.");

            return new(true, true, false, workObserved,
                $"{Path.GetFileName(modJar)} + gpucraft_cuda.dll bundled and ready for server launch.");
        }
        catch (Exception ex)
        {
            return new(false, false, false, false, $"Could not inspect GPUCraft integration: {ex.Message}");
        }
    }

    public static string? TryFindBuiltGpuCraftJar()
    {
        var roots = new[] { AppContext.BaseDirectory, Directory.GetCurrentDirectory() };
        foreach (var start in roots)
        {
            var dir = new DirectoryInfo(start);
            for (var depth = 0; depth < 8 && dir is not null; depth++, dir = dir.Parent)
            {
                var libsDir = Path.Combine(dir.FullName, "port", "mods-src", "gpucraft", "build", "libs");
                if (!Directory.Exists(libsDir)) continue;
                var jar = Directory.GetFiles(libsDir, "gpucraft-*.jar", SearchOption.TopDirectoryOnly)
                    .Where(p => !p.EndsWith("-sources.jar", StringComparison.OrdinalIgnoreCase) &&
                                !p.EndsWith("-javadoc.jar", StringComparison.OrdinalIgnoreCase))
                    .OrderByDescending(File.GetLastWriteTimeUtc)
                    .FirstOrDefault();
                if (jar is not null) return jar;
            }
        }
        return null;
    }

    public static string InstallGpuCraftMod(string serverDirectory)
    {
        var sourceJar = TryFindBuiltGpuCraftJar()
            ?? throw new FileNotFoundException("Built gpucraft-*.jar was not found under port/mods-src/gpucraft/build/libs. Run the Gradle build first.");
        var modsDirectory = Path.Combine(serverDirectory, "mods");
        Directory.CreateDirectory(modsDirectory);

        foreach (var oldJar in Directory.GetFiles(modsDirectory, "gpucraft-*.jar", SearchOption.TopDirectoryOnly))
        {
            File.Delete(oldJar);
        }

        var destination = Path.Combine(modsDirectory, Path.GetFileName(sourceJar));
        File.Copy(sourceJar, destination, overwrite: true);
        return destination;
    }

    private static string? FindInstalledModJar(string modsDirectory)
    {
        if (!Directory.Exists(modsDirectory)) return null;
        return Directory.GetFiles(modsDirectory, "gpucraft-*.jar", SearchOption.TopDirectoryOnly)
            .OrderByDescending(File.GetLastWriteTimeUtc)
            .FirstOrDefault();
    }

    private static bool JarContainsEntry(string jarPath, string entryPath)
    {
        try
        {
            using var archive = ZipFile.OpenRead(jarPath);
            return archive.GetEntry(entryPath) is not null;
        }
        catch { return false; }
    }

    private static string ReadTail(string path)
    {
        if (!File.Exists(path)) return "";
        using var stream = new FileStream(path, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete);
        var start = Math.Max(0, stream.Length - MaximumLogBytes);
        stream.Position = start;
        using var reader = new StreamReader(stream, Encoding.UTF8, detectEncodingFromByteOrderMarks: true, leaveOpen: true);
        var text = reader.ReadToEnd();
        if (start > 0)
        {
            var firstBreak = text.IndexOf('\n');
            if (firstBreak >= 0) text = text[(firstBreak + 1)..];
        }
        return text;
    }
}
