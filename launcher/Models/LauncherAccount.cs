namespace OalgoCraft.Launcher.Models;

public enum AccountMode
{
    Offline,
    Microsoft
}

public sealed record LauncherAccount(AccountMode Mode, string Name, string Uuid, string? RefreshToken = null);

public sealed record GameSession(string Name, string Uuid, string AccessToken, string UserType, string Xuid);
