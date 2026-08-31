# ADR-008: Acoustic Shot Timer and Bimodal DSP Engine

## Status
Accepted

## Context
A software-based acoustic shot timer on mobile devices provides marksmen and competitive shooters with instant, real-time feedback on split times, draw presentation speed, and drill cadence. Unlike dedicated hardware devices (PACT Club Timer III, Competition Electronics Pocket Pro II, SG Timer 2), mobile smartphones utilize standard capacitive or piezoelectric MEMS microphones and run on top of the Android Audio Hardware Abstraction Layer (HAL).

Gunshots generate extreme sound pressure levels ($>160\text{ dB SPL}$) characterized by an instantaneous supersonic N-wave shockwave that violently saturates the microphone diaphragm ($120\text{--}130\text{ dB SPL}$ saturation threshold) and ADC into hard digital clipping ($+1.0f / -1.0f$). Standard amplitude thresholding fails because non-ballistic noises (shouts, clapping, car horns, dropped phones) also saturate to digital ceiling ($0\text{ dBFS}$).

Furthermore, dry fire practice presents the opposite acoustic challenge: capturing the subtle, high-frequency mechanical click of a firing pin or striker ($40\text{--}60\text{ dB SPL}$) buried near the ambient room noise floor, without false-triggering on low-frequency handling noise. Indoor shooting environments additionally introduce high reverberation times ($RT_{60} > 2.0\text{s}$), producing secondary echoes and acoustic crosstalk.

Historically, Android audio acquisition suffers from OEM Automatic Gain Control (AGC), noise suppression (NS) filters, and OS buffer delivery jitter that destroy acoustic transients. To achieve sub-millisecond precision parity with dedicated hardware timers, the architecture must strictly enforce raw Fast Path audio capture, microsecond-accurate hardware timestamping, and a specialized bimodal time-domain digital signal processing (DSP) engine.

---

## Decision

### 1. Low-Latency Float32 Ingestion & Hardware Fast Path
- **Audio API**: Standard `android.media.AudioRecord` executed on a dedicated high-priority worker thread (`Process.THREAD_PRIORITY_URGENT_AUDIO`).
- **Audio Format**: 32-bit Float PCM Mono (`AudioFormat.ENCODING_PCM_FLOAT`), eliminating integer wrap-around clipping distortion and providing linear calculation dynamic range in $[-1.0f, 1.0f]$.
- **Hardware Rate & Buffer Alignment**: Dynamically queries `AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE` (e.g. $48{,}000\text{ Hz}$) and `PROPERTY_OUTPUT_FRAMES_PER_BUFFER` to keep the stream on the HAL Fast Path and avoid OS resampler latency penalties ($\approx 20\text{ ms}$).
- **Audio Source Fallback Cascade**:
  1. `MediaRecorder.AudioSource.UNPROCESSED` (API 24+) — Probed via `PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED` to bypass OEM hardware AGC, Acoustic Echo Cancellation (AEC), and Noise Suppression (NS).
  2. `MediaRecorder.AudioSource.VOICE_RECOGNITION` — Reliable secondary fallback disabling AGC.
  3. `MediaRecorder.AudioSource.MIC` — Standard raw input fallback.
  4. `MediaRecorder.AudioSource.DEFAULT` — System fallback.
