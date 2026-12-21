#include "gpucraft_cpu_ref.h"
#include "gpucraft_noise_math.cuh"

#if GPUCRAFT_HAS_CUDA
#include "gpucraft_cuda_engine.h"
#endif

#include <atomic>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <thread>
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

bool compare_exact_i32(const char* label, const std::vector<int32_t>& a, const std::vector<int32_t>& b) {
    if (a.size() != b.size()) {
        std::printf("[FAIL] %s: size mismatch (%zu vs %zu)\n", label, a.size(), b.size());
        return false;
    }
    for (std::size_t i = 0; i < a.size(); ++i) {
        if (a[i] != b[i]) {
            std::printf("[FAIL] %s: mismatch at index %zu (a=%d, b=%d)\n", label, i, a[i], b[i]);
            return false;
        }
    }
    std::printf("[PASS] %s: %zu entries exact match\n", label, a.size());
    return true;
}

bool test_wrap_and_constants() {
    const double expected_half = std::nextafter(16777216.0, 0.0);
    constexpr double kHalf = 16777215.99999999813735485076904296875;
    if (double_bits(expected_half) != double_bits(kHalf)) {
        std::printf("[FAIL] kHalfRoundOff mismatch\n");
        return false;
    }
    if (gpucraft::gradient_wrap(0.0) != 0.0
        || gpucraft::gradient_wrap(33554432.0) != 0.0
        || gpucraft::gradient_wrap(-33554432.0) != 0.0
        || gpucraft::gradient_wrap(33554432.0 + 123.75) != 123.75
        || gpucraft::gradient_wrap(-16777216.0) != -16777216.0) {
        std::printf("[FAIL] gradient_wrap boundary check failed\n");
        return false;
    }
    if (gpucraft::mth_floor(-0.0001) != -1 || gpucraft::mth_floor(-1.0) != -1 || gpucraft::mth_floor(1.999) != 1) {
        std::printf("[FAIL] mth_floor check failed\n");
        return false;
    }
    // Verify MC 26.4 exact Climate$Parameter.distance formula (above = val - max + 1)
    if (gpucraft::climate_param_distance(100, 100, 200) != 0
        || gpucraft::climate_param_distance(200, 100, 200) != 1 // val == max -> val - max + 1 == 1!
        || gpucraft::climate_param_distance(199, 100, 200) != 0
        || gpucraft::climate_param_distance(99, 100, 200) != 1
        || gpucraft::climate_param_distance(205, 100, 200) != 6) {
        std::printf("[FAIL] climate_param_distance boundary check failed\n");
        return false;
    }
    std::printf("[PASS] wrap, IEEE-754 & MC 26.4 Climate$Parameter constants verified\n");
    return true;
}

} // namespace

