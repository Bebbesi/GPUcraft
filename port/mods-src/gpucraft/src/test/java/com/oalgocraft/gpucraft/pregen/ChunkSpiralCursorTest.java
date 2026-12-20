package com.oalgocraft.gpucraft.pregen;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChunkSpiralCursorTest {
    @Test
    void radiusZeroContainsOnlyOrigin() {
        ChunkSpiralCursor cursor = new ChunkSpiralCursor(0);

        assertTrue(cursor.hasNext());
        assertEquals(new ChunkSpiralCursor.Coordinate(0, 0), cursor.next());
        assertFalse(cursor.hasNext());
        assertEquals(1L, cursor.total());
    }

    @Test
    void radiusOneVisitsEveryCoordinateExactlyOnce() {
        ChunkSpiralCursor cursor = new ChunkSpiralCursor(1);
        Set<ChunkSpiralCursor.Coordinate> coordinates = new HashSet<>();

        while (cursor.hasNext()) {
            assertTrue(coordinates.add(cursor.next()), "duplicate coordinate");
        }

        assertEquals(9, coordinates.size());
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                assertTrue(coordinates.contains(new ChunkSpiralCursor.Coordinate(x, z)));
            }
        }
    }

    @Test
    void largerRadiusHasSquareCountAndStaysInsideBounds() {
        int radius = 8;
        ChunkSpiralCursor cursor = new ChunkSpiralCursor(radius);
        Set<ChunkSpiralCursor.Coordinate> coordinates = new HashSet<>();

        while (cursor.hasNext()) {
            ChunkSpiralCursor.Coordinate coordinate = cursor.next();
            assertTrue(Math.abs(coordinate.x()) <= radius);
            assertTrue(Math.abs(coordinate.z()) <= radius);
            assertTrue(coordinates.add(coordinate));
        }

        long diameter = 2L * radius + 1L;
        assertEquals(diameter * diameter, cursor.total());
        assertEquals(cursor.total(), coordinates.size());
    }

    @Test
    void nextAfterExhaustionFails() {
        ChunkSpiralCursor cursor = new ChunkSpiralCursor(0);
        cursor.next();

        assertThrows(IllegalStateException.class, cursor::next);
    }

    @Test
    void negativeRadiusIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ChunkSpiralCursor(-1));
    }
}
