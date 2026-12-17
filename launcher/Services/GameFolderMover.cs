using System.IO;

namespace OalgoCraft.Launcher.Services;

/// <summary>
/// Changing where the game is installed (Minecraft, NeoForge, the pack, worlds): which folder a pick means, and moving
/// an installed game there.
/// </summary>
public static class GameFolderMover
{
    public const string FolderName = "OalgoCraft";

    /// <summary>
    /// The game folder for a folder the player picked: the pick itself when it already holds an OalgoCraft install
    /// (a _client folder) or is named OalgoCraft, otherwise an OalgoCraft folder inside it. The game never shares a
    /// folder with other files, so uninstalling (which can delete the whole game folder) removes nothing else.
    /// </summary>
    public static string Resolve(string picked)
    {
        var full = Path.TrimEndingDirectorySeparator(Path.GetFullPath(picked));
        if (Directory.Exists(Path.Combine(full, "_client")) ||
            string.Equals(Path.GetFileName(full), FolderName, StringComparison.OrdinalIgnoreCase))
            return full;
        return Path.Combine(full, FolderName);
    }

    /// <summary>Why <paramref name="target"/> cannot be the game folder instead of <paramref name="current"/>; null if it can.</summary>
    public static string? Problem(string current, string target)
    {
        var from = Normalize(current);
        var to = Normalize(target);
        if (string.Equals(from, to, StringComparison.OrdinalIgnoreCase))
            return "The game is already installed there.";
        if (IsInside(to, from) || IsInside(from, to))
            return "Pick a folder that is not inside the current game folder, and does not contain it.";
        if (Path.GetPathRoot(to) is not { Length: > 0 } root || !Directory.Exists(root))
            return "That drive is not available.";
        if (IsInside(to, Normalize(Environment.GetFolderPath(Environment.SpecialFolder.Windows))) ||
            IsInside(to, Normalize(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFiles))) ||
            IsInside(to, Normalize(Environment.GetFolderPath(Environment.SpecialFolder.ProgramFilesX86))))
            return "Windows and Program Files need administrator rights. Pick another folder.";
        return null;
    }

    /// <summary>True when <paramref name="folder"/> holds files (an install the launcher made, or anything else).</summary>
    public static bool HasContent(string folder) =>
        Directory.Exists(folder) && Directory.EnumerateFileSystemEntries(folder).Any();

    /// <summary>
    /// Moves the game folder <paramref name="from"/> to <paramref name="to"/>, which must not exist or be empty. On the
    /// same drive this is a rename; across drives the files are copied, and the old folder is deleted only once every
    /// file has arrived, so a failed copy leaves the game where it was.
    /// </summary>
    public static async Task MoveAsync(string from, string to, IProgress<string> progress, CancellationToken ct)
    {
        from = Normalize(from);
        to = Normalize(to);
        if (HasContent(to))
            throw new IOException($"{to} is not empty.");
        Directory.CreateDirectory(Path.GetDirectoryName(to)!);
        if (Directory.Exists(to))
            Directory.Delete(to);

        if (string.Equals(Path.GetPathRoot(from), Path.GetPathRoot(to), StringComparison.OrdinalIgnoreCase))
        {
            progress.Report("Moving the game…");
            Directory.Move(from, to);
            return;
        }

        await Task.Run(() =>
        {
            var files = Directory.EnumerateFiles(from, "*", new EnumerationOptions
            {
                RecurseSubdirectories = true, AttributesToSkip = FileAttributes.ReparsePoint, IgnoreInaccessible = false
            }).ToList();
            var total = Math.Max(1, files.Count);
            var copied = 0;
            try
            {
                foreach (var file in files)
                {
                    ct.ThrowIfCancellationRequested();
                    var destination = Path.Combine(to, Path.GetRelativePath(from, file));
                    Directory.CreateDirectory(Path.GetDirectoryName(destination)!);
                    File.Copy(file, destination, overwrite: false);
                    if (++copied % 50 == 0 || copied == files.Count)
                        progress.Report($"Moving the game… {copied * 100 / total}%");
                }
            }
            catch
            {
                TryDelete(to); // the copy is incomplete: the game stays in the old folder
                throw;
            }
            progress.Report("Removing the old folder…");
            TryDelete(from);
        }, ct);
    }

    private static string Normalize(string path) => Path.TrimEndingDirectorySeparator(Path.GetFullPath(path));

    private static bool IsInside(string path, string folder) =>
        folder.Length > 0 && path.StartsWith(folder + Path.DirectorySeparatorChar, StringComparison.OrdinalIgnoreCase);

    private static void TryDelete(string folder)
    {
        try
        {
            if (Directory.Exists(folder))
                Directory.Delete(folder, recursive: true);
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
        }
    }
}