int main() {
    std::printf("=== GPUCraft v2.0 Native MC 26.4 Equivalence, Concurrency & VRAM Harness ===\n");
    std::printf("CUDA backend compiled: %s\n", GPUCRAFT_HAS_CUDA ? "YES" : "NO (CPU reference only)");

    bool all_ok = true;
    all_ok &= test_wrap_and_constants();

    SplitMix64 rng(0x26042026C0DAULL);

    uint8_t perm[256];
    fill_perm(perm, rng);
    const double ox = rng.next_double() * 256.0;
    const double oy = rng.next_double() * 256.0;
    const double oz = rng.next_double() * 256.0;

    // 1. Multi-layer NoiseStack (8 layers + 20 layers > kTileLayers=16 to test multi-tile shared mem!)
    constexpr int32_t layer_count = 8;
    constexpr double kNormalInputFactor = 1.0181268882175227;
    std::vector<uint8_t> perms_flat(layer_count * 256);
    std::vector<double> oxs(layer_count), oys(layer_count), ozs(layer_count), freqs(layer_count), fudges(layer_count);
    std::vector<float> layer_amps(layer_count);
    for (int32_t l = 0; l < layer_count; ++l) {
        fill_perm(perms_flat.data() + static_cast<std::size_t>(l) * 256, rng);
        oxs[l] = rng.next_double() * 256.0;
        oys[l] = rng.next_double() * 256.0;
        ozs[l] = rng.next_double() * 256.0;
        fudges[l] = (l % 2 == 0) ? 0.125 : 0.25;
        const int octave = l / 2;
        const double base_freq = std::ldexp(1.0, -6 + octave);
        freqs[l] = (l % 2 == 0) ? base_freq : (base_freq * kNormalInputFactor);
        layer_amps[l] = static_cast<float>(std::ldexp(1.0, -octave) * 0.16666666666666666);
    }

    // 20-layer stack (> kTileLayers=16)
    constexpr int32_t big_layers = 20;
    std::vector<uint8_t> big_perms(big_layers * 256);
    std::vector<double> big_ox(big_layers), big_oy(big_layers), big_oz(big_layers), big_freq(big_layers);
    std::vector<float> big_amp(big_layers);
    for (int32_t l = 0; l < big_layers; ++l) {
        fill_perm(big_perms.data() + static_cast<std::size_t>(l) * 256, rng);
        big_ox[l] = rng.next_double() * 256.0;
        big_oy[l] = rng.next_double() * 256.0;
        big_oz[l] = rng.next_double() * 256.0;
        big_freq[l] = std::ldexp(1.0, -8 + (l % 10));
        big_amp[l] = static_cast<float>(0.05 * (1 + (l % 4)));
    }

    // Synthetic 2-level Climate$RTree (root -> 4 subtrees -> 6 leaves each = 24 leaves, 29 nodes)
    constexpr int32_t num_sub = 4;
    constexpr int32_t leaves_per_sub = 6;
    constexpr int32_t num_leaves = num_sub * leaves_per_sub;
    constexpr int32_t node_count = 1 + num_sub + num_leaves;
    std::vector<int32_t> first_child(node_count, 0);
    std::vector<int32_t> child_count(node_count, 0);
    std::vector<int64_t> param_min(node_count * 7, 0);
    std::vector<int64_t> param_max(node_count * 7, 0);

    first_child[0] = 1;
    child_count[0] = num_sub;
    for (int32_t s = 0; s < num_sub; ++s) {
        const int32_t sub_idx = 1 + s;
        const int32_t leaf_start = 1 + num_sub + s * leaves_per_sub;
        first_child[sub_idx] = leaf_start;
        child_count[sub_idx] = leaves_per_sub;
        for (int a = 0; a < 7; ++a) {
            param_min[sub_idx * 7 + a] = INT64_MAX;
            param_max[sub_idx * 7 + a] = INT64_MIN;
        }
        for (int32_t l = 0; l < leaves_per_sub; ++l) {
            const int32_t node = leaf_start + l;
            const int32_t leaf_id = s * leaves_per_sub + l;
            first_child[node] = -(leaf_id + 1);
            child_count[node] = 0;
            for (int a = 0; a < 6; ++a) {
                const int64_t c = static_cast<int64_t>((rng.next_double() * 2.0 - 1.0) * 10000.0);
                const int64_t half_w = static_cast<int64_t>(rng.next() % 2500);
                param_min[node * 7 + a] = c - half_w;
                param_max[node * 7 + a] = c + half_w;
            }
            const int64_t off = static_cast<int64_t>((rng.next() % 500));
            param_min[node * 7 + 6] = off;
            param_max[node * 7 + 6] = off;
            for (int a = 0; a < 7; ++a) {
                if (param_min[node * 7 + a] < param_min[sub_idx * 7 + a]) param_min[sub_idx * 7 + a] = param_min[node * 7 + a];
                if (param_max[node * 7 + a] > param_max[sub_idx * 7 + a]) param_max[sub_idx * 7 + a] = param_max[node * 7 + a];
            }
        }
    }
    for (int a = 0; a < 7; ++a) {
        int64_t mn = INT64_MAX, mx = INT64_MIN;
        for (int32_t s = 0; s < num_sub; ++s) {
            if (param_min[(1 + s) * 7 + a] < mn) mn = param_min[(1 + s) * 7 + a];
            if (param_max[(1 + s) * 7 + a] > mx) mx = param_max[(1 + s) * 7 + a];
        }
        param_min[a] = mn;
        param_max[a] = mx;
    }

    constexpr int32_t biome_pts = 1536;
    std::vector<float> biome_6ch(biome_pts * 6);
    for (int32_t i = 0; i < biome_pts * 6; ++i) {
        biome_6ch[i] = static_cast<float>(rng.next_double() * 2.4 - 1.2);
    }
    std::vector<int32_t> cpu_biome_idx(biome_pts, -1);
    if (gpucraft_cpu_eval_biome_rtree(
            node_count, first_child.data(), child_count.data(),
            param_min.data(), param_max.data(),
            biome_6ch.data(), biome_pts, cpu_biome_idx.data()) != 0) {
        std::printf("[FAIL] CPU evalBiomeRTree failed\n");
        return 1;
    }

#if GPUCRAFT_HAS_CUDA
    char smoke_msg[512] = {};
    if (!gpucraft_cuda_kernel_smoke(smoke_msg, sizeof(smoke_msg))) {
        std::printf("[FAIL] CUDA smoke test: %s\n", smoke_msg);
        return 1;
    }
    std::printf("[PASS] CUDA smoke: %s\n", smoke_msg);

    if (gpucraft_cuda_configure(4, 512ULL * 1024 * 1024, 512ULL * 1024 * 1024, 128ULL * 1024 * 1024) != 0) {
        std::printf("[FAIL] gpucraft_cuda_configure failed\n");
        return 1;
    }

    const int32_t h_perlin = gpucraft_cuda_register_perlin(perm, ox, oy, oz);
    const int32_t h_smeared = gpucraft_cuda_register_smeared_perlin(perm, ox, oy, oz, 0.125);
    const int32_t h_stack = gpucraft_cuda_register_noise_stack(
        layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data());
    const int32_t h_smeared_stack = gpucraft_cuda_register_smeared_noise_stack(
        layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), fudges.data(), freqs.data(), layer_amps.data());
    const int32_t h_big_stack = gpucraft_cuda_register_noise_stack(
        big_layers, big_perms.data(), big_ox.data(), big_oy.data(), big_oz.data(), big_freq.data(), big_amp.data());
    const int32_t h_biome = gpucraft_cuda_register_biome_tree(
        node_count, first_child.data(), child_count.data(), param_min.data(), param_max.data());

    if (h_perlin <= 0 || h_smeared <= 0 || h_stack <= 0 || h_smeared_stack <= 0 || h_big_stack <= 0 || h_biome <= 0) {
        char err[512] = {};
        gpucraft_cuda_last_error(err, sizeof(err));
        std::printf("[FAIL] Handle registration failed: %s\n", err);
        return 1;
    }

    // 2. Test K=4 Y-tile edge cases across sizeY in {1, 2, 3, 4, 5, 7, 97, 384} + wrap boundary coords
    const int32_t test_ys[] = {1, 2, 3, 4, 5, 7, 97, 384};
    for (int32_t sy : test_ys) {
        constexpr int32_t sx = 5, sz = 5;
        const std::size_t cells = static_cast<std::size_t>(sx) * sy * sz;

        std::vector<float> cpu_p(cells, 0.25f), gpu_p(cells, 0.25f);
        gpucraft_cpu_eval_perlin_volume(perm, ox, oy, oz, 16777200, -64, -16777200, 4, 4, 4, sx, sy, sz, 0.0125, 0.025, 0.75f, cpu_p.data(), 1);
        int rc = gpucraft_cuda_eval_handle_volume(h_perlin, 16777200, -64, -16777200, 4, 4, 4, sx, sy, sz, 0.0125, 0.025, 0.75f, gpu_p.data(), 1, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] Perlin K4 sy=%d rc=%d\n", sy, rc); return 1; }
        char lbl[128];
        std::snprintf(lbl, sizeof(lbl), "Perlin K4 (sy=%d, wrap, acc=1)", sy);
        all_ok &= compare_exact(lbl, cpu_p, gpu_p);

        std::vector<float> cpu_sp(cells, 0.0f), gpu_sp(cells, 0.0f);
        gpucraft_cpu_eval_smeared_perlin_volume(perm, ox, oy, oz, 0.125, -128, -32, 512, 4, 4, 4, sx, sy, sz, 0.0125, 0.025, 0.5f, cpu_sp.data(), 0);
        rc = gpucraft_cuda_eval_handle_volume(h_smeared, -128, -32, 512, 4, 4, 4, sx, sy, sz, 0.0125, 0.025, 0.5f, gpu_sp.data(), 0, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] SmearedPerlin K4 sy=%d rc=%d\n", sy, rc); return 1; }
        std::snprintf(lbl, sizeof(lbl), "SmearedPerlin K4 (sy=%d, acc=0)", sy);
        all_ok &= compare_exact(lbl, cpu_sp, gpu_sp);

        std::vector<float> cpu_st(cells, 0.0f), gpu_st(cells, 0.0f);
        gpucraft_cpu_eval_noise_stack_volume(layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
            -64, -64, 128, 4, 4, 4, sx, sy, sz, 0.25, 0.125, 1.0f, cpu_st.data(), 0);
        rc = gpucraft_cuda_eval_handle_volume(h_stack, -64, -64, 128, 4, 4, 4, sx, sy, sz, 0.25, 0.125, 1.0f, gpu_st.data(), 0, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] NoiseStack K4 sy=%d rc=%d\n", sy, rc); return 1; }
        std::snprintf(lbl, sizeof(lbl), "NoiseStack K4 (sy=%d, 8L)", sy);
        all_ok &= compare_exact(lbl, cpu_st, gpu_st);

        std::vector<float> cpu_sst(cells, 0.5f), gpu_sst(cells, 0.5f);
        gpucraft_cpu_eval_smeared_noise_stack_volume(layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), fudges.data(), freqs.data(), layer_amps.data(),
            -64, -16, 128, 4, 4, 4, sx, sy, sz, 0.25, 0.125, 0.875f, cpu_sst.data(), 1);
        rc = gpucraft_cuda_eval_handle_volume(h_smeared_stack, -64, -16, 128, 4, 4, 4, sx, sy, sz, 0.25, 0.125, 0.875f, gpu_sst.data(), 1, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] SmearedNoiseStack K4 sy=%d rc=%d\n", sy, rc); return 1; }
        std::snprintf(lbl, sizeof(lbl), "SmearedNoiseStack K4 (sy=%d, 8L, acc=1)", sy);
        all_ok &= compare_exact(lbl, cpu_sst, gpu_sst);
    }

    // 3. Multi-tile (>16 layers) shared memory test
    {
        const std::size_t cells = 5 * 97 * 5;
        std::vector<float> cpu_b(cells, 0.0f), gpu_b(cells, 0.0f);
        gpucraft_cpu_eval_noise_stack_volume(big_layers, big_perms.data(), big_ox.data(), big_oy.data(), big_oz.data(), big_freq.data(), big_amp.data(),
            0, -64, 0, 4, 4, 4, 5, 97, 5, 0.25, 0.25, 1.0f, cpu_b.data(), 0);
        int rc = gpucraft_cuda_eval_handle_volume(h_big_stack, 0, -64, 0, 4, 4, 4, 5, 97, 5, 0.25, 0.25, 1.0f, gpu_b.data(), 0, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] 20-layer NoiseStack rc=%d\n", rc); return 1; }
        all_ok &= compare_exact("NoiseStack 20-layer (>16 SMEM tile)", cpu_b, gpu_b);
    }

    // 4. Multi-volume batched kernel test (B = 8 distinct chunk offsets)
    {
        constexpr int32_t B = 8;
        constexpr int32_t sx = 5, sy = 97, sz = 5;
        constexpr int32_t vol_cells = sx * sy * sz;
        std::vector<gpucraft_volume_task_desc> tasks(B);
        std::vector<float> cpu_packed(B * vol_cells, 0.0f);
        std::vector<float> gpu_packed(B * vol_cells, 0.0f);
        for (int32_t b = 0; b < B; ++b) {
            tasks[b] = { b * 16 - 64, -64, b * -16 + 32, 4, 4, 4, sx, sy, sz, b * vol_cells, 0.25, 0.125, 1.0f, 0 };
            gpucraft_cpu_eval_noise_stack_volume(
                layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
                tasks[b].min_block_x, tasks[b].min_block_y, tasks[b].min_block_z,
                tasks[b].step_block_x, tasks[b].step_block_y, tasks[b].step_block_z,
                sx, sy, sz, tasks[b].xz_scale, tasks[b].y_scale, tasks[b].amplitude,
                cpu_packed.data() + tasks[b].out_offset, 0);
        }
        int rc = gpucraft_cuda_eval_handle_volume_batch(h_stack, B, tasks.data(), gpu_packed.data(), B * vol_cells, 0, 5000);
        if (rc != 0) { std::printf("[FAIL] Batch kernel rc=%d\n", rc); return 1; }
        all_ok &= compare_exact("NoiseStack VolumeBatch (B=8 x 5x97x5)", cpu_packed, gpu_packed);
    }

    // 5. Climate$RTree GPU vs CPU exact leaf index parity
    {
        std::vector<int32_t> gpu_biome_idx(biome_pts, -1);
        int rc = gpucraft_cuda_eval_biome_rtree(h_biome, biome_6ch.data(), biome_pts, gpu_biome_idx.data(), 0, 5000);
        if (rc != 0) { std::printf("[FAIL] BiomeRTree rc=%d\n", rc); return 1; }
        all_ok &= compare_exact_i32("CPU vs GPU Climate$RTree (1536 pts)", cpu_biome_idx, gpu_biome_idx);
    }

    // 6. 8-thread concurrent stress test across 4 streams (verifying zero races / zero mismatches!)
    {
        constexpr int kThreads = 8;
        constexpr int kIters = 12;
        constexpr int32_t sx = 5, sy = 97, sz = 5;
        constexpr std::size_t cells = sx * sy * sz;

        std::vector<std::vector<float>> expected(kThreads, std::vector<float>(cells, 0.0f));
        for (int t = 0; t < kThreads; ++t) {
            gpucraft_cpu_eval_noise_stack_volume(
                layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
                t * 32, -64, t * -48, 4, 4, 4, sx, sy, sz, 0.25, 0.125, 1.0f, expected[t].data(), 0);
        }

        std::atomic<int> failures{0};
        std::atomic<int> gpu_hits{0};
        std::atomic<int> busy_overflows{0};
        std::vector<std::thread> threads;
        for (int t = 0; t < kThreads; ++t) {
            threads.emplace_back([&, t]() {
                std::vector<float> out(cells, 0.0f);
                for (int it = 0; it < kIters; ++it) {
                    const int non_blocking = (it % 2 == 0) ? 1 : 0;
                    const int rc = gpucraft_cuda_eval_handle_volume(
                        h_stack, t * 32, -64, t * -48, 4, 4, 4, sx, sy, sz,
                        0.25, 0.125, 1.0f, out.data(), 0, non_blocking, 2000);
                    if (rc == GPUCRAFT_ERR_GPU_BUSY && non_blocking) {
                        busy_overflows.fetch_add(1);
                        continue;
                    }
                    if (rc != 0) {
                        failures.fetch_add(1);
                        continue;
                    }
                    gpu_hits.fetch_add(1);
                    for (std::size_t i = 0; i < cells; ++i) {
                        if (float_bits(out[i]) != float_bits(expected[t][i])) {
                            failures.fetch_add(1);
                            break;
                        }
                    }
                }
            });
        }
        for (auto& th : threads) th.join();
        if (failures.load() != 0 || gpu_hits.load() == 0) {
            std::printf("[FAIL] 8-thread stress test: failures=%d gpu_hits=%d\n", failures.load(), gpu_hits.load());
            all_ok = false;
        } else {
            std::printf("[PASS] 8-thread x 4-stream stress test: 0 errors, 0 bit mismatches (gpu_hits=%d, unison_overflow=%d)\n",
                        gpu_hits.load(), busy_overflows.load());
        }
    }

    // 7. Throughput benchmark: CPU vs Handle-Cached K=4 GPU on 16x384x16 x 8 layers
    {
        constexpr int32_t bsx = 16, bsy = 384, bsz = 16;
        constexpr std::size_t chunk_voxels = static_cast<std::size_t>(bsx) * bsy * bsz;
        std::vector<float> cpu_vol(chunk_voxels, 0.0f);
        std::vector<float> gpu_vol(chunk_voxels, 0.0f);

        const auto c0 = std::chrono::steady_clock::now();
        gpucraft_cpu_eval_noise_stack_volume(
            layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
            1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz, 0.25, 0.125, 1.0f, cpu_vol.data(), 0);
        const auto c1 = std::chrono::steady_clock::now();
        const double cpu_ms = std::chrono::duration<double, std::milli>(c1 - c0).count();

        // Warmup
        gpucraft_cuda_eval_handle_volume(
            h_stack, 1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz,
            0.25, 0.125, 1.0f, gpu_vol.data(), 0, 0, 5000);
        const auto g0 = std::chrono::steady_clock::now();
        gpucraft_cuda_eval_handle_volume(
            h_stack, 1000000, -64, -2000000, 1, 1, 1, bsx, bsy, bsz,
            0.25, 0.125, 1.0f, gpu_vol.data(), 0, 0, 5000);
        const auto g1 = std::chrono::steady_clock::now();
        const double gpu_ms = std::chrono::duration<double, std::milli>(g1 - g0).count();

        all_ok &= compare_exact("CPU vs GPU Handle K4 (16x384x16)", cpu_vol, gpu_vol);
        std::printf("[BENCH] 16x384x16 x %dL: CPU %.3f ms vs GPU v2.0 K4 %.3f ms (speedup=%.2fx)\n",
                    layer_count, cpu_ms, gpu_ms, cpu_ms / gpu_ms);
    }

    // 8. Strict VRAM budget enforcement test (cap to 1 MB after trimming -> giant alloc returns ERR_VRAM_BUDGET)
    {
        gpucraft_cuda_trim_idle_buffers();
        gpucraft_cuda_configure(4, 1ULL * 1024 * 1024, 512ULL * 1024 * 1024, 128ULL * 1024 * 1024);
        // 16 * 384 * 64 = 393,216 floats = 1.5 MB > 1 MB cap
        std::vector<float> huge(16 * 384 * 64, 0.0f);
        const int rc = gpucraft_cuda_eval_handle_volume(
            h_stack, 0, -64, 0, 1, 1, 1, 16, 384, 64,
            0.25, 0.125, 1.0f, huge.data(), 0, 0, 2000);
        if (rc != GPUCRAFT_ERR_VRAM_BUDGET) {
            std::printf("[FAIL] VRAM budget cap test expected rc=%d, got rc=%d\n", GPUCRAFT_ERR_VRAM_BUDGET, rc);
            all_ok = false;
        } else {
            std::printf("[PASS] Strict VRAM budget cap enforced cleanly (rc=%d GPUCRAFT_ERR_VRAM_BUDGET)\n", rc);
        }
        // Restore default 512 MB cap
        gpucraft_cuda_configure(4, 512ULL * 1024 * 1024, 1536ULL * 1024 * 1024, 128ULL * 1024 * 1024);
    }

    // 9. Legacy batch test
    {
        constexpr int32_t batch_count = 4096;
        std::vector<double> xs(batch_count), ys(batch_count), zs(batch_count);
        for (int32_t i = 0; i < batch_count; ++i) {
            const double scale = (i % 16 == 0) ? 40000000.0 : 1024.0;
            xs[i] = (rng.next_double() - 0.5) * scale;
            ys[i] = (rng.next_double() - 0.5) * 512.0;
            zs[i] = (rng.next_double() - 0.5) * scale;
        }
        std::vector<float> cpu_batch(batch_count, 0.0f), gpu_batch(batch_count, 0.0f);
        gpucraft_cpu_eval_noise_stack_batch(layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
            xs.data(), ys.data(), zs.data(), cpu_batch.data(), batch_count);
        int rc = gpucraft_cuda_eval_noise_stack_batch(layer_count, perms_flat.data(), oxs.data(), oys.data(), ozs.data(), freqs.data(), layer_amps.data(),
            xs.data(), ys.data(), zs.data(), gpu_batch.data(), batch_count);
        if (rc != 0) { std::printf("[FAIL] Legacy NoiseStackBatch rc=%d\n", rc); return 1; }
        all_ok &= compare_exact("CPU vs GPU NoiseStackBatch (4096 pts)", cpu_batch, gpu_batch);
    }

    uint64_t tr = 0, pn = 0, fr = 0, tot = 0;
    int32_t as = 0, ts = 0, pp = 0;
    gpucraft_cuda_get_vram_stats(&tr, &pn, &fr, &tot, &as, &ts, &pp);
    std::printf("[STATS] VRAM tracked=%llu KB, pinned=%llu KB, hostFree=%llu MiB / %llu MiB, slots=%d/%d, pressure=%d\n",
                static_cast<unsigned long long>(tr / 1024),
                static_cast<unsigned long long>(pn / 1024),
                static_cast<unsigned long long>(fr / (1024 * 1024)),
                static_cast<unsigned long long>(tot / (1024 * 1024)),
                as, ts, pp);

    gpucraft_cuda_shutdown();
#endif

    if (!all_ok) {
        std::printf("=== FAILED ===\n");
        return 1;
    }
    std::printf("=== ALL CHECKS PASSED ===\n");
    return 0;
}
