package com.oalgocraft.gpucraft.gpu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * JNI bridge to {@code gpucraft_cuda.dll} v2.0.
 *
 * <p>Uses deterministic content-hashed DLL extraction into {@code config/gpucraft/native/<sha16>/}
 * (falling back to temp file only if read-only) so Windows never leaks orphaned DLL copies in {@code %TEMP%}.
 * All native methods fail gracefully with non-zero error codes when the DLL is absent or CUDA is unavailable.
 */
public final class CudaNative {
    public static final int OK = 0;
    public static final int ERR_UNAVAILABLE = -1;
    public static final int ERR_LINKAGE_OR_RUNTIME = -2;
    public static final int ERR_INVALID_ARG = -3;
    public static final int ERR_VRAM_BUDGET = -10;
    public static final int ERR_HOST_VRAM_PRESSURE = -11;
    public static final int ERR_GPU_BUSY = -20;
    public static final int ERR_INVALID_HANDLE = -30;

    public record VramStats(
            long trackedVramBytes,
            long pinnedHostBytes,
            long deviceFreeBytes,
            long deviceTotalBytes,
            int activeSlots,
            int totalSlots,
            boolean vramPressurePaused
    ) {
        public static final VramStats EMPTY = new VramStats(0, 0, 0, 0, 0, 0, false);

        public double trackedVramMb() {
            return trackedVramBytes / (1024.0 * 1024.0);
        }

        public double pinnedHostMb() {
            return pinnedHostBytes / (1024.0 * 1024.0);
        }

        public double deviceFreeMb() {
            return deviceFreeBytes / (1024.0 * 1024.0);
        }

        public double deviceTotalMb() {
            return deviceTotalBytes / (1024.0 * 1024.0);
        }
    }

    private static volatile boolean loadAttempted;
    private static volatile boolean loaded;

    private CudaNative() {}

    public static boolean isLoaded() {
        return loadLibrary();
    }

    public static String probe() {
        if (!loadLibrary()) {
            return "native CUDA bridge unavailable; build native/cuda and package its DLL";
        }
        try {
            String[] fields = probe0().split("\\|", -1);
            if (fields.length < 5 || "ERROR".equals(fields[0])) {
                return fields.length > 1 ? fields[1] : "CUDA driver probe failed";
            }
            long memoryBytes = Long.parseLong(fields[3]);
            int driverVersion = Integer.parseInt(fields[4]);
            return fields[0] + " (compute " + fields[1] + "." + fields[2] + ", "
                    + (memoryBytes / (1024L * 1024L)) + " MiB VRAM, CUDA driver API " + driverVersion + ")";
        } catch (LinkageError | RuntimeException exception) {
            return "CUDA probe failed: " + exception.getMessage();
        }
    }

    public static String runKernelSmokeTest() {
        if (!loadLibrary()) {
            return "CUDA C++ kernel unavailable: native bridge not loaded";
        }
        try {
            return runKernelSmoke0();
        } catch (LinkageError | RuntimeException exception) {
            return "CUDA C++ kernel test failed: " + exception.getMessage();
        }
    }

    public static String getLastError() {
        if (!loaded) {
            return "native CUDA bridge not loaded";
        }
        try {
            String err = getLastError0();
            return err == null ? "" : err;
        } catch (LinkageError | RuntimeException exception) {
            return exception.getMessage() == null ? exception.toString() : exception.getMessage();
        }
    }

    public static void shutdown() {
        if (!loaded) {
            return;
        }
        try {
            shutdown0();
        } catch (LinkageError | RuntimeException ignored) {
        }
    }

