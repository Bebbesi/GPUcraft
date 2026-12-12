using System.IO;
using System.Text.Json;
using System.Windows.Media;

namespace OalgoCraft.Launcher.Models;

public sealed record AgeJourneyItem(string Number, string Name, Brush Accent);
public sealed record AgeJourneyGroup(string Range, Brush Accent, IReadOnlyList<AgeJourneyItem> Ages);

public static class AgeJourneyMap
{
    public static IReadOnlyList<AgeJourneyGroup> Load(string agesFile)
    {
        using var document = JsonDocument.Parse(File.ReadAllText(agesFile));
        var ages = document.RootElement.GetProperty("ages").EnumerateArray().Select(entry =>
        {
            var id = entry.GetProperty("id").GetInt32();
            var fullName = entry.GetProperty("name").GetString() ?? $"Age {id}";
            var displayName = fullName.StartsWith("Age of ", StringComparison.Ordinal)
                ? fullName[7..]
                : fullName.EndsWith(" Age", StringComparison.Ordinal)
                    ? fullName[..^4]
                    : fullName;
            var color = entry.GetProperty("color").GetString() ?? "#C99A47";
            var brush = new SolidColorBrush((Color)ColorConverter.ConvertFromString(color));
            brush.Freeze();
            return new AgeJourneyItem(id.ToString("00"), displayName, brush);
        }).ToArray();

        return ages.Chunk(4)
            .Select(group => new AgeJourneyGroup(
                $"AGES {group[0].Number}–{group[^1].Number}",
                group[0].Accent,
                group))
            .ToArray();
    }
}
