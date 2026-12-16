using System.Text.Json;
using System.Text.RegularExpressions;

namespace NeoForgeServerManager.Services;

/// <summary>
/// The Minecraft, NeoForge and Java versions this manager installs and starts, from scripts/platform.json in the clone
/// (built-in values when the app runs without one). The mods are pinned separately in scripts/modlist.lock.json.
/// </summary>
public static class PackPlatform
{
    public static string Minecraft { get; } = "26.4";
    public static string NeoForge { get; } = "26.4.0.32-beta";
    public static int JavaMajor { get; } = 25;

    static PackPlatform()
    {
        if (OalgoPackService.RepoRoot is not { } root) return;
        try
        {
            using var file = JsonDocument.Parse(File.ReadAllText(Path.Combine(root, "scripts", "platform.json")));
            var json = file.RootElement;
            if (json.TryGetProperty("minecraft", out var mc) && mc.GetString() is { Length: > 0 } m) Minecraft = m;
            if (json.TryGetProperty("neoforge", out var nf) && nf.GetString() is { Length: > 0 } n) NeoForge = n;
            if (json.TryGetProperty("java", out var java) && java.TryGetInt32(out var j)) JavaMajor = j;
        }
        catch (Exception e) when (e is IOException or JsonException or UnauthorizedAccessException) { }
    }

    /// <summary>NeoForge builds for this Minecraft version start with its first two numbers: 26.4 -> "26.4.".</summary>
    public static string NeoForgePrefix => string.Join('.', NeoForge.Split('.').Take(2)) + ".";

    public static bool IsTargetNeoForge(string version) => version.StartsWith(NeoForgePrefix, StringComparison.Ordinal);

    /// <summary>Sort key for NeoForge versions such as 26.4.0.32-beta: the numbers, compared as numbers.</summary>
    public static long[] SortKey(string version) =>
        Regex.Matches(version.Split('-')[0], @"\d+").Select(m => long.TryParse(m.Value, out var n) ? n : 0).ToArray();

    public static int CompareVersions(string a, string b)
    {
        var x = SortKey(a);
        var y = SortKey(b);
        for (var i = 0; i < Math.Max(x.Length, y.Length); i++)
        {
            var c = (i < x.Length ? x[i] : 0).CompareTo(i < y.Length ? y[i] : 0);
            if (c != 0) return c;
        }
        // A release sorts above its own pre-release: 26.4.0.32 > 26.4.0.32-beta.
        return (!a.Contains('-')).CompareTo(!b.Contains('-'));
    }

    public static string Label => $"Minecraft {Minecraft} with NeoForge {NeoForgePrefix}x";
}
