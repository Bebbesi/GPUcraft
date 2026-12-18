package com.techoptimizer.tracking;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class RenderStateCacheTest {

    @Test
    void returnsCachedStateOnThrottledFramesWithoutNullFlicker() {
        RenderStateCache<String> cache = new RenderStateCache<>();
        BlockPos pos = new BlockPos(10, 64, 12);
        Object typeA = new Object();

        // Initially empty -> allows one extraction to populate cache
        assertNull(cache.get(pos, typeA, false));

        String extractedState = "state_frame_0";
        cache.put(pos, extractedState, typeA);

        // Subsequent throttled frames reuse the cached state instead of returning null
        String cachedFrame1 = cache.get(pos, typeA, false);
        String cachedFrame2 = cache.get(pos, typeA, false);
        assertNotNull(cachedFrame1);
        assertSame(extractedState, cachedFrame1);
        assertSame(extractedState, cachedFrame2);
    }

    @Test
    void invalidatesOnBreakProgressAndTypeChange() {
        RenderStateCache<String> cache = new RenderStateCache<>();
        BlockPos pos = new BlockPos(4, 70, -8);
        Object typeA = new Object();
        Object typeB = new Object();

        cache.put(pos, "state_A", typeA);
        assertSame("state_A", cache.get(pos, typeA, false));

        // Break progress invalidates cached state so crumbling overlay extracts fresh
        assertNull(cache.get(pos, typeA, true));
        assertEquals(0, cache.size());

        // Type change invalidates cached state
        cache.put(pos, "state_A", typeA);
        assertNull(cache.get(pos, typeB, false));
        assertEquals(0, cache.size());
    }

    @Test
    void evictsByBlockAndChunkAndClear() {
        RenderStateCache<String> cache = new RenderStateCache<>();
        BlockPos c0a = new BlockPos(2, 64, 3);    // chunk (0, 0)
        BlockPos c0b = new BlockPos(8, 65, 9);    // chunk (0, 0)
        BlockPos c1 = new BlockPos(20, 64, 20);   // chunk (1, 1)
        Object type = new Object();

        cache.put(c0a, "s0a", type);
        cache.put(c0b, "s0b", type);
        cache.put(c1, "s1", type);
        assertEquals(3, cache.size());

        cache.invalidate(c0a);
        assertNull(cache.get(c0a, type, false));
        assertEquals(2, cache.size());

        cache.invalidateChunk(0, 0);
        assertNull(cache.get(c0b, type, false));
        assertSame("s1", cache.get(c1, type, false));
        assertEquals(1, cache.size());

        cache.clear();
        assertEquals(0, cache.size());
    }

    @Test
    void overwritesExistingSlotInPlaceAndPreservesChunkEviction() {
        RenderStateCache<String> cache = new RenderStateCache<>();
        BlockPos pos = new BlockPos(5, 64, 5);
        Object type = new Object();
        cache.put(pos.asLong(), "v1", type);
        cache.put(pos.asLong(), "v2", type);
        assertEquals(1, cache.size());
        assertSame("v2", cache.get(pos.asLong(), type, false));

        cache.invalidateChunk(0, 0);
        assertEquals(0, cache.size());
        assertNull(cache.get(pos.asLong(), type, false));
    }
}
