param(
    [switch]$CpuOnly,
    [switch]$RunTests,
    [string]$Configuration = "Release"
)

$ErrorActionPreference = "Stop"

function Resolve-VsPaths {
    $vswhere = Join-Path ${env:ProgramFiles(x86)} "Microsoft Visual Studio\Installer\vswhere.exe"
    $vsPath = $null
    if (Test-Path $vswhere) {
        $vsPath = & $vswhere -latest -products * -requires Microsoft.Component.MSBuild -property installationPath 2>$null | Select-Object -First 1
    }
    if (-not $vsPath) {
        $candidates = @(
            "C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools",
            "C:\Program Files\Microsoft Visual Studio\2022\Community",
            "C:\Program Files\Microsoft Visual Studio\2022\Professional",
            "C:\Program Files\Microsoft Visual Studio\2022\Enterprise"
        )
        $vsPath = $candidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    }
    return $vsPath
}

function Resolve-CMakePath([string]$vsPath) {
    $cmd = Get-Command cmake -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    if ($vsPath) {
        $vsCmake = Join-Path $vsPath "Common7\IDE\CommonExtensions\Microsoft\CMake\CMake\bin\cmake.exe"
        if (Test-Path $vsCmake) { return $vsCmake }
    }
    $fallback = "C:\Program Files\CMake\bin\cmake.exe"
    if (Test-Path $fallback) { return $fallback }
    throw "cmake.exe not found in PATH or Visual Studio 2022 Build Tools."
}

function Resolve-NinjaPath([string]$vsPath) {
    $cmd = Get-Command ninja -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    if ($vsPath) {
        $vsNinja = Join-Path $vsPath "Common7\IDE\CommonExtensions\Microsoft\CMake\Ninja\ninja.exe"
        if (Test-Path $vsNinja) { return $vsNinja }
    }
    return $null
}

function Import-VsDevEnvironment([string]$vsPath) {
    if (-not $vsPath) { return }
    $vcvars = Join-Path $vsPath "VC\Auxiliary\Build\vcvars64.bat"
    if (-not (Test-Path $vcvars)) { return }
    $envDump = & cmd.exe /c "`"$vcvars`" >nul && set" 2>$null
    foreach ($line in $envDump) {
        if ($line -match "^([^=]+)=(.*)$") {
            [System.Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], "Process")
        }
    }
}

function Resolve-JavaHome {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "include\jni.h"))) {
        return $env:JAVA_HOME
    }

    $searchRoots = @(
        "C:\Program Files\Eclipse Adoptium\jdk-25*",
        "C:\Program Files\Java\jdk-25*",
        "C:\Program Files\Microsoft\jdk-25*",
        (Join-Path $env:USERPROFILE ".jdks\*25*")
    )
    foreach ($pattern in $searchRoots) {
        $matches = Get-ChildItem -Path $pattern -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending
        foreach ($dir in $matches) {
            if ((Test-Path (Join-Path $dir.FullName "include\jni.h")) -and (Test-Path (Join-Path $dir.FullName "bin\java.exe"))) {
                return $dir.FullName
            }
        }
    }
    throw "JDK 25 installation not found. Set JAVA_HOME to a valid JDK 25 directory containing include\jni.h."
}

function Resolve-Cuda12Path {
    $cudaRoot = $null
    if ($env:CUDA_PATH -and (Test-Path $env:CUDA_PATH)) {
        $cudaRoot = $env:CUDA_PATH
    } else {
        $cuda12Dirs = Get-ChildItem -Path "C:\Program Files\NVIDIA GPU Computing Toolkit\CUDA\v12.*" -Directory -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending
        if ($cuda12Dirs -and $cuda12Dirs.Count -gt 0) {
            $cudaRoot = $cuda12Dirs[0].FullName
        }
    }

    if (-not $cudaRoot) {
        throw "CUDA Toolkit 12.x not found. Install CUDA Toolkit 12.x (e.g. 12.6/12.8) and set CUDA_PATH. Do NOT use CUDA 13.x (drops GTX 1080 Ti sm_61 support)."
    }

    $nvcc = Join-Path $cudaRoot "bin\nvcc.exe"
    if (-not (Test-Path $nvcc)) {
        throw "nvcc.exe not found under CUDA_PATH '$cudaRoot'."
    }

    $nvccOutput = (& $nvcc --version 2>&1) -join "`n"
    if ($nvccOutput -match "release\s+(\d+)\.(\d+)") {
        $major = [int]$Matches[1]
        $minor = [int]$Matches[2]
        if ($major -ge 13 -or $major -lt 12) {
            throw "Unsupported CUDA Toolkit version $major.$minor at '$cudaRoot'. GPUCraft targets GTX 1080 Ti (Pascal sm_61) and strictly requires CUDA Toolkit 12.x (CUDA 13.x drops sm_61 support and is rejected)."
        }
        Write-Host "Using CUDA Toolkit $major.$minor at $cudaRoot"
    } else {
        throw "Failed to parse CUDA version from '$nvcc --version':`n$nvccOutput"
    }

    return $cudaRoot
}

