#include <cuda_runtime.h>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <vector>

__global__ void gpucraft_integer_validation_kernel(std::uint64_t* output, std::size_t count) {
    const std::size_t index = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    if (index < count) {
        const std::uint64_t value = static_cast<std::uint64_t>(index);
        output[index] = value * value + 17ULL;
    }
}

// CUDA execution validation only. This kernel does not generate terrain.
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
    constexpr unsigned int threads = 256;
    const unsigned int blocks = static_cast<unsigned int>((count + threads - 1) / threads);
    gpucraft_integer_validation_kernel<<<blocks, threads>>>(device_output, count);
    error = cudaGetLastError();
    if (error == cudaSuccess) error = cudaDeviceSynchronize();
    std::vector<std::uint64_t> host_output(count);
    if (error == cudaSuccess) error = cudaMemcpy(host_output.data(), device_output, count * sizeof(std::uint64_t), cudaMemcpyDeviceToHost);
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
