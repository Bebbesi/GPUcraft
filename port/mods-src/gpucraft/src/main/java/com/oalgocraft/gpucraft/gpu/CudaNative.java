package com.oalgocraft.gpucraft.gpu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * JNI bridge to {@code gpucraft_cuda.dll}.
 *
 * <p>All native methods fail gracefully with non-zero error codes when the DLL is absent
 * or CUDA is unavailable, allowing callers to fall back to CPU execution without interruption.
 */
public final class CudaNative {
    public static final int ERR_UNAVAILABLE = -1;
    public static final int ERR_LINKAGE_OR_RUNTIME = -2;
    public static final int ERR_INVALID_ARG = -3;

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

    public static int evalPerlinVolume(
            byte[] perm,
            double offsetX,
            double offsetY,
            double offsetZ,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    ) {
        if (perm == null || perm.length != 256 || outBuffer == null
                || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) {
            return ERR_UNAVAILABLE;
        }
        try {
            return evalPerlinVolume0(
                    perm, offsetX, offsetY, offsetZ,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude,
                    outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalSmearedPerlinVolume(
            byte[] perm,
            double offsetX,
            double offsetY,
            double offsetZ,
            double fudgeYScale,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    ) {
        if (perm == null || perm.length != 256 || outBuffer == null
                || sizeX <= 0 || sizeY <= 0 || sizeZ <= 0
                || (long) sizeX * sizeY * sizeZ > outBuffer.length) {
            return ERR_INVALID_ARG;
        }
        if (!loadLibrary()) {
            return ERR_UNAVAILABLE;
        }
        try {
            return evalSmearedPerlinVolume0(
                    perm, offsetX, offsetY, offsetZ, fudgeYScale,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude,
                    outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalNoiseStackVolume(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] frequencies,
            float[] layerAmplitudes,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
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
        if (!loadLibrary()) {
            return ERR_UNAVAILABLE;
        }
        try {
            return evalNoiseStackVolume0(
                    layerCount, permsFlat, offsetXs, offsetYs, offsetZs, frequencies, layerAmplitudes,
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale, yScale, amplitude,
                    outBuffer, accumulate);
        } catch (LinkageError | RuntimeException exception) {
            return ERR_LINKAGE_OR_RUNTIME;
        }
    }

    public static int evalNoiseStackBatch(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] frequencies,
            float[] layerAmplitudes,
            double[] xs,
            double[] ys,
            double[] zs,
            float[] out,
            int count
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
        if (count == 0) {
            return 0;
        }
        if (!loadLibrary()) {
            return ERR_UNAVAILABLE;
        }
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
                Path extracted = Files.createTempFile("gpucraft-cuda-", ".dll");
                Files.copy(input, extracted, StandardCopyOption.REPLACE_EXISTING);
                extracted.toFile().deleteOnExit();
                System.load(extracted.toAbsolutePath().toString());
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

    private static native String probe0();
    private static native String runKernelSmoke0();
    private static native String getLastError0();
    private static native void shutdown0();

    private static native int evalPerlinVolume0(
            byte[] perm,
            double offsetX,
            double offsetY,
            double offsetZ,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    );

    private static native int evalSmearedPerlinVolume0(
            byte[] perm,
            double offsetX,
            double offsetY,
            double offsetZ,
            double fudgeYScale,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    );

    private static native int evalNoiseStackVolume0(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] frequencies,
            float[] layerAmplitudes,
            int minBlockX,
            int minBlockY,
            int minBlockZ,
            int stepBlockX,
            int stepBlockY,
            int stepBlockZ,
            int sizeX,
            int sizeY,
            int sizeZ,
            double xzScale,
            double yScale,
            float amplitude,
            float[] outBuffer,
            boolean accumulate
    );

    private static native int evalNoiseStackBatch0(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] frequencies,
            float[] layerAmplitudes,
            double[] xs,
            double[] ys,
            double[] zs,
            float[] out,
            int count
    );
}
