using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Text;

namespace NeoForgeServerManager.Services;

public sealed record OpenClSmokeTestResult(bool Passed, int Elements, TimeSpan Elapsed, string DeviceName, string DriverVersion, string Message);

/// <summary>Runs a small vector-add kernel through the NVIDIA OpenCL ICD. This is diagnostic work, not Minecraft work.</summary>
public static class OpenClDriverProbe
{
    private const ulong DeviceTypeGpu = 1UL << 2;
    private const ulong MemReadOnly = 1UL << 2;
    private const ulong MemWriteOnly = 1UL << 1;
    private const uint DeviceNameInfo = 0x102B;
    private const uint DeviceVendorInfo = 0x102C;
    private const uint DeviceVendorIdInfo = 0x1001;
    private const uint DeviceDriverVersionInfo = 0x102D;
    private const uint ContextPlatform = 0x1084;
    private const string KernelSource = "__kernel void sum_u32(__global const uint* a, __global const uint* b, __global uint* c, uint n) { size_t i = get_global_id(0); if (i < n) c[i] = a[i] + b[i]; }";

    private static readonly object Gate = new();
    private static nint _library;

    public static OpenClSmokeTestResult RunVectorAddSmokeTest()
    {
        lock (Gate)
        {
            var stopwatch = Stopwatch.StartNew();
            nint context = 0, queue = 0, program = 0, kernel = 0;
            nint deviceA = 0, deviceB = 0, deviceC = 0;
            nint source = 0, sourceArray = 0, sourceLength = 0, contextProperties = 0;
            nint hostA = 0, hostB = 0, hostC = 0, globalSize = 0, localSize = 0;
            string deviceName = "NVIDIA GPU", driverVersion = "Unknown";
            try
            {
                EnsureLibrary();
                var (platform, device, foundName, foundDriver) = FindNvidiaGpu();
                deviceName = foundName;
                driverVersion = foundDriver;

                contextProperties = Marshal.AllocHGlobal(IntPtr.Size * 3);
                Marshal.WriteIntPtr(contextProperties, 0, new IntPtr(ContextPlatform));
                Marshal.WriteIntPtr(contextProperties, IntPtr.Size, platform);
                Marshal.WriteIntPtr(contextProperties, IntPtr.Size * 2, IntPtr.Zero);
                context = Get<ClCreateContext>("clCreateContext")(contextProperties, 1, new[] { device }, IntPtr.Zero, IntPtr.Zero, out var error);
                CheckCreate(context, error, "create an OpenCL context");
                queue = Get<ClCreateCommandQueue>("clCreateCommandQueue")(context, device, 0, out error);
                CheckCreate(queue, error, "create an OpenCL command queue");

                const int count = 4096;
                const int byteCount = count * sizeof(uint);
                var valuesA = new uint[count];
                var valuesB = new uint[count];
                var expected = new uint[count];
                for (var index = 0; index < count; index++)
                {
                    valuesA[index] = (uint)index;
                    valuesB[index] = (uint)(2 * index + 1);
                    expected[index] = valuesA[index] + valuesB[index];
                }

                deviceA = CreateBuffer(context, MemReadOnly, byteCount);
                deviceB = CreateBuffer(context, MemReadOnly, byteCount);
                deviceC = CreateBuffer(context, MemWriteOnly, byteCount);
                hostA = AllocateAndCopy(valuesA, byteCount);
                hostB = AllocateAndCopy(valuesB, byteCount);
                hostC = Marshal.AllocHGlobal(byteCount);
                Check(Get<ClEnqueueWriteBuffer>("clEnqueueWriteBuffer")(queue, deviceA, 1, 0, (nuint)byteCount, hostA, 0, IntPtr.Zero, IntPtr.Zero), "copy input data to the OpenCL GPU");
                Check(Get<ClEnqueueWriteBuffer>("clEnqueueWriteBuffer")(queue, deviceB, 1, 0, (nuint)byteCount, hostB, 0, IntPtr.Zero, IntPtr.Zero), "copy input data to the OpenCL GPU");

                source = Marshal.StringToHGlobalAnsi(KernelSource);
                sourceArray = Marshal.AllocHGlobal(IntPtr.Size);
                sourceLength = Marshal.AllocHGlobal(IntPtr.Size);
                Marshal.WriteIntPtr(sourceArray, source);
                Marshal.WriteIntPtr(sourceLength, new IntPtr(Encoding.ASCII.GetByteCount(KernelSource)));
                program = Get<ClCreateProgramWithSource>("clCreateProgramWithSource")(context, 1, sourceArray, sourceLength, out error);
                CheckCreate(program, error, "create the OpenCL diagnostic program");

                var devices = Marshal.AllocHGlobal(IntPtr.Size);
                var options = Marshal.StringToHGlobalAnsi("-cl-std=CL1.2");
                try
                {
                    Marshal.WriteIntPtr(devices, device);
                    Check(Get<ClBuildProgram>("clBuildProgram")(program, 1, devices, options, IntPtr.Zero, IntPtr.Zero), "compile the OpenCL diagnostic kernel");
                }
                finally
                {
                    Marshal.FreeHGlobal(options);
                    Marshal.FreeHGlobal(devices);
                }

                kernel = Get<ClCreateKernel>("clCreateKernel")(program, "sum_u32", out error);
                CheckCreate(kernel, error, "create the OpenCL diagnostic kernel");
                SetMemoryArgument(kernel, 0, deviceA);
                SetMemoryArgument(kernel, 1, deviceB);
                SetMemoryArgument(kernel, 2, deviceC);
                var countArgument = Marshal.AllocHGlobal(sizeof(uint));
                try
                {
                    Marshal.WriteInt32(countArgument, count);
                    Check(Get<ClSetKernelArg>("clSetKernelArg")(kernel, 3, sizeof(uint), countArgument), "set the OpenCL diagnostic kernel arguments");
                }
                finally { Marshal.FreeHGlobal(countArgument); }

                globalSize = Marshal.AllocHGlobal(IntPtr.Size);
                localSize = Marshal.AllocHGlobal(IntPtr.Size);
                Marshal.WriteIntPtr(globalSize, new IntPtr(count));
                Marshal.WriteIntPtr(localSize, new IntPtr(256));
                Check(Get<ClEnqueueNDRangeKernel>("clEnqueueNDRangeKernel")(queue, kernel, 1, IntPtr.Zero, globalSize, localSize, 0, IntPtr.Zero, IntPtr.Zero), "launch the OpenCL diagnostic kernel");
                Check(Get<ClEnqueueReadBuffer>("clEnqueueReadBuffer")(queue, deviceC, 1, 0, (nuint)byteCount, hostC, 0, IntPtr.Zero, IntPtr.Zero), "read the OpenCL GPU results");
                Check(Get<ClFinish>("clFinish")(queue), "wait for the OpenCL GPU kernel");

                var resultBytes = new byte[byteCount];
                var result = new uint[count];
                Marshal.Copy(hostC, resultBytes, 0, byteCount);
                Buffer.BlockCopy(resultBytes, 0, result, 0, byteCount);
                for (var index = 0; index < count; index++)
                    if (result[index] != expected[index]) throw new InvalidOperationException($"OpenCL output mismatch at element {index}.");

                stopwatch.Stop();
                return new(true, count, stopwatch.Elapsed, deviceName, driverVersion, "An OpenCL kernel ran on the NVIDIA GPU and all results matched.");
            }
            catch (Exception exception)
            {
                stopwatch.Stop();
                return new(false, 0, stopwatch.Elapsed, deviceName, driverVersion, exception.Message);
            }
            finally
            {
                if (queue != 0) Try(() => Get<ClReleaseCommandQueue>("clReleaseCommandQueue")(queue));
                if (kernel != 0) Try(() => Get<ClReleaseKernel>("clReleaseKernel")(kernel));
                if (program != 0) Try(() => Get<ClReleaseProgram>("clReleaseProgram")(program));
                if (deviceC != 0) Try(() => Get<ClReleaseMemObject>("clReleaseMemObject")(deviceC));
                if (deviceB != 0) Try(() => Get<ClReleaseMemObject>("clReleaseMemObject")(deviceB));
                if (deviceA != 0) Try(() => Get<ClReleaseMemObject>("clReleaseMemObject")(deviceA));
                if (context != 0) Try(() => Get<ClReleaseContext>("clReleaseContext")(context));
                foreach (var pointer in new[] { localSize, globalSize, hostC, hostB, hostA, contextProperties, sourceLength, sourceArray, source })
                    if (pointer != 0) Marshal.FreeHGlobal(pointer);
            }
        }
    }

