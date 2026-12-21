#include "gpucraft_cuda_engine.h"

#include <cuda.h>
#include <jni.h>

#include <cstddef>
#include <cstdint>
#include <sstream>
#include <string>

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
