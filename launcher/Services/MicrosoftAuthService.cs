using System.Net;
using System.Net.Http;
using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using OalgoCraft.Launcher.Models;

namespace OalgoCraft.Launcher.Services;

public sealed class MicrosoftAuthService
{
    private const string ClientId = "00000000402b5328";
    private const string DeviceCodeEndpoint = "https://login.live.com/oauth20_devicecode.srf";
    private const string TokenEndpoint = "https://login.live.com/oauth20_token.srf";
    private const string LoginScope = "XboxLive.signin offline_access";

    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(30) };

    public async Task<DeviceCodeInfo> BeginDeviceCodeAsync(CancellationToken cancellationToken)
    {
        using var response = await Http.PostAsync(DeviceCodeEndpoint,
            new FormUrlEncodedContent(new Dictionary<string, string>
            {
                ["client_id"] = ClientId,
                ["scope"] = LoginScope
            }), cancellationToken);

        using var document = await ReadJsonAsync(response, cancellationToken);
        var root = document.RootElement;
        return new DeviceCodeInfo(
            root.GetProperty("device_code").GetString() ?? throw new InvalidOperationException("Microsoft did not return a device code."),
            root.GetProperty("user_code").GetString() ?? throw new InvalidOperationException("Microsoft did not return a sign-in code."),
            GetString(root, "verification_uri") ?? GetString(root, "verification_url") ?? "https://microsoft.com/link",
            root.GetProperty("expires_in").GetInt32(),
            root.TryGetProperty("interval", out var interval) ? Math.Max(1, interval.GetInt32()) : 5);
    }

    public async Task<OAuthToken> WaitForMicrosoftTokenAsync(DeviceCodeInfo deviceCode, CancellationToken cancellationToken)
    {
        var expiresAt = DateTimeOffset.UtcNow.AddSeconds(deviceCode.ExpiresIn);
        var intervalSeconds = deviceCode.Interval;

        while (DateTimeOffset.UtcNow < expiresAt)
        {
            await Task.Delay(TimeSpan.FromSeconds(intervalSeconds), cancellationToken);
            using var response = await Http.PostAsync(TokenEndpoint,
                new FormUrlEncodedContent(new Dictionary<string, string>
                {
                    ["client_id"] = ClientId,
                    ["grant_type"] = "urn:ietf:params:oauth:grant-type:device_code",
                    ["device_code"] = deviceCode.Code
                }), cancellationToken);

            using var document = await JsonDocument.ParseAsync(await response.Content.ReadAsStreamAsync(cancellationToken),
                cancellationToken: cancellationToken);
            var root = document.RootElement;
            if (response.IsSuccessStatusCode)
            {
                var accessToken = GetString(root, "access_token");
                var refreshToken = GetString(root, "refresh_token");
                if (string.IsNullOrWhiteSpace(accessToken) || string.IsNullOrWhiteSpace(refreshToken))
                    throw new InvalidOperationException("Microsoft did not return the sign-in tokens needed for Minecraft.");
                return new OAuthToken(accessToken, refreshToken);
            }

            var error = GetString(root, "error") ?? "unknown_error";
            switch (error)
            {
                case "authorization_pending":
                    continue;
                case "slow_down":
                    intervalSeconds += 5;
                    continue;
                case "authorization_declined":
                    throw new InvalidOperationException("Microsoft sign-in was declined.");
                case "expired_token":
                    throw new InvalidOperationException("The sign-in code expired. Start again to get a new code.");
                case "bad_verification_code":
                    throw new InvalidOperationException("Microsoft rejected the sign-in code. Start again to get a new code.");
                default:
                    throw new InvalidOperationException(GetString(root, "error_description") ?? $"Microsoft sign-in failed ({error}).");
            }
        }

        throw new InvalidOperationException("The sign-in code expired. Start again to get a new code.");
    }

    public async Task<AuthenticatedMinecraft> FinishSignInAsync(OAuthToken microsoftToken, CancellationToken cancellationToken)
    {
        var session = await AuthenticateMinecraftAsync(microsoftToken.AccessToken, cancellationToken);
        return session with { RefreshToken = microsoftToken.RefreshToken };
    }

    public async Task<AuthenticatedMinecraft> RefreshAccountAsync(LauncherAccount account, CancellationToken cancellationToken)
    {
        if (account.Mode != AccountMode.Microsoft || string.IsNullOrWhiteSpace(account.RefreshToken))
            throw new InvalidOperationException("Sign in with Microsoft again before launching the game.");

        using var response = await Http.PostAsync(TokenEndpoint,
            new FormUrlEncodedContent(new Dictionary<string, string>
            {
                ["client_id"] = ClientId,
                ["grant_type"] = "refresh_token",
                ["refresh_token"] = account.RefreshToken,
                ["scope"] = LoginScope
            }), cancellationToken);
        using var document = await ReadJsonAsync(response, cancellationToken);
        var root = document.RootElement;
        var accessToken = GetString(root, "access_token");
        if (string.IsNullOrWhiteSpace(accessToken))
            throw new InvalidOperationException("Microsoft did not return an access token. Sign in again and retry.");

        var refreshToken = GetString(root, "refresh_token") ?? account.RefreshToken;
        var authenticated = await AuthenticateMinecraftAsync(accessToken, cancellationToken);
        return authenticated with { RefreshToken = refreshToken };
    }

    private static async Task<AuthenticatedMinecraft> AuthenticateMinecraftAsync(string microsoftAccessToken,
        CancellationToken cancellationToken)
    {
        using var xboxDocument = await PostJsonAsync("https://user.auth.xboxlive.com/user/authenticate", new
        {
            Properties = new
            {
                AuthMethod = "RPS",
                SiteName = "user.auth.xboxlive.com",
                RpsTicket = "d=" + microsoftAccessToken
            },
            RelyingParty = "http://auth.xboxlive.com",
            TokenType = "JWT"
        }, cancellationToken);
        var xboxRoot = xboxDocument.RootElement;
        var xboxToken = RequiredString(xboxRoot, "Token");

        using var xstsDocument = await PostJsonAsync("https://xsts.auth.xboxlive.com/xsts/authorize", new
        {
            Properties = new
            {
                SandboxId = "RETAIL",
                UserTokens = new[] { xboxToken }
            },
            RelyingParty = "rp://api.minecraftservices.com/",
            TokenType = "JWT"
        }, cancellationToken);
        var xstsRoot = xstsDocument.RootElement;
        var xstsToken = RequiredString(xstsRoot, "Token");
        var claims = xstsRoot.GetProperty("DisplayClaims").GetProperty("xui")[0];
        var userHash = RequiredString(claims, "uhs");
        var xuid = GetString(claims, "xid") ?? "";

        using var minecraftDocument = await PostJsonAsync("https://api.minecraftservices.com/authentication/login_with_xbox", new
        {
            identityToken = $"XBL3.0 x={userHash};{xstsToken}"
        }, cancellationToken);
        var minecraftToken = RequiredString(minecraftDocument.RootElement, "access_token");

        using var entitlementDocument = await GetMinecraftJsonAsync(
            "https://api.minecraftservices.com/entitlements/mcstore", minecraftToken, cancellationToken);
        var entitlementRoot = entitlementDocument.RootElement;
        if (!entitlementRoot.TryGetProperty("items", out var items) || items.ValueKind != JsonValueKind.Array || items.GetArrayLength() == 0)
            throw new InvalidOperationException("This Microsoft account does not have a Minecraft Java Edition entitlement.");

        using var profileDocument = await GetMinecraftJsonAsync(
            "https://api.minecraftservices.com/minecraft/profile", minecraftToken, cancellationToken);
        var profile = profileDocument.RootElement;
        var name = RequiredString(profile, "name");
        var uuid = RequiredString(profile, "id").Replace("-", "", StringComparison.Ordinal);
        if (uuid.Length != 32)
            throw new InvalidOperationException("Minecraft returned an invalid player profile.");

        var formattedUuid = $"{uuid[..8]}-{uuid[8..12]}-{uuid[12..16]}-{uuid[16..20]}-{uuid[20..]}".ToLowerInvariant();
        return new AuthenticatedMinecraft(
            new GameSession(name, formattedUuid, minecraftToken, "msa", xuid),
            name,
            formattedUuid,
            "");
    }

    private static async Task<JsonDocument> PostJsonAsync(string url, object payload, CancellationToken cancellationToken)
    {
        var json = JsonSerializer.Serialize(payload);
        using var request = new HttpRequestMessage(HttpMethod.Post, url)
        {
            Content = new StringContent(json, Encoding.UTF8, "application/json")
        };
        using var response = await Http.SendAsync(request, cancellationToken);
        return await ReadJsonAsync(response, cancellationToken);
    }

    private static async Task<JsonDocument> GetMinecraftJsonAsync(string url, string accessToken,
        CancellationToken cancellationToken)
    {
        using var request = new HttpRequestMessage(HttpMethod.Get, url);
        request.Headers.Authorization = new AuthenticationHeaderValue("Bearer", accessToken);
        using var response = await Http.SendAsync(request, cancellationToken);
        return await ReadJsonAsync(response, cancellationToken);
    }

    private static async Task<JsonDocument> ReadJsonAsync(HttpResponseMessage response, CancellationToken cancellationToken)
    {
        var body = await response.Content.ReadAsStringAsync(cancellationToken);
        JsonDocument document;
        try
        {
            document = JsonDocument.Parse(body);
        }
        catch (JsonException)
        {
            response.EnsureSuccessStatusCode();
            throw new InvalidOperationException("The sign-in service returned an unreadable response.");
        }

        if (response.IsSuccessStatusCode)
            return document;

        using (document)
        {
            var root = document.RootElement;
            var detail = GetString(root, "Message") ?? GetString(root, "error_description") ??
                         GetString(root, "error") ?? GetString(root, "path");
            if (response.StatusCode == HttpStatusCode.Unauthorized || response.StatusCode == HttpStatusCode.Forbidden)
                throw new InvalidOperationException("Minecraft or Xbox sign-in was refused. Check the Microsoft account, then try again.");
            throw new HttpRequestException(detail is null
                ? $"The sign-in service returned HTTP {(int)response.StatusCode}."
                : $"The sign-in service returned HTTP {(int)response.StatusCode}: {detail}");
        }
    }

    private static string RequiredString(JsonElement element, string propertyName) =>
        GetString(element, propertyName) ?? throw new InvalidOperationException($"The sign-in response is missing {propertyName}.");

    private static string? GetString(JsonElement element, string propertyName) =>
        element.TryGetProperty(propertyName, out var value) && value.ValueKind == JsonValueKind.String
            ? value.GetString()
            : null;
}

public sealed record DeviceCodeInfo(string Code, string UserCode, string VerificationUri, int ExpiresIn, int Interval);
public sealed record OAuthToken(string AccessToken, string RefreshToken);
public sealed record AuthenticatedMinecraft(GameSession Session, string Name, string Uuid, string RefreshToken);
