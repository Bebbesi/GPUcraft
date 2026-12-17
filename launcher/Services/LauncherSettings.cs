using System.IO;
using System.Text.Json;
using System.Text.Json.Nodes;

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
        get => Read()["memoryGb"] is JsonValue value && value.TryGetValue(out int gb)
            ? Math.Clamp(gb, MinMemoryGb, MaxMemoryGb)
            : Math.Clamp(DefaultMemoryGb, MinMemoryGb, MaxMemoryGb);
        set => Write("memoryGb", JsonValue.Create(Math.Clamp(value, MinMemoryGb, MaxMemoryGb)));
    }

    /// <summary>
    /// The folder the player chose for the game (Minecraft, NeoForge, the pack, worlds), or null for the default
    /// %LOCALAPPDATA%\OalgoCraft. Only a full local path counts; anything else falls back to the default.
    /// </summary>
    public static string? GameFolder
    {
        get => Read()["gameFolder"] is JsonValue value && value.TryGetValue(out string? path) &&
               !string.IsNullOrWhiteSpace(path) && Path.IsPathFullyQualified(path)
            ? Path.GetFullPath(path)
            : null;
        set => Write("gameFolder", value is null ? null : JsonValue.Create(Path.GetFullPath(value)));
    }

    private static JsonObject Read()
    {
        try
        {
            if (File.Exists(SettingsFilePath) && JsonNode.Parse(File.ReadAllText(SettingsFilePath)) is JsonObject settings)
                return settings;
        }
        catch (Exception exception) when (exception is IOException or JsonException or UnauthorizedAccessException)
        {
            // A damaged settings file falls back to the defaults.
        }
        return new JsonObject();
    }

    /// <summary>Sets one setting and keeps the others; null removes it.</summary>
    private static void Write(string key, JsonNode? value)
    {
        var settings = Read();
        if (value is null)
            settings.Remove(key);
        else
            settings[key] = value;
        Directory.CreateDirectory(Path.GetDirectoryName(SettingsFilePath)!);
        var temporary = SettingsFilePath + ".tmp";
        File.WriteAllText(temporary, settings.ToJsonString());
        File.Move(temporary, SettingsFilePath, overwrite: true);
    }
}
