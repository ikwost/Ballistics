---
name: shot-timer
description: >-
  Use when implementing, debugging, or modifying the Shot Timer, acoustic gunshot detection,
  split timing, drill analytics, or stage history.
---

# Shot Timer

```yaml
metadata:
  modules: [":feature:shottimer:api", ":feature:shottimer:impl"]
  package: "com.eli.ballisticspec.feature.shottimer"
  scope: "UI | DOMAIN | DSP"
  primary_adr: "ADR-008"

```

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

## HARD CONSTRAINTS
```yaml
DO:
  - "Abstract AudioRecord behind a strict Service Provider Interface (SPI) to prevent Android framework bleed into the core domain."
  - "Execute AudioRecord on a dedicated high-priority worker thread (Process.THREAD_PRIORITY_URGENT_AUDIO)."
  - "Use 32-bit Float PCM Mono (AudioFormat.ENCODING_PCM_FLOAT) for audio format to eliminate integer wrap-around clipping distortion. Fallback to 16-bit PCM if unsupported."
  - "Dynamically query AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE and PROPERTY_OUTPUT_FRAMES_PER_BUFFER to keep the stream on the HAL Fast Path."
  - "Apply AudioRecord.setPreferredMicrophoneDirection() conditionally (API 29+ only) as a best-effort hint, not a guarantee."
  - "Implement addOnRoutingChangedListener (API 24+) to handle peripheral (Bluetooth / wired headset) connect/disconnect transitions."
  - "Evaluate the discrete first derivative (rise-time gradient) across consecutive samples for Live Fire detection."
  - "Map detection sample index to hardware frame position for sub-sample hardware timestamp synchronization."
  - "Engage a refractory lockout window (80-120 ms) upon shot detection and apply adaptive dynamic exponential decay masking."
  - "Declare ShotTimerService with android:foregroundServiceType='microphone' and initiate exclusively via direct user interaction while in the foreground."
  - "Hold active PowerManager.PARTIAL_WAKE_LOCK during recording to prevent CPU sleep, but guarantee its release in a finally block."
  - "Always manage AudioManager audio focus and explicitly abandon focus when recording stops to release OS resources."
NEVER:
  - "Rely on standard amplitude thresholding for gunshot detection."
  - "Apply hardware AGC, Acoustic Echo Cancellation (AEC), or Noise Suppression (NS)."
  - "Initiate ShotTimerService from the background."
```

## RUNTIME PERMISSIONS
```yaml
permissions:
  RECORD_AUDIO:
    required: true
    rationale_string_res: "permission_record_audio_rationale"
    flow:
      - state: "NOT_REQUESTED"
        trigger: "User taps START button for first time"
        action: "Launch ActivityResultContracts.RequestPermission(RECORD_AUDIO)"
      - state: "GRANTED"
        action: "Proceed to countdown delay and arm acoustic detection"
      - state: "DENIED (first time)"
        action: "Show rationale dialog explaining microphone need for shot detection. On confirm, re-request."
      - state: "DENIED (permanently / shouldShowRequestPermission == false)"
        action: "Show snackbar with 'Open Settings' action button. Disable START button. Display fallback manual-only timer mode."
    fallback_mode: "Manual timer mode — user taps MARK button for each shot instead of acoustic detection"
```

## STATE SHAPE
```yaml
states:
  STATE_SHOT_TIMER:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "popBackStack()"
      - trigger: "tap(history_button)"
        target: "STATE_SHOT_TIMER_HISTORY"

  STATE_SHOT_TIMER_HISTORY:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_SHOT_TIMER"
```

## VIEW HIERARCHY
### Screen: Shot Timer (`ShotTimerRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `history_button` | `Drill History` | Navigates to `ShotTimerHistory` |
| `start_button` | `START` | Initiates countdown delay and arms acoustic detection |
| `stop_button` | `STOP DRILL` | Halts active drill and stops audio capture |
| `reset_button` | `Reset` | Clears active splits and resets to Idle |
| `share_button` | `Share` | Opens Android share intent with formatted drill report |
| `save_button` | `Save` | Opens `SaveSessionDialog` |
| `drill_preset_chip` | `Drill: {Preset}` | Opens `DrillPresetsDialog` |
| `mode_chip` | `Live Fire` / `Dry Fire` | Opens `OperatingModeDialog` |
| `delay_chip` | `Delay: {Mode}` | Opens `DelayModeDialog` |
| `env_chip` | `Env: {Environment}` | Opens `RangeEnvDialog` |
| `sensitivity_chip` | `Sens: {Threshold}` | Opens `SensitivityDialog` with Live VU meter |
| `lockout_chip` | `Lockout: {ms}` | Opens `LockoutDialog` |
| `par_chip` | `Par: {Time}` | Opens `ParTimeDialog` |

### Screen: Shot Timer History (`ShotTimerHistoryRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack to Shot Timer |
| `session_card_{id}` | `{Drill Name}` | Expands detailed shot splits |
| `delete_session` | `Delete Session` | Opens confirmation dialog and deletes session record |

## VALIDATION SCHEMAS
```yaml
shot_timer:
  sensitivity:
    type: "float"
    min: 0.20
    max: 0.99
    default: 0.80
  lockout_ms:
    type: "int"
    allowed_values: [50, 80, 100, 120, 150, 200]
    unit: "ms"
    default: 100
  par_time_seconds:
    type: "float"
    min: 0.1
    max: 99.9
    unit: "s"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Gradient_Attack"
    formula: "Delta[i] = |x[i]| - |x[i-1]|"
  - id: "TKEO"
    formula: "Psi[x[n]] = x^2[n] - x[n+1] * x[n-1]"
  - id: "Dynamic_Decay"
    formula: "Threshold[k] = Threshold[k-1] * 0.995"
```






## REFERENCES
- [ adr-008-rationale.md ](./references/adr-008-rationale.md)

