using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using System.IO;
using OalgoCraft.Launcher.Models;

namespace OalgoCraft.Launcher.Services;

public static class AccountStore
{
    private static readonly string AccountFilePath = Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        "OalgoCraftLauncher",
        "account.json");

    public static LauncherAccount? Load()
    {
        if (!File.Exists(AccountFilePath))
            return null;

        try
        {
            using var document = JsonDocument.Parse(File.ReadAllText(AccountFilePath));
            var root = document.RootElement;
            var mode = root.GetProperty("mode").GetString();
            var name = root.GetProperty("name").GetString();
            var uuid = root.GetProperty("uuid").GetString();
            if (string.IsNullOrWhiteSpace(name) || string.IsNullOrWhiteSpace(uuid))
                return null;

            if (string.Equals(mode, "Microsoft", StringComparison.OrdinalIgnoreCase))
            {
                var protectedToken = root.GetProperty("refreshToken").GetString();
                if (string.IsNullOrWhiteSpace(protectedToken))
                    return null;
                return new LauncherAccount(AccountMode.Microsoft, name, uuid, Unprotect(protectedToken));
            }

            return string.Equals(mode, "Offline", StringComparison.OrdinalIgnoreCase)
                ? new LauncherAccount(AccountMode.Offline, name, uuid)
                : null;
        }
        catch
        {
            return null;
        }
    }

    public static LauncherAccount SaveOffline(string name)
    {
        var uuid = CreateOfflineUuid(name);
        Write(new AccountFile("Offline", name, uuid, null));
        return new LauncherAccount(AccountMode.Offline, name, uuid);
    }

    public static LauncherAccount SaveMicrosoft(string name, string uuid, string refreshToken)
    {
        if (string.IsNullOrWhiteSpace(refreshToken))
            throw new InvalidOperationException("Microsoft sign-in did not return a refresh token.");

        Write(new AccountFile("Microsoft", name, NormalizeUuid(uuid), Protect(refreshToken)));
        return new LauncherAccount(AccountMode.Microsoft, name, NormalizeUuid(uuid), refreshToken);
    }

    public static void SignOut()
    {
        if (File.Exists(AccountFilePath))
            File.Delete(AccountFilePath);
    }

    private static void Write(AccountFile account)
    {
        var directory = Path.GetDirectoryName(AccountFilePath)!;
        Directory.CreateDirectory(directory);
        var temporaryPath = AccountFilePath + ".tmp";
        File.WriteAllText(temporaryPath, JsonSerializer.Serialize(account, new JsonSerializerOptions
        {
            WriteIndented = true,
            PropertyNamingPolicy = JsonNamingPolicy.CamelCase
        }));
        File.Move(temporaryPath, AccountFilePath, overwrite: true);
    }

    private static string CreateOfflineUuid(string name)
    {
        var bytes = MD5.HashData(Encoding.UTF8.GetBytes("OfflinePlayer:" + name));
        bytes[6] = (byte)((bytes[6] & 0x0F) | 0x30);
        bytes[8] = (byte)((bytes[8] & 0x3F) | 0x80);
        var hex = Convert.ToHexString(bytes).ToLowerInvariant();
        return $"{hex[..8]}-{hex[8..12]}-{hex[12..16]}-{hex[16..20]}-{hex[20..]}";
    }

    private static string NormalizeUuid(string value)
    {
        var hex = value.Replace("-", "", StringComparison.Ordinal).Trim();
        if (hex.Length != 32)
            throw new InvalidOperationException("Minecraft returned an invalid player ID.");
        return $"{hex[..8]}-{hex[8..12]}-{hex[12..16]}-{hex[16..20]}-{hex[20..]}".ToLowerInvariant();
    }

    internal static string Protect(string value)
    {
        var inputBytes = Encoding.UTF8.GetBytes(value);
        var input = CreateBlob(inputBytes);
        try
        {
            if (!CryptProtectData(ref input, "OalgoCraft launcher account", IntPtr.Zero, IntPtr.Zero,
                    IntPtr.Zero, UiForbidden, out var output))
                throw new CryptographicException(Marshal.GetLastWin32Error());

            try
            {
                var protectedBytes = new byte[output.Size];
                Marshal.Copy(output.Data, protectedBytes, 0, output.Size);
                return Convert.ToBase64String(protectedBytes);
            }
            finally
            {
                LocalFree(output.Data);
            }
        }
        finally
        {
            Marshal.FreeHGlobal(input.Data);
        }
    }

    internal static string Unprotect(string value)
    {
        var input = CreateBlob(Convert.FromBase64String(value));
        try
        {
            if (!CryptUnprotectData(ref input, out var description, IntPtr.Zero, IntPtr.Zero,
                    IntPtr.Zero, UiForbidden, out var output))
                throw new CryptographicException(Marshal.GetLastWin32Error());

            try
            {
                var clearBytes = new byte[output.Size];
                Marshal.Copy(output.Data, clearBytes, 0, output.Size);
                return Encoding.UTF8.GetString(clearBytes);
            }
            finally
            {
                LocalFree(output.Data);
                if (description != IntPtr.Zero)
                    LocalFree(description);
            }
        }
        finally
        {
            Marshal.FreeHGlobal(input.Data);
        }
    }

    private static DataBlob CreateBlob(byte[] bytes)
    {
        var pointer = Marshal.AllocHGlobal(bytes.Length);
        Marshal.Copy(bytes, 0, pointer, bytes.Length);
        return new DataBlob { Size = bytes.Length, Data = pointer };
    }

    private const uint UiForbidden = 0x1;

    [StructLayout(LayoutKind.Sequential)]
    private struct DataBlob
    {
        public int Size;
        public IntPtr Data;
    }

    [DllImport("crypt32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool CryptProtectData(ref DataBlob input, string description, IntPtr optionalEntropy,
        IntPtr reserved, IntPtr prompt, uint flags, out DataBlob output);

    [DllImport("crypt32.dll", SetLastError = true)]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool CryptUnprotectData(ref DataBlob input, out IntPtr description, IntPtr optionalEntropy,
        IntPtr reserved, IntPtr prompt, uint flags, out DataBlob output);

    [DllImport("kernel32.dll")]
    private static extern IntPtr LocalFree(IntPtr memory);

    private sealed record AccountFile(string Mode, string Name, string Uuid, string? RefreshToken);
}