- **Directional Beamforming**: Applies `AudioRecord.setPreferredMicrophoneDirection(MicrophoneDirection.MIC_DIRECTION_TOWARDS_USER)` (API 29+) to focus cardioid/hypercardioid reception on the shooter and attenuate lateral range noise.
- **Dynamic Routing Resilience**: Implements `addOnRoutingChangedListener` (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions.

### 2. Sub-Sample Hardware Timestamp Synchronization
To eliminate OS-level buffer delivery jitter and Dalvik/ART GC scheduling delays:
- Hardware presentation frames are queried via `AudioRecord.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME)`.
- When the DSP engine detects a transient threshold breach at sample index $k \in [0, N-1]$ within a buffer chunk, it maps $k$ directly to the hardware frame position:
  $$t_{\text{shot}} = t_{\text{hardware}} + \left(\frac{k \times 10^9}{f_s}\right)\text{ ns}$$
- When hardware timestamps are unavailable, a disciplined continuous frame clock $T_0 + \frac{\text{totalFrames} \times 10^9}{f_s}\text{ ns}$ provides monotonic timing.

### 3. Bimodal Time-Domain DSP Engine

#### A. Live Fire: Steep-Gradient Attack & Clipping Wavefront Analysis
- Evaluates the discrete first derivative (rise-time gradient $\Delta$) across consecutive samples:
  $$\Delta[i] = |x[i]| - |x[i-1]|$$
- **Trigger Criterion**:
  $$|x[i]| \ge 0.95 \quad \text{AND} \quad \Delta[i] \ge 0.80$$
- A supersonic N-wave transitions from ambient floor to hard clipping rail in $1\text{--}3\text{ samples}$ ($50\text{--}200\,\mu\text{s}$ at $48\text{ kHz}$). Shouting, car horns, or dropped phones require dozens of samples ($\Delta \ll 0.80$), successfully rejecting false positives.
- **Cross-Talk Suppression**: Adjacent bay shots lose high frequencies to atmospheric dissipation, resulting in rounded wavefronts that fail the gradient threshold.

#### B. Dry Fire: Discrete Teager-Kaiser Energy Operator (TKEO)
- Non-linear instantaneous energy operator tracking mechanical click transients:
  $$\Psi[x[n]] = x^2[n] - x[n+1] \cdot x[n-1]$$
- **Dynamic SNR Hysteresis**:
  $$\Psi[x[n]] > 4.0 \times \text{NoiseFloor}_{\text{EMA}} \quad \text{AND} \quad \Psi[x[n]] > 0.003f$$
- Operates on 3 adjacent samples with zero latency, outperforming low-pass RMS averaging.

#### C. Adaptive Dynamic Exponential Decay Masking
- Upon shot detection, engages a refractory lockout window ($80\text{--}120\text{ ms}$, half for dry fire).
- Resets dynamic threshold to maximum ($1.0f$) and exponentially decays ($0.995^\tau$) per sample back to baseline noise floor:
  $$\text{Threshold}[k] = \text{Threshold}[k-1] \times 0.995$$
- Masks late reverberations in indoor bays and resonant steel target ringing.

#### D. Continuous Adaptive Exponential Moving Average (EMA)
- Continuously calibrates ambient room noise baseline during quiet periods without being corrupted by gunshot impulses.

### 4. Acoustic Feedback & Dual-Frequency Buzzer
- **Piercing Synthesizer**: Dual-frequency tone ($2800\text{ Hz} + 3600\text{ Hz}$) with cosine envelope for maximum audibility through hearing protection, with automatic fail-safe fallback to `ToneGenerator`.
- **Acoustic Blanking Gates**: $260\text{ms}$ start buzzer blanking and $450\text{ms}$ par buzzer blanking via `pauseDetectionUntil()` to prevent microphone self-triggering.

### 5. Android 14/15/16 Foreground Service Compliance
- `ShotTimerService` declared with `android:foregroundServiceType="microphone"`.
- Initiated exclusively via direct user interaction while in the foreground (while-in-use constraint).
- Returns `Service.START_STICKY` for process resurrection under memory pressure.
- Active `PowerManager.PARTIAL_WAKE_LOCK` held during recording to prevent CPU sleep during pocket/screen-off operation.
- Non-dismissible `IMPORTANCE_LOW` notification with live shot counter and `ACTION_STOP` remote intent.

### 6. Relational Persistence & Room Schema
- `ShotTimerSessionEntity` linked relationally to `TargetAnalysisEntity` via `fkProfileId` and `fkTargetAnalysisId` (`ON DELETE SET_NULL`).
- `ShotRecordEntity` linked to `ShotTimerSessionEntity` via `sessionId` (`ON DELETE CASCADE`).
- DAO streams returning reactive `Flow<List<ShotTimerSessionWithShots>>`.

---

## Consequences

### Positive
- True sub-millisecond precision timing on commercial Android hardware.
- High-SPL gradient analysis reliably differentiates real gunshots from loud ambient noises and adjacent bay cross-talk.
- Discrete TKEO operator provides dry-fire striker click detection without CPU overhead.
- Dynamic exponential decay masking swallows indoor reflections and metal target ringing.
- Complete AGC and noise cancellation bypass ensuring consecutive rapid shots are never suppressed.
- Zero self-triggering during buzzer and par tone playback.
- Zero battery sleep drops during dynamic stages with screen off.

### Negative / Trade-offs
- Requires `RECORD_AUDIO` and foreground microphone service permissions.
- Google Play Store submissions require explicit background microphone video declarations.
