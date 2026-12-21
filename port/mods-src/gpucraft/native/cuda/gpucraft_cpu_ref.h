#pragma once

#include <cstdint>

#ifdef __cplusplus
extern "C" {
#endif

// Standalone C++ CPU reference engine matching MC 26.4 GradientNoise / PerlinNoise /
// SmearedPerlinNoise / NoiseStack / Climate$RTree with strict IEEE-754 rounding.
// All functions return 0 on success, non-zero error code on invalid arguments.

int gpucraft_cpu_eval_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cpu_eval_smeared_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cpu_eval_noise_stack_volume(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cpu_eval_smeared_noise_stack_volume(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* fudge_y_scales,
    const double* frequencies, const float* layer_amplitudes,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cpu_eval_noise_stack_batch(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    const double* xs, const double* ys, const double* zs,
    float* out, int32_t count
);

int gpucraft_cpu_eval_biome_rtree(
    int32_t node_count,
    const int32_t* first_child,
    const int32_t* child_count,
    const int64_t* param_min_7,
    const int64_t* param_max_7,
    const float* packed_6ch,
    int32_t count,
    int32_t* out_leaf_idx
);

#ifdef __cplusplus
}
#endif
