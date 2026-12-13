using System.Text;

namespace NeoForgeServerManager.Services;

public sealed record WorldgenIntegrationStatus(bool ModuleFound, bool ServerLwjglFound, string Backend, bool ParitySelfTestPassed, bool WorkloadObserved, string Summary);

/// <summary>Observes the optional WGAccel server module and its log evidence; it does not install or control that third-party mod.</summary>
public static class WorldgenIntegrationMonitor
{
    private const int MaximumLogBytes = 4 * 1024 * 1024;

    public static WorldgenIntegrationStatus Read(string serverDirectory)
    {
        try
        {
            var modsDirectory = Path.Combine(serverDirectory, "mods");
            var moduleFound = Directory.Exists(modsDirectory) && Directory.GetFiles(modsDirectory, "wgaccel-neoforge-*+mc1.21.1.jar", SearchOption.TopDirectoryOnly).Length > 0;
            var lwjglFound = Directory.Exists(modsDirectory) && Directory.GetFiles(modsDirectory, "wgaccel-lwjgl-server-3.3.*.jar", SearchOption.TopDirectoryOnly).Length > 0;
            if (!moduleFound) return new(false, lwjglFound, "Unknown", false, false, "No WGAccel server mod detected. Minecraft world-generation GPU acceleration is not connected.");
            if (!lwjglFound) return new(true, false, "Unknown", false, false, "WGAccel is present, but its dedicated-server LWJGL companion jar is missing.");

            var logDirectory = Path.Combine(serverDirectory, "logs");
            var text = ReadTail(Path.Combine(logDirectory, "latest.log"));
            var wgAccelLogDirectory = Path.Combine(logDirectory, "wgaccel");
            if (Directory.Exists(wgAccelLogDirectory))
            {
                foreach (var path in Directory.GetFiles(wgAccelLogDirectory, "*.log", SearchOption.TopDirectoryOnly)
                             .OrderByDescending(File.GetLastWriteTimeUtc).Take(4))
                    text += "\n" + ReadTail(path);
            }
            var backend = LastValueAfter(text, "WGA GPU backend:");
            var selfTest = text.Contains("WGA GPU self-test: BIT-IDENTICAL", StringComparison.OrdinalIgnoreCase);
            var workObserved = new[]
            {
                "noise fill done", "surface done", "WGA GPU noise check", "WGA GPU erosion filter check",
                "WGA GPU noise fill check", "WGA GPU biome check", "WGA GPU biomes", "WGA GPU surface"
            }.Any(marker => text.Contains(marker, StringComparison.OrdinalIgnoreCase));
            if (string.IsNullOrWhiteSpace(backend))
                return new(true, true, "Unknown", selfTest, workObserved, "WGAccel is installed; its active GPU backend is not confirmed in logs yet.");
            var backendName = backend.Trim();
            var recognizedBackend = backendName.Contains("CUDA", StringComparison.OrdinalIgnoreCase) || backendName.Contains("OPENCL", StringComparison.OrdinalIgnoreCase);
            if (!recognizedBackend)
                return new(true, true, backendName, selfTest, workObserved, $"WGAccel reports {backendName} as the active backend; NVIDIA GPU execution is not confirmed.");
            if (!selfTest)
                return new(true, true, backendName, false, workObserved, $"WGAccel reports {backendName}, but its bit-identical GPU self-check is not confirmed.");
            if (!workObserved)
                return new(true, true, backendName, true, false, $"WGAccel {backendName} self-check passed; no completed world-generation workload is present in recent logs.");
            return new(true, true, backendName, true, true, $"Latest WGAccel logs confirm {backendName}, a bit-identical self-check, and a completed world-generation GPU pass.");
        }
        catch (Exception ex)
        {
            return new(false, false, "Unknown", false, false, $"Could not inspect GPU world-generation integration: {ex.Message}");
        }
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

    private static string LastValueAfter(string text, string marker)
    {
        var value = "";
        foreach (var line in text.Split('\n'))
        {
            var index = line.IndexOf(marker, StringComparison.OrdinalIgnoreCase);
            if (index < 0) continue;
            value = line[(index + marker.Length)..].Trim().TrimEnd('\r', ']', ' ');
            if (value.Contains(']')) value = value[(value.LastIndexOf(']') + 1)..].Trim();
            if (value.Contains(' ')) value = value.Split(' ', StringSplitOptions.RemoveEmptyEntries)[0];
        }
        return value;
    }
}