$vsPath = Resolve-VsPaths
$cmakeExe = Resolve-CMakePath $vsPath
$ninjaExe = Resolve-NinjaPath $vsPath
Write-Host "Using CMake: $cmakeExe"

# $PSScriptRoot is port/mods-src/gpucraft/native/cuda -> moduleRoot is port/mods-src/gpucraft
$moduleRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$buildDir = Join-Path $moduleRoot "build\cuda"
$outConfigDir = (Join-Path $buildDir $Configuration) -replace '\\', '/'
$resourceDir = Join-Path $moduleRoot "src\main\resources\META-INF\native\windows-x86_64"

$useNinja = (-not $CpuOnly) -and ($null -ne $ninjaExe)
if ($useNinja) {
    Import-VsDevEnvironment $vsPath
    $ninjaCmake = $ninjaExe -replace '\\', '/'
    Write-Host "Using Ninja: $ninjaExe"
    $cmakeArgs = @(
        "-S", $PSScriptRoot,
        "-B", $buildDir,
        "-G", "Ninja",
        "-DCMAKE_MAKE_PROGRAM=$ninjaCmake",
        "-DCMAKE_BUILD_TYPE=$Configuration",
        "-DCMAKE_C_COMPILER=cl.exe",
        "-DCMAKE_CXX_COMPILER=cl.exe",
        "-DCMAKE_RUNTIME_OUTPUT_DIRECTORY=$outConfigDir",
        "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=$outConfigDir",
        "-DGPUCRAFT_BUILD_TESTS=ON"
    )
} else {
    $cmakeArgs = @(
        "-S", $PSScriptRoot,
        "-B", $buildDir,
        "-A", "x64",
        "-DGPUCRAFT_BUILD_TESTS=ON"
    )
}

if ($CpuOnly) {
    Write-Host "Configuring CPU-only reference & equivalence test build (GPUCRAFT_BUILD_CUDA=OFF)..."
    $cmakeArgs += "-DGPUCRAFT_BUILD_CUDA=OFF"
} else {
    $javaHome = Resolve-JavaHome
    $cudaRoot = Resolve-Cuda12Path
    $javaHomeCmake = $javaHome -replace '\\', '/'
    $cudaRootCmake = $cudaRoot -replace '\\', '/'
    $nvccExe = (Join-Path $cudaRoot "bin\nvcc.exe") -replace '\\', '/'
    Write-Host "Using JAVA_HOME: $javaHome"

    $env:CUDAFLAGS = "-allow-unsupported-compiler -D_ALLOW_COMPILER_AND_STL_VERSION_MISMATCH"
    $cmakeArgs += @(
        "-DGPUCRAFT_BUILD_CUDA=ON",
        "-DCUDAToolkit_ROOT=$cudaRootCmake",
        "-DCMAKE_CUDA_COMPILER=$nvccExe",
        "-DJAVA_HOME=$javaHomeCmake",
        "-DCMAKE_CUDA_ARCHITECTURES=61-real;61-virtual"
    )
}

& $cmakeExe @cmakeArgs
if ($LASTEXITCODE -ne 0) { throw "CMake configure failed with exit code $LASTEXITCODE" }

& $cmakeExe --build $buildDir --config $Configuration
if ($LASTEXITCODE -ne 0) { throw "CMake build failed with exit code $LASTEXITCODE" }

if (-not $CpuOnly) {
    New-Item -ItemType Directory -Force -Path $resourceDir | Out-Null
    $dll = Join-Path $buildDir "$Configuration\gpucraft_cuda.dll"
    if (-not (Test-Path $dll)) { throw "Expected native library not found: $dll" }
    Copy-Item -Force $dll (Join-Path $resourceDir "gpucraft_cuda.dll")
    Write-Host "Packaged GPUCraft CUDA C++ engine in $resourceDir"
}

if ($RunTests) {
    $testExe = Join-Path $buildDir "$Configuration\gpucraft_equiv_test.exe"
    if (-not (Test-Path $testExe)) { throw "Expected test executable not found: $testExe" }
    Write-Host "Running $testExe ..."
    & $testExe
    if ($LASTEXITCODE -ne 0) { throw "gpucraft_equiv_test failed with exit code $LASTEXITCODE" }
}
