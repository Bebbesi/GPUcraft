package com.oalgocraft.core.progression;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oalgocraft.core.OalgoCraft;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bridges FTB Quests team completion into the server-authoritative player Age.
 *
 * <p>MC 26.4 PORT GUARD: FTB Quests / Library / Teams (ARR) do not yet have NeoForge 26.4 releases on
 * {@code maven.ftb.dev} (latest is 26.1.2). Quest completion listener registration and team lookup are guarded/stubbed
 * until FTB Quests 26.4 is published; {@link #unlockTeam} falls back to unlocking the claimant directly, and
 * {@link #highestCompletedAge} returns {@link AgeState#MIN_AGE}. The unlock map loader remains active.
 */
public final class QuestAgeProgression {
    private static final Path UNLOCKS_FILE = FMLPaths.CONFIGDIR.get()
            .resolve("oalgocraft").resolve("age_unlock_quests.json");
    private static volatile Map<Long, Integer> ageByQuestId = Map.of();
    private static volatile long lastLoadMillis;

    private QuestAgeProgression() {
    }

    public static void registerCompletionListener() {
        OalgoCraft.LOG.info("[oalgocraft] FTB Quests 26.4 integration is guarded/disabled until upstream FTB Quests 26.4 is available");
    }

    public static void loadUnlockMap() {
        readUnlockMap(true);
    }

    /** Raises the claimant's Age (FTB team broadcast is guarded until FTB Quests 26.4 is available). */
    public static void unlockTeam(ServerPlayer claimant, int requestedAge) {
        AgeState.unlock(claimant, requestedAge);
    }

    /** Returns the highest Age whose final quest is completed by this player's FTB team (guarded on 26.4). */
    public static int highestCompletedAge(ServerPlayer player) {
        return AgeState.MIN_AGE;
    }

    private static Map<Long, Integer> ageByQuestId() {
        if (ageByQuestId.isEmpty() || System.currentTimeMillis() - lastLoadMillis > 30_000L) {
            readUnlockMap(false);
        }
        return ageByQuestId;
    }

    private static synchronized void readUnlockMap(boolean force) {
        if (!force && !ageByQuestId.isEmpty() && System.currentTimeMillis() - lastLoadMillis <= 30_000L) return;
        lastLoadMillis = System.currentTimeMillis();
        if (!Files.isRegularFile(UNLOCKS_FILE)) {
            OalgoCraft.LOG.warn("[oalgocraft] no FTB quest unlock map at {}; quest completion will not advance Age until it is generated",
                    UNLOCKS_FILE);
            ageByQuestId = Map.of();
            return;
        }

        try (var reader = Files.newBufferedReader(UNLOCKS_FILE, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Map<Long, Integer> parsed = new ConcurrentHashMap<>();
            for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                try {
                    int age = Integer.parseInt(entry.getKey());
                    String questHex = entry.getValue().getAsString();
                    long questId = Long.parseUnsignedLong(questHex, 16);
                    if (age > AgeState.MIN_AGE && age <= AgeState.MAX_AGE) parsed.put(questId, age);
                } catch (RuntimeException exception) {
                    OalgoCraft.LOG.warn("[oalgocraft] ignoring invalid Age unlock entry {}:{} in {}",
                            entry.getKey(), entry.getValue(), UNLOCKS_FILE);
                }
            }
            ageByQuestId = Map.copyOf(parsed);
            OalgoCraft.LOG.info("[oalgocraft] loaded {} FTB quest Age unlocks", ageByQuestId.size());
        } catch (IOException | RuntimeException exception) {
            OalgoCraft.LOG.error("[oalgocraft] could not read FTB quest unlock map {}", UNLOCKS_FILE, exception);
            ageByQuestId = Map.of();
        }
    }
}
