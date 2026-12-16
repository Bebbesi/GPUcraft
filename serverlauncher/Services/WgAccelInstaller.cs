using System.Diagnostics;
using System.IO.Compression;
using System.Net.Http.Headers;
using System.Text.Json;
using System.Text.RegularExpressions;

namespace NeoForgeServerManager.Services;

public sealed record WgAccelInstallResult(string ReleaseTag, string AccelerationJar, string ServerLwjglJar, IReadOnlyList<string> MissingRecommendedMods);

public sealed class WgAccelInstaller
{
    private const string ReleaseApi = "https://api.github.com/repos/Arona74/wgaccel/releases/latest";
    // Recent mod releases may omit the separately versioned dedicated-server
    // LWJGL asset. The project documents that this jar is Minecraft-version
    // specific and remains valid when WGAccel itself is updated.
    private const string ServerLwjglFallbackReleaseApi = "https://api.github.com/repos/Arona74/wgaccel/releases/tags/v0.70.13";
    private static readonly HttpClient Client = new() { Timeout = TimeSpan.FromMinutes(5) };

    /// <summary>WGAccel is published for Minecraft 1.21.1 only.</summary>
    public static bool SupportsPackMinecraft => PackPlatform.Minecraft == "1.21.1";

    public async Task<WgAccelInstallResult> InstallAsync(string serverDirectory, IProgress<string> progress, CancellationToken cancellationToken = default)
    {
        if (!ServerFilesService.IsInstalled(serverDirectory)) throw new InvalidOperationException("Install or import the NeoForge server before adding a world-generation mod.");
        if (!ServerFilesService.IsTargetNeoForge(serverDirectory)) throw new InvalidOperationException($"Install a {PackPlatform.Label} server first.");
        if (!SupportsPackMinecraft) throw new InvalidOperationException(
            $"WGAccel has no build for Minecraft {PackPlatform.Minecraft} yet (only 1.21.1). It is not installed, so the server runs world generation on the CPU.");
        var mods = Path.Combine(serverDirectory, "mods");
        Directory.CreateDirectory(mods);
        var conflictingOpenCl = Directory.GetFiles(mods, "*c2me*", SearchOption.TopDirectoryOnly)
            .Any(file => Path.GetFileName(file).Contains("opts-accel-opencl", StringComparison.OrdinalIgnoreCase));
        if (conflictingOpenCl) throw new InvalidOperationException("Remove C2ME's c2me-opts-accel-opencl add-on before installing WGAccel. The two GPU world-generation paths conflict.");

        var allWgaJars = Directory.GetFiles(mods, "wgaccel-neoforge-*.jar", SearchOption.TopDirectoryOnly);
        var compatibleWgaJars = allWgaJars.Where(path => Regex.IsMatch(Path.GetFileName(path), @"\+mc1\.21\.1\.jar$", RegexOptions.IgnoreCase)).ToArray();
        if (allWgaJars.Length > 0 && compatibleWgaJars.Length == 0)
            throw new InvalidOperationException("A WGAccel jar for another Minecraft version is already present. Remove it before installing the 1.21.1 build.");
        if (compatibleWgaJars.Length > 1) throw new InvalidOperationException("More than one WGAccel 1.21.1 jar is present. Keep exactly one version before enabling GPU acceleration.");
        var presentWga = compatibleWgaJars.SingleOrDefault();
        var allServerLibraries = Directory.GetFiles(mods, "wgaccel-lwjgl-server-*.jar", SearchOption.TopDirectoryOnly);
        var compatibleServerLibraries = allServerLibraries.Where(path => Regex.IsMatch(Path.GetFileName(path), @"wgaccel-lwjgl-server-3\.3\.\d+\.jar$", RegexOptions.IgnoreCase)).ToArray();
        if (allServerLibraries.Length > 0 && compatibleServerLibraries.Length == 0)
            throw new InvalidOperationException("A WGAccel server LWJGL jar for another Minecraft generation is already present. Remove it before enabling this 1.21.1 integration.");
        if (compatibleServerLibraries.Length > 1) throw new InvalidOperationException("More than one WGAccel 1.21.1 server LWJGL jar is present. Keep exactly one version before enabling GPU acceleration.");
        var presentServerLibrary = compatibleServerLibraries.SingleOrDefault();
        var releaseTag = "installed";
        string accelerationJar;
        string serverLwjglJar;
        if (presentWga is not null && presentServerLibrary is not null)
        {
            accelerationJar = Path.GetFileName(presentWga);
            serverLwjglJar = Path.GetFileName(presentServerLibrary);
            progress.Report("WGAccel and its 1.21.1 server library are already installed.");
        }
        else
        {
            progress.Report("Checking the latest WGAccel release for NeoForge 1.21.1 files…");
            var assets = await ReadLatestAssetsAsync(cancellationToken);
            var modAsset = assets.FirstOrDefault(asset => asset.Name.StartsWith("wgaccel-neoforge-", StringComparison.OrdinalIgnoreCase)
                && asset.Name.Contains("mc1.21.1", StringComparison.OrdinalIgnoreCase) && asset.Name.EndsWith(".jar", StringComparison.OrdinalIgnoreCase));
            var lwjglAsset = assets.Where(asset => Regex.IsMatch(asset.Name, @"^wgaccel-lwjgl-server-3\.3\.\d+\.jar$", RegexOptions.IgnoreCase))
                .OrderByDescending(asset => ParseLwjglVersion(asset.Name)).FirstOrDefault();
            if (lwjglAsset is null)
            {
                progress.Report("The latest WGAccel release omits the dedicated-server library; checking the compatible 1.21.1 library release…");
                var compatibleAssets = await ReadReleaseAssetsAsync(ServerLwjglFallbackReleaseApi, cancellationToken);
                lwjglAsset = compatibleAssets.Where(asset => Regex.IsMatch(asset.Name, @"^wgaccel-lwjgl-server-3\.3\.\d+\.jar$", RegexOptions.IgnoreCase))
                    .OrderByDescending(asset => ParseLwjglVersion(asset.Name)).FirstOrDefault();
            }
            if (modAsset is null)
                throw new InvalidOperationException("The current WGAccel release does not provide a NeoForge 1.21.1 server mod.");
            if (lwjglAsset is null)
                throw new InvalidOperationException("WGAccel's latest and compatible-library releases do not provide the required 1.21.1 dedicated-server LWJGL jar.");
            releaseTag = modAsset.ReleaseTag;
            accelerationJar = presentWga is null ? SafeAssetName(modAsset.Name) : Path.GetFileName(presentWga);
            serverLwjglJar = presentServerLibrary is null ? SafeAssetName(lwjglAsset.Name) : Path.GetFileName(presentServerLibrary);
            var staging = Path.Combine(serverDirectory, ".wgaccel-downloads");
            Directory.CreateDirectory(staging);
            var stagedFiles = new List<string>();
            try
            {
                if (presentWga is null)
                {
                    var staged = Path.Combine(staging, accelerationJar + ".download");
                    await DownloadJarAsync(modAsset.DownloadUrl, staged, requireNeoForgeMetadata: true, cancellationToken);
                    stagedFiles.Add(staged);
                }
                if (presentServerLibrary is null)
                {
                    var staged = Path.Combine(staging, serverLwjglJar + ".download");
                    await DownloadJarAsync(lwjglAsset.DownloadUrl, staged, requireNeoForgeMetadata: false, cancellationToken);
                    stagedFiles.Add(staged);
                }
                progress.Report("Installing the server-side GPU module and LWJGL companion jar…");
                if (presentWga is null) File.Move(stagedFiles[0], Path.Combine(mods, accelerationJar));
                if (presentServerLibrary is null)
                {
                    var stagedLibrary = stagedFiles[^1];
                    File.Move(stagedLibrary, Path.Combine(mods, serverLwjglJar));
                }
            }
            finally
            {
                foreach (var staged in stagedFiles) if (File.Exists(staged)) File.Delete(staged);
                try { if (Directory.Exists(staging) && !Directory.EnumerateFileSystemEntries(staging).Any()) Directory.Delete(staging); } catch { }
            }
        }

        progress.Report("WGAccel files are installed. Select a compute mode in Settings to configure CUDA or NVIDIA OpenCL.");
        var missing = GetMissingRecommendedMods(mods);
        return new WgAccelInstallResult(releaseTag, accelerationJar, serverLwjglJar, missing);
    }