    private static (nint Platform, nint Device, string Name, string Driver) FindNvidiaGpu()
    {
        var getPlatforms = Get<ClGetPlatformIDs>("clGetPlatformIDs");
        Check(getPlatforms(0, null, out var platformCount), "query OpenCL platforms");
        if (platformCount == 0) throw new InvalidOperationException("No OpenCL platform is installed. Install the NVIDIA graphics driver with its OpenCL component.");
        var platforms = new nint[platformCount];
        Check(getPlatforms(platformCount, platforms, out _), "read OpenCL platforms");

        var getDevices = Get<ClGetDeviceIDs>("clGetDeviceIDs");
        foreach (var platform in platforms)
        {
            var result = getDevices(platform, DeviceTypeGpu, 0, null, out var deviceCount);
            if (result == -1 || deviceCount == 0) continue;
            Check(result, "query OpenCL GPU devices");
            var devices = new nint[deviceCount];
            Check(getDevices(platform, DeviceTypeGpu, deviceCount, devices, out _), "read OpenCL GPU devices");
            foreach (var device in devices)
            {
                var vendorId = GetDeviceUInt(device, DeviceVendorIdInfo);
                var vendor = GetDeviceString(device, DeviceVendorInfo);
                if (vendorId != 0x10DE && !vendor.Contains("NVIDIA", StringComparison.OrdinalIgnoreCase)) continue;
                return (platform, device, GetDeviceString(device, DeviceNameInfo), GetDeviceString(device, DeviceDriverVersionInfo));
            }
        }
        throw new InvalidOperationException("No NVIDIA GPU was exposed through OpenCL. Check that the NVIDIA driver and OpenCL component are installed.");
    }

