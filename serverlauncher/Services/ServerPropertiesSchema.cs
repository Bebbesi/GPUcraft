namespace NeoForgeServerManager.Services;

public enum ServerPropertyKind
{
    String,
    Bool,
    Int,
    Enum,
    Secret
}

public sealed record ServerPropertyDef(
    string Key,
    string Category,
    ServerPropertyKind Kind,
    string DefaultValue = "",
    string[]? EnumOptions = null,
    int MinValue = int.MinValue,
    int MaxValue = int.MaxValue,
    string Description = "");

/// <summary>
/// Categorized schema covering all MC 26.4 server.properties keys plus dynamic extra-key fallback.
/// </summary>
public static class ServerPropertiesSchema
{
    public const string CatNetwork = "Rete & Accesso";
    public const string CatWorld = "Mondo & Gameplay";
    public const string CatPerformance = "Prestazioni & Chunk";
    public const string CatSecurity = "Permessi, Sicurezza & Chat";
    public const string CatRcon = "RCON, Query & Management Server";
    public const string CatResourcePack = "Resource Pack";
    public const string CatExtra = "Altre proprietà (Extra)";

    public static readonly string[] CategoryOrder =
    {
        CatNetwork,
        CatWorld,
        CatPerformance,
        CatSecurity,
        CatRcon,
        CatResourcePack,
        CatExtra
    };

    public static readonly IReadOnlyList<ServerPropertyDef> KnownProperties = new ServerPropertyDef[]
    {
        // 1. Rete & Accesso (19)
        new("motd", CatNetwork, ServerPropertyKind.String, "A Minecraft Server"),
        new("server-ip", CatNetwork, ServerPropertyKind.String, ""),
        new("server-port", CatNetwork, ServerPropertyKind.Int, "25565", null, 1, 65535),
        new("max-players", CatNetwork, ServerPropertyKind.Int, "20", null, 0, 100000),
        new("online-mode", CatNetwork, ServerPropertyKind.Bool, "true"),
        new("white-list", CatNetwork, ServerPropertyKind.Bool, "false"),
        new("enforce-whitelist", CatNetwork, ServerPropertyKind.Bool, "false"),
        new("prevent-proxy-connections", CatNetwork, ServerPropertyKind.Bool, "false"),
        new("accepts-transfers", CatNetwork, ServerPropertyKind.Bool, "false"),
        new("allowed-connection-ids", CatNetwork, ServerPropertyKind.String, ""),
        new("log-ips", CatNetwork, ServerPropertyKind.Bool, "true"),
        new("network-compression-threshold", CatNetwork, ServerPropertyKind.Int, "256", null, -1, 65536),
        new("rate-limit", CatNetwork, ServerPropertyKind.Int, "0", null, 0, 100000),
        new("use-native-transport", CatNetwork, ServerPropertyKind.Bool, "true"),
        new("enable-status", CatNetwork, ServerPropertyKind.Bool, "true"),
        new("enable-legacy-status", CatNetwork, ServerPropertyKind.Bool, "true"),
        new("hide-online-players", CatNetwork, ServerPropertyKind.Bool, "false"),
        new("status-contact-details", CatNetwork, ServerPropertyKind.String, ""),
        new("status-heartbeat-interval", CatNetwork, ServerPropertyKind.Int, "0", null, 0, 86400),

        // 2. Mondo & Gameplay (16)
        new("level-name", CatWorld, ServerPropertyKind.String, "world"),
        new("level-seed", CatWorld, ServerPropertyKind.String, ""),
        new("level-type", CatWorld, ServerPropertyKind.String, @"minecraft\:normal"),
        new("generator-settings", CatWorld, ServerPropertyKind.String, "{}"),
        new("generate-structures", CatWorld, ServerPropertyKind.Bool, "true"),
        new("difficulty", CatWorld, ServerPropertyKind.Enum, "normal", new[] { "peaceful", "easy", "normal", "hard" }),
        new("gamemode", CatWorld, ServerPropertyKind.Enum, "survival", new[] { "survival", "creative", "adventure", "spectator" }),
        new("force-gamemode", CatWorld, ServerPropertyKind.Bool, "false"),
        new("hardcore", CatWorld, ServerPropertyKind.Bool, "false"),
        new("allow-flight", CatWorld, ServerPropertyKind.Bool, "false"),
        new("spawn-protection", CatWorld, ServerPropertyKind.Int, "16", null, 0, 10000),
        new("max-world-size", CatWorld, ServerPropertyKind.Int, "29999984", null, 1, 29999984),
        new("player-idle-timeout", CatWorld, ServerPropertyKind.Int, "0", null, 0, 10080),
        new("pause-when-empty-seconds", CatWorld, ServerPropertyKind.Int, "60", null, -1, 86400),
        new("initial-enabled-packs", CatWorld, ServerPropertyKind.String, "vanilla"),
        new("initial-disabled-packs", CatWorld, ServerPropertyKind.String, ""),

        // 3. Prestazioni & Chunk (8)
        new("view-distance", CatPerformance, ServerPropertyKind.Int, "10", null, 2, 64),
        new("simulation-distance", CatPerformance, ServerPropertyKind.Int, "10", null, 2, 64),
        new("entity-broadcast-range-percentage", CatPerformance, ServerPropertyKind.Int, "100", null, 10, 1000),
        new("max-tick-time", CatPerformance, ServerPropertyKind.Int, "60000", null, -1, int.MaxValue),
        new("max-chained-neighbor-updates", CatPerformance, ServerPropertyKind.Int, "1000000", null, -1, int.MaxValue),
        new("region-file-compression", CatPerformance, ServerPropertyKind.Enum, "deflate", new[] { "deflate", "lz4", "none" }),
        new("sync-chunk-writes", CatPerformance, ServerPropertyKind.Bool, "true"),
        new("enable-jmx-monitoring", CatPerformance, ServerPropertyKind.Bool, "false"),

        // 4. Permessi, Sicurezza & Chat (12)
        new("op-permission-level", CatSecurity, ServerPropertyKind.Enum, "4", new[] { "1", "2", "3", "4" }),
        new("function-permission-level", CatSecurity, ServerPropertyKind.Enum, "2", new[] { "1", "2", "3", "4" }),
        new("broadcast-console-to-ops", CatSecurity, ServerPropertyKind.Bool, "true"),
        new("broadcast-rcon-to-ops", CatSecurity, ServerPropertyKind.Bool, "true"),
        new("enforce-secure-profile", CatSecurity, ServerPropertyKind.Bool, "true"),
        new("enable-code-of-conduct", CatSecurity, ServerPropertyKind.Bool, "false"),
        new("chat-spam-threshold-seconds", CatSecurity, ServerPropertyKind.Int, "0", null, 0, 3600),
        new("command-spam-threshold-seconds", CatSecurity, ServerPropertyKind.Int, "0", null, 0, 3600),
        new("key-rotation-period-seconds", CatSecurity, ServerPropertyKind.Int, "0", null, 0, int.MaxValue),
        new("text-filtering-config", CatSecurity, ServerPropertyKind.String, ""),
        new("text-filtering-version", CatSecurity, ServerPropertyKind.Int, "0", null, 0, 10),
        new("bug-report-link", CatSecurity, ServerPropertyKind.String, ""),

        // 5. RCON, Query & Management Server (12)
        new("enable-rcon", CatRcon, ServerPropertyKind.Bool, "false"),
        new("rcon.port", CatRcon, ServerPropertyKind.Int, "25575", null, 1, 65535),
        new("rcon.password", CatRcon, ServerPropertyKind.Secret, ""),
        new("enable-query", CatRcon, ServerPropertyKind.Bool, "false"),
        new("query.port", CatRcon, ServerPropertyKind.Int, "25565", null, 1, 65535),
        new("management-server-enabled", CatRcon, ServerPropertyKind.Bool, "false"),
        new("management-server-host", CatRcon, ServerPropertyKind.String, "localhost"),
        new("management-server-port", CatRcon, ServerPropertyKind.Int, "0", null, 0, 65535),
        new("management-server-secret", CatRcon, ServerPropertyKind.Secret, ""),
        new("management-server-tls-enabled", CatRcon, ServerPropertyKind.Bool, "true"),
        new("management-server-tls-keystore", CatRcon, ServerPropertyKind.String, ""),
        new("management-server-tls-keystore-password", CatRcon, ServerPropertyKind.Secret, ""),

        // 6. Resource Pack (5)
        new("require-resource-pack", CatResourcePack, ServerPropertyKind.Bool, "false"),
        new("resource-pack", CatResourcePack, ServerPropertyKind.String, ""),
        new("resource-pack-id", CatResourcePack, ServerPropertyKind.String, ""),
        new("resource-pack-sha1", CatResourcePack, ServerPropertyKind.String, ""),
        new("resource-pack-prompt", CatResourcePack, ServerPropertyKind.String, "")
    };

