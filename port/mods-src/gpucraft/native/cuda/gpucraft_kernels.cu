#include "gpucraft_cuda_engine.h"
#include "gpucraft_noise_math.cuh"

#include <cuda_runtime.h>

#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>

namespace {

constexpr unsigned int kBlockSize = 256;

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

template <typename T>
struct DeviceBuffer {
    T* ptr = nullptr;
    std::size_t capacity = 0;

    cudaError_t ensure(std::size_t count) {
        if (count <= capacity) {
            return cudaSuccess;
        }
        if (ptr) {
            cudaFree(ptr);
            ptr = nullptr;
            capacity = 0;
        }
        const cudaError_t err = cudaMalloc(&ptr, count * sizeof(T));
        if (err == cudaSuccess) {
            capacity = count;
        }
        return err;
    }

    void reset() {
        if (ptr) {
            cudaFree(ptr);
            ptr = nullptr;
            capacity = 0;
        }
    }
};

template <typename T>
struct PinnedHostBuffer {
    T* ptr = nullptr;
    std::size_t capacity = 0;

    cudaError_t ensure(std::size_t count) {
        if (count <= capacity) {
            return cudaSuccess;
        }
        if (ptr) {
            cudaFreeHost(ptr);
            ptr = nullptr;
            capacity = 0;
        }
        const cudaError_t err = cudaHostAlloc(&ptr, count * sizeof(T), cudaHostAllocDefault);
        if (err == cudaSuccess) {
            capacity = count;
        }
        return err;
    }

    void reset() {
        if (ptr) {
            cudaFreeHost(ptr);
            ptr = nullptr;
            capacity = 0;
        }
    }
};

struct CudaRuntime {
    std::mutex mutex;
    bool initialized = false;
    cudaStream_t stream = nullptr;
    std::string last_error;

    DeviceBuffer<uint8_t> d_perms;
    DeviceBuffer<double> d_offset_xs;
    DeviceBuffer<double> d_offset_ys;
    DeviceBuffer<double> d_offset_zs;
    DeviceBuffer<double> d_frequencies;
    DeviceBuffer<float> d_layer_amps;
    DeviceBuffer<double> d_xs;
    DeviceBuffer<double> d_ys;
    DeviceBuffer<double> d_zs;
    DeviceBuffer<float> d_out;
    PinnedHostBuffer<float> h_pinned_out;

    ~CudaRuntime() {
        shutdown_locked();
    }

    int set_error(const char* context, cudaError_t err) {
        last_error = std::string(context) + ": " + cudaGetErrorString(err);
        return static_cast<int>(err == cudaSuccess ? -1 : err);
    }

    int set_error_msg(const char* msg) {
        last_error = msg;
        return -1;
    }

    int ensure_initialized_locked() {
        if (initialized) {
            return 0;
        }
        cudaError_t err = cudaSetDevice(0);
        if (err != cudaSuccess) {
            return set_error("cudaSetDevice", err);
        }
        err = cudaStreamCreateWithFlags(&stream, cudaStreamNonBlocking);
        if (err != cudaSuccess) {
            return set_error("cudaStreamCreateWithFlags", err);
        }
        initialized = true;
        return 0;
    }

    void shutdown_locked() {
        if (stream) {
            cudaStreamSynchronize(stream);
        }
        d_perms.reset();
        d_offset_xs.reset();
        d_offset_ys.reset();
        d_offset_zs.reset();
        d_frequencies.reset();
        d_layer_amps.reset();
        d_xs.reset();
        d_ys.reset();
        d_zs.reset();
        d_out.reset();
        h_pinned_out.reset();
        if (stream) {
            cudaStreamDestroy(stream);
            stream = nullptr;
        }
        initialized = false;
    }
};

CudaRuntime& runtime() {
    static CudaRuntime instance;
    return instance;
}

} // namespace

// ---------------------------------------------------------------------------
// CUDA Device Kernels (compiled with --fmad=false --ftz=false --prec-div=true)
// ---------------------------------------------------------------------------

__global__ void gpucraft_integer_validation_kernel(std::uint64_t* output, std::size_t count) {
    const std::size_t index = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    if (index < count) {
        const std::uint64_t value = static_cast<std::uint64_t>(index);
        output[index] = value * value + 17ULL;
    }
}

