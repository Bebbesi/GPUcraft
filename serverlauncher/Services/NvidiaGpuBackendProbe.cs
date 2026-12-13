namespace NeoForgeServerManager.Services;

public sealed record GpuBackendProbeResult(bool Passed, string Backend, string DeviceName, TimeSpan Elapsed, string Message);

/// <summary>Prefers CUDA when WGAccel's NVRTC runtime is ready, then tests NVIDIA OpenCL as a driver-only fallback.</summary>
public static class NvidiaGpuBackendProbe
{
    public static (GpuBackendProbeResult Result, NvrtcInfo? Runtime) TestPreferredBackend()
    {
        var runtime = NvidiaToolkitDetector.Detect(refresh: true);
        var cudaFailure = runtime.SupportedForWgAccel ? "CUDA is not available." : "CUDA Toolkit NVRTC 12.x or 13.x was not found.";
        if (runtime.SupportedForWgAccel)
        {
            var device = CudaDriverProbe.Inspect(refresh: true);
            if (device.Available)
            {
                var nvrtc = NvidiaToolkitDetector.ValidateRuntime(runtime, device.ComputeCapability);
                if (nvrtc.Passed)
                {
                    var cuda = CudaDriverProbe.RunVectorAddSmokeTest();
                    if (cuda.Passed)
                        return (new GpuBackendProbeResult(true, "CUDA", device.Name, cuda.Elapsed, "CUDA NVRTC and a real NVIDIA GPU kernel passed."), runtime);
                    cudaFailure = $"CUDA kernel preflight failed: {cuda.Message}";
                }
                else cudaFailure = nvrtc.Message;
            }
            else cudaFailure = device.Error;
        }

        var openCl = OpenClDriverProbe.RunVectorAddSmokeTest();
        if (openCl.Passed)
        {
            var message = runtime.SupportedForWgAccel
                ? $"CUDA preflight did not pass ({cudaFailure}); NVIDIA OpenCL passed on {openCl.DeviceName}."
                : $"NVIDIA OpenCL passed on {openCl.DeviceName}; no CUDA Toolkit is needed for this backend.";
            return (new GpuBackendProbeResult(true, "OPENCL", openCl.DeviceName, openCl.Elapsed, message), runtime);
        }

        return (new GpuBackendProbeResult(false, "CPU", "No compatible NVIDIA GPU backend", openCl.Elapsed,
            $"CUDA preflight did not pass ({cudaFailure}). NVIDIA OpenCL preflight failed: {openCl.Message}"), runtime);
    }
}