    private static nint CreateBuffer(nint context, ulong flags, int byteCount)
    {
        var memory = Get<ClCreateBuffer>("clCreateBuffer")(context, flags, (nuint)byteCount, IntPtr.Zero, out var error);
        CheckCreate(memory, error, "allocate OpenCL GPU memory");
        return memory;
    }

    private static nint AllocateAndCopy(uint[] values, int byteCount)
    {
        var bytes = new byte[byteCount];
        Buffer.BlockCopy(values, 0, bytes, 0, byteCount);
        var pointer = Marshal.AllocHGlobal(byteCount);
        Marshal.Copy(bytes, 0, pointer, byteCount);
        return pointer;
    }

    private static void SetMemoryArgument(nint kernel, uint index, nint memory)
    {
        var argument = Marshal.AllocHGlobal(IntPtr.Size);
        try
        {
            Marshal.WriteIntPtr(argument, memory);
            Check(Get<ClSetKernelArg>("clSetKernelArg")(kernel, index, (nuint)IntPtr.Size, argument), "set an OpenCL memory argument");
        }
        finally { Marshal.FreeHGlobal(argument); }
    }

    private static uint GetDeviceUInt(nint device, uint name)
    {
        var value = Marshal.AllocHGlobal(sizeof(uint));
        try
        {
            Check(Get<ClGetDeviceInfo>("clGetDeviceInfo")(device, name, sizeof(uint), value, out _), "query an OpenCL GPU property");
            return unchecked((uint)Marshal.ReadInt32(value));
        }
        finally { Marshal.FreeHGlobal(value); }
    }

