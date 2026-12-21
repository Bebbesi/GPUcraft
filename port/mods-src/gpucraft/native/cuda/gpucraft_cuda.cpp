#include "gpucraft_cuda_engine.h"

#include <cuda.h>
#include <jni.h>

#include <cstddef>
#include <cstdint>
#include <sstream>
#include <string>
#include <vector>

namespace {

std::string cuda_driver_error(CUresult result) {
    const char* message = nullptr;
    cuGetErrorString(result, &message);
    return message ? message : "unknown CUDA driver error";
}

bool compute_volume_count(jint size_x, jint size_y, jint size_z, jsize* out_count) {
    if (size_x <= 0 || size_y <= 0 || size_z <= 0) return false;
    const int64_t total = static_cast<int64_t>(size_x) * static_cast<int64_t>(size_y) * static_cast<int64_t>(size_z);
    if (total <= 0 || total > INT32_MAX) return false;
    *out_count = static_cast<jsize>(total);
    return true;
}

class JniByteArrayView {
public:
    JniByteArrayView(JNIEnv* env, jbyteArray arr) : env_(env), arr_(arr) {
        if (arr_) {
            len_ = env_->GetArrayLength(arr_);
            ptr_ = env_->GetByteArrayElements(arr_, nullptr);
        }
    }
    ~JniByteArrayView() {
        if (ptr_) {
            env_->ReleaseByteArrayElements(arr_, ptr_, JNI_ABORT);
        }
    }
    JniByteArrayView(const JniByteArrayView&) = delete;
    JniByteArrayView& operator=(const JniByteArrayView&) = delete;

    const uint8_t* data() const { return reinterpret_cast<const uint8_t*>(ptr_); }
    jsize size() const { return len_; }
    bool valid() const { return ptr_ != nullptr; }

private:
    JNIEnv* env_;
    jbyteArray arr_;
    jbyte* ptr_ = nullptr;
    jsize len_ = 0;
};

class JniIntArrayView {
public:
    JniIntArrayView(JNIEnv* env, jintArray arr) : env_(env), arr_(arr) {
        if (arr_) {
            len_ = env_->GetArrayLength(arr_);
            ptr_ = env_->GetIntArrayElements(arr_, nullptr);
        }
    }
    ~JniIntArrayView() {
        if (ptr_) {
            env_->ReleaseIntArrayElements(arr_, ptr_, JNI_ABORT);
        }
    }
    JniIntArrayView(const JniIntArrayView&) = delete;
    JniIntArrayView& operator=(const JniIntArrayView&) = delete;

    const int32_t* data() const { return reinterpret_cast<const int32_t*>(ptr_); }
    jsize size() const { return len_; }
    bool valid() const { return ptr_ != nullptr; }

private:
    JNIEnv* env_;
    jintArray arr_;
    jint* ptr_ = nullptr;
    jsize len_ = 0;
};

class JniLongArrayView {
public:
    JniLongArrayView(JNIEnv* env, jlongArray arr) : env_(env), arr_(arr) {
        if (arr_) {
            len_ = env_->GetArrayLength(arr_);
            ptr_ = env_->GetLongArrayElements(arr_, nullptr);
        }
    }
    ~JniLongArrayView() {
        if (ptr_) {
            env_->ReleaseLongArrayElements(arr_, ptr_, JNI_ABORT);
        }
    }
    JniLongArrayView(const JniLongArrayView&) = delete;
    JniLongArrayView& operator=(const JniLongArrayView&) = delete;

    const int64_t* data() const { return reinterpret_cast<const int64_t*>(ptr_); }
    jsize size() const { return len_; }
    bool valid() const { return ptr_ != nullptr; }

private:
    JNIEnv* env_;
    jlongArray arr_;
    jlong* ptr_ = nullptr;
    jsize len_ = 0;
};

class JniDoubleArrayView {
public:
    JniDoubleArrayView(JNIEnv* env, jdoubleArray arr) : env_(env), arr_(arr) {
        if (arr_) {
            len_ = env_->GetArrayLength(arr_);
            ptr_ = env_->GetDoubleArrayElements(arr_, nullptr);
        }
    }
    ~JniDoubleArrayView() {
        if (ptr_) {
            env_->ReleaseDoubleArrayElements(arr_, ptr_, JNI_ABORT);
        }
    }
    JniDoubleArrayView(const JniDoubleArrayView&) = delete;
    JniDoubleArrayView& operator=(const JniDoubleArrayView&) = delete;

