package com.oalgocraft.core.progression;

import com.oalgocraft.core.rules.AgeRules;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class StarterBookGrantsTest {
    private static final String RULES_JSON = """
            {
              "ages": [
                {"id": 1, "name": "Primitive Age"},
                {"id": 2, "name": "Stone Age"},
                {"id": 7, "name": "Renaissance Age"},
                {"id": 16, "name": "Age of Singularity"}
              ],
              "fallback_age": 16,
              "namespaces": {
                "minecraft": 1,
                "nourished": 1,
                "alexsmobs": 2,
                "ars_nouveau": 7
              }
            }
            """;

    private final AgeRules rules = AgeRules.parse(RULES_JSON);

    @Test
    void deferredStarterBooksGrantOnceAtTheirResolvedAgeWithNoDuplicates() {
        Set<String> granted = new HashSet<>();

        // Age 1: none of the deferred locked books should spawn on first join.
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 1, granted, id -> true));
        assertTrue(granted.isEmpty());

        // Age 2: Alex's Mobs Animal Dictionary unlocks once.
        assertEquals(List.of("alexsmobs:animal_dictionary"),
                StarterBookGrants.selectBooksToGrant(rules, 2, granted, id -> true));
        // Re-running at Age 2 (re-login / repeated unlock) must NOT duplicate.
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 2, granted, id -> true));

        // Advancing to Age 7 grants Ars Nouveau Worn Notebook without re-granting Age 2.
        assertEquals(List.of("ars_nouveau:worn_notebook"),
                StarterBookGrants.selectBooksToGrant(rules, 7, granted, id -> true));
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 7, granted, id -> true));

        // Lowering to Age 1 and returning to Age 7 never duplicates already-granted books.
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 1, granted, id -> true));
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 7, granted, id -> true));

        // Age 16 grants Tinkers' Construct and Immersive Vehicles guides once.
        assertEquals(List.of(
                        "tconstruct:materials_and_you",
                        "mts:mts.handbook_car",
                        "mts:mts.handbook_plane",
                        "mts:mts.partscanner"),
                StarterBookGrants.selectBooksToGrant(rules, 16, granted, id -> true));
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(rules, 16, granted, id -> true));
    }

    @Test
    void deferredStarterBooksRespectDynamicAgesJsonChangesAndMissingMods() {
        AgeRules custom = AgeRules.parse("""
                {
                  "ages": [{"id": 1}, {"id": 4}, {"id": 9}, {"id": 16}],
                  "fallback_age": 16,
                  "namespaces": {
                    "alexsmobs": 2,
                    "tconstruct": 4,
                    "ars_nouveau": 7,
                    "mts": 9
                  }
                }
                """);
        Set<String> granted = new HashSet<>();

        // Missing item (e.g. tconstruct uninstalled) is skipped and NOT recorded as granted.
        assertEquals(List.of("alexsmobs:animal_dictionary"),
                StarterBookGrants.selectBooksToGrant(custom, 4, granted, id -> !id.startsWith("tconstruct:")));
        assertFalse(granted.contains("tconstruct:materials_and_you"));

        // Once present, tconstruct grants cleanly at Age 4 without duplicating alexsmobs.
        assertEquals(List.of("tconstruct:materials_and_you"),
                StarterBookGrants.selectBooksToGrant(custom, 4, granted, id -> true));

        // At Age 9, Ars Nouveau (Age 7) and MTS (Age 9) grant together.
        assertEquals(List.of(
                        "ars_nouveau:worn_notebook",
                        "mts:mts.handbook_car",
                        "mts:mts.handbook_plane",
                        "mts:mts.partscanner"),
                StarterBookGrants.selectBooksToGrant(custom, 9, granted, id -> true));
    }

    @Test
    void shippedAgesJsonDefersAllLockedStarterBooksAtAgeOne() throws Exception {
        Path p = Path.of("..", "..", "..", "config", "oalgocraft", "ages.json");
        if (!Files.isRegularFile(p)) return;
        AgeRules shipped = AgeRules.parse(Files.readString(p));

        Set<String> granted = new HashSet<>();
        assertEquals(List.of(), StarterBookGrants.selectBooksToGrant(shipped, 1, granted, id -> true));
        assertEquals(List.of("alexsmobs:animal_dictionary"),
                StarterBookGrants.selectBooksToGrant(shipped, 2, granted, id -> true));
    }
}
