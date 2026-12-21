#include "gpucraft_cpu_ref.h"
#include "gpucraft_noise_math.cuh"

#if GPUCRAFT_HAS_CUDA
#include "gpucraft_cuda_engine.h"
#endif

#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <vector>

namespace {

uint32_t float_bits(float v) {
    uint32_t bits = 0;
    std::memcpy(&bits, &v, sizeof(bits));
    return bits;
}

uint64_t double_bits(double v) {
    uint64_t bits = 0;
    std::memcpy(&bits, &v, sizeof(bits));
    return bits;
}

// Deterministic SplitMix64 PRNG for repeatable permutation tables and offsets
struct SplitMix64 {
    uint64_t state;
    explicit SplitMix64(uint64_t seed) : state(seed) {}
    uint64_t next() {
        uint64_t z = (state += 0x9E3779B97F4A7C15ULL);
        z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9ULL;
        z = (z ^ (z >> 27)) * 0x94D049BB133111EBULL;
        return z ^ (z >> 31);
    }
    double next_double() {
        return static_cast<double>(next() >> 11) * (1.0 / 9007199254740992.0);
    }
};

void fill_perm(uint8_t* perm, SplitMix64& rng) {
    for (int i = 0; i < 256; ++i) {
        perm[i] = static_cast<uint8_t>(i);
    }
    for (int i = 0; i < 256; ++i) {
        const int j = i + static_cast<int>(rng.next() % static_cast<uint64_t>(256 - i));
        const uint8_t tmp = perm[i];
        perm[i] = perm[j];
        perm[j] = tmp;
    }
}

uint64_t fnv1a_float_buffer(const std::vector<float>& buf) {
    uint64_t hash = 14695981039346656037ULL;
    for (float v : buf) {
        const uint32_t b = float_bits(v);
        hash ^= static_cast<uint64_t>(b);
        hash *= 1099511628211ULL;
    }
    return hash;
}

bool compare_exact(const char* label, const std::vector<float>& a, const std::vector<float>& b) {
    if (a.size() != b.size()) {
        std::printf("[FAIL] %s: size mismatch (%zu vs %zu)\n", label, a.size(), b.size());
        return false;
    }
    for (std::size_t i = 0; i < a.size(); ++i) {
        const uint32_t ba = float_bits(a[i]);
        const uint32_t bb = float_bits(b[i]);
        if (ba != bb) {
            std::printf("[FAIL] %s: bit mismatch at index %zu (a=%.9g [0x%08X], b=%.9g [0x%08X])\n",
                        label, i, a[i], ba, b[i], bb);
            return false;
        }
    }
    std::printf("[PASS] %s: %zu samples bit-exact (0 ULP, hash=0x%016llX)\n",
                label, a.size(), static_cast<unsigned long long>(fnv1a_float_buffer(a)));
    return true;
}

bool test_wrap_and_constants() {
    const double expected_half = std::nextafter(16777216.0, 0.0);
    constexpr double kHalf = 16777215.99999999813735485076904296875;
    if (double_bits(expected_half) != double_bits(kHalf)) {
        std::printf("[FAIL] kHalfRoundOff mismatch: expected 0x%016llX got 0x%016llX\n",
                    static_cast<unsigned long long>(double_bits(expected_half)),
                    static_cast<unsigned long long>(double_bits(kHalf)));
        return false;
    }

    const double w0 = gpucraft::gradient_wrap(0.0);
    const double w1 = gpucraft::gradient_wrap(33554432.0);
    const double w2 = gpucraft::gradient_wrap(-33554432.0);
    const double w3 = gpucraft::gradient_wrap(33554432.0 + 123.75);
    const double w4 = gpucraft::gradient_wrap(-16777216.0);
    if (w0 != 0.0 || w1 != 0.0 || w2 != 0.0 || w3 != 123.75 || w4 != -16777216.0) {
        std::printf("[FAIL] gradient_wrap boundary check failed: %.9g %.9g %.9g %.9g %.9g\n", w0, w1, w2, w3, w4);
        return false;
    }

    if (gpucraft::mth_floor(-0.0001) != -1 || gpucraft::mth_floor(-1.0) != -1 || gpucraft::mth_floor(1.999) != 1) {
        std::printf("[FAIL] mth_floor check failed\n");
        return false;
    }

    std::printf("[PASS] wrap & IEEE-754 constants verified (HALF_ROUND_OFF=0x%016llX)\n",
                static_cast<unsigned long long>(double_bits(kHalf)));
    return true;
}

} // namespace

