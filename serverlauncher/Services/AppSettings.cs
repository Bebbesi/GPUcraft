using System.Text.Json;

namespace NeoForgeServerManager.Services;

public sealed class AppSettings
{
    public string ServerDirectory { get; set; } = OalgoPackService.DefaultServerDirectory;
    public string JavaPath { get; set; } = "java";
    public string NeoForgeVersion { get; set; } = "";
    public int HeapGigabytes { get; set; } = 8;   // OalgoCraft: 8 GB is the tested minimum (documentation/SERVER.md)

    // Watchdog OalgoCraft settings
    public bool WatchdogEnabled { get; set; } = true;
    public bool WatchdogAutoRestartOnCrash { get; set; } = true;
    public int WatchdogFreezeTimeoutSeconds { get; set; } = 120;
    public int WatchdogScheduledRestartMinutes { get; set; } = 0; // 0 = disabled, 1..10080 minutes

    // Watchdog OalgoCraft 5-timer customizable messages (null = default, empty/whitespace = skip)
    public const string DefaultOalgoMsg300s = "[OalgoCraft Watchdog] Scheduled server restart in 5 minute(s)!";
    public const string DefaultOalgoMsg60s = "[OalgoCraft Watchdog] Scheduled server restart in 1 minute(s)!";
    public const string DefaultOalgoMsg30s = "[OalgoCraft Watchdog] Scheduled server restart in 30 seconds!";
    public const string DefaultOalgoMsg10s = "[OalgoCraft Watchdog] Scheduled server restart in 10 seconds!";
    public const string DefaultOalgoMsg0s = "[OalgoCraft Watchdog] Scheduled server restart starting now — saving world...";

    public string? WatchdogMsg300s { get; set; } = DefaultOalgoMsg300s;
    public string? WatchdogMsg60s { get; set; } = DefaultOalgoMsg60s;
    public string? WatchdogMsg30s { get; set; } = DefaultOalgoMsg30s;
    public string? WatchdogMsg10s { get; set; } = DefaultOalgoMsg10s;
    public string? WatchdogMsg0s { get; set; } = DefaultOalgoMsg0s;

    // Watchdog Drake (Windows system reboot) settings — default DISABLED so Drake never reboots unexpectedly on first launch
    public bool WatchdogDrakeEnabled { get; set; } = false;
    public int WatchdogDrakeRestartMinutes { get; set; } = 0; // 0 = disabled, 1..43200 minutes
    public bool WatchdogDrakeRconWarnings { get; set; } = true;
    public bool WatchdogDrakeWindowsAutostart { get; set; } = true;

    // Watchdog Drake 5-timer customizable messages (null = default, empty/whitespace = skip)
    public const string DefaultDrakeMsg300s = "[Watchdog Drake] Riavvio programmato del sistema tra 5 minuti!";
    public const string DefaultDrakeMsg60s = "[Watchdog Drake] Riavvio programmato del sistema tra 1 minuto!";
    public const string DefaultDrakeMsg30s = "[Watchdog Drake] Riavvio programmato del sistema tra 30 secondi!";
    public const string DefaultDrakeMsg10s = "[Watchdog Drake] Riavvio programmato del sistema tra 10 secondi!";
    public const string DefaultDrakeMsg0s = "[Watchdog Drake] Riavvio programmato del sistema ora — salvataggio del mondo in corso...";

    public string? WatchdogDrakeMsg300s { get; set; } = DefaultDrakeMsg300s;
    public string? WatchdogDrakeMsg60s { get; set; } = DefaultDrakeMsg60s;
    public string? WatchdogDrakeMsg30s { get; set; } = DefaultDrakeMsg30s;
    public string? WatchdogDrakeMsg10s { get; set; } = DefaultDrakeMsg10s;
    public string? WatchdogDrakeMsg0s { get; set; } = DefaultDrakeMsg0s;

    public string? ResolveOalgoMessage(int seconds) => ResolveTimerMessage(seconds switch
    {
        300 => (WatchdogMsg300s, DefaultOalgoMsg300s),
        60 => (WatchdogMsg60s, DefaultOalgoMsg60s),
        30 => (WatchdogMsg30s, DefaultOalgoMsg30s),
        10 => (WatchdogMsg10s, DefaultOalgoMsg10s),
        0 => (WatchdogMsg0s, DefaultOalgoMsg0s),
        _ => (null, "")
    });

    public string? ResolveDrakeMessage(int seconds) => ResolveTimerMessage(seconds switch
    {
        300 => (WatchdogDrakeMsg300s, DefaultDrakeMsg300s),
        60 => (WatchdogDrakeMsg60s, DefaultDrakeMsg60s),
        30 => (WatchdogDrakeMsg30s, DefaultDrakeMsg30s),
        10 => (WatchdogDrakeMsg10s, DefaultDrakeMsg10s),
        0 => (WatchdogDrakeMsg0s, DefaultDrakeMsg0s),
        _ => (null, "")
    });

    public void ResetOalgoMessagesToDefaults()
    {
        WatchdogMsg300s = DefaultOalgoMsg300s;
        WatchdogMsg60s = DefaultOalgoMsg60s;
        WatchdogMsg30s = DefaultOalgoMsg30s;
        WatchdogMsg10s = DefaultOalgoMsg10s;
        WatchdogMsg0s = DefaultOalgoMsg0s;
    }

    public void ResetDrakeMessagesToDefaults()
    {
        WatchdogDrakeMsg300s = DefaultDrakeMsg300s;
        WatchdogDrakeMsg60s = DefaultDrakeMsg60s;
        WatchdogDrakeMsg30s = DefaultDrakeMsg30s;
        WatchdogDrakeMsg10s = DefaultDrakeMsg10s;
        WatchdogDrakeMsg0s = DefaultDrakeMsg0s;
    }

    private static string? ResolveTimerMessage((string? Configured, string Fallback) pair)
    {
        if (pair.Configured is null)
            return string.IsNullOrWhiteSpace(pair.Fallback) ? null : pair.Fallback;
        return string.IsNullOrWhiteSpace(pair.Configured) ? null : pair.Configured.Trim();
    }
}

public static class SettingsStore
{
    private static readonly string SettingsPath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "OalgoCraftServer", "settings.json");   // OalgoCraft: separate from client launcher settings

    public static AppSettings Load()
    {
        try
        {
            if (File.Exists(SettingsPath))
            {
                var data = JsonSerializer.Deserialize<AppSettings>(File.ReadAllText(SettingsPath));
                if (data is not null) return data;
            }
        }
        catch { }
        return new AppSettings();
    }

    public static void Save(AppSettings settings)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(SettingsPath)!);
        var tempPath = SettingsPath + ".tmp";
        File.WriteAllText(tempPath, JsonSerializer.Serialize(settings, new JsonSerializerOptions { WriteIndented = true }));
        File.Move(tempPath, SettingsPath, true);
    }
}