    const double* data() const { return ptr_; }
    jsize size() const { return len_; }
    bool valid() const { return ptr_ != nullptr; }

private:
    JNIEnv* env_;
    jdoubleArray arr_;
    jdouble* ptr_ = nullptr;
    jsize len_ = 0;
};

class JniFloatArrayView {
public:
    JniFloatArrayView(JNIEnv* env, jfloatArray arr, bool commit_on_success = false)
        : env_(env), arr_(arr), commit_(commit_on_success) {
        if (arr_) {
            len_ = env_->GetArrayLength(arr_);
            ptr_ = env_->GetFloatArrayElements(arr_, nullptr);
        }
    }
    ~JniFloatArrayView() {
        if (ptr_) {
            env_->ReleaseFloatArrayElements(arr_, ptr_, (commit_ && succeeded_) ? 0 : JNI_ABORT);
        }
    }
    JniFloatArrayView(const JniFloatArrayView&) = delete;
    JniFloatArrayView& operator=(const JniFloatArrayView&) = delete;

    float* data() const { return ptr_; }
    jsize size() const { return len_; }
    bool valid() const { return ptr_ != nullptr; }
    void mark_success() { succeeded_ = true; }

private:
    JNIEnv* env_;
    jfloatArray arr_;
    jfloat* ptr_ = nullptr;
    jsize len_ = 0;
    bool commit_ = false;
    bool succeeded_ = false;
};

// Zero-double-copy JNI staging directly into/from CUDA StreamSlot pinned host buffers!
struct JniFloatRegionCtx {
    JNIEnv* env;
    jfloatArray arr;
};

int jni_copy_in_f32(void* ctx, float* dst_pinned, std::size_t count) {
    auto* c = static_cast<JniFloatRegionCtx*>(ctx);
    c->env->GetFloatArrayRegion(c->arr, 0, static_cast<jsize>(count), dst_pinned);
    return c->env->ExceptionCheck() ? -1 : 0;
}

int jni_copy_out_f32(void* ctx, const float* src_pinned, std::size_t count) {
    auto* c = static_cast<JniFloatRegionCtx*>(ctx);
    c->env->SetFloatArrayRegion(c->arr, 0, static_cast<jsize>(count), src_pinned);
    return c->env->ExceptionCheck() ? -1 : 0;
}

struct JniBiome6ChCtx {
    JNIEnv* env;
    jfloatArray temp;
    jfloatArray hum;
    jfloatArray cont;
    jfloatArray eros;
    jfloatArray depth;
    jfloatArray weird;
    jintArray out_idx;
    jsize count;
};

int jni_copy_in_biome_6ch(void* ctx, float* dst_pinned, std::size_t /*packed_count*/) {
    auto* c = static_cast<JniBiome6ChCtx*>(ctx);
    const jsize n = c->count;
    c->env->GetFloatArrayRegion(c->temp,  0, n, dst_pinned);
    c->env->GetFloatArrayRegion(c->hum,   0, n, dst_pinned + n);
    c->env->GetFloatArrayRegion(c->cont,  0, n, dst_pinned + 2 * n);
    c->env->GetFloatArrayRegion(c->eros,  0, n, dst_pinned + 3 * n);
    c->env->GetFloatArrayRegion(c->depth, 0, n, dst_pinned + 4 * n);
    c->env->GetFloatArrayRegion(c->weird, 0, n, dst_pinned + 5 * n);
    return c->env->ExceptionCheck() ? -1 : 0;
}

int jni_copy_out_biome_idx(void* ctx, const int32_t* src_pinned, std::size_t count) {
    auto* c = static_cast<JniBiome6ChCtx*>(ctx);
    c->env->SetIntArrayRegion(c->out_idx, 0, static_cast<jsize>(count), reinterpret_cast<const jint*>(src_pinned));
    return c->env->ExceptionCheck() ? -1 : 0;
}

} // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_probe0(JNIEnv* env, jclass) {
    CUresult result = cuInit(0);
    if (result != CUDA_SUCCESS) return env->NewStringUTF(("ERROR|cuInit: " + cuda_driver_error(result)).c_str());
    int device_count = 0;
    result = cuDeviceGetCount(&device_count);
    if (result != CUDA_SUCCESS || device_count < 1) {
        return env->NewStringUTF(
            ("ERROR|" + (result == CUDA_SUCCESS ? std::string("no NVIDIA CUDA device found") : cuda_driver_error(result))).c_str()
        );
    }
    CUdevice device;
    result = cuDeviceGet(&device, 0);
    if (result != CUDA_SUCCESS) return env->NewStringUTF(("ERROR|cuDeviceGet: " + cuda_driver_error(result)).c_str());
    char name[256] = {};
    int major = 0, minor = 0, driver_version = 0;
    size_t total_memory = 0;
    if ((result = cuDeviceGetName(name, sizeof(name), device)) != CUDA_SUCCESS
        || (result = cuDeviceGetAttribute(&major, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, device)) != CUDA_SUCCESS
        || (result = cuDeviceGetAttribute(&minor, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, device)) != CUDA_SUCCESS
        || (result = cuDeviceTotalMem_v2(&total_memory, device)) != CUDA_SUCCESS
        || (result = cuDriverGetVersion(&driver_version)) != CUDA_SUCCESS) {
        return env->NewStringUTF(("ERROR|" + cuda_driver_error(result)).c_str());
    }
    std::ostringstream output;
    output << name << "|" << major << "|" << minor << "|" << static_cast<unsigned long long>(total_memory) << "|" << driver_version;
    return env->NewStringUTF(output.str().c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_runKernelSmoke0(JNIEnv* env, jclass) {
    char message[512] = {};
    const int success = gpucraft_cuda_kernel_smoke(message, sizeof(message));
    if (!success && message[0] == '\0') return env->NewStringUTF("ERROR|CUDA kernel failed without diagnostic");
    return env->NewStringUTF(message);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_getLastError0(JNIEnv* env, jclass) {
    char message[512] = {};
    gpucraft_cuda_last_error(message, sizeof(message));
    return env->NewStringUTF(message);
}

extern "C" JNIEXPORT void JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_shutdown0(JNIEnv*, jclass) {
    gpucraft_cuda_shutdown();
}

// ---------------------------------------------------------------------------
// v2.0 Configuration, VRAM Stats & Handle Cache JNI Bindings
// ---------------------------------------------------------------------------

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_configure0(
    JNIEnv*, jclass,
    jint streamCount, jlong vramBudgetBytes, jlong minFreeReserveBytes, jlong pinnedCapBytes
) {
    return gpucraft_cuda_configure(
        streamCount,
        vramBudgetBytes > 0 ? static_cast<uint64_t>(vramBudgetBytes) : 0ULL,
        minFreeReserveBytes > 0 ? static_cast<uint64_t>(minFreeReserveBytes) : 0ULL,
        pinnedCapBytes > 0 ? static_cast<uint64_t>(pinnedCapBytes) : 0ULL
    );
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_getVramStats0(JNIEnv* env, jclass, jlongArray outStats) {
    if (!outStats || env->GetArrayLength(outStats) < 7) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    uint64_t tracked = 0, pinned = 0, dev_free = 0, dev_total = 0;
    int32_t active_slots = 0, total_slots = 0, pressure_paused = 0;
    const int rc = gpucraft_cuda_get_vram_stats(
        &tracked, &pinned, &dev_free, &dev_total, &active_slots, &total_slots, &pressure_paused
    );
    jlong vals[7] = {
        static_cast<jlong>(tracked),
        static_cast<jlong>(pinned),
        static_cast<jlong>(dev_free),
        static_cast<jlong>(dev_total),
        static_cast<jlong>(active_slots),
        static_cast<jlong>(total_slots),
        static_cast<jlong>(pressure_paused)
    };
    env->SetLongArrayRegion(outStats, 0, 7, vals);
    return rc;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_trimIdleBuffers0(JNIEnv*, jclass) {
    return gpucraft_cuda_trim_idle_buffers();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_registerPerlin0(
    JNIEnv* env, jclass, jbyteArray perm, jdouble ox, jdouble oy, jdouble oz
) {
    if (!perm) return GPUCRAFT_ERR_INVALID_ARG;
    JniByteArrayView perm_view(env, perm);
    if (!perm_view.valid() || perm_view.size() < 256) return -2;
    return gpucraft_cuda_register_perlin(perm_view.data(), ox, oy, oz);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_registerSmearedPerlin0(
    JNIEnv* env, jclass, jbyteArray perm, jdouble ox, jdouble oy, jdouble oz, jdouble fudgeYScale
) {
    if (!perm) return GPUCRAFT_ERR_INVALID_ARG;
    JniByteArrayView perm_view(env, perm);
    if (!perm_view.valid() || perm_view.size() < 256) return -2;
    return gpucraft_cuda_register_smeared_perlin(perm_view.data(), ox, oy, oz, fudgeYScale);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_registerNoiseStack0(
    JNIEnv* env, jclass,
    jint layerCount, jbyteArray permsFlat,
    jdoubleArray offsetXs, jdoubleArray offsetYs, jdoubleArray offsetZs,
    jdoubleArray frequencies, jfloatArray layerAmplitudes
) {
    if (layerCount <= 0 || !permsFlat || !offsetXs || !offsetYs || !offsetZs || !frequencies || !layerAmplitudes) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    JniByteArrayView perms_view(env, permsFlat);
    JniDoubleArrayView ox_view(env, offsetXs);
    JniDoubleArrayView oy_view(env, offsetYs);
    JniDoubleArrayView oz_view(env, offsetZs);
    JniDoubleArrayView freq_view(env, frequencies);
    JniFloatArrayView amp_view(env, layerAmplitudes);
    if (!perms_view.valid() || !ox_view.valid() || !oy_view.valid() || !oz_view.valid()
        || !freq_view.valid() || !amp_view.valid()
        || static_cast<int64_t>(perms_view.size()) < static_cast<int64_t>(layerCount) * 256
        || ox_view.size() < layerCount || oy_view.size() < layerCount || oz_view.size() < layerCount
        || freq_view.size() < layerCount || amp_view.size() < layerCount) {
        return -2;
    }
    return gpucraft_cuda_register_noise_stack(
        layerCount, perms_view.data(),
        ox_view.data(), oy_view.data(), oz_view.data(),
        freq_view.data(), amp_view.data()
    );
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_registerSmearedNoiseStack0(
    JNIEnv* env, jclass,
    jint layerCount, jbyteArray permsFlat,
    jdoubleArray offsetXs, jdoubleArray offsetYs, jdoubleArray offsetZs,
    jdoubleArray fudgeYScales,
    jdoubleArray frequencies, jfloatArray layerAmplitudes
) {
    if (layerCount <= 0 || !permsFlat || !offsetXs || !offsetYs || !offsetZs
        || !fudgeYScales || !frequencies || !layerAmplitudes) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    JniByteArrayView perms_view(env, permsFlat);
    JniDoubleArrayView ox_view(env, offsetXs);
    JniDoubleArrayView oy_view(env, offsetYs);
    JniDoubleArrayView oz_view(env, offsetZs);
    JniDoubleArrayView fudge_view(env, fudgeYScales);
    JniDoubleArrayView freq_view(env, frequencies);
    JniFloatArrayView amp_view(env, layerAmplitudes);
    if (!perms_view.valid() || !ox_view.valid() || !oy_view.valid() || !oz_view.valid()
        || !fudge_view.valid() || !freq_view.valid() || !amp_view.valid()
        || static_cast<int64_t>(perms_view.size()) < static_cast<int64_t>(layerCount) * 256
        || ox_view.size() < layerCount || oy_view.size() < layerCount || oz_view.size() < layerCount
        || fudge_view.size() < layerCount || freq_view.size() < layerCount || amp_view.size() < layerCount) {
        return -2;
    }
    return gpucraft_cuda_register_smeared_noise_stack(
        layerCount, perms_view.data(),
        ox_view.data(), oy_view.data(), oz_view.data(),
        fudge_view.data(), freq_view.data(), amp_view.data()
    );
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_registerBiomeTree0(
    JNIEnv* env, jclass,
    jint nodeCount, jintArray firstChild, jintArray childCount,
    jlongArray paramMin7, jlongArray paramMax7
) {
    if (nodeCount <= 0 || !firstChild || !childCount || !paramMin7 || !paramMax7) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    JniIntArrayView fc_view(env, firstChild);
    JniIntArrayView cc_view(env, childCount);
    JniLongArrayView min_view(env, paramMin7);
    JniLongArrayView max_view(env, paramMax7);
    const int64_t req_params = static_cast<int64_t>(nodeCount) * 7;
    if (!fc_view.valid() || !cc_view.valid() || !min_view.valid() || !max_view.valid()
        || fc_view.size() < nodeCount || cc_view.size() < nodeCount
        || static_cast<int64_t>(min_view.size()) < req_params
        || static_cast<int64_t>(max_view.size()) < req_params) {
        return -2;
    }
    return gpucraft_cuda_register_biome_tree(
        nodeCount, fc_view.data(), cc_view.data(), min_view.data(), max_view.data()
    );
}

extern "C" JNIEXPORT void JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evictHandle0(JNIEnv*, jclass, jint handle) {
    gpucraft_cuda_evict_handle(handle);
}

extern "C" JNIEXPORT void JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_clearCaches0(JNIEnv*, jclass) {
    gpucraft_cuda_clear_caches();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalHandleVolume0(
    JNIEnv* env, jclass,
    jint handle,
    jint minBlockX, jint minBlockY, jint minBlockZ,
    jint stepBlockX, jint stepBlockY, jint stepBlockZ,
    jint sizeX, jint sizeY, jint sizeZ,
    jdouble xzScale, jdouble yScale, jfloat amplitude,
    jfloatArray outBuffer, jboolean accumulate,
    jboolean nonBlocking, jint waitMs
) {
    jsize total = 0;
    if (handle <= 0 || !outBuffer || !compute_volume_count(sizeX, sizeY, sizeZ, &total)) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    if (env->GetArrayLength(outBuffer) < total) {
        return -2;
    }
    JniFloatRegionCtx ctx{env, outBuffer};
    return gpucraft_cuda_eval_handle_volume_cb(
        handle,
        minBlockX, minBlockY, minBlockZ,
        stepBlockX, stepBlockY, stepBlockZ,
        sizeX, sizeY, sizeZ,
        xzScale, yScale, amplitude,
        accumulate == JNI_TRUE ? 1 : 0,
        nonBlocking == JNI_TRUE ? 1 : 0,
        waitMs,
        jni_copy_in_f32, jni_copy_out_f32, &ctx
    );
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalHandleVolumeBatch0(
    JNIEnv* env, jclass,
    jint handle,
    jint batchCount,
    jintArray taskInts,
    jdoubleArray taskScales,
    jfloatArray taskAmps,
    jfloatArray packedOut,
    jint totalOutFloats,
    jboolean accumulate,
    jint waitMs
) {
    if (handle <= 0 || batchCount <= 0 || totalOutFloats <= 0
        || !taskInts || !taskScales || !taskAmps || !packedOut) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    if (env->GetArrayLength(packedOut) < totalOutFloats) {
        return -2;
    }
    JniIntArrayView ints_view(env, taskInts);
    JniDoubleArrayView scales_view(env, taskScales);
    JniFloatArrayView amps_view(env, taskAmps);
    if (!ints_view.valid() || !scales_view.valid() || !amps_view.valid()
        || ints_view.size() < batchCount * 10
        || scales_view.size() < batchCount * 2
        || amps_view.size() < batchCount) {
        return -2;
    }

    std::vector<gpucraft_volume_task_desc> tasks(static_cast<std::size_t>(batchCount));
    const int32_t* iv = ints_view.data();
    const double* sv = scales_view.data();
    const float* av = amps_view.data();
    for (int32_t b = 0; b < batchCount; ++b) {
        const int32_t ib = b * 10;
        tasks[b].min_block_x = iv[ib + 0];
        tasks[b].min_block_y = iv[ib + 1];
        tasks[b].min_block_z = iv[ib + 2];
        tasks[b].step_block_x = iv[ib + 3];
        tasks[b].step_block_y = iv[ib + 4];
        tasks[b].step_block_z = iv[ib + 5];
        tasks[b].size_x = iv[ib + 6];
        tasks[b].size_y = iv[ib + 7];
        tasks[b].size_z = iv[ib + 8];
        tasks[b].out_offset = iv[ib + 9];
        tasks[b].xz_scale = sv[b * 2 + 0];
        tasks[b].y_scale = sv[b * 2 + 1];
        tasks[b].amplitude = av[b];
        tasks[b]._pad = 0;
    }

    JniFloatRegionCtx ctx{env, packedOut};
    return gpucraft_cuda_eval_handle_volume_batch_cb(
        handle, batchCount, tasks.data(), totalOutFloats,
        accumulate == JNI_TRUE ? 1 : 0, waitMs,
        jni_copy_in_f32, jni_copy_out_f32, &ctx
    );
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalBiomeRTree0(
    JNIEnv* env, jclass,
    jint treeHandle,
    jfloatArray temp, jfloatArray hum, jfloatArray cont,
    jfloatArray eros, jfloatArray depth, jfloatArray weird,
    jint count,
    jintArray outLeafIdx,
    jboolean nonBlocking,
    jint waitMs
) {
    if (treeHandle <= 0 || count < 0 || !temp || !hum || !cont || !eros || !depth || !weird || !outLeafIdx) {
        return GPUCRAFT_ERR_INVALID_ARG;
    }
    if (count == 0) return GPUCRAFT_OK;
    if (env->GetArrayLength(temp) < count || env->GetArrayLength(hum) < count
        || env->GetArrayLength(cont) < count || env->GetArrayLength(eros) < count
        || env->GetArrayLength(depth) < count || env->GetArrayLength(weird) < count
        || env->GetArrayLength(outLeafIdx) < count) {
        return -2;
    }
    JniBiome6ChCtx ctx{env, temp, hum, cont, eros, depth, weird, outLeafIdx, count};
    return gpucraft_cuda_eval_biome_rtree_cb(
        treeHandle, count,
        nonBlocking == JNI_TRUE ? 1 : 0, waitMs,
        jni_copy_in_biome_6ch, jni_copy_out_biome_idx, &ctx
    );
}

// ---------------------------------------------------------------------------
// Legacy Non-Handle JNI Exports (preserved for backward compatibility)
// ---------------------------------------------------------------------------

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalPerlinVolume0(
    JNIEnv* env, jclass,
    jbyteArray perm,
    jdouble offsetX, jdouble offsetY, jdouble offsetZ,
    jint minBlockX, jint minBlockY, jint minBlockZ,
    jint stepBlockX, jint stepBlockY, jint stepBlockZ,
    jint sizeX, jint sizeY, jint sizeZ,
    jdouble xzScale, jdouble yScale, jfloat amplitude,
    jfloatArray outBuffer, jboolean accumulate
) {
    jsize total = 0;
    if (!perm || !outBuffer || !compute_volume_count(sizeX, sizeY, sizeZ, &total)) {
        return -1;
    }

    JniByteArrayView perm_view(env, perm);
    JniFloatArrayView out_view(env, outBuffer, true);
    if (!perm_view.valid() || !out_view.valid() || perm_view.size() < 256 || out_view.size() < total) {
        return -2;
    }

    const int rc = gpucraft_cuda_eval_perlin_volume(
        perm_view.data(),
        offsetX, offsetY, offsetZ,
        minBlockX, minBlockY, minBlockZ,
        stepBlockX, stepBlockY, stepBlockZ,
        sizeX, sizeY, sizeZ,
        xzScale, yScale, amplitude,
        out_view.data(), accumulate == JNI_TRUE ? 1 : 0
    );
    if (rc == 0) {
        out_view.mark_success();
    }
    return rc;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalSmearedPerlinVolume0(
    JNIEnv* env, jclass,
    jbyteArray perm,
    jdouble offsetX, jdouble offsetY, jdouble offsetZ,
    jdouble fudgeYScale,
    jint minBlockX, jint minBlockY, jint minBlockZ,
    jint stepBlockX, jint stepBlockY, jint stepBlockZ,
    jint sizeX, jint sizeY, jint sizeZ,
    jdouble xzScale, jdouble yScale, jfloat amplitude,
    jfloatArray outBuffer, jboolean accumulate
) {
    jsize total = 0;
    if (!perm || !outBuffer || fudgeYScale == 0.0 || !compute_volume_count(sizeX, sizeY, sizeZ, &total)) {
        return -1;
    }

    JniByteArrayView perm_view(env, perm);
    JniFloatArrayView out_view(env, outBuffer, true);
    if (!perm_view.valid() || !out_view.valid() || perm_view.size() < 256 || out_view.size() < total) {
        return -2;
    }

    const int rc = gpucraft_cuda_eval_smeared_perlin_volume(
        perm_view.data(),
        offsetX, offsetY, offsetZ,
        fudgeYScale,
        minBlockX, minBlockY, minBlockZ,
        stepBlockX, stepBlockY, stepBlockZ,
        sizeX, sizeY, sizeZ,
        xzScale, yScale, amplitude,
        out_view.data(), accumulate == JNI_TRUE ? 1 : 0
    );
    if (rc == 0) {
        out_view.mark_success();
    }
    return rc;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalNoiseStackVolume0(
    JNIEnv* env, jclass,
    jint layerCount,
    jbyteArray permsFlat,
    jdoubleArray offsetXs, jdoubleArray offsetYs, jdoubleArray offsetZs,
    jdoubleArray frequencies, jfloatArray layerAmplitudes,
    jint minBlockX, jint minBlockY, jint minBlockZ,
    jint stepBlockX, jint stepBlockY, jint stepBlockZ,
    jint sizeX, jint sizeY, jint sizeZ,
    jdouble xzScale, jdouble yScale, jfloat amplitude,
    jfloatArray outBuffer, jboolean accumulate
) {
    jsize total = 0;
    if (layerCount < 0 || !outBuffer || !compute_volume_count(sizeX, sizeY, sizeZ, &total)) {
        return -1;
    }

    JniFloatArrayView out_view(env, outBuffer, true);
    if (!out_view.valid() || out_view.size() < total) {
        return -2;
    }

    if (layerCount == 0) {
        const int rc = gpucraft_cuda_eval_noise_stack_volume(
            0, nullptr, nullptr, nullptr, nullptr, nullptr, nullptr,
            minBlockX, minBlockY, minBlockZ,
            stepBlockX, stepBlockY, stepBlockZ,
            sizeX, sizeY, sizeZ,
            xzScale, yScale, amplitude,
            out_view.data(), accumulate == JNI_TRUE ? 1 : 0
        );
        if (rc == 0) out_view.mark_success();
        return rc;
    }

    if (!permsFlat || !offsetXs || !offsetYs || !offsetZs || !frequencies || !layerAmplitudes) {
        return -1;
    }

    JniByteArrayView perms_view(env, permsFlat);
    JniDoubleArrayView ox_view(env, offsetXs);
    JniDoubleArrayView oy_view(env, offsetYs);
    JniDoubleArrayView oz_view(env, offsetZs);
    JniDoubleArrayView freq_view(env, frequencies);
    JniFloatArrayView amp_view(env, layerAmplitudes);

    const int64_t required_perm_bytes = static_cast<int64_t>(layerCount) * 256;
    if (!perms_view.valid() || !ox_view.valid() || !oy_view.valid() || !oz_view.valid()
        || !freq_view.valid() || !amp_view.valid()
        || static_cast<int64_t>(perms_view.size()) < required_perm_bytes
        || ox_view.size() < layerCount || oy_view.size() < layerCount || oz_view.size() < layerCount
        || freq_view.size() < layerCount || amp_view.size() < layerCount) {
        return -2;
    }

    const int rc = gpucraft_cuda_eval_noise_stack_volume(
        layerCount,
        perms_view.data(),
        ox_view.data(), oy_view.data(), oz_view.data(),
        freq_view.data(), amp_view.data(),
        minBlockX, minBlockY, minBlockZ,
        stepBlockX, stepBlockY, stepBlockZ,
        sizeX, sizeY, sizeZ,
        xzScale, yScale, amplitude,
        out_view.data(), accumulate == JNI_TRUE ? 1 : 0
    );
    if (rc == 0) {
        out_view.mark_success();
    }
    return rc;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_evalNoiseStackBatch0(
    JNIEnv* env, jclass,
    jint layerCount,
    jbyteArray permsFlat,
    jdoubleArray offsetXs, jdoubleArray offsetYs, jdoubleArray offsetZs,
    jdoubleArray frequencies, jfloatArray layerAmplitudes,
    jdoubleArray xs, jdoubleArray ys, jdoubleArray zs,
    jfloatArray out, jint count
) {
    if (layerCount < 0 || count < 0) {
        return -1;
    }
    if (count == 0) {
        return 0;
    }
    if (!xs || !ys || !zs || !out) {
        return -1;
    }

    JniDoubleArrayView xs_view(env, xs);
    JniDoubleArrayView ys_view(env, ys);
    JniDoubleArrayView zs_view(env, zs);
    JniFloatArrayView out_view(env, out, true);
    if (!xs_view.valid() || !ys_view.valid() || !zs_view.valid() || !out_view.valid()
        || xs_view.size() < count || ys_view.size() < count || zs_view.size() < count || out_view.size() < count) {
        return -2;
    }

    if (layerCount == 0) {
        const int rc = gpucraft_cuda_eval_noise_stack_batch(
            0, nullptr, nullptr, nullptr, nullptr, nullptr, nullptr,
            xs_view.data(), ys_view.data(), zs_view.data(),
            out_view.data(), count
        );
        if (rc == 0) out_view.mark_success();
        return rc;
    }

    if (!permsFlat || !offsetXs || !offsetYs || !offsetZs || !frequencies || !layerAmplitudes) {
        return -1;
    }

    JniByteArrayView perms_view(env, permsFlat);
    JniDoubleArrayView ox_view(env, offsetXs);
    JniDoubleArrayView oy_view(env, offsetYs);
    JniDoubleArrayView oz_view(env, offsetZs);
    JniDoubleArrayView freq_view(env, frequencies);
    JniFloatArrayView amp_view(env, layerAmplitudes);

    const int64_t required_perm_bytes = static_cast<int64_t>(layerCount) * 256;
    if (!perms_view.valid() || !ox_view.valid() || !oy_view.valid() || !oz_view.valid()
        || !freq_view.valid() || !amp_view.valid()
        || static_cast<int64_t>(perms_view.size()) < required_perm_bytes
        || ox_view.size() < layerCount || oy_view.size() < layerCount || oz_view.size() < layerCount
        || freq_view.size() < layerCount || amp_view.size() < layerCount) {
        return -2;
    }

    const int rc = gpucraft_cuda_eval_noise_stack_batch(
        layerCount,
        perms_view.data(),
        ox_view.data(), oy_view.data(), oz_view.data(),
        freq_view.data(), amp_view.data(),
        xs_view.data(), ys_view.data(), zs_view.data(),
        out_view.data(), count
    );
    if (rc == 0) {
        out_view.mark_success();
    }
    return rc;
}
