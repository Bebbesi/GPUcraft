package com.oalgocraft.gpucraft.pregen;

/** Memory-bounded square spiral. It yields every chunk coordinate exactly once. */
public final class ChunkSpiralCursor {
    public record Coordinate(int x, int z) {}

    public record Snapshot(int radius, long emitted, int x, int z, int dx, int dz) {}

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

    private ChunkSpiralCursor(int radius, long emitted, int x, int z, int dx, int dz) {
        this(radius);
        if (emitted < 0 || emitted > this.total) {
            throw new IllegalArgumentException("invalid emitted count: " + emitted);
        }
        this.emitted = emitted;
        this.x = x;
        this.z = z;
        this.dx = dx;
        this.dz = dz;
    }

    public static ChunkSpiralCursor restore(Snapshot snapshot) {
        return new ChunkSpiralCursor(
                snapshot.radius(),
                snapshot.emitted(),
                snapshot.x(),
                snapshot.z(),
                snapshot.dx(),
                snapshot.dz()
        );
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(radius, emitted, x, z, dx, dz);
    }

    public int radius() {
        return radius;
    }

    public synchronized boolean hasNext() {
        return emitted < total;
    }

    public long total() {
        return total;
    }

    public synchronized long emitted() {
        return emitted;
    }

    public synchronized Coordinate next() {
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
