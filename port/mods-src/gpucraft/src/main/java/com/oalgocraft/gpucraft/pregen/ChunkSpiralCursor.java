package com.oalgocraft.gpucraft.pregen;

/** Memory-bounded square spiral. It yields every chunk coordinate exactly once. */
public final class ChunkSpiralCursor {
    public record Coordinate(int x, int z) {}

    private final int radius;
    private final long total;
    private long emitted;
    private int x;
    private int z;
    private int dx;
    private int dz = -1;

    public ChunkSpiralCursor(int radius) {
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be >= 0");
        }
        this.radius = radius;
        long diameter = 2L * radius + 1L;
        this.total = Math.multiplyExact(diameter, diameter);
    }

    public boolean hasNext() {
        return emitted < total;
    }

    public long total() {
        return total;
    }

    public long emitted() {
        return emitted;
    }

    public Coordinate next() {
        if (!hasNext()) {
            throw new IllegalStateException("cursor exhausted");
        }

        Coordinate result = new Coordinate(x, z);
        emitted++;

        if (hasNext()) {
            if (x == z || (x < 0 && x == -z) || (x > 0 && x == 1 - z)) {
                int oldDx = dx;
                dx = -dz;
                dz = oldDx;
            }
            x += dx;
            z += dz;
        }

        if (Math.abs(result.x()) > radius || Math.abs(result.z()) > radius) {
            throw new IllegalStateException("spiral escaped its radius");
        }
        return result;
    }
}
