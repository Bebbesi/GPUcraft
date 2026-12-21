#include "gpucraft_cpu_ref.h"
#include "gpucraft_noise_math.cuh"

#include <cstddef>

namespace {

bool validate_volume_dims(int32_t size_x, int32_t size_y, int32_t size_z, std::size_t* total_out) {
    if (size_x <= 0 || size_y <= 0 || size_z <= 0) {
        return false;
    }
    const std::size_t sx = static_cast<std::size_t>(size_x);
    const std::size_t sy = static_cast<std::size_t>(size_y);
    const std::size_t sz = static_cast<std::size_t>(size_z);
    if (sx > SIZE_MAX / sy) return false;
    const std::size_t sxy = sx * sy;
    if (sxy > SIZE_MAX / sz) return false;
    *total_out = sxy * sz;
    return true;
}

} // namespace

extern "C" int gpucraft_cpu_eval_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
) {
    std::size_t total = 0;
    if (!perm || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return -1;
    }

    // DensityVolume layout: index = iy + (iz + ix * sizeZ) * sizeY
    std::size_t idx = 0;
    for (int32_t ix = 0; ix < size_x; ++ix) {
        const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * xz_scale;
        for (int32_t iz = 0; iz < size_z; ++iz) {
            const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * xz_scale;
            for (int32_t iy = 0; iy < size_y; ++iy) {
                const double scaled_y = static_cast<double>(min_block_y + iy * step_block_y) * y_scale;
                const float sample = gpucraft::perlin_sample_3d(
                    perm, offset_x, offset_y, offset_z, scaled_x, scaled_y, scaled_z
                );
                const float contrib = amplitude * sample;
                out_buffer[idx] = accumulate ? (out_buffer[idx] + contrib) : contrib;
                ++idx;
            }
        }
    }
    return 0;
}

extern "C" int gpucraft_cpu_eval_smeared_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
) {
    std::size_t total = 0;
    if (!perm || !out_buffer || fudge_y_scale == 0.0 || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return -1;
    }

    std::size_t idx = 0;
    for (int32_t ix = 0; ix < size_x; ++ix) {
        const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * xz_scale;
        for (int32_t iz = 0; iz < size_z; ++iz) {
            const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * xz_scale;
            for (int32_t iy = 0; iy < size_y; ++iy) {
                const double original_y = static_cast<double>(min_block_y + iy * step_block_y) * y_scale;
                const float sample = gpucraft::smeared_perlin_sample_3d(
                    perm, offset_x, offset_y, offset_z, fudge_y_scale, scaled_x, original_y, scaled_z
                );
                const float contrib = amplitude * sample;
                out_buffer[idx] = accumulate ? (out_buffer[idx] + contrib) : contrib;
                ++idx;
            }
        }
    }
    return 0;
}

extern "C" int gpucraft_cpu_eval_noise_stack_volume(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
) {
    std::size_t total = 0;
    if (layer_count < 0 || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return -1;
    }
    if (layer_count > 0 && (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes)) {
        return -1;
    }

    if (!accumulate) {
        for (std::size_t i = 0; i < total; ++i) {
            out_buffer[i] = 0.0f;
        }
    }

    // Accumulate in exact NoiseStack.addToVolume layer order 0 .. layer_count-1
    for (int32_t l = 0; l < layer_count; ++l) {
        const uint8_t* perm = perms_flat + static_cast<std::size_t>(l) * 256;
        const double freq = frequencies[l];
        const double layer_xz_scale = xz_scale * freq;
        const double layer_y_scale = y_scale * freq;
        const float layer_amp = amplitude * layer_amplitudes[l];

        std::size_t idx = 0;
        for (int32_t ix = 0; ix < size_x; ++ix) {
            const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * layer_xz_scale;
            for (int32_t iz = 0; iz < size_z; ++iz) {
                const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * layer_xz_scale;
                for (int32_t iy = 0; iy < size_y; ++iy) {
                    const double scaled_y = static_cast<double>(min_block_y + iy * step_block_y) * layer_y_scale;
                    const float sample = gpucraft::perlin_sample_3d(
                        perm, offset_xs[l], offset_ys[l], offset_zs[l], scaled_x, scaled_y, scaled_z
                    );
                    out_buffer[idx] += layer_amp * sample;
                    ++idx;
                }
            }
        }
    }
    return 0;
}

