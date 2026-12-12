package com.oalgocraft.core.progression;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oalgocraft.core.OalgoCraft;
import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbquests.events.ObjectCompletedEvent;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bridges FTB Quests team completion into the server-authoritative player Age. */
public final class QuestAgeProgression {
    private static final Path UNLOCKS_FILE = FMLPaths.CONFIGDIR.get()
            .resolve("oalgocraft").resolve("age_unlock_quests.json");
    private static volatile Map<Long, Integer> ageByQuestId = Map.of();
    private static volatile long lastLoadMillis;

    private QuestAgeProgression() {
    }

    public static void registerCompletionListener() {
        ObjectCompletedEvent.QUEST.register(event -> {
            int unlockedAge = ageByQuestId().getOrDefault(event.getQuest().getId(), 0);
            if (unlockedAge > AgeState.MIN_AGE) {
                for (ServerPlayer member : event.getOnlineMembers()) {
                    AgeState.unlock(member, unlockedAge);
                    if (unlockedAge == AgeState.MAX_AGE) {
                        member.getPersistentData().putBoolean("oalgocraft_boss_unlocked", true);
                    }
                }
            }
            return EventResult.pass();
        });
    }

    public static void loadUnlockMap() {
        readUnlockMap(true);
    }

    /** Raises all online members of the claimant's FTB team; the login check handles offline members. */
    public static void unlockTeam(ServerPlayer claimant, int requestedAge) {
        TeamData data = TeamData.get(claimant);
        Collection<ServerPlayer> members = data == null ? List.of(claimant) : data.getOnlineMembers();
        if (members.isEmpty()) members = List.of(claimant);
        for (ServerPlayer member : members) AgeState.unlock(member, requestedAge);
    }

    /** Returns the highest Age whose final quest is completed by this player's FTB team. */
    public static int highestCompletedAge(ServerPlayer player) {
        ServerQuestFile file = ServerQuestFile.getInstance().orElse(null);
        if (file == null) return AgeState.MIN_AGE;
        TeamData data = TeamData.get(player);
        if (data == null) return AgeState.MIN_AGE;

        int highest = AgeState.MIN_AGE;
        for (Map.Entry<Long, Integer> entry : ageByQuestId().entrySet().stream()
                .sorted(Map.Entry.comparingByValue()).toList()) {
            Quest quest = file.getQuest(entry.getKey());
            if (quest != null && data.isCompleted(quest)) highest = Math.max(highest, entry.getValue());
        }
        return highest;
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
