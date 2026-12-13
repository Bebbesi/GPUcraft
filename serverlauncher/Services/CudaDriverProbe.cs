using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Text;

namespace NeoForgeServerManager.Services;

public sealed record CudaDeviceInfo(bool Available, string Name, string ComputeCapability, string DriverVersion, string Error);
public sealed record CudaSmokeTestResult(bool Passed, int Elements, TimeSpan Elapsed, string Message);

/// <summary>Uses the installed NVIDIA driver directly. A successful smoke test proves CUDA execution only; it is not a Minecraft acceleration.</summary>
public static class CudaDriverProbe
{
    private static nint _library;
    private static readonly object Gate = new();
    private static CudaDeviceInfo? _cachedInfo;
    private static DateTime _cacheExpires;
    private const int ComputeCapabilityMajor = 75;
    private const int ComputeCapabilityMinor = 76;

    private static readonly string VectorAddPtx = ".version 6.4\n.target sm_52\n.address_size 64\n" +
        ".visible .entry sum_u32(.param .u64 p_a, .param .u64 p_b, .param .u64 p_c, .param .u32 p_n)\n" +
        "{\n.reg .pred %p<2>;\n.reg .b32 %r<6>;\n.reg .b64 %rd<8>;\n" +
        "ld.param.u64 %rd1, [p_a];\nld.param.u64 %rd2, [p_b];\nld.param.u64 %rd3, [p_c];\nld.param.u32 %r5, [p_n];\n" +
        "mov.u32 %r1, %ctaid.x;\nmov.u32 %r2, %ntid.x;\nmov.u32 %r3, %tid.x;\nmad.lo.u32 %r4, %r1, %r2, %r3;\n" +
        "setp.ge.u32 %p1, %r4, %r5;\n@%p1 bra DONE;\n" +
        "mul.wide.u32 %rd4, %r4, 4;\nadd.s64 %rd5, %rd1, %rd4;\nadd.s64 %rd6, %rd2, %rd4;\nadd.s64 %rd7, %rd3, %rd4;\n" +
        "ld.global.u32 %r1, [%rd5];\nld.global.u32 %r2, [%rd6];\nadd.u32 %r3, %r1, %r2;\nst.global.u32 [%rd7], %r3;\n" +
        "DONE: ret;\n}\n";

    public static CudaDeviceInfo Inspect(bool refresh = false)
    {
        lock (Gate)
        {
            if (!refresh && _cachedInfo is not null && DateTime.UtcNow < _cacheExpires) return _cachedInfo;
            _cachedInfo = InspectInternal();
            _cacheExpires = DateTime.UtcNow.AddSeconds(15);
            return _cachedInfo;
        }
    }

    private static CudaDeviceInfo InspectInternal()
    {
        lock (Gate)
        {
            try
            {
                EnsureLibrary();
                if (Get<CuInit>("cuInit")(0) != 0) return Missing("NVIDIA driver did not initialize CUDA.");
                if (Get<CuDeviceGetCount>("cuDeviceGetCount")(out var count) != 0 || count == 0) return Missing("No CUDA-capable device was found.");
                if (Get<CuDeviceGet>("cuDeviceGet")(out var device, 0) != 0) return Missing("Could not query the CUDA device.");
                var nameBytes = new byte[256];
                var nameResult = Get<CuDeviceGetName>("cuDeviceGetName")(nameBytes, nameBytes.Length, device);
                var end = Array.IndexOf(nameBytes, (byte)0);
                var name = nameResult == 0 ? Encoding.ASCII.GetString(nameBytes, 0, end >= 0 ? end : nameBytes.Length).Trim() : "NVIDIA GPU";
                var major = 0;
                var minor = 0;
                Get<CuDeviceGetAttribute>("cuDeviceGetAttribute")(out major, ComputeCapabilityMajor, device);
                Get<CuDeviceGetAttribute>("cuDeviceGetAttribute")(out minor, ComputeCapabilityMinor, device);
                var version = 0;
                Get<CuDriverGetVersion>("cuDriverGetVersion")(out version);
                var driverText = version <= 0 ? "Unknown" : $"{version / 1000}.{(version % 1000) / 10}";
                return new CudaDeviceInfo(true, name, $"{major}.{minor}", driverText, "");
            }
            catch (Exception ex) { return Missing(ex.Message); }
        }
    }

