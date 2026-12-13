using System.IO;
using System.Text.Json;

namespace OalgoCraft.Launcher.Services;

/// <summary>Launcher preferences, kept next to the account file in %APPDATA%\OalgoCraftLauncher.</summary>
public static class LauncherSettings
{
    public const int MinMemoryGb = 4;
    public const int DefaultMemoryGb = 8;

    private static readonly string SettingsFilePath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        "OalgoCraftLauncher",
        "settings.json");

    /// <summary>The most the game may take: the computer's memory minus 2 GB for Windows, at least the minimum.</summary>
    public static int MaxMemoryGb
    {
        get
        {
            var totalGb = (int)(GC.GetGCMemoryInfo().TotalAvailableMemoryBytes / (1024L * 1024 * 1024));
            return Math.Max(MinMemoryGb, totalGb - 2);
        }
    }

    public static int MemoryGb
    {
        get
        {
            try
            {
                if (File.Exists(SettingsFilePath))
                {
                    using var document = JsonDocument.Parse(File.ReadAllText(SettingsFilePath));
                    if (document.RootElement.TryGetProperty("memoryGb", out var value) && value.TryGetInt32(out var gb))
                        return Math.Clamp(gb, MinMemoryGb, MaxMemoryGb);
                }
            }
            catch
            {
                // A damaged settings file falls back to the default.
            }

            return Math.Clamp(DefaultMemoryGb, MinMemoryGb, MaxMemoryGb);
        }
        set
        {
            Directory.CreateDirectory(Path.GetDirectoryName(SettingsFilePath)!);
            File.WriteAllText(SettingsFilePath, JsonSerializer.Serialize(new { memoryGb = Math.Clamp(value, MinMemoryGb, MaxMemoryGb) }));
        }
    }
}
