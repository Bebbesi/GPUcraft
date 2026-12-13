using System.Diagnostics;
using System.Net.Http;
using System.Text.RegularExpressions;
using System.Xml.Linq;

namespace NeoForgeServerManager.Services;

public sealed class NeoForgeService
{
    private const string MetadataUrl = "https://maven.neoforged.net/releases/net/neoforged/neoforge/maven-metadata.xml";
    private static readonly HttpClient Client = new() { Timeout = TimeSpan.FromMinutes(3) };

    public async Task<IReadOnlyList<string>> GetStable1211VersionsAsync(CancellationToken cancellationToken = default)
    {
        using var response = await Client.GetAsync(MetadataUrl, cancellationToken);
        response.EnsureSuccessStatusCode();
        await using var stream = await response.Content.ReadAsStreamAsync(cancellationToken);
        var document = await XDocument.LoadAsync(stream, LoadOptions.None, cancellationToken);
        return document.Descendants().Where(node => node.Name.LocalName == "version")
            .Select(node => node.Value.Trim())
            .Where(version => Regex.IsMatch(version, @"^21\.1\.\d+$"))
            .Distinct(StringComparer.Ordinal)
            .OrderByDescending(ParseVersion)
            .ToArray();
    }

    private static long ParseVersion(string version)
    {
        var parts = version.Split('.');
        return long.Parse(parts[0]) * 1_000_000_000L + long.Parse(parts[1]) * 1_000_000L + long.Parse(parts[2]);
    }

    public async Task InstallServerAsync(string version, string directory, string javaPath, IProgress<string> progress, CancellationToken cancellationToken = default)
    {
        if (!Regex.IsMatch(version, @"^21\.1\.\d+(?:-[A-Za-z0-9.-]+)?$"))
            throw new InvalidOperationException("Enter a NeoForge 21.1 build for Minecraft 1.21.1 (for example, 21.1.234). Use a stable version unless you intentionally need a beta build.");
        if (string.IsNullOrWhiteSpace(directory)) throw new InvalidOperationException("Choose a server folder first.");
        var java = await JavaDiscovery.InspectAsync(javaPath, cancellationToken);
        if (!java.IsCompatible) throw new InvalidOperationException($"NeoForge 1.21.1 requires Java 21 for this setup. Found Java {java.VersionText}.");

        Directory.CreateDirectory(directory);
        var installerName = $"neoforge-{version}-installer.jar";
        var installerPath = Path.Combine(directory, installerName);
        var installerUrl = $"https://maven.neoforged.net/releases/net/neoforged/neoforge/{version}/{installerName}";
        if (!File.Exists(installerPath))
        {
            progress.Report($"Downloading NeoForge {version} installer…");
            using var response = await Client.GetAsync(installerUrl, HttpCompletionOption.ResponseHeadersRead, cancellationToken);
            response.EnsureSuccessStatusCode();
            var temporary = installerPath + ".download";
            try
            {
                await using (var remote = await response.Content.ReadAsStreamAsync(cancellationToken))
                await using (var local = new FileStream(temporary, FileMode.Create, FileAccess.Write, FileShare.None, 81920, useAsync: true))
                {
                    await remote.CopyToAsync(local, cancellationToken);
                    await local.FlushAsync(cancellationToken);
                }
                File.Move(temporary, installerPath, true);
            }
            finally
            {
                if (File.Exists(temporary)) File.Delete(temporary);
            }
        }

        progress.Report("Running the NeoForge server installer…");
        var start = new ProcessStartInfo
        {
            FileName = javaPath,
            WorkingDirectory = directory,
            UseShellExecute = false,
            RedirectStandardOutput = true,
            RedirectStandardError = true,
            CreateNoWindow = true
        };
        start.ArgumentList.Add("-jar");
        start.ArgumentList.Add(installerPath);
        start.ArgumentList.Add("--installServer");
        using var process = Process.Start(start) ?? throw new InvalidOperationException("Could not start the NeoForge installer.");
        var output = new List<string>();
        var outputLock = new object();
        process.OutputDataReceived += (_, e) => { if (e.Data is not null) { lock (outputLock) output.Add(e.Data); progress.Report(e.Data); } };
        process.ErrorDataReceived += (_, e) => { if (e.Data is not null) { lock (outputLock) output.Add(e.Data); progress.Report(e.Data); } };
        process.BeginOutputReadLine();
        process.BeginErrorReadLine();
        await process.WaitForExitAsync(cancellationToken);
        if (process.ExitCode != 0)
        {
            string tail;
            lock (outputLock) tail = string.Join(Environment.NewLine, output.TakeLast(12));
            throw new InvalidOperationException($"NeoForge installer exited with code {process.ExitCode}. {tail}");
        }
        if (!File.Exists(Path.Combine(directory, "run.bat")))
            throw new InvalidOperationException("Installer completed but run.bat was not created. Check the installer output and selected folder.");
        progress.Report("NeoForge server installation completed. Review the EULA before starting the server.");
    }
}
