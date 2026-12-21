package com.oalgocraft.gpucraft.gpu;

import java.util.Arrays;

/**
 * Pure-Java bit-exact reference implementation of MC 26.4 {@code PerlinNoise},
 * {@code SmearedPerlinNoise}, and {@code NoiseStack} volume/batch evaluation using
 * the exact flat array layout shared with the CUDA JNI bridge.
 *
 * <p>Coordinate wrapping and floor are performed in IEEE-754 FP64 ({@code double}),
 * while gradient dot products, {@code smoothstep}, {@code lerp3}, and buffer accumulation
 * match MC 26.4's IEEE-754 FP32 ({@code float}) semantics.
 */
public final class CpuNoiseReference {
    private static final double ROUND_OFF = 33554432.0;
    private static final double HALF_ROUND_OFF = Math.nextDown(1.6777216E7);
    private static final float SHIFT_UP_EPSILON = 1.0E-7F;

    private static final int[] GRAD_X = {1, -1, 1, -1, 1, -1, 1, -1, 0, 0, 0, 0, 1, 0, -1, 0};
    private static final int[] GRAD_Y = {1, 1, -1, -1, 0, 0, 0, 0, 1, -1, 1, -1, 1, -1, 1, -1};
    private static final int[] GRAD_Z = {0, 0, 0, 0, 1, 1, -1, -1, 1, 1, -1, -1, 0, 1, 0, -1};

    private CpuNoiseReference() {}

    public static double wrap(double x) {
        return x >= -HALF_ROUND_OFF && x < HALF_ROUND_OFF
                ? x
                : x - Math.floor(x / ROUND_OFF + 0.5) * ROUND_OFF;
    }

    public static int floor(double v) {
        return (int) Math.floor(v);
    }

    public static float smoothstep(float x) {
        return x * x * x * (x * (x * 6.0F - 15.0F) + 10.0F);
    }

    public static float lerp(float alpha, float p0, float p1) {
        return p0 + alpha * (p1 - p0);
    }

    public static float lerp2(float a1, float a2, float x00, float x10, float x01, float x11) {
        return lerp(a2, lerp(a1, x00, x10), lerp(a1, x01, x11));
    }

    public static float lerp3(
            float a1, float a2, float a3,
            float x000, float x100, float x010, float x110,
            float x001, float x101, float x011, float x111
    ) {
        return lerp(a3,
                lerp2(a1, a2, x000, x100, x010, x110),
                lerp2(a1, a2, x001, x101, x011, x111));
    }

    private static int permute(byte[] perms, int baseOffset, int x) {
        return perms[baseOffset + (x & 0xFF)] & 0xFF;
    }

    private static float gradDot(int hash, float x, float y, float z) {
        int g = hash & 15;
        return GRAD_X[g] * x + GRAD_Y[g] * y + GRAD_Z[g] * z;
    }

    private static float gradDotXz(int g, float x, float z) {
        return GRAD_X[g] * x + GRAD_Z[g] * z;
    }

    public static void evalPerlinVolume(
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
        int total = sizeX * sizeY * sizeZ;
        if (!accumulate) {
            Arrays.fill(outBuffer, 0, total, 0.0F);
        }
        evalPerlinVolumeLayer(
                perm, 0, offsetX, offsetY, offsetZ,
                minBlockX, minBlockY, minBlockZ,
                stepBlockX, stepBlockY, stepBlockZ,
                sizeX, sizeY, sizeZ,
                xzScale, yScale, amplitude, outBuffer);
    }

