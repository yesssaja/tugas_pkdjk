using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;
using System.Runtime.InteropServices;
using System.Text;
using System.Threading;

namespace ZyncWinCam
{
    internal static class Program
    {
        private const uint COINIT_MULTITHREADED = 0x0;
        private const uint MF_VERSION_WIN8 = 0x00020070;
        private const uint MF_VERSION_WIN7 = 0x00010070;
        private const uint MFSTARTUP_FULL = 0;
        private const uint MF_SOURCE_READER_FIRST_VIDEO_STREAM = 0xFFFFFFFC;
        private const uint MF_SOURCE_READERF_ERROR = 0x00000001;
        private const uint MF_SOURCE_READERF_ENDOFSTREAM = 0x00000002;
        private const uint MF_SOURCE_READERF_CURRENTMEDIATYPECHANGED = 0x00000020;
        private const uint MF_SOURCE_READERF_STREAMTICK = 0x00000100;

        private static readonly Guid MF_DEVSOURCE_ATTRIBUTE_SOURCE_TYPE = new Guid("c60ac5fe-252a-478f-a0ef-bc8fa5f7cad3");
        private static readonly Guid MF_DEVSOURCE_ATTRIBUTE_SOURCE_TYPE_VIDCAP_GUID = new Guid("8ac3587a-4ae7-42d8-99e0-0a6013eef90f");
        private static readonly Guid MF_DEVSOURCE_ATTRIBUTE_FRIENDLY_NAME = new Guid("60d0e559-52f8-4fa2-bbce-acdb34a8ec01");

        private static readonly Guid MF_SOURCE_READER_ENABLE_VIDEO_PROCESSING = new Guid("fb394f3d-ccf1-42ee-bbb3-f9b845d5681d");
        private static readonly Guid MF_MT_MAJOR_TYPE = new Guid("48eba18e-f8c9-4687-bf11-0a74c9f96a8f");
        private static readonly Guid MF_MT_SUBTYPE = new Guid("f7e34c9a-42e8-4714-b74b-cb29d72c35e5");
        private static readonly Guid MF_MT_FRAME_SIZE = new Guid("1652c33d-d6b2-4012-b834-72030849a37d");
        private static readonly Guid MF_MT_DEFAULT_STRIDE = new Guid("644b4e48-1e02-4516-b0eb-f6be679537dd");

        private static readonly Guid MFMediaType_Video = new Guid("73646976-0000-0010-8000-00AA00389B71");
        private static readonly Guid MFVideoFormat_RGB32 = new Guid("00000016-0000-0010-8000-00AA00389B71");
        private static readonly Guid MFVideoFormat_RGB24 = new Guid("00000014-0000-0010-8000-00AA00389B71");
        private static readonly Guid IID_IMFMediaSource = new Guid("279a808d-aec7-40c8-9c6b-a6b492c78a66");

        private static volatile bool stopRequested = false;

        [DllImport("ole32.dll")]
        private static extern int CoInitializeEx(IntPtr pvReserved, uint dwCoInit);

        [DllImport("mfplat.dll")]
        private static extern int MFStartup(uint version, uint dwFlags);

        [DllImport("mfplat.dll")]
        private static extern int MFShutdown();

        [DllImport("mfplat.dll")]
        private static extern int MFCreateAttributes(out IMFAttributes ppMFAttributes, uint cInitialSize);

        [DllImport("mfplat.dll")]
        private static extern int MFCreateMediaType(out IMFMediaType ppMFType);

        [DllImport("mf.dll")]
        private static extern int MFEnumDeviceSources(IMFAttributes pAttributes, out IntPtr pppSourceActivate, out uint pcSourceActivate);

        [DllImport("mfreadwrite.dll")]
        private static extern int MFCreateSourceReaderFromMediaSource(IMFMediaSource pMediaSource, IMFAttributes pAttributes, out IMFSourceReader ppSourceReader);

