# ADR-008: Bimodal Acoustic Shot Detection and DSP Pipeline

## Status
**ACCEPTED** (2026-08-27)

*Rationale and context for this decision have been moved to `.agents/skills/shot-timer/references/adr-008-rationale.md`.*
*Canonical constraints are now managed in `.agents/skills/shot-timer/SKILL.md`.*

---

## HARD CONSTRAINTS

```yaml
DO:
  - "Execute AudioRecord on a dedicated high-priority worker thread (Process.THREAD_PRIORITY_URGENT_AUDIO)."
  - "Use 32-bit Float PCM Mono (AudioFormat.ENCODING_PCM_FLOAT) for audio format to eliminate integer wrap-around clipping distortion."
  - "Dynamically query AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE and PROPERTY_OUTPUT_FRAMES_PER_BUFFER to keep the stream on the HAL Fast Path."
  - "Apply AudioRecord.setPreferredMicrophoneDirection(MicrophoneDirection.MIC_DIRECTION_TOWARDS_USER) to focus cardioid reception on the shooter."
  - "Implement addOnRoutingChangedListener (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions."
  - "Evaluate the discrete first derivative (rise-time gradient) across consecutive samples for Live Fire detection."
  - "Map detection sample index to hardware frame position for sub-sample hardware timestamp synchronization."
  - "Engage a refractory lockout window (80-120 ms) upon shot detection and apply adaptive dynamic exponential decay masking."
  - "Declare ShotTimerService with android:foregroundServiceType='microphone' and initiate exclusively via direct user interaction while in the foreground."
  - "Hold active PowerManager.PARTIAL_WAKE_LOCK during recording to prevent CPU sleep during pocket/screen-off operation."
NEVER:
  - "Rely on standard amplitude thresholding for gunshot detection."
  - "Apply hardware AGC, Acoustic Echo Cancellation (AEC), or Noise Suppression (NS)."
  - "Initiate ShotTimerService from the background."
```

---

## Consequences & Verification
**Verification:**
`& .\scripts\agent\run_test.ps1 -Class "ShotTimerDspEngineTest"`
`& .\scripts\agent\run_test.ps1 -Class "AudioRecordFastPathValidator"`