    private static readonly HashSet<string> KnownKeySet = new(
        KnownProperties.Select(p => p.Key),
        StringComparer.OrdinalIgnoreCase);

    public static bool IsKnownKey(string key) => KnownKeySet.Contains(key);

    /// <summary>
    /// Returns all known properties grouped by category, plus a dynamic "Altre proprietà (Extra)"
    /// group containing any extra keys found in the live server.properties dictionary.
    /// </summary>
    public static IReadOnlyList<(string Category, IReadOnlyList<ServerPropertyDef> Properties)> BuildGroups(
        IReadOnlyDictionary<string, string>? liveProperties)
    {
        var result = new List<(string, IReadOnlyList<ServerPropertyDef>)>();
        foreach (var cat in CategoryOrder)
        {
            if (cat == CatExtra)
            {
                if (liveProperties is null || liveProperties.Count == 0) continue;
                var extras = liveProperties.Keys
                    .Where(k => !KnownKeySet.Contains(k))
                    .OrderBy(k => k, StringComparer.OrdinalIgnoreCase)
                    .Select(k => new ServerPropertyDef(k, CatExtra, ServerPropertyKind.String, ""))
                    .ToArray();
                if (extras.Length > 0)
                    result.Add((CatExtra, extras));
            }
            else
            {
                var defs = KnownProperties.Where(p => p.Category == cat).ToArray();
                result.Add((cat, defs));
            }
        }
        return result;
    }
}
