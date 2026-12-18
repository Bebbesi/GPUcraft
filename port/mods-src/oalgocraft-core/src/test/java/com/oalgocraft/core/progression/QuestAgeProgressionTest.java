package com.oalgocraft.core.progression;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class QuestAgeProgressionTest {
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
}
