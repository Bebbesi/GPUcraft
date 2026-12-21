package com.oalgocraft.gpucraft.gpu;

import net.minecraft.world.level.levelgen.synth.GradientNoise;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;

import java.lang.reflect.Field;
import java.util.Optional;

/**
 * Extracts flat, immutable parameter descriptors from MC 26.4 vanilla {@link Noise}
 * implementations ({@link PerlinNoise}, {@link SmearedPerlinNoise}, all-Perlin {@link NoiseStack},
 * and all-SmearedPerlin {@link NoiseStack}).
 *
 * <p>Unrecognized or modded {@link Noise} subclasses return {@link Optional#empty()} so the
 * caller preserves native CPU execution.
 */
public sealed interface NoiseDescriptor {
    int layerCount();

    record Perlin(byte[] perms, double offsetX, double offsetY, double offsetZ) implements NoiseDescriptor {
        @Override
        public int layerCount() {
            return 1;
        }
    }

    record SmearedPerlin(
            byte[] perms,
            double offsetX,
            double offsetY,
            double offsetZ,
            double fudgeYScale
    ) implements NoiseDescriptor {
        @Override
        public int layerCount() {
            return 1;
        }
    }

    record PerlinStack(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] frequencies,
            float[] layerAmplitudes
    ) implements NoiseDescriptor {}

    record SmearedPerlinStack(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] fudgeYScales,
            double[] frequencies,
            float[] layerAmplitudes
    ) implements NoiseDescriptor {}

    final class Extractor {
        private static final Field PERMS_FIELD = findField(GradientNoise.class, "perms");
        private static final Field OFFSET_X_FIELD = findField(GradientNoise.class, "offsetX");
        private static final Field OFFSET_Y_FIELD = findField(GradientNoise.class, "offsetY");
        private static final Field OFFSET_Z_FIELD = findField(GradientNoise.class, "offsetZ");
        private static final Field FUDGE_Y_SCALE_FIELD = findField(SmearedPerlinNoise.class, "fudgeYScale");
        private static final Field LAYERS_FIELD = findField(NoiseStack.class, "layers");
        private static final Field LAYER_NOISE_FIELD;
        private static final Field LAYER_FREQUENCY_FIELD;
        private static final Field LAYER_AMPLITUDE_FIELD;
        private static final boolean REFLECTION_READY;

        static {
            Field noiseF = null;
            Field freqF = null;
            Field ampF = null;
            try {
                Class<?> layerClass = Class.forName("net.minecraft.world.level.levelgen.synth.NoiseStack$Layer");
                noiseF = findField(layerClass, "noise");
                freqF = findField(layerClass, "frequency");
                ampF = findField(layerClass, "amplitude");
            } catch (ClassNotFoundException ignored) {
            }
            LAYER_NOISE_FIELD = noiseF;
            LAYER_FREQUENCY_FIELD = freqF;
            LAYER_AMPLITUDE_FIELD = ampF;
            REFLECTION_READY = PERMS_FIELD != null
                    && OFFSET_X_FIELD != null
                    && OFFSET_Y_FIELD != null
                    && OFFSET_Z_FIELD != null
                    && FUDGE_Y_SCALE_FIELD != null
                    && LAYERS_FIELD != null
                    && LAYER_NOISE_FIELD != null
                    && LAYER_FREQUENCY_FIELD != null
                    && LAYER_AMPLITUDE_FIELD != null;
        }

        private Extractor() {}

        public static boolean isAvailable() {
            return REFLECTION_READY;
        }

        public static Optional<NoiseDescriptor> extract(Noise noise) {
            if (!REFLECTION_READY || noise == null) {
                return Optional.empty();
            }
            try {
                Class<?> cls = noise.getClass();
                if (cls == PerlinNoise.class) {
                    return Optional.of(extractPerlin((PerlinNoise) noise));
                }
                if (cls == SmearedPerlinNoise.class) {
                    return Optional.of(extractSmearedPerlin((SmearedPerlinNoise) noise));
                }
                if (noise instanceof NoiseStack stack) {
                    return extractNoiseStack(stack);
                }
                return Optional.empty();
            } catch (IllegalAccessException | RuntimeException ignored) {
                return Optional.empty();
            }
        }

        private static Perlin extractPerlin(PerlinNoise noise) throws IllegalAccessException {
            byte[] perms = (byte[]) PERMS_FIELD.get(noise);
            double ox = OFFSET_X_FIELD.getDouble(noise);
            double oy = OFFSET_Y_FIELD.getDouble(noise);
            double oz = OFFSET_Z_FIELD.getDouble(noise);
            return new Perlin(perms.clone(), ox, oy, oz);
        }

        private static SmearedPerlin extractSmearedPerlin(SmearedPerlinNoise noise) throws IllegalAccessException {
            byte[] perms = (byte[]) PERMS_FIELD.get(noise);
            double ox = OFFSET_X_FIELD.getDouble(noise);
            double oy = OFFSET_Y_FIELD.getDouble(noise);
            double oz = OFFSET_Z_FIELD.getDouble(noise);
            double fudgeYScale = FUDGE_Y_SCALE_FIELD.getDouble(noise);
            return new SmearedPerlin(perms.clone(), ox, oy, oz, fudgeYScale);
        }

        private static Optional<NoiseDescriptor> extractNoiseStack(NoiseStack stack) throws IllegalAccessException {
            Object[] layers = (Object[]) LAYERS_FIELD.get(stack);
            if (layers == null || layers.length == 0) {
                return Optional.empty();
            }
            int count = layers.length;
            boolean allPerlin = true;
            boolean allSmeared = true;
            for (Object layer : layers) {
                Object layerNoise = LAYER_NOISE_FIELD.get(layer);
                if (layerNoise == null) return Optional.empty();
                Class<?> lc = layerNoise.getClass();
                if (lc != PerlinNoise.class) allPerlin = false;
                if (lc != SmearedPerlinNoise.class) allSmeared = false;
            }
            if (!allPerlin && !allSmeared) {
                return Optional.empty();
            }

            byte[] permsFlat = new byte[count * 256];
            double[] offsetXs = new double[count];
            double[] offsetYs = new double[count];
            double[] offsetZs = new double[count];
            double[] frequencies = new double[count];
            float[] layerAmplitudes = new float[count];
            double[] fudgeYScales = allSmeared ? new double[count] : null;

            for (int i = 0; i < count; i++) {
                Object layer = layers[i];
                Object layerNoise = LAYER_NOISE_FIELD.get(layer);
                byte[] perms = (byte[]) PERMS_FIELD.get(layerNoise);
                System.arraycopy(perms, 0, permsFlat, i * 256, 256);
                offsetXs[i] = OFFSET_X_FIELD.getDouble(layerNoise);
                offsetYs[i] = OFFSET_Y_FIELD.getDouble(layerNoise);
                offsetZs[i] = OFFSET_Z_FIELD.getDouble(layerNoise);
                frequencies[i] = LAYER_FREQUENCY_FIELD.getDouble(layer);
                layerAmplitudes[i] = LAYER_AMPLITUDE_FIELD.getFloat(layer);
                if (allSmeared) {
                    double fudge = FUDGE_Y_SCALE_FIELD.getDouble(layerNoise);
                    if (fudge == 0.0) {
                        return Optional.empty();
                    }
                    fudgeYScales[i] = fudge;
                }
            }
            if (allSmeared) {
                return Optional.of(new SmearedPerlinStack(
                        count, permsFlat, offsetXs, offsetYs, offsetZs, fudgeYScales, frequencies, layerAmplitudes));
            }
            return Optional.of(new PerlinStack(
                    count, permsFlat, offsetXs, offsetYs, offsetZs, frequencies, layerAmplitudes));
        }

        private static Field findField(Class<?> owner, String name) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException | RuntimeException ignored) {
                return null;
            }
        }
    }
}