    public static int configure(int streamCount, long vramBudgetBytes, long minFreeReserveBytes, long pinnedCapBytes) {
        if (!loadLibrary()) {
            return ERR_UNAVAILABLE;
        }
        try {
            return configure0(streamCount, vramBudgetBytes, minFreeReserveBytes, pinnedCapBytes);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static VramStats getVramStats() {
        if (!loadLibrary()) {
            return VramStats.EMPTY;
        }
        try {
            long[] stats = new long[7];
            if (getVramStats0(stats) != OK) {
                return VramStats.EMPTY;
            }
            return new VramStats(
                    stats[0], stats[1], stats[2], stats[3],
                    (int) stats[4], (int) stats[5], stats[6] != 0L
            );
        } catch (LinkageError | RuntimeException exception) {
            return VramStats.EMPTY;
        }
    }

    public static int trimIdleBuffers() {
        if (!loaded) {
            return 0;
        }
        try {
            return trimIdleBuffers0();
        } catch (LinkageError | RuntimeException exception) {
            return 0;
        }
    }

    public static int registerPerlin(byte[] perm, double ox, double oy, double oz) {
        if (perm == null || perm.length < 256) return ERR_INVALID_ARG;
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return registerPerlin0(perm, ox, oy, oz);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int registerSmearedPerlin(byte[] perm, double ox, double oy, double oz, double fudgeYScale) {
        if (perm == null || perm.length < 256 || fudgeYScale == 0.0) return ERR_INVALID_ARG;
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return registerSmearedPerlin0(perm, ox, oy, oz, fudgeYScale);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int registerNoiseStack(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes
    ) {
        if (layerCount <= 0 || permsFlat == null || permsFlat.length < layerCount * 256
                || offsetXs == null || offsetXs.length < layerCount
                || offsetYs == null || offsetYs.length < layerCount
                || offsetZs == null || offsetZs.length < layerCount
                || frequencies == null || frequencies.length < layerCount
                || layerAmplitudes == null || layerAmplitudes.length < layerCount) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return registerNoiseStack0(layerCount, permsFlat, offsetXs, offsetYs, offsetZs, frequencies, layerAmplitudes);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int registerSmearedNoiseStack(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] fudgeYScales,
            double[] frequencies, float[] layerAmplitudes
    ) {
        if (layerCount <= 0 || permsFlat == null || permsFlat.length < layerCount * 256
                || offsetXs == null || offsetXs.length < layerCount
                || offsetYs == null || offsetYs.length < layerCount
                || offsetZs == null || offsetZs.length < layerCount
                || fudgeYScales == null || fudgeYScales.length < layerCount
                || frequencies == null || frequencies.length < layerCount
                || layerAmplitudes == null || layerAmplitudes.length < layerCount) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return registerSmearedNoiseStack0(
                    layerCount, permsFlat, offsetXs, offsetYs, offsetZs, fudgeYScales, frequencies, layerAmplitudes);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int registerBiomeTree(
            int nodeCount, int[] firstChild, int[] childCount, long[] paramMin7, long[] paramMax7
    ) {
        if (nodeCount <= 0 || firstChild == null || childCount == null || paramMin7 == null || paramMax7 == null
                || firstChild.length < nodeCount || childCount.length < nodeCount
                || paramMin7.length < nodeCount * 7 || paramMax7.length < nodeCount * 7) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return registerBiomeTree0(nodeCount, firstChild, childCount, paramMin7, paramMax7);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static void evictHandle(int handle) {
        if (!loaded || handle <= 0) return;
        try {
            evictHandle0(handle);
        } catch (LinkageError | RuntimeException ignored) {
        }
    }

    public static void clearCaches() {
        if (!loaded) return;
        try {
            clearCaches0();
        } catch (LinkageError | RuntimeException ignored) {
        }
    }

    public static int evalHandleVolume(
            int handle,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate,
            boolean nonBlocking, int waitMs
    ) {
        if (handle <= 0 || outBuffer == null || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalHandleVolume0(
                    handle, minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude,
                    outBuffer, accumulate, nonBlocking, waitMs);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalHandleVolumeBatch(
            int handle,
            int batchCount,
            int[] taskInts,
            double[] taskScales,
            float[] taskAmps,
            float[] packedOut,
            int totalOutFloats,
            boolean accumulate,
            int waitMs
    ) {
        if (handle <= 0 || batchCount <= 0 || totalOutFloats <= 0
                || taskInts == null || taskInts.length < batchCount * 10
                || taskScales == null || taskScales.length < batchCount * 2
                || taskAmps == null || taskAmps.length < batchCount
                || packedOut == null || packedOut.length < totalOutFloats) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalHandleVolumeBatch0(
                    handle, batchCount, taskInts, taskScales, taskAmps,
                    packedOut, totalOutFloats, accumulate, waitMs);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalBiomeRTree(
            int treeHandle,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count,
            int[] outLeafIdx,
            boolean nonBlocking,
            int waitMs
    ) {
        if (treeHandle <= 0 || count < 0
                || temp == null || hum == null || cont == null
                || eros == null || depth == null || weird == null || outLeafIdx == null
                || temp.length < count || hum.length < count || cont.length < count
                || eros.length < count || depth.length < count || weird.length < count
                || outLeafIdx.length < count) {
            return ERR_INVALID_ARG;
        }
        if (count == 0) return OK;
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalBiomeRTree0(
                    treeHandle, temp, hum, cont, eros, depth, weird,
                    count, outLeafIdx, nonBlocking, waitMs);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    // Legacy direct-array evaluators (preserved for compatibility)
    public static int evalPerlinVolume(
            byte[] perm, double offsetX, double offsetY, double offsetZ,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate
    ) {
        if (perm == null || perm.length != 256 || outBuffer == null
                || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalPerlinVolume0(
                    perm, offsetX, offsetY, offsetZ,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude, outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalSmearedPerlinVolume(
            byte[] perm, double offsetX, double offsetY, double offsetZ, double fudgeYScale,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate
    ) {
        if (perm == null || perm.length != 256 || outBuffer == null
                || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalSmearedPerlinVolume0(
                    perm, offsetX, offsetY, offsetZ, fudgeYScale,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude, outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalNoiseStackVolume(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate
    ) {
        if (layerCount <= 0 || permsFlat == null || permsFlat.length < layerCount * 256
                || offsetXs == null || offsetXs.length < layerCount
                || offsetYs == null || offsetYs.length < layerCount
                || offsetZs == null || offsetZs.length < layerCount
                || frequencies == null || frequencies.length < layerCount
                || layerAmplitudes == null || layerAmplitudes.length < layerCount
                || outBuffer == null || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalNoiseStackVolume0(
                    layerCount, permsFlat, offsetXs, offsetYs, offsetZs, frequencies, layerAmplitudes,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude, outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalNoiseStackBatch(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes,
            double[] xs, double[] ys, double[] zs,
            float[] out, int count
    ) {
        if (layerCount <= 0 || count < 0
                || permsFlat == null || permsFlat.length < layerCount * 256
                || offsetXs == null || offsetXs.length < layerCount
                || offsetYs == null || offsetYs.length < layerCount
                || offsetZs == null || offsetZs.length < layerCount
                || frequencies == null || frequencies.length < layerCount
                || layerAmplitudes == null || layerAmplitudes.length < layerCount
                || xs == null || xs.length < count
                || ys == null || ys.length < count
                || zs == null || zs.length < count
                || out == null || out.length < count) {
            return ERR_INVALID_ARG;
        }
        if (count == 0) return OK;
        if (!loadLibrary()) return ERR_UNAVAILABLE;
        try {
            return evalNoiseStackBatch0(
                    layerCount, permsFlat, offsetXs, offsetYs, offsetZs, frequencies, layerAmplitudes,
                    xs, ys, zs, out, count);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    private static synchronized boolean loadLibrary() {
        if (loadAttempted) {
            return loaded;
        }
        loadAttempted = true;
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win") || !(arch.equals("amd64") || arch.equals("x86_64"))) {
            return false;
        }
        String resource = "/META-INF/native/windows-x86_64/gpucraft_cuda.dll";
        try (InputStream input = CudaNative.class.getResourceAsStream(resource)) {
            if (input != null) {
                byte[] dllBytes = input.readAllBytes();
                Path target = extractDeterministic(dllBytes);
                System.load(target.toAbsolutePath().toString());
                loaded = true;
                return true;
            }
        } catch (IOException | LinkageError exception) {
            return false;
        }
        try {
            System.loadLibrary("gpucraft_cuda");
            loaded = true;
        } catch (LinkageError ignored) {
            loaded = false;
        }
        return loaded;
    }

    private static Path extractDeterministic(byte[] dllBytes) throws IOException {
        String hashPrefix = sha256Prefix16(dllBytes);
        Path cacheDir = Paths.get("config", "gpucraft", "native", hashPrefix);
        Path target = cacheDir.resolve("gpucraft_cuda.dll");
        try {
            Files.createDirectories(cacheDir);
            if (!Files.exists(target) || Files.size(target) != dllBytes.length) {
                Path tmp = Files.createTempFile(cacheDir, "gpucraft_cuda-", ".tmp");
                try {
                    Files.write(tmp, dllBytes);
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException moveEx) {
                    Files.deleteIfExists(tmp);
                    if (!Files.exists(target) || Files.size(target) != dllBytes.length) {
                        throw moveEx;
                    }
                }
            }
            return target;
        } catch (IOException ignored) {
            // Read-only working directory fallback
            Path fallback = Files.createTempFile("gpucraft-cuda-", ".dll");
            Files.write(fallback, dllBytes);
            fallback.toFile().deleteOnExit();
            return fallback;
        }
    }

    private static String sha256Prefix16(byte[] data) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(data.length);
        }
    }

    private static native String probe0();
    private static native String runKernelSmoke0();
    private static native String getLastError0();
    private static native void shutdown0();

    private static native int configure0(int streamCount, long vramBudgetBytes, long minFreeReserveBytes, long pinnedCapBytes);
    private static native int getVramStats0(long[] outStats);
    private static native int trimIdleBuffers0();

    private static native int registerPerlin0(byte[] perm, double ox, double oy, double oz);
    private static native int registerSmearedPerlin0(byte[] perm, double ox, double oy, double oz, double fudgeYScale);
    private static native int registerNoiseStack0(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes);
    private static native int registerSmearedNoiseStack0(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] fudgeYScales, double[] frequencies, float[] layerAmplitudes);
    private static native int registerBiomeTree0(
            int nodeCount, int[] firstChild, int[] childCount, long[] paramMin7, long[] paramMax7);
    private static native void evictHandle0(int handle);
    private static native void clearCaches0();

    private static native int evalHandleVolume0(
            int handle,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate,
            boolean nonBlocking, int waitMs);

    private static native int evalHandleVolumeBatch0(
            int handle, int batchCount,
            int[] taskInts, double[] taskScales, float[] taskAmps,
            float[] packedOut, int totalOutFloats,
            boolean accumulate, int waitMs);

    private static native int evalBiomeRTree0(
            int treeHandle,
            float[] temp, float[] hum, float[] cont,
            float[] eros, float[] depth, float[] weird,
            int count, int[] outLeafIdx,
            boolean nonBlocking, int waitMs);

    private static native int evalPerlinVolume0(
            byte[] perm, double offsetX, double offsetY, double offsetZ,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate);

    private static native int evalSmearedPerlinVolume0(
            byte[] perm, double offsetX, double offsetY, double offsetZ, double fudgeYScale,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate);

    private static native int evalNoiseStackVolume0(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes,
            int minBlockX, int minBlockY, int minBlockZ,
            int stepBlockX, int stepBlockY, int stepBlockZ,
            int sizeX, int sizeY, int sizeZ,
            double xzScale, double yScale, float amplitude,
            float[] outBuffer, boolean accumulate);

    private static native int evalNoiseStackBatch0(
            int layerCount, byte[] permsFlat,
            double[] offsetXs, double[] offsetYs, double[] offsetZs,
            double[] frequencies, float[] layerAmplitudes,
            double[] xs, double[] ys, double[] zs,
            float[] out, int count);
}
