package com.oalgocraft.core.progression;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class QuestAgeProgressionTest {
    @AfterEach
    void resetCache() {
        QuestAgeProgression.resetCacheForTest();
    }

    @Test
    void parseUnlockMapParsesValidHexIdsAndSkipsInvalidEntries() {
        String raw = """
                {
                  "1": "0000000000000001",
                  "2": "4A3B2C1D0E0F1234",
                  "16": "ffffffffffffffff",
                  "17": "0000000000000099",
                  "bad_age": "1234",
                  "3": "not-hex"
                }
                """;
        Map<Long, Integer> parsed = QuestAgeProgression.parseUnlockMap(raw);
        assertEquals(2, parsed.size());
        assertEquals(2, parsed.get(Long.parseUnsignedLong("4A3B2C1D0E0F1234", 16)));
        assertEquals(16, parsed.get(-1L));
        assertFalse(parsed.containsValue(1));
        assertFalse(parsed.containsValue(17));
        assertFalse(parsed.containsValue(3));
    }

    @Test
    void readUnlockMapThrottlesMissingAndSkipsUnchangedMtime(@TempDir Path tempDir) throws Exception {
        QuestAgeProgression.resetCacheForTest();
        Path file = tempDir.resolve("age_unlock_quests.json");
        long t0 = 1_000_000L;

        // Missing file does not reload; creating it inside the reload window is throttled.
        assertFalse(QuestAgeProgression.readUnlockMap(file, false, t0));
        assertTrue(QuestAgeProgression.cachedUnlockMap().isEmpty());

        Files.writeString(file, "{\"2\": \"000000000000000a\"}");
        Files.setLastModifiedTime(file, FileTime.fromMillis(t0 + 100L));
        assertFalse(QuestAgeProgression.readUnlockMap(file, false, t0 + 1_000L),
                "Recheck inside reload interval should be throttled even when map is empty");

        // After interval elapses, new file is loaded.
        long t1 = t0 + QuestAgeProgression.RELOAD_INTERVAL_MILLIS + 1L;
        assertTrue(QuestAgeProgression.readUnlockMap(file, false, t1));
        assertEquals(Map.of(0xAL, 2), QuestAgeProgression.cachedUnlockMap());

        // After another interval with unchanged mtime and size, file is not re-read.
        long t2 = t1 + QuestAgeProgression.RELOAD_INTERVAL_MILLIS + 1L;
        assertFalse(QuestAgeProgression.readUnlockMap(file, false, t2),
                "Unchanged mtime and size should skip re-reading disk");

        // Updating mtime triggers reload after interval.
        Files.writeString(file, "{\"3\": \"000000000000000b\"}");
        Files.setLastModifiedTime(file, FileTime.fromMillis(t2 + 5_000L));
        long t3 = t2 + QuestAgeProgression.RELOAD_INTERVAL_MILLIS + 1L;
        assertTrue(QuestAgeProgression.readUnlockMap(file, false, t3));
        assertEquals(Map.of(0xBL, 3), QuestAgeProgression.cachedUnlockMap());
    }
}