__global__ void gpucraft_perlin_volume_kernel(
    const uint8_t* __restrict__ d_perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_y, int32_t size_z,
    std::size_t total,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perm[256];
    s_perm[threadIdx.x] = d_perm[threadIdx.x];
    __syncthreads();

    const std::size_t idx = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    if (idx < total) {
        // DensityVolume layout: idx = iy + (iz + ix * sizeZ) * sizeY
        const int32_t iy = static_cast<int32_t>(idx % static_cast<std::size_t>(size_y));
        const std::size_t xz = idx / static_cast<std::size_t>(size_y);
        const int32_t iz = static_cast<int32_t>(xz % static_cast<std::size_t>(size_z));
        const int32_t ix = static_cast<int32_t>(xz / static_cast<std::size_t>(size_z));

        const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * xz_scale;
        const double scaled_y = static_cast<double>(min_block_y + iy * step_block_y) * y_scale;
        const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * xz_scale;

        const float sample = gpucraft::perlin_sample_3d(
            s_perm, offset_x, offset_y, offset_z, scaled_x, scaled_y, scaled_z
        );
        const float contrib = amplitude * sample;
        d_out[idx] = accumulate ? (d_out[idx] + contrib) : contrib;
    }
}

__global__ void gpucraft_smeared_perlin_volume_kernel(
    const uint8_t* __restrict__ d_perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_y, int32_t size_z,
    std::size_t total,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perm[256];
    s_perm[threadIdx.x] = d_perm[threadIdx.x];
    __syncthreads();

    const std::size_t idx = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    if (idx < total) {
        const int32_t iy = static_cast<int32_t>(idx % static_cast<std::size_t>(size_y));
        const std::size_t xz = idx / static_cast<std::size_t>(size_y);
        const int32_t iz = static_cast<int32_t>(xz % static_cast<std::size_t>(size_z));
        const int32_t ix = static_cast<int32_t>(xz / static_cast<std::size_t>(size_z));

        const double scaled_x = static_cast<double>(min_block_x + ix * step_block_x) * xz_scale;
        const double original_y = static_cast<double>(min_block_y + iy * step_block_y) * y_scale;
        const double scaled_z = static_cast<double>(min_block_z + iz * step_block_z) * xz_scale;

        const float sample = gpucraft::smeared_perlin_sample_3d(
            s_perm, offset_x, offset_y, offset_z, fudge_y_scale, scaled_x, original_y, scaled_z
        );
        const float contrib = amplitude * sample;
        d_out[idx] = accumulate ? (d_out[idx] + contrib) : contrib;
    }
}

__global__ void gpucraft_noise_stack_volume_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_y, int32_t size_z,
    std::size_t total,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perm[256];

    const std::size_t idx = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    const bool active = idx < total;

    double block_x = 0.0;
    double block_y = 0.0;
    double block_z = 0.0;
    float acc = 0.0f;

    if (active) {
        const int32_t iy = static_cast<int32_t>(idx % static_cast<std::size_t>(size_y));
        const std::size_t xz = idx / static_cast<std::size_t>(size_y);
        const int32_t iz = static_cast<int32_t>(xz % static_cast<std::size_t>(size_z));
        const int32_t ix = static_cast<int32_t>(xz / static_cast<std::size_t>(size_z));

        block_x = static_cast<double>(min_block_x + ix * step_block_x);
        block_y = static_cast<double>(min_block_y + iy * step_block_y);
        block_z = static_cast<double>(min_block_z + iz * step_block_z);
        acc = accumulate ? d_out[idx] : 0.0f;
    }

    // All threads participate in shared-memory loads and __syncthreads() to prevent deadlock on partial blocks
    for (int32_t l = 0; l < layer_count; ++l) {
        s_perm[threadIdx.x] = d_perms_flat[static_cast<std::size_t>(l) * 256 + threadIdx.x];
        __syncthreads();

        if (active) {
            const double freq = d_frequencies[l];
            const double layer_xz_scale = xz_scale * freq;
            const double layer_y_scale = y_scale * freq;
            const float layer_amp = amplitude * d_layer_amps[l];

            const float sample = gpucraft::perlin_sample_3d(
                s_perm,
                d_offset_xs[l], d_offset_ys[l], d_offset_zs[l],
                block_x * layer_xz_scale,
                block_y * layer_y_scale,
                block_z * layer_xz_scale
            );
            acc += layer_amp * sample;
        }
        __syncthreads();
    }

    if (active) {
        d_out[idx] = acc;
    }
}

