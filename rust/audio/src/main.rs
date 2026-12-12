//  ███╗   ███╗██╗███████╗████████╗██╗     ██╗   ██╗
//  ████╗ ████║██║██╔════╝╚══██╔══╝██║     ╚██╗ ██╔╝
//  ██╔████╔██║██║███████╗   ██║   ██║      ╚████╔╝
//  ██║╚██╔╝██║██║╚════██║   ██║   ██║       ╚██╔╝
//  ██║ ╚═╝ ██║██║███████║   ██║   ███████╗   ██║
//  ╚═╝     ╚═╝╚═╝╚══════╝   ╚═╝   ╚══════╝   ╚═╝
//
//  Mistly Client · https://mistly.cc
//  Code : https://github.com/Mistly-MC/Mistly-Client
//  Discord : https://discord.mistly.cc
//  Contact : hi@mistly.cc
//  Misty License 1.0 : free to use, modify and share, not to sell (LICENSE.txt)
//
//! mistly-audio: the sound of the clips of Mistly Client (Windows).
//!
//! Captures the sound of a process and its children (Minecraft: `--pid <pid>`), or of the whole
//! PC (`--system`), and writes it to a named pipe that FFmpeg reads as its second input, while it
//! encodes the picture: `mistly-audio --pipe \\.\pipe\name (--pid <pid> | --system)`.
//!
//! The sound goes out as raw PCM. Its format is written on the standard output once the pipe is
//! ready, for FFmpeg's options: `READY s16le 48000 2` (format, rate, channels); `ERROR <why>` and
//! a non-zero exit code when nothing can be captured (an older Windows has no capture of one
//! process). The stream keeps time: silence (nothing played, so nothing captured) is written as
//! zeros, so the sound stays with the picture. It stops when FFmpeg closes the pipe, or when the
//! game closes our standard input (it stopped, or crashed).

#[cfg(windows)]
fn main() {
    if let Err(e) = windows_main::run() {
        println!("ERROR {e}");
        std::process::exit(1);
    }
}

#[cfg(not(windows))]
fn main() {
    println!("ERROR Windows only");
    std::process::exit(1);
}

#[cfg(windows)]
mod windows_main {
    use std::io::{Read, Write};
    use std::time::{Duration, Instant};
    use windows::core::{implement, Interface, HSTRING, PCWSTR};
    use windows::Win32::Foundation::{CloseHandle, HANDLE, INVALID_HANDLE_VALUE, WAIT_OBJECT_0};
    use windows::Win32::Media::Audio::{
        eConsole, eRender, ActivateAudioInterfaceAsync, IActivateAudioInterfaceAsyncOperation,
        IActivateAudioInterfaceCompletionHandler, IActivateAudioInterfaceCompletionHandler_Impl,
        IAudioCaptureClient, IAudioClient, IMMDeviceEnumerator, MMDeviceEnumerator,
        AUDCLNT_BUFFERFLAGS_SILENT, AUDCLNT_SHAREMODE_SHARED, AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM,
        AUDCLNT_STREAMFLAGS_LOOPBACK, AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY,
        AUDIOCLIENT_ACTIVATION_PARAMS, AUDIOCLIENT_ACTIVATION_PARAMS_0,
        AUDIOCLIENT_ACTIVATION_TYPE_PROCESS_LOOPBACK, AUDIOCLIENT_PROCESS_LOOPBACK_PARAMS,
        PROCESS_LOOPBACK_MODE_INCLUDE_TARGET_PROCESS_TREE, VIRTUAL_AUDIO_DEVICE_PROCESS_LOOPBACK,
        WAVEFORMATEX,
    };
    use windows::Win32::Storage::FileSystem::{WriteFile, PIPE_ACCESS_OUTBOUND};
    use windows::Win32::System::Com::StructuredStorage::PROPVARIANT;
    use windows::Win32::System::Com::{
        CoCreateInstance, CoInitializeEx, IAgileObject, IAgileObject_Impl, BLOB,
        CLSCTX_ALL, COINIT_MULTITHREADED,
    };
    use windows::Win32::System::Pipes::{ConnectNamedPipe, CreateNamedPipeW, PIPE_TYPE_BYTE, PIPE_WAIT};
    use windows::Win32::System::Threading::{CreateEventW, SetEvent, WaitForSingleObject};
    use windows::Win32::System::Variant::VT_BLOB;

    /// The format asked to Windows (it converts to it): what FFmpeg is told.
    const RATE: u32 = 48_000;
    const CHANNELS: u16 = 2;
    const BYTES_PER_FRAME: usize = 4; // 16 bits × 2 channels
    /// Nothing captured for this long: silence is written, up to now.
    const QUIET: Duration = Duration::from_millis(60);
    /// The sound ahead of the clock by more than this (it came late, in a burst): the excess is dropped.
    const AHEAD: u64 = RATE as u64 / 5;

