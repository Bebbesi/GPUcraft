#include "gpucraft_cuda_engine.h"
#include "gpucraft_noise_math.cuh"

#include <cuda_runtime.h>

#include <algorithm>
#include <atomic>
#include <chrono>
#include <condition_variable>
#include <cstddef>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <memory>
#include <mutex>
#include <shared_mutex>
#include <string>
#include <unordered_map>
#include <vector>

namespace {

constexpr unsigned int kBlockSize = 256;
constexpr int kMaxStreams = 24;
constexpr int kDefaultStreams = 16;
constexpr int kTileLayers = 16;

constexpr uint64_t kDefaultVramBudget = 512ULL * 1024ULL * 1024ULL;
constexpr uint64_t kDefaultMinFreeReserve = 1536ULL * 1024ULL * 1024ULL;
constexpr uint64_t kDefaultPinnedCap = 128ULL * 1024ULL * 1024ULL;

inline std::size_t align_up(std::size_t value, std::size_t align) {
    return (value + (align - 1)) & ~(align - 1);
}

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
    const std::size_t tot = sxy * sz;
    if (tot > static_cast<std::size_t>(INT32_MAX)) return false;
    *total_out = tot;
    return true;
}

enum class NoiseKind : int32_t {
    PERLIN = 1,
    SMEARED_PERLIN = 2,
    PERLIN_STACK = 3,
    SMEARED_STACK = 4
};

struct CudaRuntime;
CudaRuntime& runtime();

struct NoiseHandleData {
    int32_t handle = 0;
    NoiseKind kind = NoiseKind::PERLIN;
    int32_t layer_count = 1;
    void* d_blob = nullptr;
    uint64_t blob_bytes = 0;

    // Single-layer scalar parameters (for PERLIN / SMEARED_PERLIN)
    double offset_x = 0.0;
    double offset_y = 0.0;
    double offset_z = 0.0;
    double fudge_y_scale = 0.0;

    // Device pointers into d_blob
    uint8_t* d_perms = nullptr;
    double* d_ox = nullptr;
    double* d_oy = nullptr;
    double* d_oz = nullptr;
    double* d_fudge = nullptr;
    double* d_freq = nullptr;
    float* d_amp = nullptr;

    std::atomic<uint64_t> last_used_seq{0};

    ~NoiseHandleData();
};

struct BiomeTreeHandleData {
    int32_t handle = 0;
    int32_t node_count = 0;
    void* d_blob = nullptr;
    uint64_t blob_bytes = 0;

    int32_t* d_first_child = nullptr;
    int32_t* d_child_count = nullptr;
    int64_t* d_param_min = nullptr;
    int64_t* d_param_max = nullptr;

    std::atomic<uint64_t> last_used_seq{0};

    ~BiomeTreeHandleData();
};

struct VramGovernor {
    std::atomic<uint64_t> tracked_vram_bytes{0};
    std::atomic<uint64_t> tracked_pinned_bytes{0};
    std::atomic<uint64_t> vram_budget_bytes{kDefaultVramBudget};
    std::atomic<uint64_t> min_free_reserve_bytes{kDefaultMinFreeReserve};
    std::atomic<uint64_t> pinned_cap_bytes{kDefaultPinnedCap};
    std::atomic<int32_t> vram_pressure_paused{0};

    void record_device_free(uint64_t bytes) {
        if (bytes == 0) return;
        uint64_t prev = tracked_vram_bytes.load(std::memory_order_relaxed);
        while (prev >= bytes && !tracked_vram_bytes.compare_exchange_weak(
                   prev, prev - bytes, std::memory_order_relaxed)) {
        }
        if (prev < bytes) {
            tracked_vram_bytes.store(0, std::memory_order_relaxed);
        }
    }

    void record_pinned_free(uint64_t bytes) {
        if (bytes == 0) return;
        uint64_t prev = tracked_pinned_bytes.load(std::memory_order_relaxed);
        while (prev >= bytes && !tracked_pinned_bytes.compare_exchange_weak(
                   prev, prev - bytes, std::memory_order_relaxed)) {
        }
        if (prev < bytes) {
            tracked_pinned_bytes.store(0, std::memory_order_relaxed);
        }
    }
};

template <typename T>
struct TrackedDeviceBuffer {
    T* ptr = nullptr;
    std::size_t capacity = 0;
    uint64_t alloc_bytes = 0;

    void reset(VramGovernor& gov) {
        if (ptr) {
            cudaFree(ptr);
            gov.record_device_free(alloc_bytes);
            ptr = nullptr;
            capacity = 0;
            alloc_bytes = 0;
        }
    }
};

template <typename T>
struct TrackedPinnedBuffer {
    T* ptr = nullptr;
    std::size_t capacity = 0;
    uint64_t alloc_bytes = 0;

    void reset(VramGovernor& gov) {
        if (ptr) {
            cudaFreeHost(ptr);
            gov.record_pinned_free(alloc_bytes);
            ptr = nullptr;
            capacity = 0;
            alloc_bytes = 0;
        }
    }
};

struct StreamSlot {
    bool initialized = false;
    cudaStream_t stream = nullptr;
    cudaEvent_t done_event_fast = nullptr;
    cudaEvent_t done_event_blocking = nullptr;

    TrackedDeviceBuffer<float> d_out;
    TrackedPinnedBuffer<float> h_pinned_out;

    TrackedDeviceBuffer<gpucraft_volume_task_desc> d_batch_tasks;
    TrackedPinnedBuffer<gpucraft_volume_task_desc> h_pinned_batch_tasks;

    TrackedDeviceBuffer<float> d_biome_packed;
    TrackedPinnedBuffer<float> h_pinned_biome_in;
    TrackedDeviceBuffer<int32_t> d_biome_out;
    TrackedPinnedBuffer<int32_t> h_pinned_biome_out;

    // Legacy non-handle fallback staging buffers (only allocated if legacy API called)
    TrackedDeviceBuffer<uint8_t> d_legacy_perms;
    TrackedDeviceBuffer<double> d_legacy_ox;
    TrackedDeviceBuffer<double> d_legacy_oy;
    TrackedDeviceBuffer<double> d_legacy_oz;
    TrackedDeviceBuffer<double> d_legacy_freq;
    TrackedDeviceBuffer<float> d_legacy_amp;
    TrackedDeviceBuffer<double> d_legacy_xs;
    TrackedDeviceBuffer<double> d_legacy_ys;
    TrackedDeviceBuffer<double> d_legacy_zs;

    void reset_buffers(VramGovernor& gov) {
        if (stream) {
            cudaStreamSynchronize(stream);
        }
        d_out.reset(gov);
        h_pinned_out.reset(gov);
        d_batch_tasks.reset(gov);
        h_pinned_batch_tasks.reset(gov);
        d_biome_packed.reset(gov);
        h_pinned_biome_in.reset(gov);
        d_biome_out.reset(gov);
        h_pinned_biome_out.reset(gov);
        d_legacy_perms.reset(gov);
        d_legacy_ox.reset(gov);
        d_legacy_oy.reset(gov);
        d_legacy_oz.reset(gov);
        d_legacy_freq.reset(gov);
        d_legacy_amp.reset(gov);
        d_legacy_xs.reset(gov);
        d_legacy_ys.reset(gov);
        d_legacy_zs.reset(gov);
    }

    void destroy(VramGovernor& gov) {
        reset_buffers(gov);
        if (done_event_fast) {
            cudaEventDestroy(done_event_fast);
            done_event_fast = nullptr;
        }
        if (done_event_blocking) {
            cudaEventDestroy(done_event_blocking);
            done_event_blocking = nullptr;
        }
        if (stream) {
            cudaStreamDestroy(stream);
            stream = nullptr;
        }
        initialized = false;
    }
};

struct CudaRuntime {
    std::mutex init_mutex;
    std::mutex error_mutex;
    std::string last_error;
    std::atomic<bool> device_ready{false};

    VramGovernor gov;

    // Lock-free stream slot pool
    std::atomic<int32_t> active_stream_count{kDefaultStreams};
    std::atomic<uint32_t> slot_mask{0};
    std::atomic<int32_t> slot_waiters{0};
    std::mutex slot_wait_mutex;
    std::condition_variable slot_wait_cv;
    StreamSlot slots[kMaxStreams];

    // Persistent device descriptor handle caches
    std::shared_mutex cache_mutex;
    std::atomic<int32_t> next_handle_id{1};
    std::atomic<uint64_t> lru_seq{1};
    std::unordered_map<int32_t, std::shared_ptr<NoiseHandleData>> noise_cache;
    std::unordered_map<int32_t, std::shared_ptr<BiomeTreeHandleData>> biome_cache;

    ~CudaRuntime() {
        shutdown();
    }

    int set_error(const char* context, cudaError_t err) {
        std::lock_guard<std::mutex> lk(error_mutex);
        last_error = std::string(context) + ": " + cudaGetErrorString(err);
        return static_cast<int>(err == cudaSuccess ? -1 : err);
    }

    int set_error_msg(const char* msg, int code = GPUCRAFT_ERR_INVALID_ARG) {
        std::lock_guard<std::mutex> lk(error_mutex);
        last_error = msg;
        return code;
    }

    void clear_error() {
        std::lock_guard<std::mutex> lk(error_mutex);
        last_error.clear();
    }

    int ensure_device_ready() {
        if (device_ready.load(std::memory_order_acquire)) {
            return GPUCRAFT_OK;
        }
        std::lock_guard<std::mutex> lk(init_mutex);
        if (device_ready.load(std::memory_order_relaxed)) {
            return GPUCRAFT_OK;
        }
        cudaError_t err = cudaSetDevice(0);
        if (err != cudaSuccess) {
            return set_error("cudaSetDevice", err);
        }
        const int n = active_stream_count.load(std::memory_order_relaxed);
        for (int i = 0; i < n; ++i) {
            int rc = ensure_slot_init_locked(i);
            if (rc != GPUCRAFT_OK) {
                return rc;
            }
        }
        device_ready.store(true, std::memory_order_release);
        return GPUCRAFT_OK;
    }

    int ensure_slot_init_locked(int idx) {
        StreamSlot& s = slots[idx];
        if (s.initialized) {
            return GPUCRAFT_OK;
        }
        cudaError_t err = cudaStreamCreateWithFlags(&s.stream, cudaStreamNonBlocking);
        if (err != cudaSuccess) {
            return set_error("cudaStreamCreateWithFlags", err);
        }
        err = cudaEventCreateWithFlags(&s.done_event_fast, cudaEventDisableTiming);
        if (err != cudaSuccess) {
            return set_error("cudaEventCreateWithFlags(fast)", err);
        }
        err = cudaEventCreateWithFlags(&s.done_event_blocking, cudaEventDisableTiming | cudaEventBlockingSync);
        if (err != cudaSuccess) {
            return set_error("cudaEventCreateWithFlags(blocking)", err);
        }
        s.initialized = true;
        return GPUCRAFT_OK;
    }

