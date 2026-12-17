using System.Diagnostics;
using System.IO;
using System.Windows;
using Microsoft.Win32;

namespace OalgoCraft.Launcher.Services;

/// <summary>
/// The published launcher is one exe that installs itself, for the current Windows user only (no administrator
/// rights): it copies itself to %LOCALAPPDATA%\Programs\OalgoCraft, adds Desktop and Start menu shortcuts and an entry
/// in Settings → Apps so it can be uninstalled. The game goes in %LOCALAPPDATA%\OalgoCraft (or the folder chosen in the
/// launcher) on the first Play.
/// A developer build (dotnet run) is not a single file and skips all of this.
/// </summary>
public static class SelfInstaller
{
    public const string ExeName = "OalgoCraft Launcher.exe";
    private const string DisplayName = "OalgoCraft Launcher";
    private const string UninstallKey = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\OalgoCraftLauncher";

    /// <summary>
    /// Tests only: when OALGOCRAFT_TEST_ROOT is set, install, shortcuts and game data all go under that folder and the
    /// Settings → Apps entry is not written.
    /// </summary>
    public static string? TestRoot =>
        Environment.GetEnvironmentVariable("OALGOCRAFT_TEST_ROOT") is { Length: > 0 } root ? Path.GetFullPath(root) : null;

    public static string InstallDirectory => TestRoot is { } test
        ? Path.Combine(test, "Programs", "OalgoCraft")
        : Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "OalgoCraft");

    private static string DesktopFolder => TestRoot is { } test
        ? Path.Combine(test, "Desktop")
        : Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory);

    private static string StartMenuFolder => TestRoot is { } test
        ? Path.Combine(test, "StartMenu")
        : Environment.GetFolderPath(Environment.SpecialFolder.Programs);

    private static string CurrentExe => Environment.ProcessPath ?? "";

    /// <summary>A published single-file exe (an installer copy or the installed launcher), not a developer build.</summary>
#pragma warning disable IL3000 // empty in a single-file app: exactly what this asks
    public static bool IsSingleFile => string.IsNullOrEmpty(typeof(SelfInstaller).Assembly.Location);