int main() {
    std::printf("=== GPUCraft Native MC 26.4 Equivalence & Benchmark Harness ===\n");
    std::printf("CUDA backend compiled: %s\n", GPUCRAFT_HAS_CUDA ? "YES" : "NO (CPU reference only)");

    bool all_ok = true;
    all_ok &= test_wrap_and_constants();

    SplitMix64 rng(0x26042026C0DAULL);

    // 1. Single PerlinNoise volume (5 x 97 x 5 = 2425 cells, realistic MC chunk cell grid)
    uint8_t perm[256];
    fill_perm(perm, rng);
    const double ox = rng.next_double() * 256.0;
    const double oy = rng.next_double() * 256.0;
    const double oz = rng.next_double() * 256.0;

    constexpr int32_t sx = 5, sy = 97, sz = 5;
    constexpr std::size_t cell_count = static_cast<std::size_t>(sx) * sy * sz;

    std::vector<float> cpu_perlin(cell_count, 0.0f);
    if (gpucraft_cpu_eval_perlin_volume(
            perm, ox, oy, oz,
            -128, -64, 512, 4, 4, 4, sx, sy, sz,
            0.0125, 0.025, 0.75f, cpu_perlin.data(), 0) != 0) {
        std::printf("[FAIL] CPU evalPerlinVolume returned non-zero\n");
        return 1;
    }
    // Verify determinism on repeated CPU run
    std::vector<float> cpu_perlin_2(cell_count, 123.0f);
    gpucraft_cpu_eval_perlin_volume(
        perm, ox, oy, oz,
        -128, -64, 512, 4, 4, 4, sx, sy, sz,
        0.0125, 0.025, 0.75f, cpu_perlin_2.data(), 0);
    all_ok &= compare_exact("CPU PerlinVolume determinism", cpu_perlin, cpu_perlin_2);

    // 2. SmearedPerlinNoise volume with accumulate=1
    std::vector<float> cpu_smeared(cell_count, 0.5f);
    if (gpucraft_cpu_eval_smeared_perlin_volume(
            perm, ox, oy, oz, 0.125,
            -128, -64, 512, 4, 4, 4, sx, sy, sz,
            0.0125, 0.025, 0.5f, cpu_smeared.data(), 1) != 0) {
        std::printf("[FAIL] CPU evalSmearedPerlinVolume returned non-zero\n");
        return 1;
    }
    std::printf("[PASS] CPU SmearedPerlinVolume (accumulate=1): %zu samples, hash=0x%016llX\n",
                cell_count, static_cast<unsigned long long>(fnv1a_float_buffer(cpu_smeared)));

    // 3. Multi-layer NoiseStack volume (8 layers simulating MC 26.4 NormalNoise)
    constexpr int32_t layer_count = 8;
    constexpr double kNormalInputFactor = 1.0181268882175227;
    std::vector<uint8_t> perms_flat(layer_count * 256);
    std::vector<double> oxs(layer_count), oys(layer_count), ozs(layer_count), freqs(layer_count);
    std::vector<float> layer_amps(layer_count);
    for (int32_t l = 0; l < layer_count; ++l) {
        fill_perm(perms_flat.data() + static_cast<std::size_t>(l) * 256, rng);
        oxs[l] = rng.next_double() * 256.0;
        oys[l] = rng.next_double() * 256.0;
        ozs[l] = rng.next_double() * 256.0;
        const int octave = l / 2;
        const double base_freq = std::ldexp(1.0, -6 + octave);
        freqs[l] = (l % 2 == 0) ? base_freq : (base_freq * kNormalInputFactor);
        layer_amps[l] = static_cast<float>(std::ldexp(1.0, -octave) * 0.16666666666666666);
    }

    // Large block-resolution volume (16 x 384 x 16 = 98,304 samples = 1 full Overworld chunk)
    constexpr int32_t bsx = 16, bsy = 384, bsz = 16;
    constexpr std::size_t chunk_voxels = static_cast<std::size_t>(bsx) * bsy * bsz;
    std::vector<float> cpu_stack_vol(chunk_voxels, 0.0f);

    const auto t0 = std::chrono::steady_clock::now();
    if (gpucraft_cpu_eval_noise_stack_volume(
            layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(),
            freqs.data(), layer_amps.data(),
            1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz,
            0.25, 0.125, 1.0f, cpu_stack_vol.data(), 0) != 0) {
        std::printf("[FAIL] CPU evalNoiseStackVolume returned non-zero\n");
        return 1;
    }
    const auto t1 = std::chrono::steady_clock::now();
    const double cpu_ms = std::chrono::duration<double, std::milli>(t1 - t0).count();
    std::printf("[BENCH] CPU NoiseStackVolume (16x384x16 x %d layers): %.3f ms (%.2f M samples/s, hash=0x%016llX)\n",
                layer_count, cpu_ms, (static_cast<double>(chunk_voxels) / (cpu_ms * 1000.0)),
                static_cast<unsigned long long>(fnv1a_float_buffer(cpu_stack_vol)));

    // 4. Arbitrary point batch (4096 points including wrap-boundary large coordinates)
    constexpr int32_t batch_count = 4096;
    std::vector<double> xs(batch_count), ys(batch_count), zs(batch_count);
    for (int32_t i = 0; i < batch_count; ++i) {
        const double scale = (i % 16 == 0) ? 40000000.0 : 1024.0;
        xs[i] = (rng.next_double() - 0.5) * scale;
        ys[i] = (rng.next_double() - 0.5) * 512.0;
        zs[i] = (rng.next_double() - 0.5) * scale;
    }
    std::vector<float> cpu_batch(batch_count, 0.0f);
    if (gpucraft_cpu_eval_noise_stack_batch(
            layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(),
            freqs.data(), layer_amps.data(),
            xs.data(), ys.data(), zs.data(), cpu_batch.data(), batch_count) != 0) {
        std::printf("[FAIL] CPU evalNoiseStackBatch returned non-zero\n");
        return 1;
    }
    std::printf("[PASS] CPU NoiseStackBatch (%d points): hash=0x%016llX\n",
                batch_count, static_cast<unsigned long long>(fnv1a_float_buffer(cpu_batch)));

#if GPUCRAFT_HAS_CUDA
    char smoke_msg[512] = {};
    if (!gpucraft_cuda_kernel_smoke(smoke_msg, sizeof(smoke_msg))) {
        std::printf("[FAIL] CUDA smoke test: %s\n", smoke_msg);
        return 1;
    }
    std::printf("[PASS] CUDA smoke: %s\n", smoke_msg);

    std::vector<float> gpu_perlin(cell_count, 0.0f);
    if (gpucraft_cuda_eval_perlin_volume(
            perm, ox, oy, oz,
            -128, -64, 512, 4, 4, 4, sx, sy, sz,
            0.0125, 0.025, 0.75f, gpu_perlin.data(), 0) != 0) {
        char err[512] = {};
        gpucraft_cuda_last_error(err, sizeof(err));
        std::printf("[FAIL] GPU evalPerlinVolume: %s\n", err);
        return 1;
    }
    all_ok &= compare_exact("CPU vs GPU PerlinVolume", cpu_perlin, gpu_perlin);

    std::vector<float> gpu_smeared(cell_count, 0.5f);
    if (gpucraft_cuda_eval_smeared_perlin_volume(
            perm, ox, oy, oz, 0.125,
            -128, -64, 512, 4, 4, 4, sx, sy, sz,
            0.0125, 0.025, 0.5f, gpu_smeared.data(), 1) != 0) {
        char err[512] = {};
        gpucraft_cuda_last_error(err, sizeof(err));
        std::printf("[FAIL] GPU evalSmearedPerlinVolume: %s\n", err);
        return 1;
    }
    all_ok &= compare_exact("CPU vs GPU SmearedPerlinVolume", cpu_smeared, gpu_smeared);

    // Warmup + timed GPU NoiseStackVolume
    std::vector<float> gpu_stack_vol(chunk_voxels, 0.0f);
    if (gpucraft_cuda_eval_noise_stack_volume(
            layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(),
            freqs.data(), layer_amps.data(),
            1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz,
            0.25, 0.125, 1.0f, gpu_stack_vol.data(), 0) != 0) {
        char err[512] = {};
        gpucraft_cuda_last_error(err, sizeof(err));
        std::printf("[FAIL] GPU evalNoiseStackVolume (warmup): %s\n", err);
        return 1;
    }
    const auto g0 = std::chrono::steady_clock::now();
    gpucraft_cuda_eval_noise_stack_volume(
        layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(),
        freqs.data(), layer_amps.data(),
        1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz,
        0.25, 0.125, 1.0f, gpu_stack_vol.data(), 0);
    const auto g1 = std::chrono::steady_clock::now();
    const double gpu_ms = std::chrono::duration<double, std::milli>(g1 - g0).count();
    all_ok &= compare_exact("CPU vs GPU NoiseStackVolume (16x384x16)", cpu_stack_vol, gpu_stack_vol);
    std::printf("[BENCH] GPU NoiseStackVolume (16x384x16 x %d layers): %.3f ms (%.2f M samples/s, speedup=%.2fx)\n",
                layer_count, gpu_ms, (static_cast<double>(chunk_voxels) / (gpu_ms * 1000.0)), cpu_ms / gpu_ms);

    std::vector<float> gpu_batch(batch_count, 0.0f);
    if (gpucraft_cuda_eval_noise_stack_batch(
            layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(),
            freqs.data(), layer_amps.data(),
            xs.data(), ys.data(), zs.data(), gpu_batch.data(), batch_count) != 0) {
        char err[512] = {};
        gpucraft_cuda_last_error(err, sizeof(err));
        std::printf("[FAIL] GPU evalNoiseStackBatch: %s\n", err);
        return 1;
    }
    all_ok &= compare_exact("CPU vs GPU NoiseStackBatch", cpu_batch, gpu_batch);

    gpucraft_cuda_shutdown();
#endif

    if (!all_ok) {
        std::printf("=== FAILED ===\n");
        return 1;
    }
    std::printf("=== ALL CHECKS PASSED ===\n");
    return 0;
}