    enum Source {
        Process(u32),
        System,
    }

    struct Args {
        pipe: String,
        source: Source,
    }

    fn args() -> Result<Args, String> {
        let mut pipe = None;
        let mut source = None;
        let mut it = std::env::args().skip(1);
        while let Some(a) = it.next() {
            match a.as_str() {
                "--pipe" => pipe = it.next(),
                "--pid" => {
                    let pid = it.next().and_then(|p| p.parse().ok()).ok_or("bad --pid")?;
                    source = Some(Source::Process(pid));
                }
                "--system" => source = Some(Source::System),
                other => return Err(format!("unknown argument {other}")),
            }
        }
        let pipe = pipe.filter(|p| p.starts_with(r"\\.\pipe\")).ok_or("--pipe \\\\.\\pipe\\<name> needed")?;
        Ok(Args { pipe, source: source.ok_or("--pid <pid> or --system needed")? })
    }

    /// Signals an event when Windows has activated the capture of a process.
    #[implement(IActivateAudioInterfaceCompletionHandler, IAgileObject)]
    struct Activated(HANDLE);

    impl IActivateAudioInterfaceCompletionHandler_Impl for Activated_Impl {
        fn ActivateCompleted(&self, _: windows_core::Ref<IActivateAudioInterfaceAsyncOperation>) -> windows::core::Result<()> {
            unsafe { SetEvent(self.0) }
        }
    }

    impl IAgileObject_Impl for Activated_Impl {}

    /// The audio client that captures the sound of a process and of its children.
    fn process_client(pid: u32) -> windows::core::Result<IAudioClient> {
        let params = AUDIOCLIENT_ACTIVATION_PARAMS {
            ActivationType: AUDIOCLIENT_ACTIVATION_TYPE_PROCESS_LOOPBACK,
            Anonymous: AUDIOCLIENT_ACTIVATION_PARAMS_0 {
                ProcessLoopbackParams: AUDIOCLIENT_PROCESS_LOOPBACK_PARAMS {
                    TargetProcessId: pid,
                    ProcessLoopbackMode: PROCESS_LOOPBACK_MODE_INCLUDE_TARGET_PROCESS_TREE,
                },
            },
        };
        // never dropped: clearing it would free `params`, which is ours (on the stack)
        let mut variant = std::mem::ManuallyDrop::new(PROPVARIANT::default());
        unsafe {
            let inner = &mut *variant.Anonymous.Anonymous;
            inner.vt = VT_BLOB;
            inner.Anonymous.blob = BLOB {
                cbSize: std::mem::size_of::<AUDIOCLIENT_ACTIVATION_PARAMS>() as u32,
                pBlobData: &params as *const _ as *mut u8,
            };
            let done = CreateEventW(None, true, false, PCWSTR::null())?;
            let handler: IActivateAudioInterfaceCompletionHandler = Activated(done).into();
            let operation = ActivateAudioInterfaceAsync(
                VIRTUAL_AUDIO_DEVICE_PROCESS_LOOPBACK,
                &IAudioClient::IID,
                Some(&*variant),
                &handler,
            )?;
            let waited = WaitForSingleObject(done, 5_000);
            let _ = CloseHandle(done);
            if waited != WAIT_OBJECT_0 {
                return Err(windows::core::Error::from_hresult(windows::Win32::Foundation::E_FAIL));
            }
            let mut result = windows::core::HRESULT(0);
            let mut unknown = None;
            operation.GetActivateResult(&mut result, &mut unknown)?;
            result.ok()?;
            unknown.ok_or_else(|| windows::core::Error::from_hresult(windows::Win32::Foundation::E_FAIL))?.cast()
        }
    }

    /// The audio client that captures what the default speakers play (the whole PC).
    fn system_client() -> windows::core::Result<IAudioClient> {
        unsafe {
            let devices: IMMDeviceEnumerator = CoCreateInstance(&MMDeviceEnumerator, None, CLSCTX_ALL)?;
            devices.GetDefaultAudioEndpoint(eRender, eConsole)?.Activate(CLSCTX_ALL, None)
        }
    }

    /// The pipe FFmpeg reads, made before it starts and waited for once READY is written.
    fn pipe(name: &str) -> Result<HANDLE, String> {
        let handle = unsafe {
            CreateNamedPipeW(
                &HSTRING::from(name),
                PIPE_ACCESS_OUTBOUND,
                PIPE_TYPE_BYTE | PIPE_WAIT,
                1,
                1 << 20,
                0,
                0,
                None,
            )
        };
        if handle == INVALID_HANDLE_VALUE {
            return Err(format!("pipe not made: {}", windows::core::Error::from_thread()));
        }
        Ok(handle)
    }

    fn write(pipe: HANDLE, bytes: &[u8]) -> bool {
        let mut done = 0u32;
        let mut at = 0;
        while at < bytes.len() {
            if unsafe { WriteFile(pipe, Some(&bytes[at..]), Some(&mut done), None) }.is_err() || done == 0 {
                return false;
            }
            at += done as usize;
        }
        true
    }

    pub fn run() -> Result<(), String> {
        let args = args()?;
        unsafe { CoInitializeEx(None, COINIT_MULTITHREADED) }.ok().map_err(|e| e.to_string())?;
        let client = match args.source {
            Source::Process(pid) => process_client(pid).map_err(|e| format!("no capture of the game's sound ({e})"))?,
            Source::System => system_client().map_err(|e| format!("no capture of the PC's sound ({e})"))?,
        };
        let format = WAVEFORMATEX {
            wFormatTag: 1, // PCM
            nChannels: CHANNELS,
            nSamplesPerSec: RATE,
            nAvgBytesPerSec: RATE * BYTES_PER_FRAME as u32,
            nBlockAlign: BYTES_PER_FRAME as u16,
            wBitsPerSample: 16,
            cbSize: 0,
        };
        unsafe {
            client
                .Initialize(
                    AUDCLNT_SHAREMODE_SHARED,
                    AUDCLNT_STREAMFLAGS_LOOPBACK | AUDCLNT_STREAMFLAGS_AUTOCONVERTPCM | AUDCLNT_STREAMFLAGS_SRC_DEFAULT_QUALITY,
                    2_000_000, // 200 ms of buffer
                    0,
                    &format,
                    None,
                )
                .map_err(|e| format!("capture not started ({e})"))?;
        }
        let capture: IAudioCaptureClient = unsafe { client.GetService() }.map_err(|e| e.to_string())?;
        let pipe = pipe(&args.pipe)?;

        // the game closes our input when it stops: we stop too
        std::thread::spawn(|| {
            let mut sink = [0u8; 64];
            while matches!(std::io::stdin().read(&mut sink), Ok(n) if n > 0) {}
            std::process::exit(0);
        });

        println!("READY s16le {RATE} {CHANNELS}");
        let _ = std::io::stdout().flush();
        unsafe { ConnectNamedPipe(pipe, None) }.or_else(|e| {
            // FFmpeg opened the pipe between its making and this call: it is connected
            if e.code() == windows::Win32::Foundation::ERROR_PIPE_CONNECTED.to_hresult() { Ok(()) } else { Err(e.to_string()) }
        })?;
        unsafe { client.Start() }.map_err(|e| e.to_string())?;

        let start = Instant::now();
        let mut last = Instant::now();
        let mut written: u64 = 0;
        let silence = vec![0u8; RATE as usize / 10 * BYTES_PER_FRAME];
        loop {
            std::thread::sleep(Duration::from_millis(10));
            let due = start.elapsed().as_micros() as u64 * RATE as u64 / 1_000_000;
            loop {
                let waiting = unsafe { capture.GetNextPacketSize() }.map_err(|e| e.to_string())?;
                if waiting == 0 {
                    break;
                }
                let mut data = std::ptr::null_mut();
                let mut frames = 0u32;
                let mut flags = 0u32;
                unsafe { capture.GetBuffer(&mut data, &mut frames, &mut flags, None, None) }.map_err(|e| e.to_string())?;
                // ahead of the clock (a late burst): dropped, so the sound stays with the picture
                let keep = if written >= due + AHEAD { 0 } else { frames as u64 };
                let bytes = keep as usize * BYTES_PER_FRAME;
                let ok = if keep == 0 {
                    true
                } else if flags & AUDCLNT_BUFFERFLAGS_SILENT.0 as u32 != 0 || data.is_null() {
                    write_silence(pipe, &silence, bytes)
                } else {
                    write(pipe, unsafe { std::slice::from_raw_parts(data, bytes) })
                };
                unsafe { capture.ReleaseBuffer(frames) }.map_err(|e| e.to_string())?;
                if !ok {
                    return Ok(()); // FFmpeg closed the pipe
                }
                written += keep;
                last = Instant::now();
            }
            // nothing played: Windows gives nothing, the silence is ours to write
            if last.elapsed() >= QUIET && written < due {
                if !write_silence(pipe, &silence, (due - written) as usize * BYTES_PER_FRAME) {
                    return Ok(());
                }
                written = due;
            }
        }
    }

    fn write_silence(pipe: HANDLE, silence: &[u8], mut bytes: usize) -> bool {
        while bytes > 0 {
            let n = bytes.min(silence.len());
            if !write(pipe, &silence[..n]) {
                return false;
            }
            bytes -= n;
        }
        true
    }
}
