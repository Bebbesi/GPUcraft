cmake_minimum_required(VERSION 3.24)
project(gpucraft_cuda LANGUAGES CXX)

option(GPUCRAFT_BUILD_CUDA "Build CUDA C++ terrain kernels and JNI bridge (requires CUDA 12.x)" ON)
option(GPUCRAFT_BUILD_TESTS "Build standalone C++ CPU reference and equivalence test harness" ON)

# ---------------------------------------------------------------------------
# Strict IEEE-754 FP64 CPU Reference Library (always built with MSVC / C++17)
# ---------------------------------------------------------------------------
add_library(gpucraft_cpu_ref STATIC
    gpucraft_cpu_ref.cpp
    gpucraft_cpu_ref.h
    gpucraft_noise_math.cuh
)
target_include_directories(gpucraft_cpu_ref PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_features(gpucraft_cpu_ref PUBLIC cxx_std_17)
if(MSVC)
    target_compile_options(gpucraft_cpu_ref PRIVATE /W4 /fp:precise)
else()
    target_compile_options(gpucraft_cpu_ref PRIVATE -Wall -Wextra -ffp-contract=off)
endif()

# ---------------------------------------------------------------------------
# CUDA 12.x C++ Engine + JNI Bridge (sm_61 native SASS + compute_61 PTX)
# ---------------------------------------------------------------------------
if(GPUCRAFT_BUILD_CUDA)
    enable_language(CUDA)
    find_package(CUDAToolkit 12.0 REQUIRED)

    if(CUDAToolkit_VERSION_MAJOR GREATER_EQUAL 13 OR CUDAToolkit_VERSION_MAJOR LESS 12)
        message(FATAL_ERROR
            "GPUCraft targets GTX 1080 Ti (Pascal sm_61) and strictly requires CUDA Toolkit 12.x. "
            "Detected CUDA ${CUDAToolkit_VERSION}. CUDA 13.x drops sm_61 support and is rejected.")
    endif()

    find_package(JNI REQUIRED)

    # Static CUDA core (kernels + GPU memory/stream runtime) shared by JNI DLL and test harness
    add_library(gpucraft_cuda_core STATIC
        gpucraft_kernels.cu
        gpucraft_cuda_engine.h
        gpucraft_noise_math.cuh
    )
    target_include_directories(gpucraft_cuda_core PUBLIC ${CMAKE_CURRENT_SOURCE_DIR})
    target_link_libraries(gpucraft_cuda_core PUBLIC CUDA::cudart_static)
    target_compile_features(gpucraft_cuda_core PUBLIC cxx_std_17)
    set_target_properties(gpucraft_cuda_core PROPERTIES
        CUDA_ARCHITECTURES "61-real;61-virtual"
        CUDA_STANDARD 17
        CUDA_STANDARD_REQUIRED ON
        CUDA_SEPARABLE_COMPILATION OFF
    )
    # Disable FMA contraction, flush-to-zero, and approximate div/sqrt so FP64 matches Java IEEE-754 bit-for-bit
    target_compile_options(gpucraft_cuda_core PRIVATE
        $<$<COMPILE_LANGUAGE:CUDA>:-allow-unsupported-compiler;-D_ALLOW_COMPILER_AND_STL_VERSION_MISMATCH;--fmad=false;--ftz=false;--prec-div=true;--prec-sqrt=true>
        $<$<AND:$<COMPILE_LANGUAGE:CUDA>,$<CXX_COMPILER_ID:MSVC>>:-Xcompiler=/fp:precise>
    )

    # JNI shared library packaged into META-INF/native/windows-x86_64/gpucraft_cuda.dll
    add_library(gpucraft_cuda SHARED
        gpucraft_cuda.cpp
    )
    target_include_directories(gpucraft_cuda PRIVATE ${JNI_INCLUDE_DIRS})
    target_link_libraries(gpucraft_cuda PRIVATE
        gpucraft_cuda_core
        gpucraft_cpu_ref
        CUDA::cuda_driver
        CUDA::cudart_static
    )
    target_compile_features(gpucraft_cuda PRIVATE cxx_std_17)
    if(MSVC)
        target_compile_options(gpucraft_cuda PRIVATE /W4 /fp:precise)
    endif()
    set_target_properties(gpucraft_cuda PROPERTIES
        OUTPUT_NAME "gpucraft_cuda"
        WINDOWS_EXPORT_ALL_SYMBOLS ON
    )
endif()

# ---------------------------------------------------------------------------
# Standalone C++ Deterministic Equivalence & Microbenchmark Harness
# ---------------------------------------------------------------------------
if(GPUCRAFT_BUILD_TESTS)
    add_executable(gpucraft_equiv_test
        gpucraft_equiv_test.cpp
    )
    target_link_libraries(gpucraft_equiv_test PRIVATE gpucraft_cpu_ref)
    target_compile_features(gpucraft_equiv_test PRIVATE cxx_std_17)
    if(MSVC)
        target_compile_options(gpucraft_equiv_test PRIVATE /W4 /fp:precise)
    endif()
    if(GPUCRAFT_BUILD_CUDA)
        target_compile_definitions(gpucraft_equiv_test PRIVATE GPUCRAFT_HAS_CUDA=1)
        target_link_libraries(gpucraft_equiv_test PRIVATE gpucraft_cuda_core)
    else()
        target_compile_definitions(gpucraft_equiv_test PRIVATE GPUCRAFT_HAS_CUDA=0)
    endif()
endif()