        [ComImport, Guid("2cd2d921-c447-44a7-a13c-4adabfc247e3"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFAttributes
        {
            [PreserveSig] int GetItem(ref Guid guidKey, IntPtr pValue);
            [PreserveSig] int GetItemType(ref Guid guidKey, out int pType);
            [PreserveSig] int CompareItem(ref Guid guidKey, IntPtr Value, out bool pbResult);
            [PreserveSig] int Compare(IMFAttributes pTheirs, int MatchType, out bool pbResult);
            [PreserveSig] int GetUINT32(ref Guid guidKey, out uint punValue);
            [PreserveSig] int GetUINT64(ref Guid guidKey, out ulong punValue);
            [PreserveSig] int GetDouble(ref Guid guidKey, out double pfValue);
            [PreserveSig] int GetGUID(ref Guid guidKey, out Guid pguidValue);
            [PreserveSig] int GetStringLength(ref Guid guidKey, out uint pcchLength);
            [PreserveSig] int GetString(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pwszValue, uint cchBufSize, out uint pcchLength);
            [PreserveSig] int GetAllocatedString(ref Guid guidKey, out IntPtr ppwszValue, out uint pcchLength);
            [PreserveSig] int GetBlobSize(ref Guid guidKey, out uint pcbBlobSize);
            [PreserveSig] int GetBlob(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize, out uint pcbBlobSize);
            [PreserveSig] int GetAllocatedBlob(ref Guid guidKey, out IntPtr ppBuf, out uint pcbSize);
            [PreserveSig] int GetUnknown(ref Guid guidKey, ref Guid riid, out IntPtr ppv);
            [PreserveSig] int SetItem(ref Guid guidKey, IntPtr Value);
            [PreserveSig] int DeleteItem(ref Guid guidKey);
            [PreserveSig] int DeleteAllItems();
            [PreserveSig] int SetUINT32(ref Guid guidKey, uint unValue);
            [PreserveSig] int SetUINT64(ref Guid guidKey, ulong unValue);
            [PreserveSig] int SetDouble(ref Guid guidKey, double fValue);
            [PreserveSig] int SetGUID(ref Guid guidKey, ref Guid guidValue);
            [PreserveSig] int SetString(ref Guid guidKey, [MarshalAs(UnmanagedType.LPWStr)] string wszValue);
            [PreserveSig] int SetBlob(ref Guid guidKey, [MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize);
            [PreserveSig] int SetUnknown(ref Guid guidKey, [MarshalAs(UnmanagedType.IUnknown)] object pUnknown);
            [PreserveSig] int LockStore();
            [PreserveSig] int UnlockStore();
            [PreserveSig] int GetCount(out uint pcItems);
            [PreserveSig] int GetItemByIndex(uint unIndex, out Guid pguidKey, IntPtr pValue);
            [PreserveSig] int CopyAllItems(IMFAttributes pDest);
        }

        [ComImport, Guid("7FEE9E9A-4A89-47a6-899C-B6A53A70FB67"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFActivate
        {
            [PreserveSig] int GetItem(ref Guid guidKey, IntPtr pValue);
            [PreserveSig] int GetItemType(ref Guid guidKey, out int pType);
            [PreserveSig] int CompareItem(ref Guid guidKey, IntPtr Value, out bool pbResult);
            [PreserveSig] int Compare(IMFAttributes pTheirs, int MatchType, out bool pbResult);
            [PreserveSig] int GetUINT32(ref Guid guidKey, out uint punValue);
            [PreserveSig] int GetUINT64(ref Guid guidKey, out ulong punValue);
            [PreserveSig] int GetDouble(ref Guid guidKey, out double pfValue);
            [PreserveSig] int GetGUID(ref Guid guidKey, out Guid pguidValue);
            [PreserveSig] int GetStringLength(ref Guid guidKey, out uint pcchLength);
            [PreserveSig] int GetString(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pwszValue, uint cchBufSize, out uint pcchLength);
            [PreserveSig] int GetAllocatedString(ref Guid guidKey, out IntPtr ppwszValue, out uint pcchLength);
            [PreserveSig] int GetBlobSize(ref Guid guidKey, out uint pcbBlobSize);
            [PreserveSig] int GetBlob(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize, out uint pcbBlobSize);
            [PreserveSig] int GetAllocatedBlob(ref Guid guidKey, out IntPtr ppBuf, out uint pcbSize);
            [PreserveSig] int GetUnknown(ref Guid guidKey, ref Guid riid, out IntPtr ppv);
            [PreserveSig] int SetItem(ref Guid guidKey, IntPtr Value);
            [PreserveSig] int DeleteItem(ref Guid guidKey);
            [PreserveSig] int DeleteAllItems();
            [PreserveSig] int SetUINT32(ref Guid guidKey, uint unValue);
            [PreserveSig] int SetUINT64(ref Guid guidKey, ulong unValue);
            [PreserveSig] int SetDouble(ref Guid guidKey, double fValue);
            [PreserveSig] int SetGUID(ref Guid guidKey, ref Guid guidValue);
            [PreserveSig] int SetString(ref Guid guidKey, [MarshalAs(UnmanagedType.LPWStr)] string wszValue);
            [PreserveSig] int SetBlob(ref Guid guidKey, [MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize);
            [PreserveSig] int SetUnknown(ref Guid guidKey, [MarshalAs(UnmanagedType.IUnknown)] object pUnknown);
            [PreserveSig] int LockStore();
            [PreserveSig] int UnlockStore();
            [PreserveSig] int GetCount(out uint pcItems);
            [PreserveSig] int GetItemByIndex(uint unIndex, out Guid pguidKey, IntPtr pValue);
            [PreserveSig] int CopyAllItems(IMFAttributes pDest);

            [PreserveSig] int ActivateObject(ref Guid riid, [MarshalAs(UnmanagedType.Interface)] out object ppv);
            [PreserveSig] int ShutdownObject();
            [PreserveSig] int DetachObject();
        }

        [ComImport, Guid("44ae0fa8-ea31-4109-8d2e-4cae4997c555"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFMediaType
        {
            [PreserveSig] int GetItem(ref Guid guidKey, IntPtr pValue);
            [PreserveSig] int GetItemType(ref Guid guidKey, out int pType);
            [PreserveSig] int CompareItem(ref Guid guidKey, IntPtr Value, out bool pbResult);
            [PreserveSig] int Compare(IMFAttributes pTheirs, int MatchType, out bool pbResult);
            [PreserveSig] int GetUINT32(ref Guid guidKey, out uint punValue);
            [PreserveSig] int GetUINT64(ref Guid guidKey, out ulong punValue);
            [PreserveSig] int GetDouble(ref Guid guidKey, out double pfValue);
            [PreserveSig] int GetGUID(ref Guid guidKey, out Guid pguidValue);
            [PreserveSig] int GetStringLength(ref Guid guidKey, out uint pcchLength);
            [PreserveSig] int GetString(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pwszValue, uint cchBufSize, out uint pcchLength);
            [PreserveSig] int GetAllocatedString(ref Guid guidKey, out IntPtr ppwszValue, out uint pcchLength);
            [PreserveSig] int GetBlobSize(ref Guid guidKey, out uint pcbBlobSize);
            [PreserveSig] int GetBlob(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize, out uint pcbBlobSize);
            [PreserveSig] int GetAllocatedBlob(ref Guid guidKey, out IntPtr ppBuf, out uint pcbSize);
            [PreserveSig] int GetUnknown(ref Guid guidKey, ref Guid riid, out IntPtr ppv);
            [PreserveSig] int SetItem(ref Guid guidKey, IntPtr Value);
            [PreserveSig] int DeleteItem(ref Guid guidKey);
            [PreserveSig] int DeleteAllItems();
            [PreserveSig] int SetUINT32(ref Guid guidKey, uint unValue);
            [PreserveSig] int SetUINT64(ref Guid guidKey, ulong unValue);
            [PreserveSig] int SetDouble(ref Guid guidKey, double fValue);
            [PreserveSig] int SetGUID(ref Guid guidKey, ref Guid guidValue);
            [PreserveSig] int SetString(ref Guid guidKey, [MarshalAs(UnmanagedType.LPWStr)] string wszValue);
            [PreserveSig] int SetBlob(ref Guid guidKey, [MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize);
            [PreserveSig] int SetUnknown(ref Guid guidKey, [MarshalAs(UnmanagedType.IUnknown)] object pUnknown);
            [PreserveSig] int LockStore();
            [PreserveSig] int UnlockStore();
            [PreserveSig] int GetCount(out uint pcItems);
            [PreserveSig] int GetItemByIndex(uint unIndex, out Guid pguidKey, IntPtr pValue);
            [PreserveSig] int CopyAllItems(IMFAttributes pDest);

            [PreserveSig] int GetMajorType(out Guid pguidMajorType);
            [PreserveSig] int IsCompressedFormat(out bool pfCompressed);
            [PreserveSig] int IsEqual(IMFMediaType pIMediaType, out uint pdwFlags);
            [PreserveSig] int GetRepresentation(Guid guidRepresentation, out IntPtr ppvRepresentation);
            [PreserveSig] int FreeRepresentation(Guid guidRepresentation, IntPtr pvRepresentation);
        }

        [ComImport, Guid("279a808d-aec7-40c8-9c6b-a6b492c78a66"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFMediaSource
        {
        }

        [ComImport, Guid("70ae66f2-c809-4e4f-8915-bdcb406b7993"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFSourceReader
        {
            [PreserveSig] int GetStreamSelection(uint dwStreamIndex, out bool pfSelected);
            [PreserveSig] int SetStreamSelection(uint dwStreamIndex, bool fSelected);
            [PreserveSig] int GetNativeMediaType(uint dwStreamIndex, uint dwMediaTypeIndex, out IMFMediaType ppMediaType);
            [PreserveSig] int GetCurrentMediaType(uint dwStreamIndex, out IMFMediaType ppMediaType);
            [PreserveSig] int SetCurrentMediaType(uint dwStreamIndex, IntPtr pdwReserved, IMFMediaType pMediaType);
            [PreserveSig] int SetCurrentPosition(ref Guid guidTimeFormat, IntPtr varPosition);
            [PreserveSig] int ReadSample(uint dwStreamIndex, uint dwControlFlags, out uint pdwActualStreamIndex, out uint pdwStreamFlags, out long pllTimestamp, out IMFSample ppSample);
            [PreserveSig] int Flush(uint dwStreamIndex);
            [PreserveSig] int GetServiceForStream(uint dwStreamIndex, ref Guid guidService, ref Guid riid, out IntPtr ppvObject);
            [PreserveSig] int GetPresentationAttribute(uint dwStreamIndex, ref Guid guidAttribute, IntPtr pvarAttribute);
        }

        [ComImport, Guid("c40a00f2-b93a-4d80-ae8c-5a1c634f58e4"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFSample
        {
            [PreserveSig] int GetItem(ref Guid guidKey, IntPtr pValue);
            [PreserveSig] int GetItemType(ref Guid guidKey, out int pType);
            [PreserveSig] int CompareItem(ref Guid guidKey, IntPtr Value, out bool pbResult);
            [PreserveSig] int Compare(IMFAttributes pTheirs, int MatchType, out bool pbResult);
            [PreserveSig] int GetUINT32(ref Guid guidKey, out uint punValue);
            [PreserveSig] int GetUINT64(ref Guid guidKey, out ulong punValue);
            [PreserveSig] int GetDouble(ref Guid guidKey, out double pfValue);
            [PreserveSig] int GetGUID(ref Guid guidKey, out Guid pguidValue);
            [PreserveSig] int GetStringLength(ref Guid guidKey, out uint pcchLength);
            [PreserveSig] int GetString(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPWStr)] StringBuilder pwszValue, uint cchBufSize, out uint pcchLength);
            [PreserveSig] int GetAllocatedString(ref Guid guidKey, out IntPtr ppwszValue, out uint pcchLength);
            [PreserveSig] int GetBlobSize(ref Guid guidKey, out uint pcbBlobSize);
            [PreserveSig] int GetBlob(ref Guid guidKey, [Out, MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize, out uint pcbBlobSize);
            [PreserveSig] int GetAllocatedBlob(ref Guid guidKey, out IntPtr ppBuf, out uint pcbSize);
            [PreserveSig] int GetUnknown(ref Guid guidKey, ref Guid riid, out IntPtr ppv);
            [PreserveSig] int SetItem(ref Guid guidKey, IntPtr Value);
            [PreserveSig] int DeleteItem(ref Guid guidKey);
            [PreserveSig] int DeleteAllItems();
            [PreserveSig] int SetUINT32(ref Guid guidKey, uint unValue);
            [PreserveSig] int SetUINT64(ref Guid guidKey, ulong unValue);
            [PreserveSig] int SetDouble(ref Guid guidKey, double fValue);
            [PreserveSig] int SetGUID(ref Guid guidKey, ref Guid guidValue);
            [PreserveSig] int SetString(ref Guid guidKey, [MarshalAs(UnmanagedType.LPWStr)] string wszValue);
            [PreserveSig] int SetBlob(ref Guid guidKey, [MarshalAs(UnmanagedType.LPArray)] byte[] pBuf, uint cbBufSize);
            [PreserveSig] int SetUnknown(ref Guid guidKey, [MarshalAs(UnmanagedType.IUnknown)] object pUnknown);
            [PreserveSig] int LockStore();
            [PreserveSig] int UnlockStore();
            [PreserveSig] int GetCount(out uint pcItems);
            [PreserveSig] int GetItemByIndex(uint unIndex, out Guid pguidKey, IntPtr pValue);
            [PreserveSig] int CopyAllItems(IMFAttributes pDest);

            [PreserveSig] int GetSampleFlags(out uint pdwSampleFlags);
            [PreserveSig] int SetSampleFlags(uint dwSampleFlags);
            [PreserveSig] int GetSampleTime(out long phnsSampleTime);
            [PreserveSig] int SetSampleTime(long hnsSampleTime);
            [PreserveSig] int GetSampleDuration(out long phnsSampleDuration);
            [PreserveSig] int SetSampleDuration(long hnsSampleDuration);
            [PreserveSig] int GetBufferCount(out uint pdwBufferCount);
            [PreserveSig] int GetBufferByIndex(uint dwIndex, out IMFMediaBuffer ppBuffer);
            [PreserveSig] int ConvertToContiguousBuffer(out IMFMediaBuffer ppBuffer);
            [PreserveSig] int AddBuffer(IMFMediaBuffer pBuffer);
            [PreserveSig] int RemoveBufferByIndex(uint dwIndex);
            [PreserveSig] int RemoveAllBuffers();
            [PreserveSig] int GetTotalLength(out uint pcbTotalLength);
            [PreserveSig] int CopyToBuffer(IMFMediaBuffer pBuffer);
        }

        [ComImport, Guid("045FA593-8799-42b8-BC8D-8968C6453507"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
        private interface IMFMediaBuffer
        {
            [PreserveSig] int Lock(out IntPtr ppbBuffer, out uint pcbMaxLength, out uint pcbCurrentLength);
            [PreserveSig] int Unlock();
            [PreserveSig] int GetCurrentLength(out uint pcbCurrentLength);
            [PreserveSig] int SetCurrentLength(uint cbCurrentLength);
            [PreserveSig] int GetMaxLength(out uint pcbMaxLength);
        }

        private sealed class CameraSession : IDisposable
        {
            public IMFActivate Activate;
            public IMFMediaSource MediaSource;
            public IMFSourceReader Reader;
            public string DeviceName;
            public int Width;
            public int Height;
            public int Stride;
            public bool IsRgb24;

            public void RefreshFormat()
            {
                IMFMediaType curType = null;
                try
                {
                    int hr = Reader.GetCurrentMediaType(MF_SOURCE_READER_FIRST_VIDEO_STREAM, out curType);
                    if (hr < 0 || curType == null) return;

                    Guid kFrameSize = MF_MT_FRAME_SIZE;
                    ulong packed;
                    if (curType.GetUINT64(ref kFrameSize, out packed) >= 0)
                    {
                        Width = (int)(packed >> 32);
                        Height = (int)(packed & 0xFFFFFFFF);
                    }

                    Guid kStride = MF_MT_DEFAULT_STRIDE;
                    uint uStride;
                    if (curType.GetUINT32(ref kStride, out uStride) >= 0)
                    {
                        Stride = unchecked((int)uStride);
                    }
                    else
                    {
                        Stride = IsRgb24 ? (((Width * 3) + 3) & ~3) : (Width * 4);
                    }
                }
                finally
                {
                    if (curType != null) Marshal.ReleaseComObject(curType);
                }
            }

            public void Dispose()
            {
                if (Reader != null)
                {
                    try { Marshal.ReleaseComObject(Reader); } catch { }
                    Reader = null;
                }
                if (Activate != null)
                {
                    try { Activate.ShutdownObject(); } catch { }
                    try { Marshal.ReleaseComObject(Activate); } catch { }
                    Activate = null;
                }
                if (MediaSource != null)
                {
                    try { Marshal.ReleaseComObject(MediaSource); } catch { }
                    MediaSource = null;
                }
            }
        }

        public static int Main(string[] args)
        {
            if (args.Length == 0)
            {
                Console.Error.WriteLine("Usage: WinCamHelper --once <outJpg> [--width 640] [--quality 85] | --stream [--width 320] [--fps 8] [--quality 65]");
                return 2;
            }

            bool onceMode = false;
            bool streamMode = false;
            string outPath = null;
            int targetWidth = 0;
            int targetFps = 8;
            long jpegQuality = 75;

            for (int i = 0; i < args.Length; i++)
            {
                string a = args[i];
                if (a == "--once" && i + 1 < args.Length)
                {
                    onceMode = true;
                    outPath = args[++i];
                }
                else if (a == "--stream")
                {
                    streamMode = true;
                }
                else if (a == "--width" && i + 1 < args.Length)
                {
                    int.TryParse(args[++i], out targetWidth);
                }
                else if (a == "--fps" && i + 1 < args.Length)
                {
                    int.TryParse(args[++i], out targetFps);
                }
                else if (a == "--quality" && i + 1 < args.Length)
                {
                    long.TryParse(args[++i], out jpegQuality);
                }
            }

            if (onceMode && targetWidth <= 0) targetWidth = 640;
            if (streamMode && targetWidth <= 0) targetWidth = 320;
            if (targetFps < 1) targetFps = 1;
            if (targetFps > 30) targetFps = 30;
            if (jpegQuality < 20) jpegQuality = 20;
            if (jpegQuality > 95) jpegQuality = 95;

            if (!onceMode && !streamMode)
            {
                Console.Error.WriteLine("Argumen mode harus --once atau --stream.");
                return 2;
            }

            CoInitializeEx(IntPtr.Zero, COINIT_MULTITHREADED);
            int mfHr = MFStartup(MF_VERSION_WIN8, MFSTARTUP_FULL);
            if (mfHr < 0)
            {
                mfHr = MFStartup(MF_VERSION_WIN7, MFSTARTUP_FULL);
            }
            if (mfHr < 0)
            {
                Console.Error.WriteLine("Gagal inisialisasi Windows Media Foundation (hr=0x" + mfHr.ToString("X8") + ").");
                return 2;
            }

            try
            {
                string openErr;
                using (CameraSession cam = OpenBestCamera(out openErr))
                {
                    if (cam == null)
                    {
                        Console.Error.WriteLine(openErr);
                        return openErr.StartsWith("NO_CAMERA:") ? 1 : 2;
                    }

                    Console.Error.WriteLine("DEVICE:" + cam.DeviceName);

                    if (onceMode)
                    {
                        return RunOnce(cam, outPath, targetWidth, jpegQuality);
                    }
                    else
                    {
                        return RunStream(cam, targetWidth, targetFps, jpegQuality);
                    }
                }
            }
            finally
            {
                try { MFShutdown(); } catch { }
            }
        }

        private static CameraSession OpenBestCamera(out string errorMessage)
        {
            errorMessage = "";
            IMFAttributes enumAttrs = null;
            IntPtr devicesPtr = IntPtr.Zero;
            uint count = 0;

            try
            {
                int hr = MFCreateAttributes(out enumAttrs, 1);
                if (hr < 0)
                {
                    errorMessage = "MFCreateAttributes gagal (hr=0x" + hr.ToString("X8") + ")";
                    return null;
                }

                Guid kSourceType = MF_DEVSOURCE_ATTRIBUTE_SOURCE_TYPE;
                Guid vVidCap = MF_DEVSOURCE_ATTRIBUTE_SOURCE_TYPE_VIDCAP_GUID;
                enumAttrs.SetGUID(ref kSourceType, ref vVidCap);

                hr = MFEnumDeviceSources(enumAttrs, out devicesPtr, out count);
                if (hr < 0)
                {
                    errorMessage = "MFEnumDeviceSources gagal (hr=0x" + hr.ToString("X8") + ")";
                    return null;
                }

                if (count == 0 || devicesPtr == IntPtr.Zero)
                {
                    errorMessage = "NO_CAMERA: Tidak ada perangkat kamera/webcam yang terdeteksi di Windows.";
                    return null;
                }

                List<KeyValuePair<IMFActivate, string>> candidates = new List<KeyValuePair<IMFActivate, string>>();
                for (int i = 0; i < count; i++)
                {
                    IntPtr pUnk = Marshal.ReadIntPtr(devicesPtr, i * IntPtr.Size);
                    if (pUnk == IntPtr.Zero) continue;
                    IMFActivate act = (IMFActivate)Marshal.GetObjectForIUnknown(pUnk);
                    Marshal.Release(pUnk);

                    string name = GetFriendlyName(act);
                    candidates.Add(new KeyValuePair<IMFActivate, string>(act, name));
                }

                // Utamakan kamera RGB biasa dibanding kamera IR/Depth
                candidates.Sort((a, b) => ScoreCameraName(a.Value).CompareTo(ScoreCameraName(b.Value)));

                string lastFail = "Kamera gagal dibuka.";
                CameraSession opened = null;

                for (int i = 0; i < candidates.Count; i++)
                {
                    IMFActivate act = candidates[i].Key;
                    string name = candidates[i].Value;

                    if (opened == null)
                    {
                        string tryErr;
                        opened = TryOpenCandidate(act, name, out tryErr);
                        if (opened != null)
                        {
                            // Sisa kandidat dirilis di bawah
                            continue;
                        }
                        lastFail = name + ": " + tryErr;
                    }

                    try { Marshal.ReleaseComObject(act); } catch { }
                }

                if (opened == null)
                {
                    errorMessage = "CAMERA_BUSY: " + lastFail;
                    return null;
                }

                return opened;
            }
            finally
            {
                if (devicesPtr != IntPtr.Zero) Marshal.FreeCoTaskMem(devicesPtr);
                if (enumAttrs != null) Marshal.ReleaseComObject(enumAttrs);
            }
        }

        private static int ScoreCameraName(string name)
        {
            string low = (name ?? "").ToLowerInvariant();
            if (low.Contains("infrared") || low.Contains("ir camera") || low.Contains("depth") || low.Contains("virtual"))
            {
                return 1;
            }
            return 0;
        }

        private static string GetFriendlyName(IMFActivate act)
        {
            try
            {
                Guid kName = MF_DEVSOURCE_ATTRIBUTE_FRIENDLY_NAME;
                uint len;
                if (act.GetStringLength(ref kName, out len) >= 0 && len > 0)
                {
                    StringBuilder sb = new StringBuilder((int)len + 2);
                    uint outLen;
                    if (act.GetString(ref kName, sb, len + 1, out outLen) >= 0)
                    {
                        return sb.ToString();
                    }
                }
            }
            catch { }
            return "Webcam";
        }

        private static CameraSession TryOpenCandidate(IMFActivate act, string name, out string err)
        {
            err = "";
            object obj = null;
            IMFMediaSource mediaSource = null;
            IMFAttributes readerAttrs = null;
            IMFSourceReader reader = null;

            try
            {
                Guid iidSource = IID_IMFMediaSource;
                int hr = act.ActivateObject(ref iidSource, out obj);
                if (hr < 0 || obj == null)
                {
                    err = "ActivateObject gagal (hr=0x" + hr.ToString("X8") + ")";
                    return null;
                }
                mediaSource = (IMFMediaSource)obj;

                hr = MFCreateAttributes(out readerAttrs, 1);
                if (hr >= 0 && readerAttrs != null)
                {
                    Guid kVidProc = MF_SOURCE_READER_ENABLE_VIDEO_PROCESSING;
                    readerAttrs.SetUINT32(ref kVidProc, 1);
                }

                hr = MFCreateSourceReaderFromMediaSource(mediaSource, readerAttrs, out reader);
                if (hr < 0 || reader == null)
                {
                    err = "MFCreateSourceReader gagal (hr=0x" + hr.ToString("X8") + ")";
                    try { act.ShutdownObject(); } catch { }
                    return null;
                }

                bool isRgb24 = false;
                if (!ConfigureOutputFormat(reader, MFVideoFormat_RGB32))
                {
                    if (!ConfigureOutputFormat(reader, MFVideoFormat_RGB24))
                    {
                        err = "Format RGB32/RGB24 tidak didukung kamera.";
                        Marshal.ReleaseComObject(reader);
                        try { act.ShutdownObject(); } catch { }
                        return null;
                    }
                    isRgb24 = true;
                }

                CameraSession session = new CameraSession
                {
                    Activate = act,
                    MediaSource = mediaSource,
                    Reader = reader,
                    DeviceName = name,
                    IsRgb24 = isRgb24
                };
                session.RefreshFormat();

                if (session.Width <= 0 || session.Height <= 0)
                {
                    err = "Resolusi kamera tidak valid.";
                    session.Dispose();
                    return null;
                }

                return session;
            }
            catch (Exception ex)
            {
                err = ex.Message;
                if (reader != null) try { Marshal.ReleaseComObject(reader); } catch { }
                if (mediaSource != null) try { Marshal.ReleaseComObject(mediaSource); } catch { }
                try { act.ShutdownObject(); } catch { }
                return null;
            }
            finally
            {
                if (readerAttrs != null) try { Marshal.ReleaseComObject(readerAttrs); } catch { }
            }
        }

        private static bool ConfigureOutputFormat(IMFSourceReader reader, Guid subtype)
        {
            IMFMediaType mediaType = null;
            try
            {
                int hr = MFCreateMediaType(out mediaType);
                if (hr < 0 || mediaType == null) return false;

                Guid kMajor = MF_MT_MAJOR_TYPE;
                Guid vVideo = MFMediaType_Video;
                mediaType.SetGUID(ref kMajor, ref vVideo);

                Guid kSub = MF_MT_SUBTYPE;
                Guid vSub = subtype;
                mediaType.SetGUID(ref kSub, ref vSub);

                hr = reader.SetCurrentMediaType(MF_SOURCE_READER_FIRST_VIDEO_STREAM, IntPtr.Zero, mediaType);
                return hr >= 0;
            }
            finally
            {
                if (mediaType != null) Marshal.ReleaseComObject(mediaType);
            }
        }

        private static int RunOnce(CameraSession cam, string outPath, int targetWidth, long quality)
        {
            Bitmap lastBmp = null;
            int validFrames = 0;
            int ticks = 0;
            DateTime firstValidAt = DateTime.MinValue;

            while (ticks < 45)
            {
                ticks++;
                bool eof;
                string readErr;
                Bitmap bmp = ReadFrameBitmap(cam, out eof, out readErr);
                if (bmp != null)
                {
                    if (lastBmp != null) lastBmp.Dispose();
                    lastBmp = bmp;
                    validFrames++;
                    if (firstValidAt == DateTime.MinValue) firstValidAt = DateTime.UtcNow;

                    if (validFrames >= 5 && (DateTime.UtcNow - firstValidAt).TotalMilliseconds >= 300)
                    {
                        break;
                    }
                }
                else if (eof)
                {
                    if (lastBmp == null) Console.Error.WriteLine(readErr);
                    break;
                }
                else if (readErr != null && readErr.Length > 0 && lastBmp == null && ticks > 15)
                {
                    Console.Error.WriteLine(readErr);
                    break;
                }
                Thread.Sleep(25);
            }

            if (lastBmp == null)
            {
                Console.Error.WriteLine("Gagal membaca frame dari kamera (mungkin sedang dipakai aplikasi lain atau diblokir privasi Windows).");
                return 2;
            }

            try
            {
                byte[] jpg = EncodeResizedJpeg(lastBmp, targetWidth, quality);
                string dir = Path.GetDirectoryName(outPath);
                if (!string.IsNullOrEmpty(dir)) Directory.CreateDirectory(dir);
                File.WriteAllBytes(outPath, jpg);
                return 0;
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine("Gagal menyimpan JPEG: " + ex.Message);
                return 2;
            }
            finally
            {
                lastBmp.Dispose();
            }
        }

        private static int RunStream(CameraSession cam, int targetWidth, int fps, long quality)
        {
            Thread stdinWatch = new Thread(() =>
            {
                try
                {
                    Stream stdin = Console.OpenStandardInput();
                    byte[] tmp = new byte[64];
                    while (stdin.Read(tmp, 0, tmp.Length) > 0) { }
                }
                catch { }
                stopRequested = true;
            });
            stdinWatch.IsBackground = true;
            stdinWatch.Start();

            Stream stdout = Console.OpenStandardOutput();
            int intervalMs = Math.Max(30, 1000 / fps);
            int emptyRetries = 0;

            while (!stopRequested)
            {
                long tickStart = Environment.TickCount;
                bool eof;
                string readErr;
                Bitmap bmp = ReadFrameBitmap(cam, out eof, out readErr);

                if (bmp != null)
                {
                    emptyRetries = 0;
                    try
                    {
                        byte[] jpg = EncodeResizedJpeg(bmp, targetWidth, quality);
                        byte[] lenBytes = new byte[4];
                        lenBytes[0] = (byte)((jpg.Length >> 24) & 0xFF);
                        lenBytes[1] = (byte)((jpg.Length >> 16) & 0xFF);
                        lenBytes[2] = (byte)((jpg.Length >> 8) & 0xFF);
                        lenBytes[3] = (byte)(jpg.Length & 0xFF);

                        stdout.Write(lenBytes, 0, 4);
                        stdout.Write(jpg, 0, jpg.Length);
                        stdout.Flush();
                    }
                    catch
                    {
                        bmp.Dispose();
                        break;
                    }
                    bmp.Dispose();
                }
                else
                {
                    emptyRetries++;
                    if (eof || emptyRetries > 60)
                    {
                        if (!string.IsNullOrEmpty(readErr)) Console.Error.WriteLine(readErr);
                        break;
                    }
                    Thread.Sleep(20);
                    continue;
                }

                long elapsed = unchecked((uint)Environment.TickCount - (uint)tickStart);
                int wait = intervalMs - (int)elapsed;
                if (wait > 5 && !stopRequested)
                {
                    Thread.Sleep(wait);
                }
            }

            return 0;
        }

        private static Bitmap ReadFrameBitmap(CameraSession cam, out bool isErrorOrEof, out string err)
        {
            isErrorOrEof = false;
            err = "";

            uint actualIdx;
            uint flags;
            long timestamp;
            IMFSample sample = null;
            IMFMediaBuffer buf = null;
            bool locked = false;

            try
            {
                int hr = cam.Reader.ReadSample(
                    MF_SOURCE_READER_FIRST_VIDEO_STREAM,
                    0,
                    out actualIdx,
                    out flags,
                    out timestamp,
                    out sample
                );

                if (hr < 0)
                {
                    isErrorOrEof = true;
                    err = "ReadSample gagal (hr=0x" + hr.ToString("X8") + ")";
                    return null;
                }

                if ((flags & MF_SOURCE_READERF_ERROR) != 0 || (flags & MF_SOURCE_READERF_ENDOFSTREAM) != 0)
                {
                    isErrorOrEof = true;
                    err = "Stream kamera berakhir atau mengalami error.";
                    return null;
                }

                if ((flags & MF_SOURCE_READERF_CURRENTMEDIATYPECHANGED) != 0)
                {
                    cam.RefreshFormat();
                }

                if ((flags & MF_SOURCE_READERF_STREAMTICK) != 0 || sample == null)
                {
                    return null;
                }

                hr = sample.ConvertToContiguousBuffer(out buf);
                if (hr < 0 || buf == null) return null;

                IntPtr dataPtr;
                uint maxLen;
                uint curLen;
                hr = buf.Lock(out dataPtr, out maxLen, out curLen);
                if (hr < 0 || dataPtr == IntPtr.Zero) return null;
                locked = true;

                int w = cam.Width;
                int h = cam.Height;
                int stride = cam.Stride;
                int absStride = Math.Abs(stride);
                int bytesPerPixel = cam.IsRgb24 ? 3 : 4;
                int rowBytes = w * bytesPerPixel;

                if (w <= 0 || h <= 0 || absStride < rowBytes || curLen < (uint)(h * absStride))
                {
                    return null;
                }

                PixelFormat pf = cam.IsRgb24 ? PixelFormat.Format24bppRgb : PixelFormat.Format32bppRgb;
                Bitmap bmp = new Bitmap(w, h, pf);
                BitmapData bd = bmp.LockBits(new Rectangle(0, 0, w, h), ImageLockMode.WriteOnly, pf);
                try
                {
                    byte[] rowBuf = new byte[rowBytes];
                    for (int y = 0; y < h; y++)
                    {
                        int srcY = stride < 0 ? (h - 1 - y) : y;
                        IntPtr srcRowPtr = IntPtr.Add(dataPtr, srcY * absStride);
                        Marshal.Copy(srcRowPtr, rowBuf, 0, rowBytes);

                        IntPtr dstRowPtr = IntPtr.Add(bd.Scan0, y * bd.Stride);
                        Marshal.Copy(rowBuf, 0, dstRowPtr, rowBytes);
                    }
                }
                finally
                {
                    bmp.UnlockBits(bd);
                }

                return bmp;
            }
            finally
            {
                if (locked && buf != null)
                {
                    try { buf.Unlock(); } catch { }
                }
                if (buf != null)
                {
                    try { Marshal.ReleaseComObject(buf); } catch { }
                }
                if (sample != null)
                {
                    try { Marshal.ReleaseComObject(sample); } catch { }
                }
            }
        }

        private static byte[] EncodeResizedJpeg(Bitmap src, int maxWidth, long quality)
        {
            Bitmap toSave = src;
            bool ownsToSave = false;

            if (maxWidth > 0 && src.Width > maxWidth)
            {
                int newH = Math.Max(1, (int)Math.Round((double)src.Height * maxWidth / src.Width));
                Bitmap resized = new Bitmap(maxWidth, newH, PixelFormat.Format24bppRgb);
                using (Graphics g = Graphics.FromImage(resized))
                {
                    g.InterpolationMode = InterpolationMode.Bilinear;
                    g.DrawImage(src, 0, 0, maxWidth, newH);
                }
                toSave = resized;
                ownsToSave = true;
            }

            try
            {
                ImageCodecInfo jpegCodec = null;
                foreach (ImageCodecInfo codec in ImageCodecInfo.GetImageEncoders())
                {
                    if (codec.FormatID == ImageFormat.Jpeg.Guid)
                    {
                        jpegCodec = codec;
                        break;
                    }
                }

                using (MemoryStream ms = new MemoryStream())
                {
                    if (jpegCodec != null)
                    {
                        using (EncoderParameters eps = new EncoderParameters(1))
                        {
                            eps.Param[0] = new EncoderParameter(System.Drawing.Imaging.Encoder.Quality, quality);
                            toSave.Save(ms, jpegCodec, eps);
                        }
                    }
                    else
                    {
                        toSave.Save(ms, ImageFormat.Jpeg);
                    }
                    return ms.ToArray();
                }
            }
            finally
            {
                if (ownsToSave) toSave.Dispose();
            }
        }
    }
}