    int ensure_slot_ready(int idx) {
        if (slots[idx].initialized) {
            return GPUCRAFT_OK;
        }
        std::lock_guard<std::mutex> lk(init_mutex);
        return ensure_slot_init_locked(idx);
    }

    int try_claim_slot_once() {
        const int count = active_stream_count.load(std::memory_order_acquire);
        uint32_t mask = slot_mask.load(std::memory_order_relaxed);
        while (true) {
            int free_idx = -1;
            for (int i = 0; i < count; ++i) {
                if ((mask & (1u << i)) == 0u) {
                    free_idx = i;
                    break;
                }
            }
            if (free_idx < 0) {
                return -1;
            }
            const uint32_t desired = mask | (1u << free_idx);
            if (slot_mask.compare_exchange_weak(mask, desired,
                    std::memory_order_acquire, std::memory_order_relaxed)) {
                return free_idx;
            }
        }
    }

    int acquire_slot(bool non_blocking, int wait_ms) {
        int idx = try_claim_slot_once();
        if (idx >= 0 || non_blocking || wait_ms <= 0) {
            return idx;
        }
        const auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(wait_ms);
        slot_waiters.fetch_add(1, std::memory_order_relaxed);
        std::unique_lock<std::mutex> lk(slot_wait_mutex);
        while (true) {
            idx = try_claim_slot_once();
            if (idx >= 0) {
                break;
            }
            if (slot_wait_cv.wait_until(lk, deadline) == std::cv_status::timeout) {
                idx = try_claim_slot_once();
                break;
            }
        }
        slot_waiters.fetch_sub(1, std::memory_order_relaxed);
        return idx;
    }

    void release_slot(int idx) {
        if (idx < 0 || idx >= kMaxStreams) return;
        slot_mask.fetch_and(~(1u << idx), std::memory_order_release);
        if (slot_waiters.load(std::memory_order_relaxed) > 0) {
            std::lock_guard<std::mutex> lk(slot_wait_mutex);
            slot_wait_cv.notify_one();
        }
    }

    // Evicts the oldest cached noise or biome handle not currently referenced by an active stream.
    bool evict_one_lru_cache_entry() {
        std::unique_lock<std::shared_mutex> lk(cache_mutex);
        int32_t oldest_noise = -1;
        uint64_t oldest_noise_seq = UINT64_MAX;
        for (const auto& kv : noise_cache) {
            if (kv.second.use_count() == 1) {
                const uint64_t seq = kv.second->last_used_seq.load(std::memory_order_relaxed);
                if (seq < oldest_noise_seq) {
                    oldest_noise_seq = seq;
                    oldest_noise = kv.first;
                }
            }
        }
        int32_t oldest_biome = -1;
        uint64_t oldest_biome_seq = UINT64_MAX;
        for (const auto& kv : biome_cache) {
            if (kv.second.use_count() == 1) {
                const uint64_t seq = kv.second->last_used_seq.load(std::memory_order_relaxed);
                if (seq < oldest_biome_seq) {
                    oldest_biome_seq = seq;
                    oldest_biome = kv.first;
                }
            }
        }
        if (oldest_noise < 0 && oldest_biome < 0) {
            return false;
        }
        if (oldest_noise >= 0 && (oldest_biome < 0 || oldest_noise_seq <= oldest_biome_seq)) {
            noise_cache.erase(oldest_noise);
            return true;
        }
        biome_cache.erase(oldest_biome);
        return true;
    }

    int alloc_device_checked(void** out_ptr, uint64_t bytes) {
        if (bytes == 0) {
            *out_ptr = nullptr;
            return GPUCRAFT_OK;
        }
        const uint64_t budget = gov.vram_budget_bytes.load(std::memory_order_relaxed);
        while (gov.tracked_vram_bytes.load(std::memory_order_relaxed) + bytes > budget) {
            if (!evict_one_lru_cache_entry()) {
                return set_error_msg("VRAM budget exceeded", GPUCRAFT_ERR_VRAM_BUDGET);
            }
        }

        std::size_t free_mem = 0;
        std::size_t total_mem = 0;
        cudaError_t info_err = cudaMemGetInfo(&free_mem, &total_mem);
        if (info_err == cudaSuccess) {
            const uint64_t reserve = gov.min_free_reserve_bytes.load(std::memory_order_relaxed);
            if (static_cast<uint64_t>(free_mem) < reserve + bytes) {
                if (static_cast<uint64_t>(free_mem) < reserve / 2ULL) {
                    gov.vram_pressure_paused.store(1, std::memory_order_release);
                }
                return set_error_msg("Host free VRAM below reserve threshold", GPUCRAFT_ERR_HOST_VRAM_PRESSURE);
            }
            if (static_cast<uint64_t>(free_mem) >= reserve) {
                gov.vram_pressure_paused.store(0, std::memory_order_release);
            }
        }

        // Reserve budget atomically before calling cudaMalloc
        uint64_t prev = gov.tracked_vram_bytes.load(std::memory_order_relaxed);
        while (true) {
            if (prev + bytes > budget) {
                return set_error_msg("VRAM budget exceeded under concurrent alloc", GPUCRAFT_ERR_VRAM_BUDGET);
            }
            if (gov.tracked_vram_bytes.compare_exchange_weak(
                    prev, prev + bytes, std::memory_order_acq_rel, std::memory_order_relaxed)) {
                break;
            }
        }

        void* ptr = nullptr;
        cudaError_t err = cudaMalloc(&ptr, static_cast<std::size_t>(bytes));
        if (err != cudaSuccess) {
            gov.record_device_free(bytes);
            if (err == cudaErrorMemoryAllocation) {
                return set_error_msg("cudaMalloc out of memory", GPUCRAFT_ERR_HOST_VRAM_PRESSURE);
            }
            return set_error("cudaMalloc", err);
        }
        *out_ptr = ptr;
        return GPUCRAFT_OK;
    }

    int alloc_pinned_checked(void** out_ptr, uint64_t bytes) {
        if (bytes == 0) {
            *out_ptr = nullptr;
            return GPUCRAFT_OK;
        }
        const uint64_t cap = gov.pinned_cap_bytes.load(std::memory_order_relaxed);
        uint64_t prev = gov.tracked_pinned_bytes.load(std::memory_order_relaxed);
        while (true) {
            if (prev + bytes > cap) {
                return set_error_msg("Pinned host staging cap exceeded", GPUCRAFT_ERR_VRAM_BUDGET);
            }
            if (gov.tracked_pinned_bytes.compare_exchange_weak(
                    prev, prev + bytes, std::memory_order_acq_rel, std::memory_order_relaxed)) {
                break;
            }
        }
        void* ptr = nullptr;
        cudaError_t err = cudaHostAlloc(&ptr, static_cast<std::size_t>(bytes), cudaHostAllocDefault);
        if (err != cudaSuccess) {
            gov.record_pinned_free(bytes);
            return set_error("cudaHostAlloc", err);
        }
        *out_ptr = ptr;
        return GPUCRAFT_OK;
    }

    template <typename T>
    int ensure_device_buf(TrackedDeviceBuffer<T>& buf, std::size_t count) {
        if (count <= buf.capacity) {
            return GPUCRAFT_OK;
        }
        buf.reset(gov);
        const uint64_t bytes = static_cast<uint64_t>(count) * sizeof(T);
        void* ptr = nullptr;
        const int rc = alloc_device_checked(&ptr, bytes);
        if (rc != GPUCRAFT_OK) {
            return rc;
        }
        buf.ptr = static_cast<T*>(ptr);
        buf.capacity = count;
        buf.alloc_bytes = bytes;
        return GPUCRAFT_OK;
    }

    template <typename T>
    int ensure_pinned_buf(TrackedPinnedBuffer<T>& buf, std::size_t count) {
        if (count <= buf.capacity) {
            return GPUCRAFT_OK;
        }
        buf.reset(gov);
        const uint64_t bytes = static_cast<uint64_t>(count) * sizeof(T);
        void* ptr = nullptr;
        const int rc = alloc_pinned_checked(&ptr, bytes);
        if (rc != GPUCRAFT_OK) {
            return rc;
        }
        buf.ptr = static_cast<T*>(ptr);
        buf.capacity = count;
        buf.alloc_bytes = bytes;
        return GPUCRAFT_OK;
    }

    int trim_idle_buffers() {
        const int count = active_stream_count.load(std::memory_order_acquire);
        int trimmed = 0;
        for (int i = 0; i < count; ++i) {
            uint32_t mask = slot_mask.load(std::memory_order_relaxed);
            if ((mask & (1u << i)) != 0u) continue;
            if (slot_mask.compare_exchange_strong(mask, mask | (1u << i),
                    std::memory_order_acquire, std::memory_order_relaxed)) {
                slots[i].reset_buffers(gov);
                release_slot(i);
                trimmed++;
            }
        }
        return trimmed;
    }

    void clear_caches() {
        std::unique_lock<std::shared_mutex> lk(cache_mutex);
        noise_cache.clear();
        biome_cache.clear();
    }

    void shutdown() {
        // Wait up to 2.5s for any active slots to finish cleanly
        const auto deadline = std::chrono::steady_clock::now() + std::chrono::milliseconds(2500);
        while (slot_mask.load(std::memory_order_acquire) != 0u) {
            if (std::chrono::steady_clock::now() >= deadline) {
                break;
            }
            std::unique_lock<std::mutex> lk(slot_wait_mutex);
            slot_wait_cv.wait_for(lk, std::chrono::milliseconds(10));
        }

        clear_caches();

        std::lock_guard<std::mutex> lk(init_mutex);
        for (int i = 0; i < kMaxStreams; ++i) {
            slots[i].destroy(gov);
        }
        device_ready.store(false, std::memory_order_release);
        gov.vram_pressure_paused.store(0, std::memory_order_release);
    }
};

CudaRuntime& runtime() {
    static CudaRuntime instance;
    return instance;
}

NoiseHandleData::~NoiseHandleData() {
    if (d_blob) {
        cudaFree(d_blob);
        runtime().gov.record_device_free(blob_bytes);
        d_blob = nullptr;
        blob_bytes = 0;
    }
}

BiomeTreeHandleData::~BiomeTreeHandleData() {
    if (d_blob) {
        cudaFree(d_blob);
        runtime().gov.record_device_free(blob_bytes);
        d_blob = nullptr;
        blob_bytes = 0;
    }
}

struct SlotGuard {
    CudaRuntime& rt;
    int idx;
    SlotGuard(CudaRuntime& r, int i) : rt(r), idx(i) {}
    ~SlotGuard() {
        if (idx >= 0) {
            rt.release_slot(idx);
        }
    }
    SlotGuard(const SlotGuard&) = delete;
    SlotGuard& operator=(const SlotGuard&) = delete;
};

