using System.Windows;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class App : Application
{
    private static SingleInstanceGuard? _singleInstance;

    public static void ReleaseSingleInstance()
    {
        var guard = Interlocked.Exchange(ref _singleInstance, null);
        guard?.Release();
    }

    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        // The published exe is also its own installer: run from anywhere else, it installs itself and starts that copy.
        if (LauncherUpdater.FinishUpdate(e.Args) || SelfInstaller.HandleStartup(e.Args))
        {
            Shutdown();
            return;
        }
        if (!SingleInstanceGuard.ShouldBypass(e.Args))
        {
            _singleInstance = SingleInstanceGuard.TryAcquire();
            if (_singleInstance is null)
            {
                if (!SingleInstanceGuard.TryFocusExistingInstance())
                {
                    MessageBox.Show("OalgoCraft Launcher is already running.", "OalgoCraft Launcher",
                        MessageBoxButton.OK, MessageBoxImage.Information);
                }
                Shutdown();
                return;
            }
        }
        try
        {
            var logPath = System.IO.Path.Combine(LauncherPaths.FindProjectRoot().GameDirectory, "logs", "oalgocraft-launcher.log");
            DiskMaintenanceService.RotateLauncherLogSafe(logPath);
        }
        catch
        {
        }
        new MainWindow().Show();
    }

    protected override void OnExit(ExitEventArgs e)
    {
        ReleaseSingleInstance();
        base.OnExit(e);
    }
}
