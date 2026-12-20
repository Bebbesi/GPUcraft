package com.oalgocraft.gpucraft.gpu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class CudaNative {
    private static volatile boolean loadAttempted;
    private static volatile boolean loaded;
    private CudaNative() {}

    public static String probe() {
        if (!loadLibrary()) return "native CUDA bridge unavailable; build native/cuda and package its DLL";
        try {
            String[] fields = probe0().split("\\|", -1);
            if (fields.length < 5 || "ERROR".equals(fields[0])) return fields.length > 1 ? fields[1] : "CUDA driver probe failed";
            long memoryBytes = Long.parseLong(fields[3]);
            int driverVersion = Integer.parseInt(fields[4]);
            return fields[0] + " (compute " + fields[1] + "." + fields[2] + ", " + (memoryBytes / (1024L * 1024L)) + " MiB VRAM, CUDA driver API " + driverVersion + ")";
        } catch (LinkageError | RuntimeException exception) { return "CUDA probe failed: " + exception.getMessage(); }
    }

    public static String runKernelSmokeTest() {
        if (!loadLibrary()) return "CUDA C++ kernel unavailable: native bridge not loaded";
        try { return runKernelSmoke0(); }
        catch (LinkageError | RuntimeException exception) { return "CUDA C++ kernel test failed: " + exception.getMessage(); }
    }

    private static synchronized boolean loadLibrary() {
        if (loadAttempted) return loaded;
        loadAttempted = true;
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win") || !(arch.equals("amd64") || arch.equals("x86_64"))) return false;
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
        } catch (IOException | LinkageError exception) { return false; }
        try { System.loadLibrary("gpucraft_cuda"); loaded = true; }
        catch (LinkageError ignored) { loaded = false; }
        return loaded;
    }

    private static native String probe0();
    private static native String runKernelSmoke0();
}
