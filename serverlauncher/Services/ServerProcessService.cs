using System.Diagnostics;
using System.Text;

namespace NeoForgeServerManager.Services;

public sealed class ServerProcessService : IDisposable
{
    private Process? _process;
    private readonly object _gate = new();
    public event Action<string>? OutputReceived;
    public event Action<bool>? RunningChanged;
    public bool IsRunning { get { lock (_gate) return _process is { HasExited: false }; } }
    public int? ProcessId { get { lock (_gate) return _process is { HasExited: false } p ? p.Id : null; } }

    public void Start(string serverDirectory, string javaPath, string? additionalPath = null)
    {
        if (!File.Exists(Path.Combine(serverDirectory, "run.bat")))
            throw new InvalidOperationException("This folder does not contain a NeoForge run.bat. Install the server first.");
        if (!ServerFilesService.IsNeoForge1211(serverDirectory))
            throw new InvalidOperationException("This manager only starts Minecraft 1.21.1 NeoForge 21.1.x servers.");
        var eula = Path.Combine(serverDirectory, "eula.txt");
        if (!File.Exists(eula) || !File.ReadLines(eula).Any(line => line.Trim().Equals("eula=true", StringComparison.OrdinalIgnoreCase)))
            throw new InvalidOperationException("The Minecraft EULA has not been accepted for this server. Review it in the EULA section before starting.");

        lock (_gate)
        {
            if (_process is { HasExited: false }) throw new InvalidOperationException("The server is already running.");
            // OalgoCraft: launch Java with NeoForge's argument files instead of "cmd /c run.bat". run.bat ends with
            // "pause", which waits on the redirected stdin after the server exits, so the manager never saw it stop.
            // This is the same command scripts/server_loader.py and the test scripts use.
            var argsFile = OalgoPackService.FindArgsFile(serverDirectory)
                ?? throw new InvalidOperationException("NeoForge's argument file was not found in libraries/. Install the server first.");
            var resolvedJava = JavaDiscovery.ResolveExecutable(javaPath);
            var start = new ProcessStartInfo
            {
                FileName = resolvedJava,
                WorkingDirectory = serverDirectory,
                UseShellExecute = false,
                RedirectStandardInput = true,
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                CreateNoWindow = true,
                StandardOutputEncoding = Encoding.UTF8,
                StandardErrorEncoding = Encoding.UTF8
            };
            start.ArgumentList.Add("@user_jvm_args.txt");
            start.ArgumentList.Add("@" + Path.GetRelativePath(serverDirectory, argsFile).Replace('\\', '/'));
            start.ArgumentList.Add("nogui");
            var pathEntries = new[] { Path.GetDirectoryName(resolvedJava), additionalPath, Environment.GetEnvironmentVariable("PATH") }
                .Where(entry => !string.IsNullOrWhiteSpace(entry));
            start.Environment["PATH"] = string.Join(Path.PathSeparator, pathEntries);
            var launchedProcess = new Process { StartInfo = start, EnableRaisingEvents = true };
            _process = launchedProcess;
            launchedProcess.OutputDataReceived += (_, e) => { if (e.Data is not null) OutputReceived?.Invoke(e.Data); };
            launchedProcess.ErrorDataReceived += (_, e) => { if (e.Data is not null) OutputReceived?.Invoke(e.Data); };
            launchedProcess.Exited += (_, _) =>
            {
                OutputReceived?.Invoke($"Server process exited with code {launchedProcess.ExitCode}.");
                RunningChanged?.Invoke(false);
            };
            if (!launchedProcess.Start()) throw new InvalidOperationException("The server process could not be started.");
            launchedProcess.BeginOutputReadLine();
            launchedProcess.BeginErrorReadLine();
        }
        RunningChanged?.Invoke(true);
        OutputReceived?.Invoke("Starting the OalgoCraft server (first start takes 2–3 minutes; ready at 'Done (…)! For help')…");
    }

    public void SendCommand(string command)
    {
        lock (_gate)
        {
            if (_process is not { HasExited: false }) throw new InvalidOperationException("The server is not running.");
            _process.StandardInput.WriteLine(command);
            _process.StandardInput.Flush();
        }
    }

    public void RequestStop()
    {
        if (IsRunning) SendCommand("stop");
    }

    public void ForceStop()
    {
        lock (_gate)
        {
            if (_process is not { HasExited: false }) return;
            _process.Kill(entireProcessTree: true);
        }
        OutputReceived?.Invoke("Server process was force-stopped.");
    }

    public void Dispose()
    {
        lock (_gate)
        {
            _process?.Dispose();
            _process = null;
        }
    }
}