    public static CudaSmokeTestResult RunVectorAddSmokeTest()
    {
        var info = Inspect(refresh: true);
        if (!info.Available) return new(false, 0, TimeSpan.Zero, info.Error);
        lock (Gate)
        {
            nint context = 0;
            nint module = 0;
            ulong deviceA = 0, deviceB = 0, deviceC = 0;
            nint hostA = 0, hostB = 0, hostC = 0;
            var started = Stopwatch.StartNew();
            try
            {
                Check(Get<CuDeviceGet>("cuDeviceGet")(out var device, 0), "select device");
                Check(Get<CuCtxCreate>("cuCtxCreate_v2")(out context, 0, device), "create CUDA context");
                var ptx = Encoding.ASCII.GetBytes(VectorAddPtx + "\0");
                var pinnedPtx = GCHandle.Alloc(ptx, GCHandleType.Pinned);
                try { Check(Get<CuModuleLoadData>("cuModuleLoadData")(out module, pinnedPtx.AddrOfPinnedObject()), "load CUDA kernel"); }
                finally { pinnedPtx.Free(); }
                Check(Get<CuModuleGetFunction>("cuModuleGetFunction")(out var function, module, "sum_u32"), "find CUDA kernel");

                const int count = 4096;
                const int bytes = count * sizeof(uint);
                var a = new uint[count];
                var b = new uint[count];
                var output = new uint[count];
                for (var i = 0; i < count; i++) { a[i] = (uint)i; b[i] = (uint)(2 * i + 1); }
                hostA = Marshal.AllocHGlobal(bytes); hostB = Marshal.AllocHGlobal(bytes); hostC = Marshal.AllocHGlobal(bytes);
                Marshal.Copy(MemoryMarshal.AsBytes(a.AsSpan()).ToArray(), 0, hostA, bytes);
                Marshal.Copy(MemoryMarshal.AsBytes(b.AsSpan()).ToArray(), 0, hostB, bytes);
                Check(Get<CuMemAlloc>("cuMemAlloc_v2")(out deviceA, new UIntPtr(bytes)), "allocate CUDA memory");
                Check(Get<CuMemAlloc>("cuMemAlloc_v2")(out deviceB, new UIntPtr(bytes)), "allocate CUDA memory");
                Check(Get<CuMemAlloc>("cuMemAlloc_v2")(out deviceC, new UIntPtr(bytes)), "allocate CUDA memory");
                Check(Get<CuMemcpyHtoD>("cuMemcpyHtoD_v2")(deviceA, hostA, new UIntPtr(bytes)), "copy input to GPU");
                Check(Get<CuMemcpyHtoD>("cuMemcpyHtoD_v2")(deviceB, hostB, new UIntPtr(bytes)), "copy input to GPU");

                var argA = Marshal.AllocHGlobal(sizeof(long));
                var argB = Marshal.AllocHGlobal(sizeof(long));
                var argC = Marshal.AllocHGlobal(sizeof(long));
                var argN = Marshal.AllocHGlobal(sizeof(int));
                var parameters = Marshal.AllocHGlobal(IntPtr.Size * 4);
                try
                {
                    Marshal.WriteInt64(argA, unchecked((long)deviceA));
                    Marshal.WriteInt64(argB, unchecked((long)deviceB));
                    Marshal.WriteInt64(argC, unchecked((long)deviceC));
                    Marshal.WriteInt32(argN, count);
                    Marshal.WriteIntPtr(parameters, 0 * IntPtr.Size, argA);
                    Marshal.WriteIntPtr(parameters, 1 * IntPtr.Size, argB);
                    Marshal.WriteIntPtr(parameters, 2 * IntPtr.Size, argC);
                    Marshal.WriteIntPtr(parameters, 3 * IntPtr.Size, argN);
                    Check(Get<CuLaunchKernel>("cuLaunchKernel")(function, 16, 1, 1, 256, 1, 1, 0, 0, parameters, 0), "launch CUDA kernel");
                    Check(Get<CuCtxSynchronize>("cuCtxSynchronize")(), "wait for CUDA kernel");
                }
                finally
                {
                    Marshal.FreeHGlobal(parameters); Marshal.FreeHGlobal(argN); Marshal.FreeHGlobal(argC); Marshal.FreeHGlobal(argB); Marshal.FreeHGlobal(argA);
                }
                Check(Get<CuMemcpyDtoH>("cuMemcpyDtoH_v2")(hostC, deviceC, new UIntPtr(bytes)), "copy result from GPU");
                // Marshal.Copy does not have a byte[]-to-uint[] overload; copy through a byte buffer.
                var resultBytes = new byte[bytes];
                Marshal.Copy(hostC, resultBytes, 0, bytes);
                Buffer.BlockCopy(resultBytes, 0, output, 0, bytes);
                for (var i = 0; i < count; i++)
                    if (output[i] != a[i] + b[i]) throw new InvalidOperationException($"CUDA output mismatch at element {i}.");
                started.Stop();
                return new(true, count, started.Elapsed, "CUDA kernel ran on the NVIDIA GPU and all results matched.");
            }
            catch (Exception ex)
            {
                started.Stop();
                return new(false, 0, started.Elapsed, ex.Message);
            }
            finally
            {
                if (deviceC != 0) Try(() => Get<CuMemFree>("cuMemFree_v2")(deviceC));
                if (deviceB != 0) Try(() => Get<CuMemFree>("cuMemFree_v2")(deviceB));
                if (deviceA != 0) Try(() => Get<CuMemFree>("cuMemFree_v2")(deviceA));
                if (module != 0) Try(() => Get<CuModuleUnload>("cuModuleUnload")(module));
                if (context != 0) Try(() => Get<CuCtxDestroy>("cuCtxDestroy_v2")(context));
                if (hostC != 0) Marshal.FreeHGlobal(hostC);
                if (hostB != 0) Marshal.FreeHGlobal(hostB);
                if (hostA != 0) Marshal.FreeHGlobal(hostA);
            }
        }
    }