extern "C" int gpucraft_cpu_eval_smeared_noise_stack_volume(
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
) {
    std::size_t total = 0;
    if (layer_count < 0 || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return -1;
    }
    if (layer_count > 0 && (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !fudge_y_scales || !frequencies || !layer_amplitudes)) {
        return -1;
    }

    if (!accumulate) {
        for (std::size_t i = 0; i < total; ++i) {
            out_buffer[i] = 0.0f;
        }
    }

    for (int32_t l = 0; l < layer_count; ++l) {
        if (fudge_y_scales[l] == 0.0) {
            return -1;
        }
        const uint8_t* perm = perms_flat + static_cast<std::size_t>(l) * 256;
        const double freq = frequencies[l];
        const double layer_xz_scale = xz_scale * freq;
        const double layer_y_scale = y_scale * freq;
        const float layer_amp = amplitude * layer_amplitudes[l];

        std::size_t idx = 0;
        for (int32_t ix = 0; ix < size_x; ++ix) {
            const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * layer_xz_scale;
            for (int32_t iz = 0; iz < size_z; ++iz) {
                const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * layer_xz_scale;
                for (int32_t iy = 0; iy < size_y; ++iy) {
                    const double original_y = static_cast<double>(min_block_y + iy * step_block_y) * layer_y_scale;
                    const float sample = gpucraft::smeared_perlin_sample_3d(
                        perm, offset_xs[l], offset_ys[l], offset_zs[l], fudge_y_scales[l],
                        scaled_x, original_y, scaled_z
                    );
                    out_buffer[idx] += layer_amp * sample;
                    ++idx;
                }
            }
        }
    }
    return 0;
}

extern "C" int gpucraft_cpu_eval_noise_stack_batch(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    const double* xs, const double* ys, const double* zs,
    float* out, int32_t count
) {
    if (layer_count < 0 || count < 0) {
        return -1;
    }
    if (count == 0) {
        return 0;
    }
    if (!xs || !ys || !zs || !out) {
        return -1;
    }
    if (layer_count > 0 && (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes)) {
        return -1;
    }

    for (int32_t i = 0; i < count; ++i) {
        const double bx = xs[i];
        const double by = ys[i];
        const double bz = zs[i];
        float acc = 0.0f;
        for (int32_t l = 0; l < layer_count; ++l) {
            const uint8_t* perm = perms_flat + static_cast<std::size_t>(l) * 256;
            const double freq = frequencies[l];
            const float sample = gpucraft::perlin_sample_3d(
                perm, offset_xs[l], offset_ys[l], offset_zs[l],
                bx * freq, by * freq, bz * freq
            );
            acc += layer_amplitudes[l] * sample;
        }
        out[i] = acc;
    }
    return 0;
}

extern "C" int gpucraft_cpu_eval_biome_rtree(
    int32_t node_count,
    const int32_t* first_child,
    const int32_t* child_count,
    const int64_t* param_min_7,
    const int64_t* param_max_7,
    const float* packed_6ch,
    int32_t count,
    int32_t* out_leaf_idx
) {
    if (node_count <= 0 || count < 0) {
        return -1;
    }
    if (count == 0) {
        return 0;
    }
    if (!first_child || !child_count || !param_min_7 || !param_max_7 || !packed_6ch || !out_leaf_idx) {
        return -1;
    }
    const std::size_t n = static_cast<std::size_t>(count);
    for (std::size_t i = 0; i < n; ++i) {
        int64_t target[7];
        target[0] = gpucraft::climate_quantize_coord(packed_6ch[i]);
        target[1] = gpucraft::climate_quantize_coord(packed_6ch[n + i]);
        target[2] = gpucraft::climate_quantize_coord(packed_6ch[2 * n + i]);
        target[3] = gpucraft::climate_quantize_coord(packed_6ch[3 * n + i]);
        target[4] = gpucraft::climate_quantize_coord(packed_6ch[4 * n + i]);
        target[5] = gpucraft::climate_quantize_coord(packed_6ch[5 * n + i]);
        target[6] = 0LL;
        out_leaf_idx[i] = gpucraft::climate_rtree_search(
            node_count, first_child, child_count, param_min_7, param_max_7, target
        );
    }
    return 0;
}
