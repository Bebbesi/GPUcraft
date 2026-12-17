using System.Diagnostics;
using System.Text.RegularExpressions;

namespace NeoForgeServerManager.Services;

public sealed record JavaInfo(string Executable, string VersionText, int MajorVersion, bool IsCompatible);

public static class JavaDiscovery
{
    public static async Task<JavaInfo> InspectAsync(string executable, CancellationToken cancellationToken = default)
    {
        if (string.IsNullOrWhiteSpace(executable)) throw new InvalidOperationException("Select a Java executable first.");
        var start = new ProcessStartInfo
        {
            FileName = executable,
            UseShellExecute = false,
            RedirectStandardError = true,
            RedirectStandardOutput = true,
            CreateNoWindow = true
        };
        start.ArgumentList.Add("-version");
        using var process = Process.Start(start) ?? throw new InvalidOperationException("Java could not be started.");
        var stdoutTask = process.StandardOutput.ReadToEndAsync(cancellationToken);
        var stderrTask = process.StandardError.ReadToEndAsync(cancellationToken);
        await process.WaitForExitAsync(cancellationToken);
        var version = (await stderrTask) + " " + (await stdoutTask);
        var match = Regex.Match(version, "version \\\"(?<version>[^\\\"]+)\\\"|openjdk (?<version>\\d+(?:\\.\\d+){0,2})", RegexOptions.IgnoreCase);
        var versionText = match.Success ? match.Groups["version"].Value : version.Trim();
        var majorMatch = Regex.Match(versionText, @"^(?:1\.)?(?<major>\d+)");
        var major = majorMatch.Success && int.TryParse(majorMatch.Groups["major"].Value, out var parsed) ? parsed : -1;
        return new JavaInfo(executable, versionText, major, major >= PackPlatform.JavaMajor);
    }

    public static string? FindOnPath()
    {
        var path = Environment.GetEnvironmentVariable("PATH") ?? "";
        foreach (var directory in path.Split(Path.PathSeparator, StringSplitOptions.RemoveEmptyEntries))
        {
            var candidate = Path.Combine(directory.Trim('"'), OperatingSystem.IsWindows() ? "java.exe" : "java");
            if (File.Exists(candidate)) return candidate;
        }
        return null;
    }

    public static string ResolveExecutable(string executable)
    {
        if (File.Exists(executable)) return Path.GetFullPath(executable);
        if (string.Equals(executable, "java", StringComparison.OrdinalIgnoreCase) && FindOnPath() is { } found) return found;
        throw new FileNotFoundException("Java executable was not found. Select java.exe in Settings.", executable);
    }
}
