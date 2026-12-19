using System.Diagnostics;
using System.IO;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;

namespace OalgoCraft.Launcher.Services;

/// <summary>
/// Keeps only one installed launcher window running per Windows user session so concurrent startups cannot
/// race self-updates or fight over the same executable. Bypassed for updater helper and uninstall invocations.
/// </summary>
public sealed class SingleInstanceGuard : IDisposable
{
    private const int SwRestore = 9;

    private Mutex? _mutex;
    private bool _owned;

    private SingleInstanceGuard(Mutex mutex, bool owned)
    {
        _mutex = mutex;
        _owned = owned;
    }

    public static string DefaultMutexName
    {
        get
        {
            if (SelfInstaller.TestRoot is { } testRoot)
            {
                var hash = Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(testRoot.ToLowerInvariant())))[..12];
                return $@"Local\OalgoCraftLauncher.SingleInstance.{hash}";
            }
            return @"Local\OalgoCraftLauncher.SingleInstance";
        }
    }

    /// <summary>True for helper/uninstall invocations that must run alongside or after an exiting launcher.</summary>
    public static bool ShouldBypass(string[] args) =>
        LauncherUpdater.IsFinishUpdateArgs(args) || SelfInstaller.IsUninstallArgs(args);

    /// <summary>
    /// Attempts to acquire the per-user launcher mutex within <paramref name="waitTimeoutMs"/>.
    /// Returns null when another launcher instance holds the mutex.
    /// </summary>
    public static SingleInstanceGuard? TryAcquire(string? mutexName = null, int waitTimeoutMs = 1500)
    {
        var name = string.IsNullOrWhiteSpace(mutexName) ? DefaultMutexName : mutexName;
        var mutex = new Mutex(initiallyOwned: false, name);
        try
        {
            bool acquired;
            try
            {
                acquired = mutex.WaitOne(Math.Max(0, waitTimeoutMs));
            }
            catch (AbandonedMutexException)
            {
                // A previous launcher process exited abnormally; the OS granted ownership to us.
                acquired = true;
            }

            if (!acquired)
            {
                mutex.Dispose();
                return null;
            }
            return new SingleInstanceGuard(mutex, owned: true);
        }
        catch
        {
            mutex.Dispose();
            throw;
        }
    }

    /// <summary>Brings an already-running instance of the same launcher executable to the foreground if possible.</summary>
    public static bool TryFocusExistingInstance(string? currentExePath = null)
    {
        var exe = currentExePath ?? Environment.ProcessPath;
        if (string.IsNullOrWhiteSpace(exe))
            return false;

        string normalizedExe;
        try
        {
            normalizedExe = Path.GetFullPath(exe);
        }
        catch (Exception exception) when (exception is ArgumentException or IOException or NotSupportedException)
        {
            return false;
        }

        var myPid = Environment.ProcessId;
        var processName = Path.GetFileNameWithoutExtension(normalizedExe);
        foreach (var proc in Process.GetProcessesByName(processName))
        {
            using (proc)
            {
                if (proc.Id == myPid)
                    continue;
                try
                {
                    var modulePath = proc.MainModule?.FileName;
                    if (string.IsNullOrWhiteSpace(modulePath))
                        continue;
                    if (!string.Equals(Path.GetFullPath(modulePath), normalizedExe, StringComparison.OrdinalIgnoreCase))
                        continue;
                    var hwnd = proc.MainWindowHandle;
                    if (hwnd == IntPtr.Zero)
                        continue;
                    if (IsIconic(hwnd))
                        ShowWindow(hwnd, SwRestore);
                    SetForegroundWindow(hwnd);
                    return true;
                }
                catch (Exception exception) when (exception is InvalidOperationException
                                                      or System.ComponentModel.Win32Exception
                                                      or NotSupportedException)
                {
                }
            }
        }
        return false;
    }

    /// <summary>Releases the mutex early (for example right before spawning a restarted launcher).</summary>
    public void Release()
    {
        var mutex = Interlocked.Exchange(ref _mutex, null);
        if (mutex is null)
            return;
        try
        {
            if (_owned)
            {
                _owned = false;
                mutex.ReleaseMutex();
            }
        }
        catch (ApplicationException)
        {
            // Release called from a different thread than the acquirer (e.g. async shutdown); Dispose still frees handle.
        }
        catch (ObjectDisposedException)
        {
        }
        finally
        {
            mutex.Dispose();
        }
    }

    public void Dispose() => Release();

    [DllImport("user32.dll")]
    private static extern bool SetForegroundWindow(IntPtr hWnd);

    [DllImport("user32.dll")]
    private static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);

    [DllImport("user32.dll")]
    private static extern bool IsIconic(IntPtr hWnd);
}