__global__ void gpucraft_noise_stack_batch_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    const double* __restrict__ d_xs,
    const double* __restrict__ d_ys,
    const double* __restrict__ d_zs,
    float* __restrict__ d_out,
    int32_t count
) {
    __shared__ uint8_t s_perm[256];

    const std::size_t idx = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    const bool active = idx < static_cast<std::size_t>(count);

    const double bx = active ? d_xs[idx] : 0.0;
    const double by = active ? d_ys[idx] : 0.0;
    const double bz = active ? d_zs[idx] : 0.0;
    float acc = 0.0f;

    for (int32_t l = 0; l < layer_count; ++l) {
        s_perm[threadIdx.x] = d_perms_flat[static_cast<std::size_t>(l) * 256 + threadIdx.x];
        __syncthreads();

        if (active) {
            const double freq = d_frequencies[l];
            const float sample = gpucraft::perlin_sample_3d(
                s_perm,
                d_offset_xs[l], d_offset_ys[l], d_offset_zs[l],
                bx * freq, by * freq, bz * freq
            );
            acc += d_layer_amps[l] * sample;
        }
        __syncthreads();
    }

    if (active) {
        d_out[idx] = acc;
    }
}

// ---------------------------------------------------------------------------
// C API Implementation
// ---------------------------------------------------------------------------

// CUDA execution validation only. Kept intact for /gpucraft gpu smoke.
extern "C" int gpucraft_cuda_kernel_smoke(char* message, std::size_t capacity) {
    constexpr std::size_t count = 4096;
    std::uint64_t* device_output = nullptr;
    cudaError_t error = cudaSetDevice(0);
    if (error != cudaSuccess) {
        std::snprintf(message, capacity, "cudaSetDevice: %s", cudaGetErrorString(error));
        return 0;
    }
    error = cudaMalloc(&device_output, count * sizeof(std::uint64_t));
    if (error != cudaSuccess) {
        std::snprintf(message, capacity, "cudaMalloc: %s", cudaGetErrorString(error));
        return 0;
    }
    const unsigned int blocks = static_cast<unsigned int>((count + kBlockSize - 1) / kBlockSize);
    gpucraft_integer_validation_kernel<<<blocks, kBlockSize>>>(device_output, count);
    error = cudaGetLastError();
    if (error == cudaSuccess) error = cudaDeviceSynchronize();
    std::vector<std::uint64_t> host_output(count);
    if (error == cudaSuccess) {
        error = cudaMemcpy(host_output.data(), device_output, count * sizeof(std::uint64_t), cudaMemcpyDeviceToHost);
    }
    cudaFree(device_output);
    if (error != cudaSuccess) {
        std::snprintf(message, capacity, "CUDA kernel: %s", cudaGetErrorString(error));
        return 0;
    }
    for (std::size_t i = 0; i < count; ++i) {
        const std::uint64_t value = static_cast<std::uint64_t>(i);
        if (host_output[i] != value * value + 17ULL) {
            std::snprintf(message, capacity, "validation mismatch at index %zu", i);
            return 0;
        }
    }
    std::snprintf(message, capacity, "PASS|%zu|CUDA C++ kernel executed and validated", count);
    return 1;
}

extern "C" void gpucraft_cuda_last_error(char* message, std::size_t message_capacity) {
    if (!message || message_capacity == 0) return;
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);
    std::snprintf(message, message_capacity, "%s", rt.last_error.c_str());
}

extern "C" void gpucraft_cuda_shutdown(void) {
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);
    rt.shutdown_locked();
    rt.last_error.clear();
}

