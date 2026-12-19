using System.Windows;
using OalgoCraft.Launcher.Services;

namespace OalgoCraft.Launcher;

public partial class App : Application
{
    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        // The published exe is also its own installer: run from anywhere else, it installs itself and starts that copy.
        if (LauncherUpdater.FinishUpdate(e.Args) || SelfInstaller.HandleStartup(e.Args))
        {
            Shutdown();
            return;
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
}