    private static string GetDeviceString(nint device, uint name)
    {
        var getInfo = Get<ClGetDeviceInfo>("clGetDeviceInfo");
        Check(getInfo(device, name, 0, IntPtr.Zero, out var size), "query an OpenCL GPU property size");
        if (size == 0 || size > 4096) return "Unknown";
        var value = Marshal.AllocHGlobal(checked((int)size));
        try
        {
            Check(getInfo(device, name, size, value, out _), "read an OpenCL GPU property");
            var bytes = new byte[(int)size];
            Marshal.Copy(value, bytes, 0, bytes.Length);
            var end = Array.IndexOf(bytes, (byte)0);
            return Encoding.UTF8.GetString(bytes, 0, end < 0 ? bytes.Length : end).Trim();
        }
        finally { Marshal.FreeHGlobal(value); }
    }

    private static void EnsureLibrary()
    {
        if (_library != 0) return;
        var systemLibrary = Path.Combine(Environment.SystemDirectory, "OpenCL.dll");
        if (!NativeLibrary.TryLoad(systemLibrary, out _library) && !NativeLibrary.TryLoad("OpenCL.dll", out _library))
            throw new DllNotFoundException("OpenCL.dll was not found. Install the NVIDIA graphics driver with its OpenCL component.");
    }

    private static T Get<T>(string name) where T : Delegate => Marshal.GetDelegateForFunctionPointer<T>(NativeLibrary.GetExport(_library, name));
    private static void Check(int result, string operation) { if (result != 0) throw new InvalidOperationException($"OpenCL could not {operation} (error {result})."); }
    private static void CheckCreate(nint handle, int error, string operation) { if (error != 0 || handle == 0) throw new InvalidOperationException($"OpenCL could not {operation} (error {error})."); }
    private static void Try(Func<int> action) { try { action(); } catch { } }

    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClGetPlatformIDs(uint count, [Out] nint[]? platforms, out uint found);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClGetDeviceIDs(nint platform, ulong type, uint count, [Out] nint[]? devices, out uint found);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClGetDeviceInfo(nint device, uint name, nuint valueSize, nint value, out nuint returnedSize);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate nint ClCreateContext(nint properties, uint count, nint[] devices, nint notify, nint userData, out int error);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate nint ClCreateCommandQueue(nint context, nint device, ulong properties, out int error);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate nint ClCreateBuffer(nint context, ulong flags, nuint size, nint hostPointer, out int error);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClEnqueueWriteBuffer(nint queue, nint buffer, uint blocking, nuint offset, nuint size, nint source, uint eventCount, nint events, nint newEvent);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate nint ClCreateProgramWithSource(nint context, uint count, nint strings, nint lengths, out int error);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClBuildProgram(nint program, uint deviceCount, nint devices, nint options, nint notify, nint userData);
    [UnmanagedFunctionPointer(CallingConvention.Winapi, CharSet = CharSet.Ansi)] private delegate nint ClCreateKernel(nint program, [MarshalAs(UnmanagedType.LPStr)] string name, out int error);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClSetKernelArg(nint kernel, uint index, nuint size, nint value);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClEnqueueNDRangeKernel(nint queue, nint kernel, uint dimensions, nint offset, nint globalSize, nint localSize, uint eventCount, nint events, nint newEvent);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClEnqueueReadBuffer(nint queue, nint buffer, uint blocking, nuint offset, nuint size, nint destination, uint eventCount, nint events, nint newEvent);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClFinish(nint queue);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClReleaseCommandQueue(nint queue);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClReleaseKernel(nint kernel);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClReleaseProgram(nint program);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClReleaseMemObject(nint memory);
    [UnmanagedFunctionPointer(CallingConvention.Winapi)] private delegate int ClReleaseContext(nint context);
}
