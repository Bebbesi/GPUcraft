#include <jni.h>
#include <cuda.h>
#include <cstddef>
#include <sstream>
#include <string>

extern "C" int gpucraft_cuda_kernel_smoke(char* message, std::size_t message_capacity);

static std::string cuda_error(CUresult result) {
    const char* message = nullptr;
    cuGetErrorString(result, &message);
    return message ? message : "unknown CUDA driver error";
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_oalgocraft_gpucraft_gpu_CudaNative_probe0(JNIEnv* env, jclass) {
    CUresult result = cuInit(0);
    if (result != CUDA_SUCCESS) return env->NewStringUTF(("ERROR|cuInit: " + cuda_error(result)).c_str());
    int device_count = 0;
    result = cuDeviceGetCount(&device_count);
    if (result != CUDA_SUCCESS || device_count < 1)
        return env->NewStringUTF(("ERROR|" + (result == CUDA_SUCCESS ? std::string("no NVIDIA CUDA device found") : cuda_error(result))).c_str());
    CUdevice device;
    result = cuDeviceGet(&device, 0);
    if (result != CUDA_SUCCESS) return env->NewStringUTF(("ERROR|cuDeviceGet: " + cuda_error(result)).c_str());
    char name[256] = {};
    int major = 0, minor = 0, driver_version = 0;
    size_t total_memory = 0;
    if ((result = cuDeviceGetName(name, sizeof(name), device)) != CUDA_SUCCESS
        || (result = cuDeviceGetAttribute(&major, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MAJOR, device)) != CUDA_SUCCESS
        || (result = cuDeviceGetAttribute(&minor, CU_DEVICE_ATTRIBUTE_COMPUTE_CAPABILITY_MINOR, device)) != CUDA_SUCCESS
        || (result = cuDeviceTotalMem_v2(&total_memory, device)) != CUDA_SUCCESS
        || (result = cuDriverGetVersion(&driver_version)) != CUDA_SUCCESS)
        return env->NewStringUTF(("ERROR|" + cuda_error(result)).c_str());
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
