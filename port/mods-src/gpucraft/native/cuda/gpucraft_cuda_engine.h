#pragma once

#include <cstddef>
#include <cstdint>

#ifdef __cplusplus
extern "C" {
#endif

// Status / error codes returned by GPUCraft CUDA v2.0 APIs
#define GPUCRAFT_OK                       0
#define GPUCRAFT_ERR_INVALID_ARG         -1
#define GPUCRAFT_ERR_VRAM_BUDGET        -10
#define GPUCRAFT_ERR_HOST_VRAM_PRESSURE -11
#define GPUCRAFT_ERR_GPU_BUSY           -20
#define GPUCRAFT_ERR_INVALID_HANDLE     -30

// Batched volume task descriptor (matches GPU layout directly)
typedef struct gpucraft_volume_task_desc {
    int32_t min_block_x;
    int32_t min_block_y;
    int32_t min_block_z;
    int32_t step_block_x;
    int32_t step_block_y;
    int32_t step_block_z;
    int32_t size_x;
    int32_t size_y;
    int32_t size_z;
    int32_t out_offset;
    double  xz_scale;
    double  y_scale;
    float   amplitude;
    int32_t _pad;
} gpucraft_volume_task_desc;

// Zero-double-copy staging callbacks for JNI direct-to-pinned transfers
typedef int (*gpucraft_copy_in_f32_fn)(void* ctx, float* dst_pinned, std::size_t count);
typedef int (*gpucraft_copy_out_f32_fn)(void* ctx, const float* src_pinned, std::size_t count);
typedef int (*gpucraft_copy_out_i32_fn)(void* ctx, const int32_t* src_pinned, std::size_t count);

// Existing CUDA execution smoke test (kept intact for /gpucraft gpu smoke)
int gpucraft_cuda_kernel_smoke(char* message, std::size_t message_capacity);

// Diagnostics, configuration, VRAM governor, and clean resource teardown
void gpucraft_cuda_last_error(char* message, std::size_t message_capacity);
void gpucraft_cuda_shutdown(void);

int gpucraft_cuda_configure(
    int32_t stream_count,
    uint64_t vram_budget_bytes,
    uint64_t min_free_reserve_bytes,
    uint64_t pinned_cap_bytes
);

int gpucraft_cuda_get_vram_stats(
    uint64_t* tracked_vram_bytes,
    uint64_t* pinned_host_bytes,
    uint64_t* device_free_bytes,
    uint64_t* device_total_bytes,
    int32_t* active_slots,
    int32_t* total_slots,
    int32_t* vram_pressure_paused
);

int gpucraft_cuda_trim_idle_buffers(void);

// Persistent device-resident descriptor handle registration (returns handle > 0, or <= 0 on error)
int32_t gpucraft_cuda_register_perlin(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z
);

int32_t gpucraft_cuda_register_smeared_perlin(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale
);

int32_t gpucraft_cuda_register_noise_stack(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes
);

int32_t gpucraft_cuda_register_smeared_noise_stack(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* fudge_y_scales,
    const double* frequencies, const float* layer_amplitudes
);

int32_t gpucraft_cuda_register_biome_tree(
    int32_t node_count,
    const int32_t* first_child,
    const int32_t* child_count,
    const int64_t* param_min_7,
    const int64_t* param_max_7
);

void gpucraft_cuda_evict_handle(int32_t handle);
void gpucraft_cuda_clear_caches(void);

// Multi-stream handle-based evaluation (standard pointer + zero-copy callback variants)
int gpucraft_cuda_eval_handle_volume(
    int32_t handle,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate,
    int non_blocking, int wait_ms
);

int gpucraft_cuda_eval_handle_volume_cb(
    int32_t handle,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    int accumulate, int non_blocking, int wait_ms,
    gpucraft_copy_in_f32_fn copy_in,
    gpucraft_copy_out_f32_fn copy_out,
    void* ctx
);

int gpucraft_cuda_eval_handle_volume_batch(
    int32_t handle,
    int32_t batch_count,
    const gpucraft_volume_task_desc* tasks,
    float* packed_out,
    int32_t total_out_floats,
    int accumulate,
    int wait_ms
);

int gpucraft_cuda_eval_handle_volume_batch_cb(
    int32_t handle,
    int32_t batch_count,
    const gpucraft_volume_task_desc* tasks,
    int32_t total_out_floats,
    int accumulate,
    int wait_ms,
    gpucraft_copy_in_f32_fn copy_in,
    gpucraft_copy_out_f32_fn copy_out,
    void* ctx
);

int gpucraft_cuda_eval_biome_rtree(
    int32_t tree_handle,
    const float* packed_6ch,
    int32_t count,
    int32_t* out_leaf_idx,
    int non_blocking,
    int wait_ms
);

int gpucraft_cuda_eval_biome_rtree_cb(
    int32_t tree_handle,
    int32_t count,
    int non_blocking,
    int wait_ms,
    gpucraft_copy_in_f32_fn copy_in_6ch,
    gpucraft_copy_out_i32_fn copy_out_idx,
    void* ctx
);

// Legacy MC 26.4 CUDA terrain noise kernels (kept intact for backward compatibility)
int gpucraft_cuda_eval_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cuda_eval_smeared_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
);

int gpucraft_cuda_eval_noise_stack_volume(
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

int gpucraft_cuda_eval_noise_stack_batch(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    const double* xs, const double* ys, const double* zs,
    float* out, int32_t count
);

#ifdef __cplusplus
}
#endif
