cmake_minimum_required(VERSION 3.24)
project(gpucraft_cuda LANGUAGES CXX)

find_package(CUDAToolkit 12.0 REQUIRED)
find_package(JNI REQUIRED)

add_library(gpucraft_cuda SHARED gpucraft_cuda.cpp)
target_include_directories(gpucraft_cuda PRIVATE ${JNI_INCLUDE_DIRS})
target_link_libraries(gpucraft_cuda PRIVATE CUDA::cuda_driver)
target_compile_features(gpucraft_cuda PRIVATE cxx_std_17)

set_target_properties(gpucraft_cuda PROPERTIES
    OUTPUT_NAME "gpucraft_cuda"
    WINDOWS_EXPORT_ALL_SYMBOLS ON
)
