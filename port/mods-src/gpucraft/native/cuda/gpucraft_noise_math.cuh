#pragma once

#include <cmath>
#include <cstdint>

#if defined(_MSC_VER) && !defined(__CUDACC__)
#pragma fp_contract(off)
#endif

#ifdef __CUDACC__
#define GPUCRAFT_HD __host__ __device__ __forceinline__
#else
#define GPUCRAFT_HD inline
#endif

namespace gpucraft {

struct Gradient3 {
    int32_t x;
    int32_t y;
    int32_t z;
};

// Matches net.minecraft.world.level.levelgen.synth.GradientNoise.GRADIENT (MC 26.4)
GPUCRAFT_HD Gradient3 get_gradient(int32_t hash) {
    constexpr Gradient3 kGradients[16] = {
        { 1,  1,  0},
        {-1,  1,  0},
        { 1, -1,  0},
        {-1, -1,  0},
        { 1,  0,  1},
        {-1,  0,  1},
        { 1,  0, -1},
        {-1,  0, -1},
        { 0,  1,  1},
        { 0, -1,  1},
        { 0,  1, -1},
        { 0, -1, -1},
        { 1,  1,  0},
        { 0, -1,  1},
        {-1,  1,  0},
        { 0, -1, -1}
    };
    return kGradients[hash & 15];
}

// Matches net.minecraft.util.Mth.floor(double)
GPUCRAFT_HD int32_t mth_floor(double value) {
    const int32_t i = static_cast<int32_t>(value);
    return value < static_cast<double>(i) ? (i - 1) : i;
}

// Matches net.minecraft.world.level.levelgen.synth.GradientNoise.wrap(double)
// ROUND_OFF = 33554432 (3.3554432E7), HALF_ROUND_OFF = Math.nextDown(1.6777216E7) = 0x1.fffffffffffffp+23
GPUCRAFT_HD double gradient_wrap(double x) {
    constexpr double kRoundOff = 33554432.0;
    constexpr double kHalfRoundOff = 16777215.99999999813735485076904296875;
    if (x >= -kHalfRoundOff && x < kHalfRoundOff) {
        return x;
    }
#ifdef __CUDACC__
    return x - ::floor(x / kRoundOff + 0.5) * kRoundOff;
#else
    return x - std::floor(x / kRoundOff + 0.5) * kRoundOff;
#endif
}

// Matches net.minecraft.util.Mth.smoothstep(float)
GPUCRAFT_HD float mth_smoothstep_f(float t) {
    return t * t * t * (t * (t * 6.0f - 15.0f) + 10.0f);
}

// Matches net.minecraft.util.Mth.lerp(float, float, float)
GPUCRAFT_HD float mth_lerp_f(float delta, float start, float end) {
    return start + delta * (end - start);
}

// Matches net.minecraft.util.Mth.lerp2(float, float, float, float, float, float)
GPUCRAFT_HD float mth_lerp2_f(float delta_x, float delta_y, float v00, float v10, float v01, float v11) {
    return mth_lerp_f(delta_y, mth_lerp_f(delta_x, v00, v10), mth_lerp_f(delta_x, v01, v11));
}

// Matches net.minecraft.util.Mth.lerp3(float, float, float, ...)
GPUCRAFT_HD float mth_lerp3_f(
    float delta_x, float delta_y, float delta_z,
    float v000, float v100, float v010, float v110,
    float v001, float v101, float v011, float v111
) {
    return mth_lerp_f(
        delta_z,
        mth_lerp2_f(delta_x, delta_y, v000, v100, v010, v110),
        mth_lerp2_f(delta_x, delta_y, v001, v101, v011, v111)
    );
}

GPUCRAFT_HD int32_t permute_u8(const uint8_t* perm, int32_t x) {
    return static_cast<int32_t>(perm[x & 0xFF]);
}

// Matches GradientNoise.Gradient.dotXz(rx, rz) + g.y() * ry
GPUCRAFT_HD float grad_dot_volume_order(int32_t hash, float rx, float ry, float rz) {
    const Gradient3 g = get_gradient(hash);
    const float dxz = static_cast<float>(g.x) * rx + static_cast<float>(g.z) * rz;
    return dxz + static_cast<float>(g.y) * ry;
}

// Matches PerlinNoise.sampleAndLerp / addToVolume core evaluation
GPUCRAFT_HD float perlin_sample_and_lerp(
    const uint8_t* perm,
    int32_t floor_x, int32_t floor_y, int32_t floor_z,
    float rel_x, float rel_y, float rel_z, float orig_rel_y
) {
    const int32_t x0 = permute_u8(perm, floor_x);
    const int32_t x1 = permute_u8(perm, floor_x + 1);
    const int32_t xy00 = permute_u8(perm, x0 + floor_y);
    const int32_t xy01 = permute_u8(perm, x0 + floor_y + 1);
    const int32_t xy10 = permute_u8(perm, x1 + floor_y);
    const int32_t xy11 = permute_u8(perm, x1 + floor_y + 1);

    const float rx1 = rel_x - 1.0f;
    const float ry1 = rel_y - 1.0f;
    const float rz1 = rel_z - 1.0f;

    const float d000 = grad_dot_volume_order(permute_u8(perm, xy00 + floor_z),     rel_x, rel_y, rel_z);
    const float d100 = grad_dot_volume_order(permute_u8(perm, xy10 + floor_z),     rx1,   rel_y, rel_z);
    const float d010 = grad_dot_volume_order(permute_u8(perm, xy01 + floor_z),     rel_x, ry1,   rel_z);
    const float d110 = grad_dot_volume_order(permute_u8(perm, xy11 + floor_z),     rx1,   ry1,   rel_z);
    const float d001 = grad_dot_volume_order(permute_u8(perm, xy00 + floor_z + 1), rel_x, rel_y, rz1);
    const float d101 = grad_dot_volume_order(permute_u8(perm, xy10 + floor_z + 1), rx1,   rel_y, rz1);
    const float d011 = grad_dot_volume_order(permute_u8(perm, xy01 + floor_z + 1), rel_x, ry1,   rz1);
    const float d111 = grad_dot_volume_order(permute_u8(perm, xy11 + floor_z + 1), rx1,   ry1,   rz1);

    const float alpha_x = mth_smoothstep_f(rel_x);
    const float alpha_y = mth_smoothstep_f(orig_rel_y);
    const float alpha_z = mth_smoothstep_f(rel_z);

    return mth_lerp3_f(alpha_x, alpha_y, alpha_z, d000, d100, d010, d110, d001, d101, d011, d111);
}

// Matches PerlinNoise.get(double, double, double) and addToVolume per-voxel sample
GPUCRAFT_HD float perlin_sample_3d(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double scaled_x, double scaled_y, double scaled_z
) {
    const double x = gradient_wrap(scaled_x) + offset_x;
    const double y = gradient_wrap(scaled_y) + offset_y;
    const double z = gradient_wrap(scaled_z) + offset_z;

    const int32_t floor_x = mth_floor(x);
    const int32_t floor_y = mth_floor(y);
    const int32_t floor_z = mth_floor(z);

    const float rel_x = static_cast<float>(x - static_cast<double>(floor_x));
    const float rel_y = static_cast<float>(y - static_cast<double>(floor_y));
    const float rel_z = static_cast<float>(z - static_cast<double>(floor_z));

    return perlin_sample_and_lerp(perm, floor_x, floor_y, floor_z, rel_x, rel_y, rel_z, rel_y);
}

// Matches SmearedPerlinNoise.get(double, double, double) and addToVolume per-voxel sample
GPUCRAFT_HD float smeared_perlin_sample_3d(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    double scaled_x, double original_y, double scaled_z
) {
    const double x = gradient_wrap(scaled_x) + offset_x;
    const double y = gradient_wrap(original_y) + offset_y;
    const double z = gradient_wrap(scaled_z) + offset_z;

    const int32_t floor_x = mth_floor(x);
    const int32_t floor_y = mth_floor(y);
    const int32_t floor_z = mth_floor(z);

    const float rel_x = static_cast<float>(x - static_cast<double>(floor_x));
    const double rel_y_d = y - static_cast<double>(floor_y);
    const float rel_z = static_cast<float>(z - static_cast<double>(floor_z));

    // Matches SmearedPerlinNoise.computeFudgeY(originalY, relativeY)
    const double fudge_limit = (original_y >= 0.0 && original_y < rel_y_d) ? original_y : rel_y_d;
    constexpr double kShiftUpEpsilon = static_cast<double>(1.0e-7f);
    const double fudge_y = static_cast<double>(mth_floor(fudge_limit / fudge_y_scale + kShiftUpEpsilon)) * fudge_y_scale;
    const float fudged_rel_y = static_cast<float>(rel_y_d - fudge_y);

    return perlin_sample_and_lerp(
        perm, floor_x, floor_y, floor_z,
        rel_x, fudged_rel_y, rel_z, static_cast<float>(rel_y_d)
    );
}

} // namespace gpucraft