    private static void evalPerlinVolumeLayer(
            byte[] perms,
            int permBase,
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
            float[] outBuffer
    ) {
        float d000xz = 0.0F, d100xz = 0.0F, d010xz = 0.0F, d110xz = 0.0F;
        float d001xz = 0.0F, d101xz = 0.0F, d011xz = 0.0F, d111xz = 0.0F;
        float g000y = 0.0F, g100y = 0.0F, g010y = 0.0F, g110y = 0.0F;
        float g001y = 0.0F, g101y = 0.0F, g011y = 0.0F, g111y = 0.0F;
        int index = 0;

        for (int ix = 0; ix < sizeX; ix++) {
            double x = wrap((minBlockX + ix * stepBlockX) * xzScale) + offsetX;
            int floorX = floor(x);
            float relX = (float) (x - floorX);
            int x0 = permute(perms, permBase, floorX);
            int x1 = permute(perms, permBase, floorX + 1);
            float alphaX = smoothstep(relX);

            for (int iz = 0; iz < sizeZ; iz++) {
                double z = wrap((minBlockZ + iz * stepBlockZ) * xzScale) + offsetZ;
                int floorZ = floor(z);
                float relZ = (float) (z - floorZ);
                float alphaZ = smoothstep(relZ);
                int lastFloorY = Integer.MIN_VALUE;

                for (int iy = 0; iy < sizeY; iy++) {
                    double y = wrap((minBlockY + iy * stepBlockY) * yScale) + offsetY;
                    int floorY = floor(y);
                    float relY = (float) (y - floorY);
                    float alphaY = smoothstep(relY);

                    if (lastFloorY != floorY) {
                        int xy00 = permute(perms, permBase, x0 + floorY);
                        int xy01 = permute(perms, permBase, x0 + floorY + 1);
                        int xy10 = permute(perms, permBase, x1 + floorY);
                        int xy11 = permute(perms, permBase, x1 + floorY + 1);

                        int g000 = permute(perms, permBase, xy00 + floorZ) & 15;
                        d000xz = gradDotXz(g000, relX, relZ);
                        g000y = GRAD_Y[g000];

                        int g100 = permute(perms, permBase, xy10 + floorZ) & 15;
                        d100xz = gradDotXz(g100, relX - 1.0F, relZ);
                        g100y = GRAD_Y[g100];

                        int g010 = permute(perms, permBase, xy01 + floorZ) & 15;
                        d010xz = gradDotXz(g010, relX, relZ);
                        g010y = GRAD_Y[g010];

                        int g110 = permute(perms, permBase, xy11 + floorZ) & 15;
                        d110xz = gradDotXz(g110, relX - 1.0F, relZ);
                        g110y = GRAD_Y[g110];

                        int g001 = permute(perms, permBase, xy00 + floorZ + 1) & 15;
                        d001xz = gradDotXz(g001, relX, relZ - 1.0F);
                        g001y = GRAD_Y[g001];

                        int g101 = permute(perms, permBase, xy10 + floorZ + 1) & 15;
                        d101xz = gradDotXz(g101, relX - 1.0F, relZ - 1.0F);
                        g101y = GRAD_Y[g101];

                        int g011 = permute(perms, permBase, xy01 + floorZ + 1) & 15;
                        d011xz = gradDotXz(g011, relX, relZ - 1.0F);
                        g011y = GRAD_Y[g011];

                        int g111 = permute(perms, permBase, xy11 + floorZ + 1) & 15;
                        d111xz = gradDotXz(g111, relX - 1.0F, relZ - 1.0F);
                        g111y = GRAD_Y[g111];

                        lastFloorY = floorY;
                    }

                    outBuffer[index] += amplitude * lerp3(
                            alphaX, alphaY, alphaZ,
                            d000xz + g000y * relY,
                            d100xz + g100y * relY,
                            d010xz + g010y * (relY - 1.0F),
                            d110xz + g110y * (relY - 1.0F),
                            d001xz + g001y * relY,
                            d101xz + g101y * relY,
                            d011xz + g011y * (relY - 1.0F),
                            d111xz + g111y * (relY - 1.0F)
                    );
                    index++;
                }
            }
        }
    }

