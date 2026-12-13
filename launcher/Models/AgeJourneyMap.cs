using System.IO;
using System.Text.Json;
using System.Windows.Media;

namespace OalgoCraft.Launcher.Models;

public sealed record AgeJourneyItem(string Number, string Name, Brush Accent)
{
    public string Label => $"Age {Number}  ·  {Name}";
}

public static class AgeJourneyMap
{
    public static IReadOnlyList<AgeJourneyItem> Load(string agesFile)
    {
        using var document = JsonDocument.Parse(File.ReadAllText(agesFile));
        return document.RootElement.GetProperty("ages").EnumerateArray().Select(entry =>
        {
            var id = entry.GetProperty("id").GetInt32();
            var fullName = entry.GetProperty("name").GetString() ?? $"Age {id}";
            var displayName = fullName.StartsWith("Age of ", StringComparison.Ordinal)
                ? fullName[7..]
                : fullName.EndsWith(" Age", StringComparison.Ordinal)
                    ? fullName[..^4]
                    : fullName;
            var color = (Color)ColorConverter.ConvertFromString(entry.GetProperty("color").GetString() ?? "#C99A47");
            var brush = new SolidColorBrush(Lift(color));
            brush.Freeze();
            return new AgeJourneyItem(id.ToString("00"), displayName, brush);
        }).ToArray();
    }

    // Some age colours are nearly black (Oblivion is #2A0F3A); on the dark launcher they would vanish.
    // Mix those toward white until they reach a minimum brightness, keeping their hue.
    private static Color Lift(Color color)
    {
        const double floor = 0.30;
        double Luma(Color c) => (0.2126 * c.R + 0.7152 * c.G + 0.0722 * c.B) / 255.0;
        var luma = Luma(color);
        if (luma >= floor)
            return color;

        var t = (floor - luma) / (1 - luma);
        byte Mix(byte channel) => (byte)Math.Round(channel + (255 - channel) * t);
        return Color.FromRgb(Mix(color.R), Mix(color.G), Mix(color.B));
    }
}
