package com.oalgocraft.gpucraft.pregen;

/**
 * Validated runtime configuration for {@link PregenScheduler}.
 */
public record PregenConfig(
        int maxInFlightGlobal,
        int maxInFlightPerDimension,
        int maxDispatchesPerTick,
        long throttleTickNanos,
        long pauseTickNanos,
        int maxConsecutiveErrorsPerJob
) {
    public static final PregenConfig DEFAULT = new PregenConfig(
            4,
            1,
            2,
            30_000_000L,
            40_000_000L,
            16
    );

    public PregenConfig {
        if (maxInFlightGlobal < 1 || maxInFlightGlobal > 64) {
            throw new IllegalArgumentException("maxInFlightGlobal must be between 1 and 64");
        }
        if (maxInFlightPerDimension < 1 || maxInFlightPerDimension > 16) {
            throw new IllegalArgumentException("maxInFlightPerDimension must be between 1 and 16");
        }
        if (maxDispatchesPerTick < 1 || maxDispatchesPerTick > 32) {
            throw new IllegalArgumentException("maxDispatchesPerTick must be between 1 and 32");
        }
        if (throttleTickNanos < 1_000_000L || pauseTickNanos < throttleTickNanos) {
            throw new IllegalArgumentException("pauseTickNanos must be >= throttleTickNanos >= 1 ms");
        }
        if (maxConsecutiveErrorsPerJob < 1 || maxConsecutiveErrorsPerJob > 1000) {
            throw new IllegalArgumentException("maxConsecutiveErrorsPerJob must be between 1 and 1000");
        }
    }

    public static PregenConfig ofMspt(
            int maxInFlightGlobal,
            int maxInFlightPerDimension,
            int maxDispatchesPerTick,
            double throttleMspt,
            double pauseMspt
    ) {
        return new PregenConfig(
                maxInFlightGlobal,
                maxInFlightPerDimension,
                maxDispatchesPerTick,
                Math.round(throttleMspt * 1_000_000.0),
                Math.round(pauseMspt * 1_000_000.0),
                DEFAULT.maxConsecutiveErrorsPerJob
        );
    }

    public double throttleMspt() {
        return throttleTickNanos / 1_000_000.0;
    }

    public double pauseMspt() {
        return pauseTickNanos / 1_000_000.0;
    }
}
