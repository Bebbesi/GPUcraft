using System.Diagnostics;
using System.IO;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Security.Cryptography;
using System.Text.Json;

namespace OalgoCraft.Launcher.Services;

/// <summary>
/// Keeps the installed launcher itself up to date. The latest GitHub release of Bebbesi/oalgocraft carries
/// OalgoCraft-Setup.exe next to modpack.zip; GitHub publishes the SHA-256 of every release file, so when that hash is
/// not this exe's own, a newer launcher is out. The update is downloaded beside this exe as OalgoCraft-Update.exe and
/// checked against that hash; it is then started with --finish-update, waits for this launcher to close, copies itself
/// over it and starts it. (A single-file app keeps reading parts of itself from its own path, so the running exe is
/// never renamed or replaced.) The installed launcher deletes OalgoCraft-Update.exe at its next start.
/// Only an installed launcher updates itself; a developer build never does.
/// </summary>
public sealed class LauncherUpdater : IDisposable
{
    private const string Repository = "Bebbesi/oalgocraft";
    private const string AssetName = "OalgoCraft-Setup.exe";

    public sealed record LauncherUpdate(string Tag, Uri Url, long Size, string Sha256);

    private readonly HttpClient _http;

    public LauncherUpdater() : this(new SocketsHttpHandler { ConnectTimeout = TimeSpan.FromSeconds(10) })
    {
    }

    /// <summary>With a given handler, for tests.</summary>
    public LauncherUpdater(HttpMessageHandler handler)
    {
        _http = new HttpClient(handler) { Timeout = TimeSpan.FromMinutes(15) };
        _http.DefaultRequestHeaders.UserAgent.ParseAdd("OalgoCraftLauncher/1.0");
    }

    private const string FinishArgument = "--finish-update";
    private const string UpdatePrefix = "OalgoCraft-Update";

    private static string CurrentExe => Environment.ProcessPath ?? "";
    private static string Folder => Path.GetDirectoryName(CurrentExe) ?? "";

    /// <summary>Deletes staged update exes left by previous updates. Call at start; they may still be closing, so it retries.</summary>
    public static void CleanUp()
    {
        if (string.IsNullOrEmpty(Folder) || !Directory.Exists(Folder))
            return;

        string[] stale;
        try
        {
            stale = Directory.EnumerateFiles(Folder, $"{UpdatePrefix}*.exe")
                .Concat(Directory.EnumerateFiles(Folder, $"{UpdatePrefix}*.part"))
                .Where(path => !string.Equals(path, CurrentExe, StringComparison.OrdinalIgnoreCase))
                .ToArray();
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            return;
        }

        if (stale.Length == 0)
            return;

        _ = Task.Run(async () =>
        {
            foreach (var path in stale)
            {
                for (var attempt = 0; attempt < 20 && File.Exists(path); attempt++)
                {
                    try
                    {
                        File.Delete(path);
                    }
                    catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
                    {
                        await Task.Delay(500);
                    }
                }
            }
        });
    }

    /// <summary>
    /// Second half of an update, run by the downloaded OalgoCraft-Update-*.exe: waits for the old launcher to close,
    /// copies itself over it and starts it. True when these arguments asked for that (the app then shuts down).
    /// </summary>
    public static bool FinishUpdate(string[] args)
    {
        if (args.Length < 2 || args[0] != FinishArgument)
            return false;
        var target = Path.Combine(Folder, SelfInstaller.ExeName);
        try
        {
            var parentPid = int.TryParse(args[1], out var parsed) ? parsed : (int?)null;
            WaitForLauncherProcesses(target, parentPid);

            for (var attempt = 0; ; attempt++)
            {
                try
                {
                    File.Copy(CurrentExe, target, overwrite: true);
                    break;
                }
                catch (Exception exception) when (exception is IOException or UnauthorizedAccessException && attempt < 60)
                {
                    Thread.Sleep(500); // the old launcher or AV scanner can take a moment to let go of its exe
                }
            }
            Process.Start(new ProcessStartInfo(target) { UseShellExecute = false, WorkingDirectory = Folder });
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException
                                              or System.ComponentModel.Win32Exception)
        {
            System.Windows.MessageBox.Show(
                "The OalgoCraft Launcher could not finish updating:\n" + exception.Message +
                "\n\nOpen the launcher again to retry, or download OalgoCraft-Setup.exe again.",
                "Launcher update", System.Windows.MessageBoxButton.OK, System.Windows.MessageBoxImage.Error);
        }
        return true;
    }

    private static void WaitForLauncherProcesses(string targetExe, int? parentPid)
    {
        if (parentPid is { } pid)
        {
            try
            {
                using var old = Process.GetProcessById(pid);
                if (!old.WaitForExit(20_000) && IsLauncherAt(old, targetExe))
                {
                    // The old launcher did not close by itself (it should within seconds): end it, or it would keep
                    // its exe locked and the update could never finish.
                    old.Kill();
                    old.WaitForExit(10_000);
                }
            }
            catch (Exception exception) when (exception is ArgumentException or InvalidOperationException
                                                  or System.ComponentModel.Win32Exception)
            {
                // already closed, or it closed while being checked
            }
        }

        var myPid = Environment.ProcessId;
        var processName = Path.GetFileNameWithoutExtension(targetExe);
        foreach (var proc in Process.GetProcessesByName(processName))
        {
            using (proc)
            {
                if (proc.Id == myPid || proc.Id == parentPid)
                    continue;
                try
                {
                    if (string.Equals(proc.MainModule?.FileName, targetExe, StringComparison.OrdinalIgnoreCase))
                        proc.WaitForExit(15_000);
                }
                catch (Exception exception) when (exception is InvalidOperationException
                                                      or System.ComponentModel.Win32Exception
                                                      or NotSupportedException)
                {
                    // already exited or cannot be queried
                }
            }
        }
    }