struct MemcpyF32Ctx {
    float* ptr;
};

int memcpy_in_f32(void* ctx, float* dst_pinned, std::size_t count) {
    auto* c = static_cast<MemcpyF32Ctx*>(ctx);
    std::memcpy(dst_pinned, c->ptr, count * sizeof(float));
    return 0;
}

int memcpy_out_f32(void* ctx, const float* src_pinned, std::size_t count) {
    auto* c = static_cast<MemcpyF32Ctx*>(ctx);
    std::memcpy(c->ptr, src_pinned, count * sizeof(float));
    return 0;
}

struct MemcpyBiomeCtx {
    const float* packed_in;
    int32_t* out_idx;
};

int memcpy_in_biome(void* ctx, float* dst_pinned, std::size_t count) {
    auto* c = static_cast<MemcpyBiomeCtx*>(ctx);
    std::memcpy(dst_pinned, c->packed_in, count * sizeof(float));
    return 0;
}

int memcpy_out_biome(void* ctx, const int32_t* src_pinned, std::size_t count) {
    auto* c = static_cast<MemcpyBiomeCtx*>(ctx);
    std::memcpy(c->out_idx, src_pinned, count * sizeof(int32_t));
    return 0;
}

} // namespace

// ---------------------------------------------------------------------------
// CUDA Device Kernels (compiled with --fmad=false --ftz=false --prec-div=true)
// Pascal sm_61 Optimized: Single-Load __shared__ + K=4 Y-Column Register Reuse
// ---------------------------------------------------------------------------

__global__ void gpucraft_integer_validation_kernel(std::uint64_t* output, std::size_t count) {
    const std::size_t index = static_cast<std::size_t>(blockIdx.x) * blockDim.x + threadIdx.x;
    if (index < count) {
        const std::uint64_t value = static_cast<std::uint64_t>(index);
        output[index] = value * value + 17ULL;
    }
}

__global__ void gpucraft_perlin_volume_k4_kernel(
    const uint8_t* __restrict__ d_perm,
    double offset_x, double offset_y, double offset_z,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z,
    uint32_t y_tiles, uint32_t total_tiles,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perm[256];
    s_perm[threadIdx.x] = d_perm[threadIdx.x];
    __syncthreads();

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    if (tile_idx >= total_tiles) {
        return;
    }

    const uint32_t ty = tile_idx % y_tiles;
    const uint32_t xz = tile_idx / y_tiles;
    const uint32_t iz = xz % size_z;
    const uint32_t ix = xz / size_z;
    const uint32_t iy_base = ty << 2;

    const double scaled_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x) * xz_scale;
    const double scaled_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z) * xz_scale;

    const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
        s_perm, offset_x, offset_z, scaled_x, scaled_z
    );

    const uint32_t base_out = iy_base + xz * size_y;
    #pragma unroll
    for (uint32_t k = 0; k < 4; ++k) {
        const uint32_t iy = iy_base + k;
        if (iy < size_y) {
            const double scaled_y = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y) * y_scale;
            const float sample = gpucraft::perlin_sample_y_with_xz(s_perm, xz_setup, offset_y, scaled_y);
            const float contrib = amplitude * sample;
            const uint32_t out_idx = base_out + k;
            d_out[out_idx] = accumulate ? (d_out[out_idx] + contrib) : contrib;
        }
    }
}

__global__ void gpucraft_smeared_perlin_volume_k4_kernel(
    const uint8_t* __restrict__ d_perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z,
    uint32_t y_tiles, uint32_t total_tiles,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perm[256];
    s_perm[threadIdx.x] = d_perm[threadIdx.x];
    __syncthreads();

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    if (tile_idx >= total_tiles) {
        return;
    }

    const uint32_t ty = tile_idx % y_tiles;
    const uint32_t xz = tile_idx / y_tiles;
    const uint32_t iz = xz % size_z;
    const uint32_t ix = xz / size_z;
    const uint32_t iy_base = ty << 2;

    const double scaled_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x) * xz_scale;
    const double scaled_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z) * xz_scale;

    const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
        s_perm, offset_x, offset_z, scaled_x, scaled_z
    );

    const uint32_t base_out = iy_base + xz * size_y;
    #pragma unroll
    for (uint32_t k = 0; k < 4; ++k) {
        const uint32_t iy = iy_base + k;
        if (iy < size_y) {
            const double original_y = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y) * y_scale;
            const float sample = gpucraft::smeared_perlin_sample_y_with_xz(
                s_perm, xz_setup, offset_y, fudge_y_scale, original_y
            );
            const float contrib = amplitude * sample;
            const uint32_t out_idx = base_out + k;
            d_out[out_idx] = accumulate ? (d_out[out_idx] + contrib) : contrib;
        }
    }
}

__global__ void gpucraft_noise_stack_volume_k4_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z,
    uint32_t y_tiles, uint32_t total_tiles,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perms[kTileLayers * 256];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = tile_idx < total_tiles;

    double block_x = 0.0;
    double block_z = 0.0;
    double block_y[4] = {0.0, 0.0, 0.0, 0.0};
    float acc[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    uint32_t iy_base = 0;
    uint32_t base_out = 0;

    if (active) {
        const uint32_t ty = tile_idx % y_tiles;
        const uint32_t xz = tile_idx / y_tiles;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;
        iy_base = ty << 2;
        base_out = iy_base + xz * size_y;

        block_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x);
        block_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z);
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            const uint32_t iy = iy_base + k;
            if (iy < size_y) {
                block_y[k] = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y);
                acc[k] = accumulate ? d_out[base_out + k] : 0.0f;
            }
        }
    }

    // All threads participate in cooperative shared-memory loads & __syncthreads()
    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms[tl * 256 + threadIdx.x] =
                d_perms_flat[static_cast<std::size_t>(base + tl) * 256 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = xz_scale * freq;
                const double layer_y_scale = y_scale * freq;
                const float layer_amp = amplitude * s_amp[tl];
                const double oy = s_oy[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );

                #pragma unroll
                for (uint32_t k = 0; k < 4; ++k) {
                    if (iy_base + k < size_y) {
                        const float sample = gpucraft::perlin_sample_y_with_xz(
                            perm, xz_setup, oy, block_y[k] * layer_y_scale
                        );
                        acc[k] += layer_amp * sample;
                    }
                }
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            if (iy_base + k < size_y) {
                d_out[base_out + k] = acc[k];
            }
        }
    }
}

// Small-volume K=1 specialization (blockSize=64) for Overworld 5x49x5 (1225 cells) and 4x96x4 (1536 cells):
// Launches 20-24 blocks across Pascal sm_61 SMs instead of 2 blocks with K=4, cutting latency ~3-4x.
__global__ void gpucraft_noise_stack_volume_k1_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z, uint32_t total_cells,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint32_t s_perms_u32[kTileLayers * 64];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const uint32_t cell_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = cell_idx < total_cells;

    double block_x = 0.0;
    double block_y = 0.0;
    double block_z = 0.0;
    float acc = 0.0f;

    if (active) {
        const uint32_t iy = cell_idx % size_y;
        const uint32_t xz = cell_idx / size_y;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;

        block_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x);
        block_y = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y);
        block_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z);
        acc = accumulate ? d_out[cell_idx] : 0.0f;
    }

    const uint32_t* d_perms_u32 = reinterpret_cast<const uint32_t*>(d_perms_flat);
    const uint8_t* s_perms = reinterpret_cast<const uint8_t*>(s_perms_u32);

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms_u32[tl * 64 + threadIdx.x] =
                d_perms_u32[static_cast<std::size_t>(base + tl) * 64 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = xz_scale * freq;
                const double layer_y_scale = y_scale * freq;
                const float layer_amp = amplitude * s_amp[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );
                const float sample = gpucraft::perlin_sample_y_with_xz(
                    perm, xz_setup, s_oy[tl], block_y * layer_y_scale
                );
                acc += layer_amp * sample;
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        d_out[cell_idx] = acc;
    }
}

__global__ void gpucraft_smeared_stack_volume_k1_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_fudge_y_scales,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z, uint32_t total_cells,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint32_t s_perms_u32[kTileLayers * 64];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_fudge[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const uint32_t cell_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = cell_idx < total_cells;

    double block_x = 0.0;
    double block_y = 0.0;
    double block_z = 0.0;
    float acc = 0.0f;

    if (active) {
        const uint32_t iy = cell_idx % size_y;
        const uint32_t xz = cell_idx / size_y;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;

        block_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x);
        block_y = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y);
        block_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z);
        acc = accumulate ? d_out[cell_idx] : 0.0f;
    }

    const uint32_t* d_perms_u32 = reinterpret_cast<const uint32_t*>(d_perms_flat);
    const uint8_t* s_perms = reinterpret_cast<const uint8_t*>(s_perms_u32);

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms_u32[tl * 64 + threadIdx.x] =
                d_perms_u32[static_cast<std::size_t>(base + tl) * 64 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_fudge[threadIdx.x] = d_fudge_y_scales[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = xz_scale * freq;
                const double layer_y_scale = y_scale * freq;
                const float layer_amp = amplitude * s_amp[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );
                const float sample = gpucraft::smeared_perlin_sample_y_with_xz(
                    perm, xz_setup, s_oy[tl], s_fudge[tl], block_y * layer_y_scale
                );
                acc += layer_amp * sample;
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        d_out[cell_idx] = acc;
    }
}

__global__ void gpucraft_smeared_stack_volume_k4_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_fudge_y_scales,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    uint32_t size_y, uint32_t size_z,
    uint32_t y_tiles, uint32_t total_tiles,
    double xz_scale, double y_scale, float amplitude,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perms[kTileLayers * 256];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_fudge[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = tile_idx < total_tiles;

    double block_x = 0.0;
    double block_z = 0.0;
    double block_y[4] = {0.0, 0.0, 0.0, 0.0};
    float acc[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    uint32_t iy_base = 0;
    uint32_t base_out = 0;

    if (active) {
        const uint32_t ty = tile_idx % y_tiles;
        const uint32_t xz = tile_idx / y_tiles;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;
        iy_base = ty << 2;
        base_out = iy_base + xz * size_y;

        block_x = static_cast<double>(min_block_x + static_cast<int32_t>(ix) * step_block_x);
        block_z = static_cast<double>(min_block_z + static_cast<int32_t>(iz) * step_block_z);
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            const uint32_t iy = iy_base + k;
            if (iy < size_y) {
                block_y[k] = static_cast<double>(min_block_y + static_cast<int32_t>(iy) * step_block_y);
                acc[k] = accumulate ? d_out[base_out + k] : 0.0f;
            }
        }
    }

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms[tl * 256 + threadIdx.x] =
                d_perms_flat[static_cast<std::size_t>(base + tl) * 256 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_fudge[threadIdx.x] = d_fudge_y_scales[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = xz_scale * freq;
                const double layer_y_scale = y_scale * freq;
                const float layer_amp = amplitude * s_amp[tl];
                const double oy = s_oy[tl];
                const double fudge = s_fudge[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );

                #pragma unroll
                for (uint32_t k = 0; k < 4; ++k) {
                    if (iy_base + k < size_y) {
                        const float sample = gpucraft::smeared_perlin_sample_y_with_xz(
                            perm, xz_setup, oy, fudge, block_y[k] * layer_y_scale
                        );
                        acc[k] += layer_amp * sample;
                    }
                }
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            if (iy_base + k < size_y) {
                d_out[base_out + k] = acc[k];
            }
        }
    }
}