extern "C" int gpucraft_cuda_eval_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
) {
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);

    std::size_t total = 0;
    if (!perm || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalPerlinVolume: invalid arguments or volume dimensions");
    }
    if (int rc = rt.ensure_initialized_locked(); rc != 0) return rc;

    cudaError_t err = rt.d_perms.ensure(256);
    if (err != cudaSuccess) return rt.set_error("d_perms.ensure", err);
    err = rt.d_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("d_out.ensure", err);
    err = rt.h_pinned_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("h_pinned_out.ensure", err);

    err = cudaMemcpyAsync(rt.d_perms.ptr, perm, 256, cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perm)", err);

    if (accumulate) {
        std::memcpy(rt.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(rt.d_out.ptr, rt.h_pinned_out.ptr, total * sizeof(float), cudaMemcpyHostToDevice, rt.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const unsigned int blocks = static_cast<unsigned int>((total + kBlockSize - 1) / kBlockSize);
    gpucraft_perlin_volume_kernel<<<blocks, kBlockSize, 0, rt.stream>>>(
        rt.d_perms.ptr,
        offset_x, offset_y, offset_z,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        size_y, size_z, total,
        xz_scale, y_scale, amplitude,
        rt.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_perlin_volume_kernel", err);

    err = cudaMemcpyAsync(rt.h_pinned_out.ptr, rt.d_out.ptr, total * sizeof(float), cudaMemcpyDeviceToHost, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, rt.h_pinned_out.ptr, total * sizeof(float));
    rt.last_error.clear();
    return 0;
}

extern "C" int gpucraft_cuda_eval_smeared_perlin_volume(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate
) {
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);

    std::size_t total = 0;
    if (!perm || !out_buffer || fudge_y_scale == 0.0 || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalSmearedPerlinVolume: invalid arguments or volume dimensions");
    }
    if (int rc = rt.ensure_initialized_locked(); rc != 0) return rc;

    cudaError_t err = rt.d_perms.ensure(256);
    if (err != cudaSuccess) return rt.set_error("d_perms.ensure", err);
    err = rt.d_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("d_out.ensure", err);
    err = rt.h_pinned_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("h_pinned_out.ensure", err);

    err = cudaMemcpyAsync(rt.d_perms.ptr, perm, 256, cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perm)", err);

    if (accumulate) {
        std::memcpy(rt.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(rt.d_out.ptr, rt.h_pinned_out.ptr, total * sizeof(float), cudaMemcpyHostToDevice, rt.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const unsigned int blocks = static_cast<unsigned int>((total + kBlockSize - 1) / kBlockSize);
    gpucraft_smeared_perlin_volume_kernel<<<blocks, kBlockSize, 0, rt.stream>>>(
        rt.d_perms.ptr,
        offset_x, offset_y, offset_z,
        fudge_y_scale,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        size_y, size_z, total,
        xz_scale, y_scale, amplitude,
        rt.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_smeared_perlin_volume_kernel", err);

    err = cudaMemcpyAsync(rt.h_pinned_out.ptr, rt.d_out.ptr, total * sizeof(float), cudaMemcpyDeviceToHost, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, rt.h_pinned_out.ptr, total * sizeof(float));
    rt.last_error.clear();
    return 0;
}

extern "C" int gpucraft_cuda_eval_noise_stack_volume(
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
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);

    std::size_t total = 0;
    if (layer_count < 0 || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalNoiseStackVolume: invalid arguments or volume dimensions");
    }
    if (layer_count == 0) {
        if (!accumulate) {
            std::memset(out_buffer, 0, total * sizeof(float));
        }
        rt.last_error.clear();
        return 0;
    }
    if (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("evalNoiseStackVolume: null layer parameter pointer");
    }
    if (int rc = rt.ensure_initialized_locked(); rc != 0) return rc;

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    cudaError_t err = rt.d_perms.ensure(lc * 256);
    if (err != cudaSuccess) return rt.set_error("d_perms.ensure", err);
    err = rt.d_offset_xs.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_xs.ensure", err);
    err = rt.d_offset_ys.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_ys.ensure", err);
    err = rt.d_offset_zs.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_zs.ensure", err);
    err = rt.d_frequencies.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_frequencies.ensure", err);
    err = rt.d_layer_amps.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_layer_amps.ensure", err);
    err = rt.d_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("d_out.ensure", err);
    err = rt.h_pinned_out.ensure(total);
    if (err != cudaSuccess) return rt.set_error("h_pinned_out.ensure", err);

    err = cudaMemcpyAsync(rt.d_perms.ptr, perms_flat, lc * 256, cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perms)", err);
    err = cudaMemcpyAsync(rt.d_offset_xs.ptr, offset_xs, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_xs)", err);
    err = cudaMemcpyAsync(rt.d_offset_ys.ptr, offset_ys, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_ys)", err);
    err = cudaMemcpyAsync(rt.d_offset_zs.ptr, offset_zs, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_zs)", err);
    err = cudaMemcpyAsync(rt.d_frequencies.ptr, frequencies, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(frequencies)", err);
    err = cudaMemcpyAsync(rt.d_layer_amps.ptr, layer_amplitudes, lc * sizeof(float), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(layer_amps)", err);

    if (accumulate) {
        std::memcpy(rt.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(rt.d_out.ptr, rt.h_pinned_out.ptr, total * sizeof(float), cudaMemcpyHostToDevice, rt.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const unsigned int blocks = static_cast<unsigned int>((total + kBlockSize - 1) / kBlockSize);
    gpucraft_noise_stack_volume_kernel<<<blocks, kBlockSize, 0, rt.stream>>>(
        layer_count,
        rt.d_perms.ptr,
        rt.d_offset_xs.ptr, rt.d_offset_ys.ptr, rt.d_offset_zs.ptr,
        rt.d_frequencies.ptr, rt.d_layer_amps.ptr,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        size_y, size_z, total,
        xz_scale, y_scale, amplitude,
        rt.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_noise_stack_volume_kernel", err);

    err = cudaMemcpyAsync(rt.h_pinned_out.ptr, rt.d_out.ptr, total * sizeof(float), cudaMemcpyDeviceToHost, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, rt.h_pinned_out.ptr, total * sizeof(float));
    rt.last_error.clear();
    return 0;
}

extern "C" int gpucraft_cuda_eval_noise_stack_batch(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes,
    const double* xs, const double* ys, const double* zs,
    float* out, int32_t count
) {
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lock(rt.mutex);

    if (layer_count < 0 || count < 0) {
        return rt.set_error_msg("evalNoiseStackBatch: negative layer_count or count");
    }
    if (count == 0) {
        rt.last_error.clear();
        return 0;
    }
    if (!xs || !ys || !zs || !out) {
        return rt.set_error_msg("evalNoiseStackBatch: null coordinate or output pointer");
    }
    if (layer_count == 0) {
        std::memset(out, 0, static_cast<std::size_t>(count) * sizeof(float));
        rt.last_error.clear();
        return 0;
    }
    if (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("evalNoiseStackBatch: null layer parameter pointer");
    }
    if (int rc = rt.ensure_initialized_locked(); rc != 0) return rc;

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    const std::size_t n = static_cast<std::size_t>(count);

    cudaError_t err = rt.d_perms.ensure(lc * 256);
    if (err != cudaSuccess) return rt.set_error("d_perms.ensure", err);
    err = rt.d_offset_xs.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_xs.ensure", err);
    err = rt.d_offset_ys.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_ys.ensure", err);
    err = rt.d_offset_zs.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_offset_zs.ensure", err);
    err = rt.d_frequencies.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_frequencies.ensure", err);
    err = rt.d_layer_amps.ensure(lc);
    if (err != cudaSuccess) return rt.set_error("d_layer_amps.ensure", err);
    err = rt.d_xs.ensure(n);
    if (err != cudaSuccess) return rt.set_error("d_xs.ensure", err);
    err = rt.d_ys.ensure(n);
    if (err != cudaSuccess) return rt.set_error("d_ys.ensure", err);
    err = rt.d_zs.ensure(n);
    if (err != cudaSuccess) return rt.set_error("d_zs.ensure", err);
    err = rt.d_out.ensure(n);
    if (err != cudaSuccess) return rt.set_error("d_out.ensure", err);
    err = rt.h_pinned_out.ensure(n);
    if (err != cudaSuccess) return rt.set_error("h_pinned_out.ensure", err);

    err = cudaMemcpyAsync(rt.d_perms.ptr, perms_flat, lc * 256, cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perms)", err);
    err = cudaMemcpyAsync(rt.d_offset_xs.ptr, offset_xs, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_xs)", err);
    err = cudaMemcpyAsync(rt.d_offset_ys.ptr, offset_ys, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_ys)", err);
    err = cudaMemcpyAsync(rt.d_offset_zs.ptr, offset_zs, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(offset_zs)", err);
    err = cudaMemcpyAsync(rt.d_frequencies.ptr, frequencies, lc * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(frequencies)", err);
    err = cudaMemcpyAsync(rt.d_layer_amps.ptr, layer_amplitudes, lc * sizeof(float), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(layer_amps)", err);
    err = cudaMemcpyAsync(rt.d_xs.ptr, xs, n * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(xs)", err);
    err = cudaMemcpyAsync(rt.d_ys.ptr, ys, n * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(ys)", err);
    err = cudaMemcpyAsync(rt.d_zs.ptr, zs, n * sizeof(double), cudaMemcpyHostToDevice, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(zs)", err);

    const unsigned int blocks = static_cast<unsigned int>((n + kBlockSize - 1) / kBlockSize);
    gpucraft_noise_stack_batch_kernel<<<blocks, kBlockSize, 0, rt.stream>>>(
        layer_count,
        rt.d_perms.ptr,
        rt.d_offset_xs.ptr, rt.d_offset_ys.ptr, rt.d_offset_zs.ptr,
        rt.d_frequencies.ptr, rt.d_layer_amps.ptr,
        rt.d_xs.ptr, rt.d_ys.ptr, rt.d_zs.ptr,
        rt.d_out.ptr, count
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_noise_stack_batch_kernel", err);

    err = cudaMemcpyAsync(rt.h_pinned_out.ptr, rt.d_out.ptr, n * sizeof(float), cudaMemcpyDeviceToHost, rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(rt.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out, rt.h_pinned_out.ptr, n * sizeof(float));
    rt.last_error.clear();
    return 0;
}
