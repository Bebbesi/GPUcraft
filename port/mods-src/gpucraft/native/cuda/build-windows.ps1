$ErrorActionPreference = "Stop"

if (-not $env:JAVA_HOME) {
    throw "JAVA_HOME must point to a JDK 25 installation."
}
if (-not $env:CUDA_PATH) {
    throw "CUDA_PATH must point to a CUDA Toolkit 12.x installation (Pascal-compatible)."
}

$moduleRoot = Split-Path -Parent $PSScriptRoot
$buildDir = Join-Path $moduleRoot "build/cuda"
$resourceDir = Join-Path $moduleRoot "src/main/resources/META-INF/native/windows-x86_64"

cmake -S $PSScriptRoot -B $buildDir -A x64 "-DCUDAToolkit_ROOT=$env:CUDA_PATH" "-DJAVA_HOME=$env:JAVA_HOME"
cmake --build $buildDir --config Release

New-Item -ItemType Directory -Force -Path $resourceDir | Out-Null
$dll = Join-Path $buildDir "Release/gpucraft_cuda.dll"
if (-not (Test-Path $dll)) {
    throw "Expected native library not found: $dll"
}
Copy-Item -Force $dll (Join-Path $resourceDir "gpucraft_cuda.dll")
Write-Host "Packaged GPUCraft CUDA bridge in $resourceDir"