    public static void evalSmearedPerlinVolume(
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
        int total = sizeX * sizeY * sizeZ;
        if (!accumulate) {
            Arrays.fill(outBuffer, 0, total, 0.0F);
        }

        float d000xz = 0.0F, d100xz = 0.0F, d010xz = 0.0F, d110xz = 0.0F;
        float d001xz = 0.0F, d101xz = 0.0F, d011xz = 0.0F, d111xz = 0.0F;
        float g000y = 0.0F, g100y = 0.0F, g010y = 0.0F, g110y = 0.0F;
        float g001y = 0.0F, g101y = 0.0F, g011y = 0.0F, g111y = 0.0F;
        int index = 0;

        for (int ix = 0; ix < sizeX; ix++) {
            double x = wrap((minBlockX + ix * stepBlockX) * xzScale) + offsetX;
            int floorX = floor(x);
            float relX = (float) (x - floorX);
            int x0 = permute(perm, 0, floorX);
            int x1 = permute(perm, 0, floorX + 1);
            float alphaX = smoothstep(relX);

            for (int iz = 0; iz < sizeZ; iz++) {
                double z = wrap((minBlockZ + iz * stepBlockZ) * xzScale) + offsetZ;
                int floorZ = floor(z);
                float relZ = (float) (z - floorZ);
                float alphaZ = smoothstep(relZ);
                int lastFloorY = Integer.MIN_VALUE;

                for (int iy = 0; iy < sizeY; iy++) {
                    double originalY = (minBlockY + iy * stepBlockY) * yScale;
                    double y = wrap(originalY) + offsetY;
                    int floorY = floor(y);
                    double relY = y - floorY;
                    float alphaY = smoothstep((float) relY);

                    if (lastFloorY != floorY) {
                        int xy00 = permute(perm, 0, x0 + floorY);
                        int xy01 = permute(perm, 0, x0 + floorY + 1);
                        int xy10 = permute(perm, 0, x1 + floorY);
                        int xy11 = permute(perm, 0, x1 + floorY + 1);

                        int g000 = permute(perm, 0, xy00 + floorZ) & 15;
                        d000xz = gradDotXz(g000, relX, relZ);
                        g000y = GRAD_Y[g000];

                        int g100 = permute(perm, 0, xy10 + floorZ) & 15;
                        d100xz = gradDotXz(g100, relX - 1.0F, relZ);
                        g100y = GRAD_Y[g100];

                        int g010 = permute(perm, 0, xy01 + floorZ) & 15;
                        d010xz = gradDotXz(g010, relX, relZ);
                        g010y = GRAD_Y[g010];

                        int g110 = permute(perm, 0, xy11 + floorZ) & 15;
                        d110xz = gradDotXz(g110, relX - 1.0F, relZ);
                        g110y = GRAD_Y[g110];

                        int g001 = permute(perm, 0, xy00 + floorZ + 1) & 15;
                        d001xz = gradDotXz(g001, relX, relZ - 1.0F);
                        g001y = GRAD_Y[g001];

                        int g101 = permute(perm, 0, xy10 + floorZ + 1) & 15;
                        d101xz = gradDotXz(g101, relX - 1.0F, relZ - 1.0F);
                        g101y = GRAD_Y[g101];

                        int g011 = permute(perm, 0, xy01 + floorZ + 1) & 15;
                        d011xz = gradDotXz(g011, relX, relZ - 1.0F);
                        g011y = GRAD_Y[g011];

                        int g111 = permute(perm, 0, xy11 + floorZ + 1) & 15;
                        d111xz = gradDotXz(g111, relX - 1.0F, relZ - 1.0F);
                        g111y = GRAD_Y[g111];

                        lastFloorY = floorY;
                    }

                    double fudgeLimit = (originalY >= 0.0 && originalY < relY) ? originalY : relY;
                    double fudgeY = floor(fudgeLimit / fudgeYScale + SHIFT_UP_EPSILON) * fudgeYScale;
                    float fudgedRelY = (float) (relY - fudgeY);

                    outBuffer[index] += amplitude * lerp3(
                            alphaX, alphaY, alphaZ,
                            d000xz + g000y * fudgedRelY,
                            d100xz + g100y * fudgedRelY,
                            d010xz + g010y * (fudgedRelY - 1.0F),
                            d110xz + g110y * (fudgedRelY - 1.0F),
                            d001xz + g001y * fudgedRelY,
                            d101xz + g101y * fudgedRelY,
                            d011xz + g011y * (fudgedRelY - 1.0F),
                            d111xz + g111y * (fudgedRelY - 1.0F)
                    );
                    index++;
                }
            }
        }
    }

    public static void evalNoiseStackVolume(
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
        int total = sizeX * sizeY * sizeZ;
        if (!accumulate) {
            Arrays.fill(outBuffer, 0, total, 0.0F);
        }
        for (int layer = 0; layer < layerCount; layer++) {
            double freq = frequencies[layer];
            evalPerlinVolumeLayer(
                    permsFlat, layer * 256,
                    offsetXs[layer], offsetYs[layer], offsetZs[layer],
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale * freq, yScale * freq,
                    amplitude * layerAmplitudes[layer],
                    outBuffer);
        }
    }

    public static void evalNoiseStackBatch(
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
        for (int i = 0; i < count; i++) {
            double bx = xs[i];
            double by = ys[i];
            double bz = zs[i];
            float sum = 0.0F;
            for (int layer = 0; layer < layerCount; layer++) {
                double freq = frequencies[layer];
                int base = layer * 256;
                double x = wrap(bx * freq) + offsetXs[layer];
                double y = wrap(by * freq) + offsetYs[layer];
                double z = wrap(bz * freq) + offsetZs[layer];
                int floorX = floor(x);
                int floorY = floor(y);
                int floorZ = floor(z);
                float relX = (float) (x - floorX);
                float relY = (float) (y - floorY);
                float relZ = (float) (z - floorZ);

                int x0 = permute(permsFlat, base, floorX);
                int x1 = permute(permsFlat, base, floorX + 1);
                int xy00 = permute(permsFlat, base, x0 + floorY);
                int xy01 = permute(permsFlat, base, x0 + floorY + 1);
                int xy10 = permute(permsFlat, base, x1 + floorY);
                int xy11 = permute(permsFlat, base, x1 + floorY + 1);

                float d000 = gradDot(permute(permsFlat, base, xy00 + floorZ), relX, relY, relZ);
                float d100 = gradDot(permute(permsFlat, base, xy10 + floorZ), relX - 1.0F, relY, relZ);
                float d010 = gradDot(permute(permsFlat, base, xy01 + floorZ), relX, relY - 1.0F, relZ);
                float d110 = gradDot(permute(permsFlat, base, xy11 + floorZ), relX - 1.0F, relY - 1.0F, relZ);
                float d001 = gradDot(permute(permsFlat, base, xy00 + floorZ + 1), relX, relY, relZ - 1.0F);
                float d101 = gradDot(permute(permsFlat, base, xy10 + floorZ + 1), relX - 1.0F, relY, relZ - 1.0F);
                float d011 = gradDot(permute(permsFlat, base, xy01 + floorZ + 1), relX, relY - 1.0F, relZ - 1.0F);
                float d111 = gradDot(permute(permsFlat, base, xy11 + floorZ + 1), relX - 1.0F, relY - 1.0F, relZ - 1.0F);

                float sample = lerp3(
                        smoothstep(relX), smoothstep(relY), smoothstep(relZ),
                        d000, d100, d010, d110, d001, d101, d011, d111);
                sum += layerAmplitudes[layer] * sample;
            }
            out[i] = sum;
        }
    }