#pragma warning restore IL3000

    public static bool IsRunningInstalled => IsSingleFile &&
        string.Equals(Path.GetDirectoryName(Path.GetFullPath(CurrentExe)), Path.GetFullPath(InstallDirectory),
            StringComparison.OrdinalIgnoreCase);

    /// <summary>True when the app should close now: it installed and started the installed copy, or uninstalled.</summary>
    public static bool HandleStartup(string[] args)
    {
        if (args.Contains("--uninstall", StringComparer.OrdinalIgnoreCase))
        {
            Uninstall();
            return true;
        }
        if (!IsSingleFile || IsRunningInstalled)
            return false;

        var target = Path.Combine(InstallDirectory, ExeName);
        var update = File.Exists(target);
        var question = update
            ? "OalgoCraft Launcher is already installed. Replace it with this version?"
            : "Install OalgoCraft Launcher on this PC?\n\n" +
              "It is added to your Desktop and Start menu. The game itself (about 3 GB) is downloaded the first time " +
              "you press Play.";
        if (MessageBox.Show(question, DisplayName, MessageBoxButton.YesNo, MessageBoxImage.Question) != MessageBoxResult.Yes)
            return true;

        try
        {
            Directory.CreateDirectory(InstallDirectory);
            File.Copy(CurrentExe, target, overwrite: true);
            CreateShortcut(Path.Combine(DesktopFolder, "OalgoCraft.lnk"), target);
            CreateShortcut(Path.Combine(StartMenuFolder, "OalgoCraft.lnk"), target);
            if (TestRoot is null)
                RegisterUninstall(target);
        }
        catch (IOException)
        {
            MessageBox.Show("OalgoCraft Launcher is open. Close it, then run this setup again.", DisplayName,
                MessageBoxButton.OK, MessageBoxImage.Warning);
            return true;
        }
        catch (Exception exception) when (exception is UnauthorizedAccessException or System.Runtime.InteropServices.COMException)
        {
            MessageBox.Show("OalgoCraft Launcher could not be installed:\n\n" + exception.Message, DisplayName,
                MessageBoxButton.OK, MessageBoxImage.Error);
            return true;
        }

        Process.Start(new ProcessStartInfo(target) { UseShellExecute = true, WorkingDirectory = InstallDirectory });
        return true;
    }

    private static void CreateShortcut(string path, string target)
    {
        Directory.CreateDirectory(Path.GetDirectoryName(path)!);
        var shellType = Type.GetTypeFromProgID("WScript.Shell")
                        ?? throw new InvalidOperationException("Windows Script Host is not available to make shortcuts.");
        dynamic shell = Activator.CreateInstance(shellType)!;
        try
        {
            dynamic link = shell.CreateShortcut(path);
            link.TargetPath = target;
            link.WorkingDirectory = Path.GetDirectoryName(target);
            link.IconLocation = target + ",0";
            link.Description = DisplayName;
            link.Save();
        }
        finally
        {
            System.Runtime.InteropServices.Marshal.FinalReleaseComObject(shell);
        }
    }

    private static void RegisterUninstall(string target)
    {
        using var key = Registry.CurrentUser.CreateSubKey(UninstallKey);
        key.SetValue("DisplayName", DisplayName);
        key.SetValue("DisplayIcon", target + ",0");
        key.SetValue("Publisher", "OalgoCraft");
        key.SetValue("DisplayVersion", typeof(SelfInstaller).Assembly.GetName().Version?.ToString(3) ?? "1.0.0");
        key.SetValue("InstallLocation", InstallDirectory);
        key.SetValue("UninstallString", $"\"{target}\" --uninstall");
        key.SetValue("NoModify", 1, RegistryValueKind.DWord);
        key.SetValue("NoRepair", 1, RegistryValueKind.DWord);
    }

    private static void Uninstall()
    {
        if (MessageBox.Show("Remove OalgoCraft Launcher from this PC?", DisplayName, MessageBoxButton.YesNo,
                MessageBoxImage.Question) != MessageBoxResult.Yes)
            return;

        var data = LauncherPaths.DataRoot;
        var deleteGame = Directory.Exists(data) && MessageBox.Show(
            "Also delete the downloaded game, including your singleplayer worlds, screenshots and settings?\n\n" + data,
            DisplayName, MessageBoxButton.YesNo, MessageBoxImage.Warning, MessageBoxResult.No) == MessageBoxResult.Yes;

        foreach (var shortcut in new[] { Path.Combine(DesktopFolder, "OalgoCraft.lnk"), Path.Combine(StartMenuFolder, "OalgoCraft.lnk") })
            TryDelete(() => File.Delete(shortcut));
        if (TestRoot is null)
            TryDelete(() => Registry.CurrentUser.DeleteSubKeyTree(UninstallKey, throwOnMissingSubKey: false));
        // Saved sign-ins (Microsoft account, OalgoCraft login) go with the launcher; tests leave the real ones alone.
        if (TestRoot is null)
            TryDelete(() => Directory.Delete(Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "OalgoCraftLauncher"), true));
        if (deleteGame)
            TryDelete(() => Directory.Delete(data, true));

        // This exe is still running, so a short-lived cmd removes its folder a moment after it exits.
        if (IsRunningInstalled)
            Process.Start(new ProcessStartInfo("cmd.exe",
                $"/c ping 127.0.0.1 -n 3 >nul & rmdir /s /q \"{InstallDirectory}\"")
            {
                CreateNoWindow = true, UseShellExecute = false, WorkingDirectory = Path.GetTempPath()
            });

        MessageBox.Show("OalgoCraft Launcher was removed." + (deleteGame || !Directory.Exists(data)
            ? "" : "\n\nThe game files are still in " + data + "."), DisplayName);
    }

    private static void TryDelete(Action delete)
    {
        try
        {
            delete();
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
        }
    }
}
