# ADR-008: Acoustic Shot Timer and DSP Engine

## Status
Accepted

## Context
A software-based shot timer on mobile devices provides marksmen and competitive shooters with instant, real-time feedback on split times, draw presentation speed, and drill cadence. Unlike dedicated hardware devices (PACT Club Timer III, Competition Electronics Pocket Pro II, SG Timer 2), mobile smartphones utilize standard capacitive or piezoelectric MEMS microphones and run on top of the Android Audio Hardware Abstraction Layer (HAL).

Gunshots generate extreme sound pressure levels ($>140\text{ dB SPL}$) characterized by an instantaneous Friedlander waveform / N-wave leading edge shockwave that violently saturates the microphone diaphragm and ADC into hard digital clipping ($+32767 / -32768$). Furthermore, indoor shooting environments introduce high reverberation times ($RT_{60} > 2.0\text{s}$), producing secondary echoes and acoustic crosstalk.

Historically, Android audio acquisition suffers from Automatic Gain Control (AGC), noise suppression filters, and OS buffer delivery jitter that destroy the acoustic transient. To achieve sub-millisecond precision parity with dedicated hardware timers, the architecture must strictly enforce raw audio capture, sample-accurate hardware timestamping, and time-domain digital signal processing.

---

## Decision

### 1. Audio Hardware Capture & AGC Bypass
- **Audio API**: Standard `android.media.AudioRecord` executed on a dedicated coroutine with elevated thread priority (`Process.THREAD_PRIORITY_URGENT_AUDIO`).
- **Audio Source Multi-Stage Cascade**:
  1. `MediaRecorder.AudioSource.UNPROCESSED` (API 24+) — Guarantees a flat frequency response ($\pm 10\text{ dB}$, $100\text{ Hz} - 7000\text{ Hz}$) and bypasses AGC, high-pass filters, and noise suppression.
  2. `MediaRecorder.AudioSource.VOICE_RECOGNITION` — Fallback disabling AGC and voice enhancers.
  3. `MediaRecorder.AudioSource.MIC` — Standard raw input fallback.
  4. `MediaRecorder.AudioSource.DEFAULT` — System fallback.
- **Audio Format**: 16-bit PCM Mono stream at native hardware sample rate ($f_s \ge 44.1\text{ kHz}$).

### 2. Sub-Sample Hardware Timestamp Synchronization
To eliminate OS-level buffer delivery jitter and Dalvik/ART GC scheduling delays:
- Hardware frame positions are queried via `AudioRecord.getTimestamp(audioTimestamp, AudioTimestamp.TIMEBASE_BOOTTIME)`.
- When the DSP engine detects a transient threshold breach at sample index $k \in [0, 255]$ within a buffer chunk, it maps $k$ directly to the hardware frame position:
  $$t_{\text{shot}} = t_{\text{hardware}} + \left(\frac{k \times 10^9}{f_s}\right)\text{ ns}$$
- When hardware timestamps are unavailable, a disciplined continuous frame clock $T_0 + \frac{\text{totalFrames} \times 10^9}{f_s}\text{ ns}$ provides monotonic timing.

### 3. Digital Signal Processing (DSP) Pipeline
- **50Hz DC-Blocking IIR Filter**: $y[n] = x[n] - x[n-1] + 0.995 y[n-1]$ to reject handling rumble and low-frequency air displacement.
- **Leading-Edge Hard Saturation Detection**: Validates rail breaches ($|x[k]| \ge 31000$) paired with steep transient rise-time slopes ($\Delta x \ge 0.12$ for Live Fire, $\Delta x \ge 0.03$ for Dry Fire).
- **Short-Time Energy (STE) RMS Calculation**: $E_{\text{RMS}} = \sqrt{\frac{1}{N}\sum_{n=0}^{N-1} x[n]^2}$ over 256-sample chunks.
- **Continuous Dynamic Noise Floor Tracking (CNFT)**: $0.999 \cdot \text{noiseFloor} + 0.001 \cdot \text{chunkRms}$, gated when $\text{RMS} > 0.5 \cdot \text{threshold}$ so gunfire never pollutes the ambient noise floor.
- **Adaptive Exponential Reverberation Decay**: Dynamic thresholding with calibrated $\tau$ constants ($35\text{ms}$ outdoor, $75\text{ms}$ indoor).
- **Temporal Refractory Lockout**: Dropping buffers for user-configured lockout windows ($50\text{ms} - 300\text{ms}$, default $80\text{ms}$ outdoor / $160\text{ms}$ indoor).

### 4. Acoustic Feedback & Dual-Frequency Buzzer
- **Piercing Synthesizer**: Dual-frequency tone ($2800\text{ Hz} + 3600\text{ Hz}$) with cosine attack/decay envelope for maximum audibility through hearing protection, with automatic fail-safe fallback to `ToneGenerator`.
- **Acoustic Blanking Gates**: $260\text{ms}$ start buzzer blanking ($200\text{ms}$ tone + $60\text{ms}$ acoustic decay) and $450\text{ms}$ par buzzer blanking via `pauseDetectionUntil()` to prevent microphone self-triggering while capturing sub-0.5s fast draws.

### 5. Android 14+ Foreground Service Compliance
- `ShotTimerService` declared with `android:foregroundServiceType="microphone"`.
- Runtime pre-flight checks enforce `RECORD_AUDIO` and `POST_NOTIFICATIONS` permissions before calling `startForeground()`.
- Active `PARTIAL_WAKE_LOCK` held during recording to prevent CPU sleep when screen is turned off or device placed in a pocket.
- Sticky ongoing notification with live shot counter and `ACTION_STOP` remote intent.

### 6. Relational Persistence & Room Schema
- `ShotTimerSessionEntity` linked relationally to `TargetAnalysisEntity` via `fkProfileId` and `fkTargetAnalysisId` (`ON DELETE SET_NULL`).
- `ShotRecordEntity` linked to `ShotTimerSessionEntity` via `sessionId` (`ON DELETE CASCADE`).
- DAO streams returning reactive `Flow<List<ShotTimerSessionWithShots>>`.

---

## Consequences

### Positive
- True sub-millisecond precision timing on commercial Android hardware.
- Complete AGC and noise cancellation bypass ensuring consecutive shots are never suppressed.
- Zero self-triggering during buzzer and par tone playback.
- Zero battery sleep drops during dynamic stages with screen off.
- Seamless correlation between drill split times, firearm profiles, and ballistic trajectory tables.

### Negative / Trade-offs
- Requires `RECORD_AUDIO` and foreground microphone service permissions.
- Google Play Store submissions require explicit background microphone video declarations.