    private static void EnsureLibrary()
    {
        if (_library != 0) return;
        if (!NativeLibrary.TryLoad("nvcuda.dll", out _library)) throw new DllNotFoundException("NVIDIA CUDA driver library nvcuda.dll was not found.");
    }

    private static T Get<T>(string name) where T : Delegate
    {
        EnsureLibrary();
        return Marshal.GetDelegateForFunctionPointer<T>(NativeLibrary.GetExport(_library, name));
    }

    private static CudaDeviceInfo Missing(string reason) => new(false, "No CUDA device", "Unavailable", "Unavailable", reason);
    private static void Check(int result, string operation) { if (result != 0) throw new InvalidOperationException($"CUDA could not {operation} (driver error {result})."); }
    private static void Try(Func<int> action) { try { action(); } catch { } }

    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuInit(uint flags);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuDeviceGetCount(out int count);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuDeviceGet(out int device, int ordinal);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuDeviceGetName([Out] byte[] name, int length, int device);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuDeviceGetAttribute(out int value, int attribute, int device);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuDriverGetVersion(out int version);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuCtxCreate(out nint context, uint flags, int device);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuCtxDestroy(nint context);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuCtxSynchronize();
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuModuleLoadData(out nint module, nint image);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuModuleUnload(nint module);
    [UnmanagedFunctionPointer(CallingConvention.Winapi, CharSet = CharSet.Ansi)] private delegate int CuModuleGetFunction(out nint function, nint module, [MarshalAs(UnmanagedType.LPStr)] string name);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuMemAlloc(out ulong pointer, UIntPtr bytes);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuMemFree(ulong pointer);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuMemcpyHtoD(ulong destination, nint source, UIntPtr bytes);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuMemcpyDtoH(nint destination, ulong source, UIntPtr bytes);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int CuLaunchKernel(nint function, uint gridX, uint gridY, uint gridZ, uint blockX, uint blockY, uint blockZ, uint sharedMemory, nint stream, nint kernelParameters, nint extra);
}