__global__ void gpucraft_noise_stack_volume_batch_k4_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    const gpucraft_volume_task_desc* __restrict__ d_tasks,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perms[kTileLayers * 256];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const gpucraft_volume_task_desc task = d_tasks[blockIdx.y];
    const uint32_t size_x = static_cast<uint32_t>(task.size_x);
    const uint32_t size_y = static_cast<uint32_t>(task.size_y);
    const uint32_t size_z = static_cast<uint32_t>(task.size_z);
    const uint32_t y_tiles = (size_y + 3u) >> 2;
    const uint32_t total_tiles = size_x * size_z * y_tiles;

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = tile_idx < total_tiles;

    double block_x = 0.0;
    double block_z = 0.0;
    double block_y[4] = {0.0, 0.0, 0.0, 0.0};
    float acc[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    uint32_t iy_base = 0;
    uint32_t base_out = 0;
    float* task_out = d_out + task.out_offset;

    if (active) {
        const uint32_t ty = tile_idx % y_tiles;
        const uint32_t xz = tile_idx / y_tiles;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;
        iy_base = ty << 2;
        base_out = iy_base + xz * size_y;

        block_x = static_cast<double>(task.min_block_x + static_cast<int32_t>(ix) * task.step_block_x);
        block_z = static_cast<double>(task.min_block_z + static_cast<int32_t>(iz) * task.step_block_z);
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            const uint32_t iy = iy_base + k;
            if (iy < size_y) {
                block_y[k] = static_cast<double>(task.min_block_y + static_cast<int32_t>(iy) * task.step_block_y);
                acc[k] = accumulate ? task_out[base_out + k] : 0.0f;
            }
        }
    }

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms[tl * 256 + threadIdx.x] =
                d_perms_flat[static_cast<std::size_t>(base + tl) * 256 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = task.xz_scale * freq;
                const double layer_y_scale = task.y_scale * freq;
                const float layer_amp = task.amplitude * s_amp[tl];
                const double oy = s_oy[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );

                #pragma unroll
                for (uint32_t k = 0; k < 4; ++k) {
                    if (iy_base + k < size_y) {
                        const float sample = gpucraft::perlin_sample_y_with_xz(
                            perm, xz_setup, oy, block_y[k] * layer_y_scale
                        );
                        acc[k] += layer_amp * sample;
                    }
                }
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            if (iy_base + k < size_y) {
                task_out[base_out + k] = acc[k];
            }
        }
    }
}

