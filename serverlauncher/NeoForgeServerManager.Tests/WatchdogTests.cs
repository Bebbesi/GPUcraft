using System.Text.Json;
using NeoForgeServerManager.Services;
using Xunit;

namespace NeoForgeServerManager.Tests;

public sealed class WatchdogTests
{
    private sealed class FakePowerController : ISystemPowerController
    {
        public TimeSpan SystemUptime { get; set; } = TimeSpan.FromHours(5) + TimeSpan.FromMinutes(12);
        public bool AutostartRegistered { get; private set; }
        public string? LastAutostartExe { get; private set; }
        public int RebootCalls { get; private set; }
        public int LastRebootDelaySeconds { get; private set; }
        public string? LastRebootComment { get; private set; }
        public int CancelCalls { get; private set; }

        public TimeSpan GetSystemUptime() => SystemUptime;
        public bool IsAutostartRegistered() => AutostartRegistered;

        public void SetAutostartRegistered(bool enabled, string exePath)
        {
            AutostartRegistered = enabled;
            LastAutostartExe = enabled ? FormatAutostartCommand(exePath) : null;
        }

        public string FormatAutostartCommand(string exePath)
            => $"\"{(exePath ?? "").Trim().Trim('"')}\" {DrakeWatchdogService.AutostartArg}";

        public void ScheduleWindowsReboot(int delaySeconds, string comment)
        {
            RebootCalls++;
            LastRebootDelaySeconds = delaySeconds;
            LastRebootComment = comment;
        }

        public void CancelWindowsReboot()
        {
            CancelCalls++;
        }
    }

    [Fact]
    public void AppSettings_Defaults_DrakeWatchdogIsDisabled()
    {
        var defaults = new AppSettings();
        Assert.True(defaults.WatchdogEnabled);
        Assert.True(defaults.WatchdogAutoRestartOnCrash);
        Assert.False(defaults.WatchdogDrakeEnabled);
        Assert.Equal(0, defaults.WatchdogDrakeRestartMinutes);
        Assert.True(defaults.WatchdogDrakeRconWarnings);
        Assert.True(defaults.WatchdogDrakeWindowsAutostart);
    }

    [Fact]
    public void AppSettings_JsonRoundTrip_PreservesAllWatchdogFields()
    {
        var original = new AppSettings
        {
            WatchdogEnabled = true,
            WatchdogAutoRestartOnCrash = false,
            WatchdogFreezeTimeoutSeconds = 240,
            WatchdogScheduledRestartMinutes = 360,
            WatchdogDrakeEnabled = true,
            WatchdogDrakeRestartMinutes = 1440,
            WatchdogDrakeRconWarnings = false,
            WatchdogDrakeWindowsAutostart = true
        };

        var json = JsonSerializer.Serialize(original);
        var restored = JsonSerializer.Deserialize<AppSettings>(json);

        Assert.NotNull(restored);
        Assert.Equal(original.WatchdogEnabled, restored!.WatchdogEnabled);
        Assert.Equal(original.WatchdogAutoRestartOnCrash, restored.WatchdogAutoRestartOnCrash);
        Assert.Equal(original.WatchdogFreezeTimeoutSeconds, restored.WatchdogFreezeTimeoutSeconds);
        Assert.Equal(original.WatchdogScheduledRestartMinutes, restored.WatchdogScheduledRestartMinutes);
        Assert.Equal(original.WatchdogDrakeEnabled, restored.WatchdogDrakeEnabled);
        Assert.Equal(original.WatchdogDrakeRestartMinutes, restored.WatchdogDrakeRestartMinutes);
        Assert.Equal(original.WatchdogDrakeRconWarnings, restored.WatchdogDrakeRconWarnings);
        Assert.Equal(original.WatchdogDrakeWindowsAutostart, restored.WatchdogDrakeWindowsAutostart);
    }

    [Theory]
    [InlineData(new[] { "--autostart-server" }, true)]
    [InlineData(new[] { "--foo", "--AUTOSTART-SERVER" }, true)]
    [InlineData(new[] { "--other" }, false)]
    [InlineData(new string[0], false)]
    public void HasAutostartArg_DetectsCliFlagCaseInsensitively(string[] args, bool expected)
    {
        Assert.Equal(expected, DrakeWatchdogService.HasAutostartArg(args));
    }

    [Fact]
    public void WindowsPowerController_FormatsAutostartRegistryCommand()
    {
        var controller = new WindowsSystemPowerController();
        var cmd = controller.FormatAutostartCommand(@"C:\OalgoCraft\OalgoCraft.Server.exe");
        Assert.Equal("\"C:\\OalgoCraft\\OalgoCraft.Server.exe\" --autostart-server", cmd);
    }