    public static void evalSmearedNoiseStackVolume(
            int layerCount,
            byte[] permsFlat,
            double[] offsetXs,
            double[] offsetYs,
            double[] offsetZs,
            double[] fudgeYScales,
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
        int total = sizeX * sizeY * sizeZ;
        if (!accumulate) {
            Arrays.fill(outBuffer, 0, total, 0.0F);
        }
        byte[] permTmp = new byte[256];
        for (int layer = 0; layer < layerCount; layer++) {
            System.arraycopy(permsFlat, layer * 256, permTmp, 0, 256);
            double freq = frequencies[layer];
            evalSmearedPerlinVolume(
                    permTmp,
                    offsetXs[layer], offsetYs[layer], offsetZs[layer],
                    fudgeYScales[layer],
                    minBlockX, minBlockY, minBlockZ,
                    stepBlockX, stepBlockY, stepBlockZ,
                    sizeX, sizeY, sizeZ,
                    xzScale * freq, yScale * freq,
                    amplitude * layerAmplitudes[layer],
                    outBuffer, true);
        }
    }

    public static void evalBiomeRTree(
            int nodeCount,
            int[] firstChild,
            int[] childCount,
            long[] paramMin7,
            long[] paramMax7,
            float[] temp,
            float[] hum,
            float[] cont,
            float[] eros,
            float[] depth,
            float[] weird,
            int count,
            int[] outLeafIdx
    ) {
        int[] stack = new int[128];
        long[] target = new long[7];
        for (int idx = 0; idx < count; idx++) {
            target[0] = (long) (temp[idx] * 10000.0F);
            target[1] = (long) (hum[idx] * 10000.0F);
            target[2] = (long) (cont[idx] * 10000.0F);
            target[3] = (long) (eros[idx] * 10000.0F);
            target[4] = (long) (depth[idx] * 10000.0F);
            target[5] = (long) (weird[idx] * 10000.0F);
            target[6] = 0L;

            if (nodeCount <= 0) {
                outLeafIdx[idx] = 0;
                continue;
            }
            if (firstChild[0] < 0) {
                outLeafIdx[idx] = -(firstChild[0] + 1);
                continue;
            }

            long bestDist = Long.MAX_VALUE;
            int bestLeaf = 0;
            int sp = 0;
            int rfc = firstChild[0];
            int rcc = childCount[0];
            for (int i = rcc - 1; i >= 0; i--) {
                if (sp < stack.length) {
                    stack[sp++] = rfc + i;
                }
            }
            while (sp > 0) {
                int node = stack[--sp];
                long dist = biomeNodeDistance(node, target, paramMin7, paramMax7);
                if (bestDist > dist) {
                    int fc = firstChild[node];
                    if (fc < 0) {
                        bestDist = dist;
                        bestLeaf = -(fc + 1);
                    } else {
                        int cc = childCount[node];
                        for (int i = cc - 1; i >= 0; i--) {
                            if (sp < stack.length) {
                                stack[sp++] = fc + i;
                            }
                        }
                    }
                }
            }
            outLeafIdx[idx] = bestLeaf;
        }
    }

    private static long biomeNodeDistance(int node, long[] target, long[] paramMin7, long[] paramMax7) {
        int base = node * 7;
        long sum = 0L;
        for (int a = 0; a < 7; a++) {
            long val = target[a];
            long above = val - paramMax7[base + a] + 1L;
            long d = above > 0L ? above : Math.max(paramMin7[base + a] - val, 0L);
            sum += d * d;
        }
        return sum;
    }
}
