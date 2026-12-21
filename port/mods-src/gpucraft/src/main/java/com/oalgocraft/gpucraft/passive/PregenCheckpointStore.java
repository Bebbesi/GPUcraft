package com.oalgocraft.gpucraft.passive;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.oalgocraft.gpucraft.GpuCraft;
import com.oalgocraft.gpucraft.pregen.ChunkSpiralCursor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Atomic JSON checkpoint store for Mode 2 passive pre-generation progress
 * ({@code world/data/gpucraft_pregen_state.json}).
 */
public final class PregenCheckpointStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String CHECKPOINT_FILENAME = "gpucraft_pregen_state.json";

    public static final class DimensionCheckpoint {
        public int radiusBlocks;
        public int radiusChunks;
        public long emitted;
        public int x;
        public int z;
        public int dx;
        public int dz;
        public long completed;
        public long skippedExisting;
        public long failed;

        public DimensionCheckpoint() {}

        public DimensionCheckpoint(int radiusBlocks, ChunkSpiralCursor.Snapshot snap,
                                   long completed, long skippedExisting, long failed) {
            this.radiusBlocks = radiusBlocks;
            this.radiusChunks = snap.radius();
            this.emitted = snap.emitted();
            this.x = snap.x();
            this.z = snap.z();
            this.dx = snap.dx();
            this.dz = snap.dz();
            this.completed = completed;
            this.skippedExisting = skippedExisting;
            this.failed = failed;
        }

        public ChunkSpiralCursor.Snapshot toSnapshot() {
            return new ChunkSpiralCursor.Snapshot(radiusChunks, emitted, x, z, dx, dz);
        }
    }

    public static final class CheckpointState {
        public int schemaVersion = 2;
        public long savedAtEpochMs;
        public Map<String, DimensionCheckpoint> dimensions = new LinkedHashMap<>();
    }

    public static Path resolvePath(Path worldDir) {
        return worldDir.resolve("data").resolve(CHECKPOINT_FILENAME);
    }

    public CheckpointState load(Path checkpointFile) {
        if (checkpointFile == null || !Files.isRegularFile(checkpointFile)) {
            return new CheckpointState();
        }
        try {
            String json = Files.readString(checkpointFile, StandardCharsets.UTF_8);
            CheckpointState state = GSON.fromJson(json, CheckpointState.class);
            if (state == null || state.dimensions == null) {
                return new CheckpointState();
            }
            return state;
        } catch (IOException | RuntimeException ex) {
            GpuCraft.LOG.warn("GPUCraft could not load passive checkpoint {}: {}", checkpointFile, ex.getMessage());
            return new CheckpointState();
        }
    }

    public boolean saveAtomic(Path checkpointFile, CheckpointState state) {
        if (checkpointFile == null || state == null) {
            return false;
        }
        try {
            Path parent = checkpointFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            state.savedAtEpochMs = System.currentTimeMillis();
            String json = GSON.toJson(state);
            Path tmp = checkpointFile.resolveSibling(checkpointFile.getFileName().toString() + ".tmp");
            Files.writeString(tmp, json, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, checkpointFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, checkpointFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException ex) {
            GpuCraft.LOG.warn("GPUCraft failed saving passive checkpoint {}: {}", checkpointFile, ex.getMessage());
            return false;
        }
    }
}
