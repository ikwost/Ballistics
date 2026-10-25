from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
transforms=[]
def proposal(path,changes):
    old=(root/path).read_bytes();current=old
    replacements=[]
    for before,after in changes:
        before=before.encode();after=after.encode();assert current.count(before)==1,(path,before[:100],current.count(before))
        current=current.replace(before,after);replacements.append(dict(before=before.decode(),after=after.decode()))
    inverse=current
    for r in reversed(replacements):
        assert inverse.count(r['after'].encode())==1;inverse=inverse.replace(r['after'].encode(),r['before'].encode())
    assert inverse==old
    name=Path(path).name;create('w12-repair-'+name+'.proposal',current);create('w12-repair-before-'+name+'.snapshot',old)
    create('w12-repair-'+name+'.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='before/'+path,tofile='after/'+path)).encode())
    transforms.append(dict(path=path,before_sha256=sha(old),after_sha256=sha(current),full_inverse_exact=True,replacements=replacements))
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt';s=(root/p).read_text(encoding='utf-8');changes=[]
# Existing sources use LF; fail rather than normalize unrelated bytes.
assert b'\r\n' not in (root/p).read_bytes()
fields='''    private val stopwatchLock = Any()
    @Volatile private var stopwatchGeneration = 0L
    @Volatile private var stopwatchElapsedMillis = 0L
    private var stopwatchPausedMillis = 0L
    private var stopwatchAnchorMillis = 0L
'''
changes.append(('    private var stageTimerJob: Job? = null\n','    private var stageTimerJob: Job? = null\n'+fields))
spans=[('// Observe active rifle/ammo profile','// Observe hardware sensors'),('// Observe BLE peripherals','    private var stopwatchJob'),('            is SniperUiAction.UpdateDistance ->','            is SniperUiAction.UpdateLookAngle ->'),('            is SniperUiAction.SelectReticle ->','            is SniperUiAction.ToggleDisplayMode ->'),('            is SniperUiAction.SelectRangeCardTarget ->','            is SniperUiAction.DeleteRangeCardTarget ->'),('            is SniperUiAction.LoadMatchStageTargets ->','            is SniperUiAction.ToggleNightVision ->'),('            is SniperUiAction.SelectStageTarget ->','            is SniperUiAction.AddStageTarget ->')]
for start,end in spans:
    a=s.index(start);b=s.index(end,a);old=s[a:b];assert '_uiState.update' in old
    changes.append((old,old.replace('_uiState.update','updateStopwatchInputs')))
start=s.index('            is SniperUiAction.ToggleStopwatch ->');end=s.index('            is SniperUiAction.SetMovingTargetDialogVisible ->',start)
changes.append((s[start:end],'''            is SniperUiAction.ToggleStopwatch -> {
                synchronized(stopwatchLock) {
                    val now = stopwatchClock.elapsedRealtimeMillis()
                    stopwatchGeneration++
                    stopwatchJob?.cancel()
                    if (_uiState.value.isStopwatchRunning) {
                        val elapsed = elapsedStopwatchMillis(now)
                        stopwatchPausedMillis = elapsed
                        stopwatchElapsedMillis = elapsed
                        _uiState.update { current ->
                            current.copy(
                                isStopwatchRunning = false,
                                stopwatchElapsedSeconds = representedStopwatchSeconds(elapsed),
                                estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                            )
                        }
                    } else {
                        stopwatchAnchorMillis = now
                        val generation = stopwatchGeneration
                        _uiState.update { it.copy(isStopwatchRunning = true) }
                        stopwatchJob = viewModelScope.launch(defaultDispatcher) {
                            while (true) {
                                delay(50)
                                synchronized(stopwatchLock) {
                                    val tickTime = stopwatchClock.elapsedRealtimeMillis()
                                    if (generation == stopwatchGeneration && _uiState.value.isStopwatchRunning) {
                                        val elapsed = elapsedStopwatchMillis(tickTime)
                                        stopwatchElapsedMillis = elapsed
                                        _uiState.update { current ->
                                            if (generation == stopwatchGeneration && current.isStopwatchRunning) {
                                                current.copy(
                                                    stopwatchElapsedSeconds = representedStopwatchSeconds(elapsed),
                                                    estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                                                )
                                            } else current
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is SniperUiAction.ResetStopwatch -> {
                synchronized(stopwatchLock) {
                    stopwatchGeneration++
                    stopwatchJob?.cancel()
                    stopwatchPausedMillis = 0L
                    stopwatchElapsedMillis = 0L
                    _uiState.update {
                        it.copy(isStopwatchRunning = false, stopwatchElapsedSeconds = 0f, estimatedTargetSpeedMps = 0f)
                    }
                }
            }
            is SniperUiAction.UpdateStopwatchSubtension -> {
                updateStopwatchInputs { it.copy(stopwatchSubtensionValue = action.value) }
            }
            is SniperUiAction.ApplyEstimatedSpeedToTarget -> {
                var applied = false
                synchronized(stopwatchLock) {
                    _uiState.update { current ->
                        val speed = movingTargetSpeed(current, stopwatchElapsedMillis)
                        applied = !current.isStopwatchRunning && speed.isFinite() && speed > 0.1f
                        if (applied) current.copy(
                            estimatedTargetSpeedMps = speed,
                            targetInput = current.targetInput.copy(targetSpeedMps = speed, targetHeadingDegrees = 90f),
                            showMovingTargetDialog = false
                        ) else current
                    }
                }
                if (applied) recalculateSolution()
            }
'''))
helper='''    private fun elapsedStopwatchMillis(now: Long): Long {
        val delta = now - stopwatchAnchorMillis
        return if (delta < 0L || stopwatchPausedMillis < 0L || delta > Long.MAX_VALUE - stopwatchPausedMillis) -1L
        else stopwatchPausedMillis + delta
    }

    private fun representedStopwatchSeconds(elapsedMillis: Long): Float =
        if (elapsedMillis < 0L) Float.NaN else (elapsedMillis / 1000.0).toFloat()

    private fun movingTargetSpeed(state: SniperUiState, elapsedMillis: Long): Float {
        val range = state.targetInput.distanceMeters
        val angle = state.stopwatchSubtensionValue
        if (!range.isFinite() || range <= 0f || !angle.isFinite() || angle <= 0f || elapsedMillis <= 50L) return Float.NaN
        val divisor = when (state.selectedReticle?.unit) {
            com.eli.ballisticspec.core.model.AngularCorrectionUnit.MIL -> 1000.0
            com.eli.ballisticspec.core.model.AngularCorrectionUnit.MOA -> 3437.75
            else -> return Float.NaN
        }
        val speed = (range.toDouble() * angle.toDouble() / divisor / (elapsedMillis / 1000.0)).toFloat()
        return if (speed.isFinite() && speed > 0f) speed else Float.NaN
    }

    private inline fun updateStopwatchInputs(transform: (SniperUiState) -> SniperUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val elapsed = stopwatchElapsedMillis
            if (elapsed == 0L) updated else updated.copy(estimatedTargetSpeedMps = movingTargetSpeed(updated, elapsed))
        }
    }

'''
changes.append(('    fun onAction(action: SniperUiAction) {',helper+'    fun onAction(action: SniperUiAction) {'))
proposal(p,changes)
create('w12-repair-transforms.json',(json.dumps(transforms,indent=2)+'\n').encode())
print('VM proposal prepared',transforms[0]['after_sha256'])