    public static IReadOnlyList<string> GetMissingRecommendedMods(string modsDirectory)
    {
        var files = Directory.Exists(modsDirectory)
            ? Directory.GetFiles(modsDirectory, "*.jar").Select(Path.GetFileName).Where(name => name is not null).Cast<string>().ToArray()
            : Array.Empty<string>();
        var recommended = new (string Id, string Label)[]
        {
            ("freeterraforged", "FreeTerraForged"), ("c2me", "C2ME"), ("lithium", "Lithium"), ("scalablelux", "ScalableLux"), ("ferritecore", "FerriteCore")
        };
        return recommended.Where(item => !files.Any(file => file.Contains(item.Id, StringComparison.OrdinalIgnoreCase))).Select(item => item.Label).ToArray();
    }

    private static Task<IReadOnlyList<ReleaseAsset>> ReadLatestAssetsAsync(CancellationToken cancellationToken) => ReadReleaseAssetsAsync(ReleaseApi, cancellationToken);

    private static async Task<IReadOnlyList<ReleaseAsset>> ReadReleaseAssetsAsync(string releaseApi, CancellationToken cancellationToken)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, releaseApi);
        request.Headers.UserAgent.Add(new ProductInfoHeaderValue("GPUcraft", "1.0"));
        request.Headers.Accept.Add(new MediaTypeWithQualityHeaderValue("application/vnd.github+json"));
        using var response = await Client.SendAsync(request, cancellationToken);
        response.EnsureSuccessStatusCode();
        await using var stream = await response.Content.ReadAsStreamAsync(cancellationToken);
        using var document = await JsonDocument.ParseAsync(stream, cancellationToken: cancellationToken);
        var root = document.RootElement;
        var tag = root.TryGetProperty("tag_name", out var tagNode) ? tagNode.GetString() ?? "unknown" : "unknown";
        if (!root.TryGetProperty("assets", out var assetsNode) || assetsNode.ValueKind != JsonValueKind.Array) return Array.Empty<ReleaseAsset>();
        return assetsNode.EnumerateArray().Select(asset => new ReleaseAsset(
            asset.GetProperty("name").GetString() ?? "",
            asset.GetProperty("browser_download_url").GetString() ?? "",
            tag)).Where(asset => !string.IsNullOrWhiteSpace(asset.Name) && !string.IsNullOrWhiteSpace(asset.DownloadUrl)).ToArray();
    }

    private static async Task DownloadJarAsync(string url, string destination, bool requireNeoForgeMetadata, CancellationToken cancellationToken)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var uri) || uri.Scheme != Uri.UriSchemeHttps)
            throw new InvalidOperationException("WGAccel release returned an invalid download URL.");
        using var response = await Client.GetAsync(uri, HttpCompletionOption.ResponseHeadersRead, cancellationToken);
        response.EnsureSuccessStatusCode();
        if (response.Content.Headers.ContentLength is > 200_000_000) throw new InvalidDataException("WGAccel release file is larger than expected.");
        await using (var remote = await response.Content.ReadAsStreamAsync(cancellationToken))
        await using (var local = new FileStream(destination, FileMode.Create, FileAccess.Write, FileShare.None, 65536, useAsync: true))
            await remote.CopyToAsync(local, cancellationToken);
        using var archive = ZipFile.OpenRead(destination);
        if (archive.Entries.Count == 0) throw new InvalidDataException("Downloaded WGAccel file is not a valid JAR archive.");
        if (requireNeoForgeMetadata && !archive.Entries.Any(entry => entry.FullName.Equals("META-INF/neoforge.mods.toml", StringComparison.OrdinalIgnoreCase) || entry.FullName.Equals("META-INF/mods.toml", StringComparison.OrdinalIgnoreCase)))
            throw new InvalidDataException("Downloaded WGAccel file does not contain NeoForge mod metadata.");
    }

    private static string SafeAssetName(string name)
    {
        if (Path.GetFileName(name) != name || !Regex.IsMatch(name, @"^[A-Za-z0-9._+\-]+\.jar$", RegexOptions.IgnoreCase))
            throw new InvalidDataException("WGAccel release provided an unsafe asset name.");
        return name;
    }

    private static Version ParseLwjglVersion(string name)
    {
        var match = Regex.Match(name, @"wgaccel-lwjgl-server-(?<version>\d+\.\d+\.\d+)\.jar", RegexOptions.IgnoreCase);
        return match.Success && Version.TryParse(match.Groups["version"].Value, out var version) ? version : new Version(0, 0);
    }

    private sealed record ReleaseAsset(string Name, string DownloadUrl, string ReleaseTag);
}