    [Fact]
    public async Task DrakeWatchdog_GracefulStopAndReboot_SavesStopsRegistersAutostartAndReboots()
    {
        var power = new FakePowerController();
        var now = new DateTimeOffset(2026, 12, 24, 19, 0, 0, TimeSpan.Zero);
        var drake = new DrakeWatchdogService(power, () => now);

        var commands = new List<string>();
        var serverRunning = true;

        var ok = await drake.ExecuteGracefulStopAndRebootAsync(
            isServerRunning: () => serverRunning,
            sendServerCommandAsync: cmd =>
            {
                commands.Add(cmd);
                if (cmd == "stop") serverRunning = false;
                return Task.CompletedTask;
            },
            exePath: @"C:\OalgoCraft\OalgoCraft.Server.exe",
            flushDelayMs: 1,
            stopTimeoutMs: 500,
            pollIntervalMs: 5,
            rebootDelaySeconds: 15);

        Assert.True(ok);
        Assert.Equal(new[] { "save-all", "stop" }, commands);
        Assert.False(serverRunning);
        Assert.True(power.AutostartRegistered);
        Assert.Equal("\"C:\\OalgoCraft\\OalgoCraft.Server.exe\" --autostart-server", power.LastAutostartExe);
        Assert.Equal(1, power.RebootCalls);
        Assert.Equal(15, power.LastRebootDelaySeconds);
        Assert.Contains("Watchdog Drake", power.LastRebootComment);
    }

    [Fact]
    public void DrakeWatchdog_Evaluate_SendsRconWarningsAndTriggersRebootAtZero()
    {
        var power = new FakePowerController { SystemUptime = TimeSpan.FromHours(3) };
        var now = new DateTimeOffset(2026, 12, 24, 19, 0, 0, TimeSpan.Zero);
        var drake = new DrakeWatchdogService(power, () => now);
        var settings = new AppSettings
        {
            WatchdogDrakeEnabled = true,
            WatchdogDrakeRestartMinutes = 10,
            WatchdogDrakeRconWarnings = true
        };

        var warnings = new List<string>();
        var rebootTriggered = 0;

        // T=0: armed & healthy (10m remaining)
        var s0 = drake.Evaluate(settings, warnings.Add, () => { rebootTriggered++; return Task.CompletedTask; });
        Assert.Equal("HEALTHY", s0.StateText);
        Assert.Equal(TimeSpan.FromHours(3), s0.SystemUptime);
        Assert.Equal(TimeSpan.FromMinutes(10), s0.NextScheduledRestartIn);
        Assert.Empty(warnings);

        // T=5m: 5-minute warning
        now = now.AddMinutes(5);
        drake.Evaluate(settings, warnings.Add, () => { rebootTriggered++; return Task.CompletedTask; });
        Assert.Single(warnings);

        // T=9m50s: 1m, 30s, 10s warnings
        now = now.AddMinutes(4).AddSeconds(50);
        drake.Evaluate(settings, warnings.Add, () => { rebootTriggered++; return Task.CompletedTask; });
        Assert.Equal(4, warnings.Count);
        Assert.Equal(0, rebootTriggered);

        // T=10m01s: triggers graceful stop + reboot
        now = now.AddSeconds(11);
        var sEnd = drake.Evaluate(settings, warnings.Add, () => { rebootTriggered++; return Task.CompletedTask; });
        Assert.Equal("REBOOTING", sEnd.StateText);
        Assert.True(sEnd.IsRebootActive);
        Assert.Equal(1, rebootTriggered);

        // Cancel pending reboot
        drake.CancelPendingReboot(settings);
        Assert.Equal(1, power.CancelCalls);
        Assert.False(drake.IsRebootInProgress);
    }

    [Fact]
    public void DrakeWatchdog_Disabled_NeverTriggersReboot()
    {
        var power = new FakePowerController();
        var now = new DateTimeOffset(2026, 12, 24, 19, 0, 0, TimeSpan.Zero);
        var drake = new DrakeWatchdogService(power, () => now);
        var settings = new AppSettings { WatchdogDrakeEnabled = false, WatchdogDrakeRestartMinutes = 5 };

        var triggered = false;
        var st = drake.Evaluate(settings, _ => { }, () => { triggered = true; return Task.CompletedTask; });
        Assert.Equal("DISABLED", st.StateText);
        Assert.Null(st.NextScheduledRestartIn);
        Assert.False(triggered);
        Assert.Equal(0, power.RebootCalls);
    }

    [Fact]
    public void OalgoCraftWatchdog_ZeroRegression_HealthyAndCrashLoopBreaker()
    {
        var wd = new ServerWatchdogService();
        var settings = new AppSettings
        {
            WatchdogEnabled = true,
            WatchdogAutoRestartOnCrash = true,
            WatchdogScheduledRestartMinutes = 60
        };
        wd.OnServerStarted(60);

        var st = wd.Evaluate(settings, true, false, true, _ => { }, () => { }, () => { });
        Assert.Equal("HEALTHY", st.StateText);
        Assert.NotNull(st.Uptime);
        Assert.NotNull(st.NextScheduledRestartIn);

        Assert.True(wd.ShouldAutoRestartAfterUnexpectedExit(settings));
        Assert.True(wd.ShouldAutoRestartAfterUnexpectedExit(settings));
        Assert.False(wd.ShouldAutoRestartAfterUnexpectedExit(settings)); // 3rd crash trips breaker
    }
}