    /// <summary>True when <paramref name="process"/> runs the installed launcher exe (never end any other process).</summary>
    private static bool IsLauncherAt(Process process, string exe)
    {
        try
        {
            return string.Equals(Path.GetFullPath(process.MainModule?.FileName ?? ""), Path.GetFullPath(exe),
                StringComparison.OrdinalIgnoreCase);
        }
        catch (Exception exception) when (exception is InvalidOperationException or System.ComponentModel.Win32Exception)
        {
            return false;
        }
    }

    /// <summary>
    /// The newer launcher, or null when this one is current, the release has no launcher, this is not an installed
    /// launcher, or GitHub cannot be asked right now. Never throws for network problems: an update can wait.
    /// </summary>
    public async Task<LauncherUpdate?> CheckAsync(CancellationToken ct)
    {
        if (!SelfInstaller.IsRunningInstalled)
            return null;
        try
        {
            using var request = new HttpRequestMessage(HttpMethod.Get, $"https://api.github.com/repos/{Repository}/releases/latest");
            request.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/vnd.github+json"));
            request.Headers.Add("X-GitHub-Api-Version", "2022-11-28");
            using var cts = CancellationTokenSource.CreateLinkedTokenSource(ct);
            cts.CancelAfter(TimeSpan.FromSeconds(15));
            using var response = await _http.SendAsync(request, cts.Token);
            if (!response.IsSuccessStatusCode)
                return null;
            using var document = JsonDocument.Parse(await response.Content.ReadAsStringAsync(cts.Token));
            var root = document.RootElement;
            foreach (var asset in root.GetProperty("assets").EnumerateArray())
            {
                if (!string.Equals(asset.GetProperty("name").GetString(), AssetName, StringComparison.OrdinalIgnoreCase))
                    continue;
                var digest = asset.TryGetProperty("digest", out var d) ? d.GetString() ?? "" : "";
                if (!digest.StartsWith("sha256:", StringComparison.OrdinalIgnoreCase))
                    return null; // no published hash: nothing to compare with or to check the download against
                var sha256 = digest["sha256:".Length..];
                var url = new Uri(asset.GetProperty("browser_download_url").GetString()!);
                if (url.Scheme != Uri.UriSchemeHttps || !url.Host.EndsWith("github.com", StringComparison.OrdinalIgnoreCase))
                    return null;
                var mine = await Task.Run(() => HashFile(CurrentExe), ct);
                return mine.Equals(sha256, StringComparison.OrdinalIgnoreCase)
                    ? null
                    : new LauncherUpdate(root.GetProperty("tag_name").GetString() ?? "", url, asset.GetProperty("size").GetInt64(), sha256);
            }
            return null;
        }
        catch (Exception exception) when (exception is HttpRequestException or TaskCanceledException or JsonException
                                              or KeyNotFoundException or InvalidOperationException or IOException)
        {
            return null;
        }
    }

    /// <summary>Downloads and checks the update and starts it to replace this launcher. The caller then closes.</summary>
    public async Task ApplyAsync(LauncherUpdate update, IProgress<string> progress, CancellationToken ct)
    {
        var stamp = $"{Environment.ProcessId}-{Guid.NewGuid().ToString("N")[..8]}";
        var partPath = Path.Combine(Folder, $"{UpdatePrefix}-{stamp}.part");
        var stagedExe = Path.Combine(Folder, $"{UpdatePrefix}-{stamp}.exe");
        try
        {
            using (var response = await _http.GetAsync(update.Url, HttpCompletionOption.ResponseHeadersRead, ct))
            {
                response.EnsureSuccessStatusCode();
                await using var source = await response.Content.ReadAsStreamAsync(ct);
                await using var target = new FileStream(partPath, FileMode.Create, FileAccess.Write, FileShare.None, 1 << 16, true);
                var buffer = new byte[1 << 16];
                long total = 0, reported = 0;
                int read;
                while ((read = await source.ReadAsync(buffer, ct)) > 0)
                {
                    await target.WriteAsync(buffer.AsMemory(0, read), ct);
                    total += read;
                    if (total - reported >= 1 << 20)
                    {
                        reported = total;
                        progress.Report($"Updating the launcher… {total * 100 / Math.Max(1, update.Size)}%");
                    }
                }
            }

            if (!HashFile(partPath).Equals(update.Sha256, StringComparison.OrdinalIgnoreCase))
                throw new InvalidDataException("The launcher update did not match its published checksum. Try again later.");

            File.Move(partPath, stagedExe, overwrite: true);
        }
        catch (HttpRequestException exception)
        {
            TryDeleteFile(partPath);
            TryDeleteFile(stagedExe);
            throw new InvalidOperationException("The launcher update could not be downloaded. Check your internet connection.", exception);
        }
        catch
        {
            TryDeleteFile(partPath);
            TryDeleteFile(stagedExe);
            throw;
        }

        Process.Start(new ProcessStartInfo(stagedExe, $"{FinishArgument} {Environment.ProcessId}")
        {
            UseShellExecute = false, WorkingDirectory = Folder
        });
    }

    private static void TryDeleteFile(string path)
    {
        try
        {
            if (File.Exists(path))
                File.Delete(path);
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
        }
    }

    private static string HashFile(string path)
    {
        using var stream = File.OpenRead(path);
        return Convert.ToHexString(SHA256.HashData(stream));
    }

    public void Dispose() => _http.Dispose();
}
