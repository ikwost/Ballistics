from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
transforms=[]
def proposal(path,changes):
    old=(root/path).read_bytes();current=old;replacements=[]
    for before,after in changes:
        before=before.encode();after=after.encode();assert current.count(before)==1,(path,before[:100],current.count(before));current=current.replace(before,after);replacements.append(dict(before=before.decode(),after=after.decode()))
    inverse=current
    for r in reversed(replacements):
        assert inverse.count(r['after'].encode())==1;inverse=inverse.replace(r['after'].encode(),r['before'].encode())
    assert inverse==old
    name=Path(path).name;create('w12-repair-'+name+'.proposal',current);create('w12-repair-before-'+name+'.snapshot',old)
    create('w12-repair-'+name+'.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='before/'+path,tofile='after/'+path)).encode())
    transforms.append(dict(path=path,before_sha256=sha(old),after_sha256=sha(current),full_inverse_exact=True,replacements=replacements))
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MovingTargetSpeedDialog.kt';s=(root/p).read_text();assert b'\r\n' not in (root/p).read_bytes()
changes=[('import androidx.compose.runtime.Composable\n','import androidx.compose.runtime.Composable\nimport androidx.compose.ui.res.stringResource\nimport com.eli.ballisticspec.core.common.R\nimport com.eli.ballisticspec.core.model.AngularCorrectionUnit\n')]
signature=s[s.index('fun MovingTargetSpeedDialog('):s.index('    val speedMph')]
internal=signature.replace('fun MovingTargetSpeedDialog(','internal fun MovingTargetSpeedDialogContent(').replace('    modifier: Modifier = Modifier','    angularUnit: AngularCorrectionUnit?,\n    modifier: Modifier = Modifier')
wrapper=signature+'''    MovingTargetSpeedDialogContent(targetDistanceMeters, isStopwatchRunning, elapsedSeconds,
        subtensionValue, estimatedSpeedMps, isMetric, onToggleStopwatch, onResetStopwatch,
        onSubtensionChanged, onApplySpeed, onDismiss, AngularCorrectionUnit.MIL, modifier)
}

@Composable
'''+internal
changes.append((signature,wrapper))
changes.append(('    val speedMph = estimatedSpeedMps * 2.23694f\n    val speedKph = estimatedSpeedMps * 3.6f\n','''    val estimateAvailable = targetDistanceMeters.isFinite() && targetDistanceMeters > 0f &&
        subtensionValue.isFinite() && subtensionValue > 0f && elapsedSeconds.isFinite() &&
        elapsedSeconds > 0.05f && estimatedSpeedMps.isFinite() && estimatedSpeedMps > 0f &&
        (angularUnit == AngularCorrectionUnit.MIL || angularUnit == AngularCorrectionUnit.MOA)
    // Preserve ordinary Float conversion/rounding; promote only overflowed display products.
    val mphFloat = estimatedSpeedMps * 2.23694f
    val kphFloat = estimatedSpeedMps * 3.6f
    val speedMph = if (mphFloat.isFinite()) mphFloat.toDouble() else estimatedSpeedMps.toDouble() * 2.23694f.toDouble()
    val speedKph = if (kphFloat.isFinite()) kphFloat.toDouble() else estimatedSpeedMps.toDouble() * 3.6f.toDouble()
'''))
changes.append(('text = String.format(Locale.US, "%.1f MIL / MOA", subtensionValue),','''text = if (subtensionValue.isFinite()) String.format(Locale.US,
                                stringResource(if (angularUnit == AngularCorrectionUnit.MOA) R.string.format_moa_val else R.string.format_mil_val),
                                subtensionValue) else "—",'''))
changes.append(('                        value = subtensionValue,','                        value = if (subtensionValue.isFinite()) subtensionValue else 0.5f,'))
changes.append(('text = String.format(Locale.US, "%.2f s", elapsedSeconds),','text = if (elapsedSeconds.isFinite()) String.format(Locale.US, "%.2f s", elapsedSeconds) else "—",'))
changes.append(('                        text = if (isMetric) {','                        text = if (!estimateAvailable) "—" else if (isMetric) {'))
changes.append(('                enabled = estimatedSpeedMps > 0.1f','                enabled = estimateAvailable && !isStopwatchRunning && estimatedSpeedMps > 0.1f'))
proposal(p,changes)
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt'
proposal(p,[('import com.eli.ballisticspec.feature.sniper.ui.components.MovingTargetSpeedDialog\n','import com.eli.ballisticspec.feature.sniper.ui.components.MovingTargetSpeedDialogContent\n'),('                MovingTargetSpeedDialog(\n','                MovingTargetSpeedDialogContent(\n'),('                    estimatedSpeedMps = uiState.estimatedTargetSpeedMps,\n','                    estimatedSpeedMps = uiState.estimatedTargetSpeedMps,\n                    angularUnit = uiState.selectedReticle?.unit,\n')])
create('w12-ui-repair-transforms.json',(json.dumps(transforms,indent=2)+'\n').encode());print([(t['path'],t['after_sha256'])for t in transforms])
