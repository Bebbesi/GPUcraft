using System.IO;
using System.Net.Http;
using System.Text;
using System.Text.Json;
using System.Windows;
using System.Windows.Media.Imaging;

namespace OalgoCraft.Launcher.Services;

/// <summary>Loads the face of a Microsoft account's skin from Mojang's session server, the same source the game uses.</summary>
public static class SkinService
{
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(10) };

    public sealed record SkinFace(BitmapSource Face, BitmapSource Hat);

    public static async Task<SkinFace?> LoadFaceAsync(string uuid, CancellationToken cancellationToken = default)
    {
        try
        {
            var id = uuid.Replace("-", "", StringComparison.Ordinal);
            using var profile = JsonDocument.Parse(await Http.GetStringAsync(
                $"https://sessionserver.mojang.com/session/minecraft/profile/{id}", cancellationToken));
            var texturesValue = profile.RootElement.GetProperty("properties").EnumerateArray()
                .First(property => property.GetProperty("name").GetString() == "textures")
                .GetProperty("value").GetString();
            if (texturesValue is null)
                return null;

            using var textures = JsonDocument.Parse(Encoding.UTF8.GetString(Convert.FromBase64String(texturesValue)));
            var skinUrl = textures.RootElement.GetProperty("textures").GetProperty("SKIN").GetProperty("url").GetString();
            if (skinUrl is null || !Uri.TryCreate(skinUrl, UriKind.Absolute, out var skinUri) ||
                !skinUri.Host.EndsWith("minecraft.net", StringComparison.OrdinalIgnoreCase))
                return null;

            // textures.minecraft.net still answers over plain http; ask for https.
            var bytes = await Http.GetByteArrayAsync(new UriBuilder(skinUri) { Scheme = "https", Port = -1 }.Uri, cancellationToken);
            var skin = new BitmapImage();
            skin.BeginInit();
            skin.CacheOption = BitmapCacheOption.OnLoad;
            skin.StreamSource = new MemoryStream(bytes);
            skin.EndInit();
            skin.Freeze();

            // Face at (8,8) and the hat overlay at (40,8), 8×8 each, in skin pixels.
            var scale = skin.PixelWidth / 64.0;
            BitmapSource Crop(int x, int y)
            {
                var crop = new CroppedBitmap(skin, new Int32Rect(
                    (int)(x * scale), (int)(y * scale), (int)(8 * scale), (int)(8 * scale)));
                crop.Freeze();
                return crop;
            }

            return new SkinFace(Crop(8, 8), Crop(40, 8));
        }
        catch
        {
            return null; // No skin is fine: the launcher shows the name's initial instead.
        }
    }
}