__global__ void gpucraft_smeared_stack_volume_batch_k4_kernel(
    int32_t layer_count,
    const uint8_t* __restrict__ d_perms_flat,
    const double* __restrict__ d_offset_xs,
    const double* __restrict__ d_offset_ys,
    const double* __restrict__ d_offset_zs,
    const double* __restrict__ d_fudge_y_scales,
    const double* __restrict__ d_frequencies,
    const float* __restrict__ d_layer_amps,
    const gpucraft_volume_task_desc* __restrict__ d_tasks,
    float* __restrict__ d_out, int accumulate
) {
    __shared__ uint8_t s_perms[kTileLayers * 256];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_fudge[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const gpucraft_volume_task_desc task = d_tasks[blockIdx.y];
    const uint32_t size_x = static_cast<uint32_t>(task.size_x);
    const uint32_t size_y = static_cast<uint32_t>(task.size_y);
    const uint32_t size_z = static_cast<uint32_t>(task.size_z);
    const uint32_t y_tiles = (size_y + 3u) >> 2;
    const uint32_t total_tiles = size_x * size_z * y_tiles;

    const uint32_t tile_idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = tile_idx < total_tiles;

    double block_x = 0.0;
    double block_z = 0.0;
    double block_y[4] = {0.0, 0.0, 0.0, 0.0};
    float acc[4] = {0.0f, 0.0f, 0.0f, 0.0f};
    uint32_t iy_base = 0;
    uint32_t base_out = 0;
    float* task_out = d_out + task.out_offset;

    if (active) {
        const uint32_t ty = tile_idx % y_tiles;
        const uint32_t xz = tile_idx / y_tiles;
        const uint32_t iz = xz % size_z;
        const uint32_t ix = xz / size_z;
        iy_base = ty << 2;
        base_out = iy_base + xz * size_y;

        block_x = static_cast<double>(task.min_block_x + static_cast<int32_t>(ix) * task.step_block_x);
        block_z = static_cast<double>(task.min_block_z + static_cast<int32_t>(iz) * task.step_block_z);
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            const uint32_t iy = iy_base + k;
            if (iy < size_y) {
                block_y[k] = static_cast<double>(task.min_block_y + static_cast<int32_t>(iy) * task.step_block_y);
                acc[k] = accumulate ? task_out[base_out + k] : 0.0f;
            }
        }
    }

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms[tl * 256 + threadIdx.x] =
                d_perms_flat[static_cast<std::size_t>(base + tl) * 256 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_fudge[threadIdx.x] = d_fudge_y_scales[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const uint8_t* perm = s_perms + tl * 256;
                const double freq = s_freq[tl];
                const double layer_xz_scale = task.xz_scale * freq;
                const double layer_y_scale = task.y_scale * freq;
                const float layer_amp = task.amplitude * s_amp[tl];
                const double oy = s_oy[tl];
                const double fudge = s_fudge[tl];

                const gpucraft::PerlinXZSetup xz_setup = gpucraft::perlin_prepare_xz(
                    perm, s_ox[tl], s_oz[tl],
                    block_x * layer_xz_scale,
                    block_z * layer_xz_scale
                );

                #pragma unroll
                for (uint32_t k = 0; k < 4; ++k) {
                    if (iy_base + k < size_y) {
                        const float sample = gpucraft::smeared_perlin_sample_y_with_xz(
                            perm, xz_setup, oy, fudge, block_y[k] * layer_y_scale
                        );
                        acc[k] += layer_amp * sample;
                    }
                }
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        #pragma unroll
        for (uint32_t k = 0; k < 4; ++k) {
            if (iy_base + k < size_y) {
                task_out[base_out + k] = acc[k];
            }
        }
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
    __shared__ uint8_t s_perms[kTileLayers * 256];
    __shared__ double s_ox[kTileLayers];
    __shared__ double s_oy[kTileLayers];
    __shared__ double s_oz[kTileLayers];
    __shared__ double s_freq[kTileLayers];
    __shared__ float s_amp[kTileLayers];

    const uint32_t idx = blockIdx.x * blockDim.x + threadIdx.x;
    const bool active = idx < static_cast<uint32_t>(count);

    const double bx = active ? d_xs[idx] : 0.0;
    const double by = active ? d_ys[idx] : 0.0;
    const double bz = active ? d_zs[idx] : 0.0;
    float acc = 0.0f;

    for (int32_t base = 0; base < layer_count; base += kTileLayers) {
        const int32_t tile_n = (layer_count - base < kTileLayers) ? (layer_count - base) : kTileLayers;
        for (int32_t tl = 0; tl < tile_n; ++tl) {
            s_perms[tl * 256 + threadIdx.x] =
                d_perms_flat[static_cast<std::size_t>(base + tl) * 256 + threadIdx.x];
        }
        if (static_cast<int32_t>(threadIdx.x) < tile_n) {
            const int32_t l = base + static_cast<int32_t>(threadIdx.x);
            s_ox[threadIdx.x] = d_offset_xs[l];
            s_oy[threadIdx.x] = d_offset_ys[l];
            s_oz[threadIdx.x] = d_offset_zs[l];
            s_freq[threadIdx.x] = d_frequencies[l];
            s_amp[threadIdx.x] = d_layer_amps[l];
        }
        __syncthreads();

        if (active) {
            for (int32_t tl = 0; tl < tile_n; ++tl) {
                const double freq = s_freq[tl];
                const float sample = gpucraft::perlin_sample_3d(
                    s_perms + tl * 256,
                    s_ox[tl], s_oy[tl], s_oz[tl],
                    bx * freq, by * freq, bz * freq
                );
                acc += s_amp[tl] * sample;
            }
        }
        if (base + kTileLayers < layer_count) {
            __syncthreads();
        }
    }

    if (active) {
        d_out[idx] = acc;
    }
}

__global__ void gpucraft_biome_rtree_kernel(
    int32_t node_count,
    const int32_t* __restrict__ d_first_child,
    const int32_t* __restrict__ d_child_count,
    const int64_t* __restrict__ d_param_min,
    const int64_t* __restrict__ d_param_max,
    const float* __restrict__ d_packed_6ch,
    int32_t count,
    int32_t* __restrict__ d_out_leaf_idx
) {
    const uint32_t idx = blockIdx.x * blockDim.x + threadIdx.x;
    if (idx >= static_cast<uint32_t>(count)) {
        return;
    }
    const std::size_t n = static_cast<std::size_t>(count);
    int64_t target[7];
    target[0] = gpucraft::climate_quantize_coord(d_packed_6ch[idx]);
    target[1] = gpucraft::climate_quantize_coord(d_packed_6ch[n + idx]);
    target[2] = gpucraft::climate_quantize_coord(d_packed_6ch[2 * n + idx]);
    target[3] = gpucraft::climate_quantize_coord(d_packed_6ch[3 * n + idx]);
    target[4] = gpucraft::climate_quantize_coord(d_packed_6ch[4 * n + idx]);
    target[5] = gpucraft::climate_quantize_coord(d_packed_6ch[5 * n + idx]);
    target[6] = 0LL;

    d_out_leaf_idx[idx] = gpucraft::climate_rtree_search(
        node_count, d_first_child, d_child_count, d_param_min, d_param_max, target
    );
}

// ---------------------------------------------------------------------------
// C API Implementation
// ---------------------------------------------------------------------------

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
    std::snprintf(message, capacity, "PASS|%zu|CUDA C++ v2.0 kernel executed and validated", count);
    return 1;
}

extern "C" void gpucraft_cuda_last_error(char* message, std::size_t message_capacity) {
    if (!message || message_capacity == 0) return;
    CudaRuntime& rt = runtime();
    std::lock_guard<std::mutex> lk(rt.error_mutex);
    std::snprintf(message, message_capacity, "%s", rt.last_error.c_str());
}

extern "C" void gpucraft_cuda_shutdown(void) {
    CudaRuntime& rt = runtime();
    rt.shutdown();
    rt.clear_error();
}

extern "C" int gpucraft_cuda_configure(
    int32_t stream_count,
    uint64_t vram_budget_bytes,
    uint64_t min_free_reserve_bytes,
    uint64_t pinned_cap_bytes
) {
    CudaRuntime& rt = runtime();
    const int32_t clamped_streams = std::max(1, std::min(stream_count, kMaxStreams));
    rt.active_stream_count.store(clamped_streams, std::memory_order_release);
    if (vram_budget_bytes > 0) {
        rt.gov.vram_budget_bytes.store(vram_budget_bytes, std::memory_order_release);
    }
    if (min_free_reserve_bytes > 0) {
        rt.gov.min_free_reserve_bytes.store(min_free_reserve_bytes, std::memory_order_release);
    }
    if (pinned_cap_bytes > 0) {
        rt.gov.pinned_cap_bytes.store(pinned_cap_bytes, std::memory_order_release);
    }
    if (rt.device_ready.load(std::memory_order_acquire)) {
        std::lock_guard<std::mutex> lk(rt.init_mutex);
        for (int i = 0; i < clamped_streams; ++i) {
            int rc = rt.ensure_slot_init_locked(i);
            if (rc != GPUCRAFT_OK) {
                return rc;
            }
        }
    }
    rt.clear_error();
    return GPUCRAFT_OK;
}

extern "C" int gpucraft_cuda_get_vram_stats(
    uint64_t* tracked_vram_bytes,
    uint64_t* pinned_host_bytes,
    uint64_t* device_free_bytes,
    uint64_t* device_total_bytes,
    int32_t* active_slots,
    int32_t* total_slots,
    int32_t* vram_pressure_paused
) {
    CudaRuntime& rt = runtime();
    if (tracked_vram_bytes) {
        *tracked_vram_bytes = rt.gov.tracked_vram_bytes.load(std::memory_order_relaxed);
    }
    if (pinned_host_bytes) {
        *pinned_host_bytes = rt.gov.tracked_pinned_bytes.load(std::memory_order_relaxed);
    }

    std::size_t free_mem = 0;
    std::size_t total_mem = 0;
    if (rt.ensure_device_ready() == GPUCRAFT_OK && cudaMemGetInfo(&free_mem, &total_mem) == cudaSuccess) {
        const uint64_t reserve = rt.gov.min_free_reserve_bytes.load(std::memory_order_relaxed);
        if (static_cast<uint64_t>(free_mem) < reserve / 2ULL) {
            rt.gov.vram_pressure_paused.store(1, std::memory_order_release);
        } else if (static_cast<uint64_t>(free_mem) >= reserve) {
            rt.gov.vram_pressure_paused.store(0, std::memory_order_release);
        }
    }
    if (device_free_bytes) *device_free_bytes = static_cast<uint64_t>(free_mem);
    if (device_total_bytes) *device_total_bytes = static_cast<uint64_t>(total_mem);

    const uint32_t mask = rt.slot_mask.load(std::memory_order_relaxed);
    int32_t busy = 0;
    for (int i = 0; i < kMaxStreams; ++i) {
        if ((mask & (1u << i)) != 0u) busy++;
    }
    if (active_slots) *active_slots = busy;
    if (total_slots) *total_slots = rt.active_stream_count.load(std::memory_order_relaxed);
    if (vram_pressure_paused) *vram_pressure_paused = rt.gov.vram_pressure_paused.load(std::memory_order_acquire);
    return GPUCRAFT_OK;
}

extern "C" int gpucraft_cuda_trim_idle_buffers(void) {
    return runtime().trim_idle_buffers();
}

// ---------------------------------------------------------------------------
// Persistent Handle Registration
// ---------------------------------------------------------------------------

extern "C" int32_t gpucraft_cuda_register_perlin(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z
) {
    CudaRuntime& rt = runtime();
    if (!perm) {
        return rt.set_error_msg("registerPerlin: null perm", GPUCRAFT_ERR_INVALID_ARG);
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    auto entry = std::make_shared<NoiseHandleData>();
    entry->kind = NoiseKind::PERLIN;
    entry->layer_count = 1;
    entry->offset_x = offset_x;
    entry->offset_y = offset_y;
    entry->offset_z = offset_z;
    entry->blob_bytes = 256;

    void* d_blob = nullptr;
    if (int rc = rt.alloc_device_checked(&d_blob, entry->blob_bytes); rc != GPUCRAFT_OK) {
        return rc;
    }
    entry->d_blob = d_blob;
    entry->d_perms = static_cast<uint8_t*>(d_blob);

    cudaError_t err = cudaMemcpy(entry->d_perms, perm, 256, cudaMemcpyHostToDevice);
    if (err == cudaSuccess) err = cudaStreamSynchronize(nullptr);
    if (err != cudaSuccess) {
        return rt.set_error("registerPerlin cudaMemcpy", err);
    }

    const int32_t id = rt.next_handle_id.fetch_add(1, std::memory_order_relaxed);
    entry->handle = id;
    entry->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
    {
        std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
        rt.noise_cache.emplace(id, std::move(entry));
    }
    return id;
}

extern "C" int32_t gpucraft_cuda_register_smeared_perlin(
    const uint8_t* perm,
    double offset_x, double offset_y, double offset_z,
    double fudge_y_scale
) {
    CudaRuntime& rt = runtime();
    if (!perm || fudge_y_scale == 0.0) {
        return rt.set_error_msg("registerSmearedPerlin: invalid args", GPUCRAFT_ERR_INVALID_ARG);
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    auto entry = std::make_shared<NoiseHandleData>();
    entry->kind = NoiseKind::SMEARED_PERLIN;
    entry->layer_count = 1;
    entry->offset_x = offset_x;
    entry->offset_y = offset_y;
    entry->offset_z = offset_z;
    entry->fudge_y_scale = fudge_y_scale;
    entry->blob_bytes = 256;

    void* d_blob = nullptr;
    if (int rc = rt.alloc_device_checked(&d_blob, entry->blob_bytes); rc != GPUCRAFT_OK) {
        return rc;
    }
    entry->d_blob = d_blob;
    entry->d_perms = static_cast<uint8_t*>(d_blob);

    cudaError_t err = cudaMemcpy(entry->d_perms, perm, 256, cudaMemcpyHostToDevice);
    if (err == cudaSuccess) err = cudaStreamSynchronize(nullptr);
    if (err != cudaSuccess) {
        return rt.set_error("registerSmearedPerlin cudaMemcpy", err);
    }

    const int32_t id = rt.next_handle_id.fetch_add(1, std::memory_order_relaxed);
    entry->handle = id;
    entry->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
    {
        std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
        rt.noise_cache.emplace(id, std::move(entry));
    }
    return id;
}

extern "C" int32_t gpucraft_cuda_register_noise_stack(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* frequencies, const float* layer_amplitudes
) {
    CudaRuntime& rt = runtime();
    if (layer_count <= 0 || !perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("registerNoiseStack: invalid args", GPUCRAFT_ERR_INVALID_ARG);
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    const std::size_t perms_bytes = lc * 256;
    const std::size_t off_ox = align_up(perms_bytes, 8);
    const std::size_t off_oy = off_ox + lc * sizeof(double);
    const std::size_t off_oz = off_oy + lc * sizeof(double);
    const std::size_t off_freq = off_oz + lc * sizeof(double);
    const std::size_t off_amp = off_freq + lc * sizeof(double);
    const std::size_t total_bytes = align_up(off_amp + lc * sizeof(float), 16);

    std::vector<uint8_t> staging(total_bytes, 0);
    std::memcpy(staging.data(), perms_flat, perms_bytes);
    std::memcpy(staging.data() + off_ox, offset_xs, lc * sizeof(double));
    std::memcpy(staging.data() + off_oy, offset_ys, lc * sizeof(double));
    std::memcpy(staging.data() + off_oz, offset_zs, lc * sizeof(double));
    std::memcpy(staging.data() + off_freq, frequencies, lc * sizeof(double));
    std::memcpy(staging.data() + off_amp, layer_amplitudes, lc * sizeof(float));

    auto entry = std::make_shared<NoiseHandleData>();
    entry->kind = NoiseKind::PERLIN_STACK;
    entry->layer_count = layer_count;
    entry->blob_bytes = total_bytes;

    void* d_blob = nullptr;
    if (int rc = rt.alloc_device_checked(&d_blob, total_bytes); rc != GPUCRAFT_OK) {
        return rc;
    }
    entry->d_blob = d_blob;
    auto* base = static_cast<uint8_t*>(d_blob);
    entry->d_perms = base;
    entry->d_ox = reinterpret_cast<double*>(base + off_ox);
    entry->d_oy = reinterpret_cast<double*>(base + off_oy);
    entry->d_oz = reinterpret_cast<double*>(base + off_oz);
    entry->d_freq = reinterpret_cast<double*>(base + off_freq);
    entry->d_amp = reinterpret_cast<float*>(base + off_amp);

    cudaError_t err = cudaMemcpy(d_blob, staging.data(), total_bytes, cudaMemcpyHostToDevice);
    if (err == cudaSuccess) err = cudaStreamSynchronize(nullptr);
    if (err != cudaSuccess) {
        return rt.set_error("registerNoiseStack cudaMemcpy", err);
    }

    const int32_t id = rt.next_handle_id.fetch_add(1, std::memory_order_relaxed);
    entry->handle = id;
    entry->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
    {
        std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
        rt.noise_cache.emplace(id, std::move(entry));
    }
    return id;
}

extern "C" int32_t gpucraft_cuda_register_smeared_noise_stack(
    int32_t layer_count,
    const uint8_t* perms_flat,
    const double* offset_xs, const double* offset_ys, const double* offset_zs,
    const double* fudge_y_scales,
    const double* frequencies, const float* layer_amplitudes
) {
    CudaRuntime& rt = runtime();
    if (layer_count <= 0 || !perms_flat || !offset_xs || !offset_ys || !offset_zs
        || !fudge_y_scales || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("registerSmearedNoiseStack: invalid args", GPUCRAFT_ERR_INVALID_ARG);
    }
    for (int32_t i = 0; i < layer_count; ++i) {
        if (fudge_y_scales[i] == 0.0) {
            return rt.set_error_msg("registerSmearedNoiseStack: zero fudge_y_scale", GPUCRAFT_ERR_INVALID_ARG);
        }
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    const std::size_t perms_bytes = lc * 256;
    const std::size_t off_ox = align_up(perms_bytes, 8);
    const std::size_t off_oy = off_ox + lc * sizeof(double);
    const std::size_t off_oz = off_oy + lc * sizeof(double);
    const std::size_t off_fudge = off_oz + lc * sizeof(double);
    const std::size_t off_freq = off_fudge + lc * sizeof(double);
    const std::size_t off_amp = off_freq + lc * sizeof(double);
    const std::size_t total_bytes = align_up(off_amp + lc * sizeof(float), 16);

    std::vector<uint8_t> staging(total_bytes, 0);
    std::memcpy(staging.data(), perms_flat, perms_bytes);
    std::memcpy(staging.data() + off_ox, offset_xs, lc * sizeof(double));
    std::memcpy(staging.data() + off_oy, offset_ys, lc * sizeof(double));
    std::memcpy(staging.data() + off_oz, offset_zs, lc * sizeof(double));
    std::memcpy(staging.data() + off_fudge, fudge_y_scales, lc * sizeof(double));
    std::memcpy(staging.data() + off_freq, frequencies, lc * sizeof(double));
    std::memcpy(staging.data() + off_amp, layer_amplitudes, lc * sizeof(float));

    auto entry = std::make_shared<NoiseHandleData>();
    entry->kind = NoiseKind::SMEARED_STACK;
    entry->layer_count = layer_count;
    entry->blob_bytes = total_bytes;

    void* d_blob = nullptr;
    if (int rc = rt.alloc_device_checked(&d_blob, total_bytes); rc != GPUCRAFT_OK) {
        return rc;
    }
    entry->d_blob = d_blob;
    auto* base = static_cast<uint8_t*>(d_blob);
    entry->d_perms = base;
    entry->d_ox = reinterpret_cast<double*>(base + off_ox);
    entry->d_oy = reinterpret_cast<double*>(base + off_oy);
    entry->d_oz = reinterpret_cast<double*>(base + off_oz);
    entry->d_fudge = reinterpret_cast<double*>(base + off_fudge);
    entry->d_freq = reinterpret_cast<double*>(base + off_freq);
    entry->d_amp = reinterpret_cast<float*>(base + off_amp);

    cudaError_t err = cudaMemcpy(d_blob, staging.data(), total_bytes, cudaMemcpyHostToDevice);
    if (err == cudaSuccess) err = cudaStreamSynchronize(nullptr);
    if (err != cudaSuccess) {
        return rt.set_error("registerSmearedNoiseStack cudaMemcpy", err);
    }

    const int32_t id = rt.next_handle_id.fetch_add(1, std::memory_order_relaxed);
    entry->handle = id;
    entry->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
    {
        std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
        rt.noise_cache.emplace(id, std::move(entry));
    }
    return id;
}

extern "C" int32_t gpucraft_cuda_register_biome_tree(
    int32_t node_count,
    const int32_t* first_child,
    const int32_t* child_count,
    const int64_t* param_min_7,
    const int64_t* param_max_7
) {
    CudaRuntime& rt = runtime();
    if (node_count <= 0 || !first_child || !child_count || !param_min_7 || !param_max_7) {
        return rt.set_error_msg("registerBiomeTree: invalid args", GPUCRAFT_ERR_INVALID_ARG);
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const std::size_t nc = static_cast<std::size_t>(node_count);
    const std::size_t off_fc = 0;
    const std::size_t off_cc = align_up(nc * sizeof(int32_t), 4);
    const std::size_t off_min = align_up(off_cc + nc * sizeof(int32_t), 8);
    const std::size_t off_max = off_min + nc * 7 * sizeof(int64_t);
    const std::size_t total_bytes = align_up(off_max + nc * 7 * sizeof(int64_t), 16);

    std::vector<uint8_t> staging(total_bytes, 0);
    std::memcpy(staging.data() + off_fc, first_child, nc * sizeof(int32_t));
    std::memcpy(staging.data() + off_cc, child_count, nc * sizeof(int32_t));
    std::memcpy(staging.data() + off_min, param_min_7, nc * 7 * sizeof(int64_t));
    std::memcpy(staging.data() + off_max, param_max_7, nc * 7 * sizeof(int64_t));

    auto entry = std::make_shared<BiomeTreeHandleData>();
    entry->node_count = node_count;
    entry->blob_bytes = total_bytes;

    void* d_blob = nullptr;
    if (int rc = rt.alloc_device_checked(&d_blob, total_bytes); rc != GPUCRAFT_OK) {
        return rc;
    }
    entry->d_blob = d_blob;
    auto* base = static_cast<uint8_t*>(d_blob);
    entry->d_first_child = reinterpret_cast<int32_t*>(base + off_fc);
    entry->d_child_count = reinterpret_cast<int32_t*>(base + off_cc);
    entry->d_param_min = reinterpret_cast<int64_t*>(base + off_min);
    entry->d_param_max = reinterpret_cast<int64_t*>(base + off_max);

    cudaError_t err = cudaMemcpy(d_blob, staging.data(), total_bytes, cudaMemcpyHostToDevice);
    if (err == cudaSuccess) err = cudaStreamSynchronize(nullptr);
    if (err != cudaSuccess) {
        return rt.set_error("registerBiomeTree cudaMemcpy", err);
    }

    const int32_t id = rt.next_handle_id.fetch_add(1, std::memory_order_relaxed);
    entry->handle = id;
    entry->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
    {
        std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
        rt.biome_cache.emplace(id, std::move(entry));
    }
    return id;
}

extern "C" void gpucraft_cuda_evict_handle(int32_t handle) {
    if (handle <= 0) return;
    CudaRuntime& rt = runtime();
    std::unique_lock<std::shared_mutex> lk(rt.cache_mutex);
    rt.noise_cache.erase(handle);
    rt.biome_cache.erase(handle);
}

extern "C" void gpucraft_cuda_clear_caches(void) {
    runtime().clear_caches();
}

// ---------------------------------------------------------------------------
// Multi-Stream Handle-Based Evaluation (Zero-Double-Copy Callback + Pointer)
// ---------------------------------------------------------------------------

extern "C" int gpucraft_cuda_eval_handle_volume_cb(
    int32_t handle,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    int accumulate, int non_blocking, int wait_ms,
    gpucraft_copy_in_f32_fn copy_in,
    gpucraft_copy_out_f32_fn copy_out,
    void* ctx
) {
    CudaRuntime& rt = runtime();
    std::size_t total = 0;
    if (handle <= 0 || !copy_out || (accumulate && !copy_in)
        || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalHandleVolume: invalid arguments");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    std::shared_ptr<NoiseHandleData> desc;
    {
        std::shared_lock<std::shared_mutex> lk(rt.cache_mutex);
        auto it = rt.noise_cache.find(handle);
        if (it != rt.noise_cache.end()) {
            desc = it->second;
            desc->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
        }
    }
    if (!desc) {
        return GPUCRAFT_ERR_INVALID_HANDLE;
    }

    const int slot_idx = rt.acquire_slot(non_blocking != 0, wait_ms);
    if (slot_idx < 0) {
        return GPUCRAFT_ERR_GPU_BUSY;
    }
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    if (int rc = rt.ensure_device_buf(slot.d_out, total); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, total); rc != GPUCRAFT_OK) return rc;

    cudaError_t err = cudaSuccess;
    if (accumulate) {
        if (copy_in(ctx, slot.h_pinned_out.ptr, total) != 0) {
            return rt.set_error_msg("evalHandleVolume: copy_in failed");
        }
        err = cudaMemcpyAsync(slot.d_out.ptr, slot.h_pinned_out.ptr,
                              total * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(H2D)", err);
    }

    const uint32_t sx = static_cast<uint32_t>(size_x);
    const uint32_t sy = static_cast<uint32_t>(size_y);
    const uint32_t sz = static_cast<uint32_t>(size_z);
    const uint32_t y_tiles = (sy + 3u) >> 2;
    const uint32_t total_tiles = sx * sz * y_tiles;
    const unsigned int blocks = (total_tiles + kBlockSize - 1u) / kBlockSize;

    switch (desc->kind) {
        case NoiseKind::PERLIN:
            gpucraft_perlin_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
                desc->d_perms,
                desc->offset_x, desc->offset_y, desc->offset_z,
                min_block_x, min_block_y, min_block_z,
                step_block_x, step_block_y, step_block_z,
                sy, sz, y_tiles, total_tiles,
                xz_scale, y_scale, amplitude,
                slot.d_out.ptr, accumulate
            );
            break;
        case NoiseKind::SMEARED_PERLIN:
            gpucraft_smeared_perlin_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
                desc->d_perms,
                desc->offset_x, desc->offset_y, desc->offset_z,
                desc->fudge_y_scale,
                min_block_x, min_block_y, min_block_z,
                step_block_x, step_block_y, step_block_z,
                sy, sz, y_tiles, total_tiles,
                xz_scale, y_scale, amplitude,
                slot.d_out.ptr, accumulate
            );
            break;
        case NoiseKind::PERLIN_STACK:
            if (total <= 4096u) {
                const uint32_t total_cells_u32 = static_cast<uint32_t>(total);
                const unsigned int k1_blocks = (total_cells_u32 + 63u) / 64u;
                gpucraft_noise_stack_volume_k1_kernel<<<k1_blocks, 64, 0, slot.stream>>>(
                    desc->layer_count,
                    desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
                    desc->d_freq, desc->d_amp,
                    min_block_x, min_block_y, min_block_z,
                    step_block_x, step_block_y, step_block_z,
                    sy, sz, total_cells_u32,
                    xz_scale, y_scale, amplitude,
                    slot.d_out.ptr, accumulate
                );
            } else {
                gpucraft_noise_stack_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
                    desc->layer_count,
                    desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
                    desc->d_freq, desc->d_amp,
                    min_block_x, min_block_y, min_block_z,
                    step_block_x, step_block_y, step_block_z,
                    sy, sz, y_tiles, total_tiles,
                    xz_scale, y_scale, amplitude,
                    slot.d_out.ptr, accumulate
                );
            }
            break;
        case NoiseKind::SMEARED_STACK:
            if (total <= 4096u) {
                const uint32_t total_cells_u32 = static_cast<uint32_t>(total);
                const unsigned int k1_blocks = (total_cells_u32 + 63u) / 64u;
                gpucraft_smeared_stack_volume_k1_kernel<<<k1_blocks, 64, 0, slot.stream>>>(
                    desc->layer_count,
                    desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
                    desc->d_fudge, desc->d_freq, desc->d_amp,
                    min_block_x, min_block_y, min_block_z,
                    step_block_x, step_block_y, step_block_z,
                    sy, sz, total_cells_u32,
                    xz_scale, y_scale, amplitude,
                    slot.d_out.ptr, accumulate
                );
            } else {
                gpucraft_smeared_stack_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
                    desc->layer_count,
                    desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
                    desc->d_fudge, desc->d_freq, desc->d_amp,
                    min_block_x, min_block_y, min_block_z,
                    step_block_x, step_block_y, step_block_z,
                    sy, sz, y_tiles, total_tiles,
                    xz_scale, y_scale, amplitude,
                    slot.d_out.ptr, accumulate
                );
            }
            break;
    }

    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("evalHandleVolume kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          total * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(D2H)", err);

    cudaEvent_t ev = (non_blocking == 0) ? slot.done_event_blocking : slot.done_event_fast;
    err = cudaEventRecord(ev, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaEventRecord", err);
    err = cudaEventSynchronize(ev);
    if (err != cudaSuccess) return rt.set_error("cudaEventSynchronize", err);

    if (copy_out(ctx, slot.h_pinned_out.ptr, total) != 0) {
        return rt.set_error_msg("evalHandleVolume: copy_out failed");
    }
    return GPUCRAFT_OK;
}

extern "C" int gpucraft_cuda_eval_handle_volume(
    int32_t handle,
    int32_t min_block_x, int32_t min_block_y, int32_t min_block_z,
    int32_t step_block_x, int32_t step_block_y, int32_t step_block_z,
    int32_t size_x, int32_t size_y, int32_t size_z,
    double xz_scale, double y_scale, float amplitude,
    float* out_buffer, int accumulate,
    int non_blocking, int wait_ms
) {
    if (!out_buffer) {
        return runtime().set_error_msg("evalHandleVolume: null out_buffer");
    }
    MemcpyF32Ctx ctx{out_buffer};
    return gpucraft_cuda_eval_handle_volume_cb(
        handle,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        size_x, size_y, size_z,
        xz_scale, y_scale, amplitude,
        accumulate, non_blocking, wait_ms,
        memcpy_in_f32, memcpy_out_f32, &ctx
    );
}

extern "C" int gpucraft_cuda_eval_handle_volume_batch_cb(
    int32_t handle,
    int32_t batch_count,
    const gpucraft_volume_task_desc* tasks,
    int32_t total_out_floats,
    int accumulate,
    int wait_ms,
    gpucraft_copy_in_f32_fn copy_in,
    gpucraft_copy_out_f32_fn copy_out,
    void* ctx
) {
    CudaRuntime& rt = runtime();
    if (handle <= 0 || batch_count <= 0 || !tasks || total_out_floats <= 0
        || !copy_out || (accumulate && !copy_in)) {
        return rt.set_error_msg("evalHandleVolumeBatch: invalid arguments");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    std::shared_ptr<NoiseHandleData> desc;
    {
        std::shared_lock<std::shared_mutex> lk(rt.cache_mutex);
        auto it = rt.noise_cache.find(handle);
        if (it != rt.noise_cache.end()) {
            desc = it->second;
            desc->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
        }
    }
    if (!desc) {
        return GPUCRAFT_ERR_INVALID_HANDLE;
    }
    if (desc->kind != NoiseKind::PERLIN_STACK && desc->kind != NoiseKind::SMEARED_STACK) {
        return rt.set_error_msg("evalHandleVolumeBatch: handle must be a NoiseStack");
    }

    uint32_t max_tiles = 0;
    for (int32_t b = 0; b < batch_count; ++b) {
        std::size_t cells = 0;
        if (!validate_volume_dims(tasks[b].size_x, tasks[b].size_y, tasks[b].size_z, &cells)) {
            return rt.set_error_msg("evalHandleVolumeBatch: invalid task dims");
        }
        if (tasks[b].out_offset < 0
            || static_cast<int64_t>(tasks[b].out_offset) + static_cast<int64_t>(cells) > total_out_floats) {
            return rt.set_error_msg("evalHandleVolumeBatch: task output bounds overflow");
        }
        const uint32_t sy = static_cast<uint32_t>(tasks[b].size_y);
        const uint32_t y_tiles = (sy + 3u) >> 2;
        const uint32_t tiles = static_cast<uint32_t>(tasks[b].size_x)
                               * static_cast<uint32_t>(tasks[b].size_z) * y_tiles;
        if (tiles > max_tiles) max_tiles = tiles;
    }

    const int slot_idx = rt.acquire_slot(wait_ms <= 0, wait_ms);
    if (slot_idx < 0) {
        return GPUCRAFT_ERR_GPU_BUSY;
    }
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    const std::size_t bcount = static_cast<std::size_t>(batch_count);
    const std::size_t total_f = static_cast<std::size_t>(total_out_floats);

    if (int rc = rt.ensure_device_buf(slot.d_batch_tasks, bcount); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_batch_tasks, bcount); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_out, total_f); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, total_f); rc != GPUCRAFT_OK) return rc;

    std::memcpy(slot.h_pinned_batch_tasks.ptr, tasks, bcount * sizeof(gpucraft_volume_task_desc));
    cudaError_t err = cudaMemcpyAsync(slot.d_batch_tasks.ptr, slot.h_pinned_batch_tasks.ptr,
                                      bcount * sizeof(gpucraft_volume_task_desc),
                                      cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(batch tasks)", err);

    if (accumulate) {
        if (copy_in(ctx, slot.h_pinned_out.ptr, total_f) != 0) {
            return rt.set_error_msg("evalHandleVolumeBatch: copy_in failed");
        }
        err = cudaMemcpyAsync(slot.d_out.ptr, slot.h_pinned_out.ptr,
                              total_f * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(batch out H2D)", err);
    }

    const dim3 grid((max_tiles + kBlockSize - 1u) / kBlockSize, static_cast<unsigned int>(batch_count), 1u);
    if (desc->kind == NoiseKind::PERLIN_STACK) {
        gpucraft_noise_stack_volume_batch_k4_kernel<<<grid, kBlockSize, 0, slot.stream>>>(
            desc->layer_count,
            desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
            desc->d_freq, desc->d_amp,
            slot.d_batch_tasks.ptr, slot.d_out.ptr, accumulate
        );
    } else {
        gpucraft_smeared_stack_volume_batch_k4_kernel<<<grid, kBlockSize, 0, slot.stream>>>(
            desc->layer_count,
            desc->d_perms, desc->d_ox, desc->d_oy, desc->d_oz,
            desc->d_fudge, desc->d_freq, desc->d_amp,
            slot.d_batch_tasks.ptr, slot.d_out.ptr, accumulate
        );
    }
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("evalHandleVolumeBatch kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          total_f * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(batch D2H)", err);

    cudaEvent_t ev = (wait_ms > 0) ? slot.done_event_blocking : slot.done_event_fast;
    err = cudaEventRecord(ev, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaEventRecord(batch)", err);
    err = cudaEventSynchronize(ev);
    if (err != cudaSuccess) return rt.set_error("cudaEventSynchronize(batch)", err);

    if (copy_out(ctx, slot.h_pinned_out.ptr, total_f) != 0) {
        return rt.set_error_msg("evalHandleVolumeBatch: copy_out failed");
    }
    return GPUCRAFT_OK;
}

extern "C" int gpucraft_cuda_eval_handle_volume_batch(
    int32_t handle,
    int32_t batch_count,
    const gpucraft_volume_task_desc* tasks,
    float* packed_out,
    int32_t total_out_floats,
    int accumulate,
    int wait_ms
) {
    if (!packed_out) {
        return runtime().set_error_msg("evalHandleVolumeBatch: null packed_out");
    }
    MemcpyF32Ctx ctx{packed_out};
    return gpucraft_cuda_eval_handle_volume_batch_cb(
        handle, batch_count, tasks, total_out_floats, accumulate, wait_ms,
        memcpy_in_f32, memcpy_out_f32, &ctx
    );
}

extern "C" int gpucraft_cuda_eval_biome_rtree_cb(
    int32_t tree_handle,
    int32_t count,
    int non_blocking,
    int wait_ms,
    gpucraft_copy_in_f32_fn copy_in_6ch,
    gpucraft_copy_out_i32_fn copy_out_idx,
    void* ctx
) {
    CudaRuntime& rt = runtime();
    if (tree_handle <= 0 || count < 0 || !copy_in_6ch || !copy_out_idx) {
        return rt.set_error_msg("evalBiomeRTree: invalid arguments");
    }
    if (count == 0) {
        return GPUCRAFT_OK;
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    std::shared_ptr<BiomeTreeHandleData> tree;
    {
        std::shared_lock<std::shared_mutex> lk(rt.cache_mutex);
        auto it = rt.biome_cache.find(tree_handle);
        if (it != rt.biome_cache.end()) {
            tree = it->second;
            tree->last_used_seq.store(rt.lru_seq.fetch_add(1, std::memory_order_relaxed), std::memory_order_relaxed);
        }
    }
    if (!tree) {
        return GPUCRAFT_ERR_INVALID_HANDLE;
    }

    const int slot_idx = rt.acquire_slot(non_blocking != 0, wait_ms);
    if (slot_idx < 0) {
        return GPUCRAFT_ERR_GPU_BUSY;
    }
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    const std::size_t n = static_cast<std::size_t>(count);
    const std::size_t packed_count = n * 6;
    if (int rc = rt.ensure_device_buf(slot.d_biome_packed, packed_count); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_biome_in, packed_count); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_biome_out, n); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_biome_out, n); rc != GPUCRAFT_OK) return rc;

    if (copy_in_6ch(ctx, slot.h_pinned_biome_in.ptr, packed_count) != 0) {
        return rt.set_error_msg("evalBiomeRTree: copy_in failed");
    }

    cudaError_t err = cudaMemcpyAsync(slot.d_biome_packed.ptr, slot.h_pinned_biome_in.ptr,
                                      packed_count * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(biome H2D)", err);

    const unsigned int blocks = static_cast<unsigned int>((n + kBlockSize - 1) / kBlockSize);
    gpucraft_biome_rtree_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
        tree->node_count,
        tree->d_first_child,
        tree->d_child_count,
        tree->d_param_min,
        tree->d_param_max,
        slot.d_biome_packed.ptr,
        count,
        slot.d_biome_out.ptr
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_biome_rtree_kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_biome_out.ptr, slot.d_biome_out.ptr,
                          n * sizeof(int32_t), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(biome D2H)", err);

    cudaEvent_t ev = (non_blocking == 0) ? slot.done_event_blocking : slot.done_event_fast;
    err = cudaEventRecord(ev, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaEventRecord(biome)", err);
    err = cudaEventSynchronize(ev);
    if (err != cudaSuccess) return rt.set_error("cudaEventSynchronize(biome)", err);

    if (copy_out_idx(ctx, slot.h_pinned_biome_out.ptr, n) != 0) {
        return rt.set_error_msg("evalBiomeRTree: copy_out failed");
    }
    return GPUCRAFT_OK;
}

extern "C" int gpucraft_cuda_eval_biome_rtree(
    int32_t tree_handle,
    const float* packed_6ch,
    int32_t count,
    int32_t* out_leaf_idx,
    int non_blocking,
    int wait_ms
) {
    if (!packed_6ch || !out_leaf_idx) {
        return runtime().set_error_msg("evalBiomeRTree: null buffer");
    }
    MemcpyBiomeCtx ctx{packed_6ch, out_leaf_idx};
    return gpucraft_cuda_eval_biome_rtree_cb(
        tree_handle, count, non_blocking, wait_ms,
        memcpy_in_biome, memcpy_out_biome, &ctx
    );
}

// ---------------------------------------------------------------------------
// Legacy Non-Handle C APIs (upgraded to StreamSlot + K=4 kernels + VramGovernor)
// ---------------------------------------------------------------------------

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
    std::size_t total = 0;
    if (!perm || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalPerlinVolume: invalid arguments");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const int slot_idx = rt.acquire_slot(false, 5000);
    if (slot_idx < 0) return GPUCRAFT_ERR_GPU_BUSY;
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    if (int rc = rt.ensure_device_buf(slot.d_legacy_perms, 256); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_out, total); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, total); rc != GPUCRAFT_OK) return rc;

    cudaError_t err = cudaMemcpyAsync(slot.d_legacy_perms.ptr, perm, 256, cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perm)", err);

    if (accumulate) {
        std::memcpy(slot.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(slot.d_out.ptr, slot.h_pinned_out.ptr,
                              total * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const uint32_t sy = static_cast<uint32_t>(size_y);
    const uint32_t sz = static_cast<uint32_t>(size_z);
    const uint32_t y_tiles = (sy + 3u) >> 2;
    const uint32_t total_tiles = static_cast<uint32_t>(size_x) * sz * y_tiles;
    const unsigned int blocks = (total_tiles + kBlockSize - 1u) / kBlockSize;

    gpucraft_perlin_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
        slot.d_legacy_perms.ptr,
        offset_x, offset_y, offset_z,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        sy, sz, y_tiles, total_tiles,
        xz_scale, y_scale, amplitude,
        slot.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_perlin_volume_k4_kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          total * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, slot.h_pinned_out.ptr, total * sizeof(float));
    return GPUCRAFT_OK;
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
    std::size_t total = 0;
    if (!perm || !out_buffer || fudge_y_scale == 0.0 || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalSmearedPerlinVolume: invalid arguments");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const int slot_idx = rt.acquire_slot(false, 5000);
    if (slot_idx < 0) return GPUCRAFT_ERR_GPU_BUSY;
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    if (int rc = rt.ensure_device_buf(slot.d_legacy_perms, 256); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_out, total); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, total); rc != GPUCRAFT_OK) return rc;

    cudaError_t err = cudaMemcpyAsync(slot.d_legacy_perms.ptr, perm, 256, cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perm)", err);

    if (accumulate) {
        std::memcpy(slot.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(slot.d_out.ptr, slot.h_pinned_out.ptr,
                              total * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const uint32_t sy = static_cast<uint32_t>(size_y);
    const uint32_t sz = static_cast<uint32_t>(size_z);
    const uint32_t y_tiles = (sy + 3u) >> 2;
    const uint32_t total_tiles = static_cast<uint32_t>(size_x) * sz * y_tiles;
    const unsigned int blocks = (total_tiles + kBlockSize - 1u) / kBlockSize;

    gpucraft_smeared_perlin_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
        slot.d_legacy_perms.ptr,
        offset_x, offset_y, offset_z, fudge_y_scale,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        sy, sz, y_tiles, total_tiles,
        xz_scale, y_scale, amplitude,
        slot.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_smeared_perlin_volume_k4_kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          total * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, slot.h_pinned_out.ptr, total * sizeof(float));
    return GPUCRAFT_OK;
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
    std::size_t total = 0;
    if (layer_count < 0 || !out_buffer || !validate_volume_dims(size_x, size_y, size_z, &total)) {
        return rt.set_error_msg("evalNoiseStackVolume: invalid arguments");
    }
    if (layer_count == 0) {
        if (!accumulate) {
            std::memset(out_buffer, 0, total * sizeof(float));
        }
        return GPUCRAFT_OK;
    }
    if (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("evalNoiseStackVolume: null layer parameter pointer");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const int slot_idx = rt.acquire_slot(false, 5000);
    if (slot_idx < 0) return GPUCRAFT_ERR_GPU_BUSY;
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    if (int rc = rt.ensure_device_buf(slot.d_legacy_perms, lc * 256); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_ox, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_oy, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_oz, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_freq, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_amp, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_out, total); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, total); rc != GPUCRAFT_OK) return rc;

    cudaError_t err = cudaMemcpyAsync(slot.d_legacy_perms.ptr, perms_flat, lc * 256, cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perms)", err);
    err = cudaMemcpyAsync(slot.d_legacy_ox.ptr, offset_xs, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(ox)", err);
    err = cudaMemcpyAsync(slot.d_legacy_oy.ptr, offset_ys, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(oy)", err);
    err = cudaMemcpyAsync(slot.d_legacy_oz.ptr, offset_zs, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(oz)", err);
    err = cudaMemcpyAsync(slot.d_legacy_freq.ptr, frequencies, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(freq)", err);
    err = cudaMemcpyAsync(slot.d_legacy_amp.ptr, layer_amplitudes, lc * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(amp)", err);

    if (accumulate) {
        std::memcpy(slot.h_pinned_out.ptr, out_buffer, total * sizeof(float));
        err = cudaMemcpyAsync(slot.d_out.ptr, slot.h_pinned_out.ptr,
                              total * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
        if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out H2D)", err);
    }

    const uint32_t sy = static_cast<uint32_t>(size_y);
    const uint32_t sz = static_cast<uint32_t>(size_z);
    const uint32_t y_tiles = (sy + 3u) >> 2;
    const uint32_t total_tiles = static_cast<uint32_t>(size_x) * sz * y_tiles;
    const unsigned int blocks = (total_tiles + kBlockSize - 1u) / kBlockSize;

    gpucraft_noise_stack_volume_k4_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
        layer_count,
        slot.d_legacy_perms.ptr, slot.d_legacy_ox.ptr, slot.d_legacy_oy.ptr, slot.d_legacy_oz.ptr,
        slot.d_legacy_freq.ptr, slot.d_legacy_amp.ptr,
        min_block_x, min_block_y, min_block_z,
        step_block_x, step_block_y, step_block_z,
        sy, sz, y_tiles, total_tiles,
        xz_scale, y_scale, amplitude,
        slot.d_out.ptr, accumulate
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_noise_stack_volume_k4_kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          total * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out_buffer, slot.h_pinned_out.ptr, total * sizeof(float));
    return GPUCRAFT_OK;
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
    if (layer_count < 0 || count < 0) {
        return rt.set_error_msg("evalNoiseStackBatch: negative layer_count or count");
    }
    if (count == 0) return GPUCRAFT_OK;
    if (!xs || !ys || !zs || !out) {
        return rt.set_error_msg("evalNoiseStackBatch: null coordinate or output pointer");
    }
    if (layer_count == 0) {
        std::memset(out, 0, static_cast<std::size_t>(count) * sizeof(float));
        return GPUCRAFT_OK;
    }
    if (!perms_flat || !offset_xs || !offset_ys || !offset_zs || !frequencies || !layer_amplitudes) {
        return rt.set_error_msg("evalNoiseStackBatch: null layer parameter pointer");
    }
    if (int rc = rt.ensure_device_ready(); rc != GPUCRAFT_OK) return rc;

    const int slot_idx = rt.acquire_slot(false, 5000);
    if (slot_idx < 0) return GPUCRAFT_ERR_GPU_BUSY;
    SlotGuard guard(rt, slot_idx);
    if (int rc = rt.ensure_slot_ready(slot_idx); rc != GPUCRAFT_OK) return rc;
    StreamSlot& slot = rt.slots[slot_idx];

    const std::size_t lc = static_cast<std::size_t>(layer_count);
    const std::size_t n = static_cast<std::size_t>(count);

    if (int rc = rt.ensure_device_buf(slot.d_legacy_perms, lc * 256); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_ox, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_oy, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_oz, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_freq, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_amp, lc); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_xs, n); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_ys, n); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_legacy_zs, n); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_device_buf(slot.d_out, n); rc != GPUCRAFT_OK) return rc;
    if (int rc = rt.ensure_pinned_buf(slot.h_pinned_out, n); rc != GPUCRAFT_OK) return rc;

    cudaError_t err = cudaMemcpyAsync(slot.d_legacy_perms.ptr, perms_flat, lc * 256, cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(perms)", err);
    err = cudaMemcpyAsync(slot.d_legacy_ox.ptr, offset_xs, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(ox)", err);
    err = cudaMemcpyAsync(slot.d_legacy_oy.ptr, offset_ys, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(oy)", err);
    err = cudaMemcpyAsync(slot.d_legacy_oz.ptr, offset_zs, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(oz)", err);
    err = cudaMemcpyAsync(slot.d_legacy_freq.ptr, frequencies, lc * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(freq)", err);
    err = cudaMemcpyAsync(slot.d_legacy_amp.ptr, layer_amplitudes, lc * sizeof(float), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(amp)", err);
    err = cudaMemcpyAsync(slot.d_legacy_xs.ptr, xs, n * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(xs)", err);
    err = cudaMemcpyAsync(slot.d_legacy_ys.ptr, ys, n * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(ys)", err);
    err = cudaMemcpyAsync(slot.d_legacy_zs.ptr, zs, n * sizeof(double), cudaMemcpyHostToDevice, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(zs)", err);

    const unsigned int blocks = static_cast<unsigned int>((n + kBlockSize - 1) / kBlockSize);
    gpucraft_noise_stack_batch_kernel<<<blocks, kBlockSize, 0, slot.stream>>>(
        layer_count,
        slot.d_legacy_perms.ptr, slot.d_legacy_ox.ptr, slot.d_legacy_oy.ptr, slot.d_legacy_oz.ptr,
        slot.d_legacy_freq.ptr, slot.d_legacy_amp.ptr,
        slot.d_legacy_xs.ptr, slot.d_legacy_ys.ptr, slot.d_legacy_zs.ptr,
        slot.d_out.ptr, count
    );
    err = cudaGetLastError();
    if (err != cudaSuccess) return rt.set_error("gpucraft_noise_stack_batch_kernel", err);

    err = cudaMemcpyAsync(slot.h_pinned_out.ptr, slot.d_out.ptr,
                          n * sizeof(float), cudaMemcpyDeviceToHost, slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaMemcpyAsync(out D2H)", err);

    err = cudaStreamSynchronize(slot.stream);
    if (err != cudaSuccess) return rt.set_error("cudaStreamSynchronize", err);

    std::memcpy(out, slot.h_pinned_out.ptr, n * sizeof(float));
    return GPUCRAFT_OK;
}
