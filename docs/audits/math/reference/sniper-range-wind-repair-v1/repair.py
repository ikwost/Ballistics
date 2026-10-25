from pathlib import Path
root=Path.cwd()
base=root/'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui'
packet=Path(__file__).parent
def edit(path, changes):
    raw=path.read_bytes(); (packet/('before-'+path.name+'.snapshot')).write_bytes(raw)
    s=raw.decode('utf-8')
    for old,new in changes:
        old=old.replace('\r\n','\n') if '\r\n' not in s else old
        assert s.count(old)==1,(path,old,s.count(old))
        s=s.replace(old,new)
    path.write_bytes(s.encode('utf-8'))
edit(base/'SniperViewModel.kt',[
('val newAzimuth = sensorSnapshot.azimuthHeadingDegrees','val newAzimuth = sensorSnapshot.azimuthHeadingDegrees\n                    if (!newPitch.isFinite() || !newAzimuth.isFinite()) return@collect'),
('val rangeMeters = bleData?.targetRangeMeters ?: return@collect','val rangeMeters = bleData?.targetRangeMeters ?: return@collect\n                    if (!validRange(rangeMeters)) return@collect'),
('val nextTarget = updatedTargets[nextIdx]','val nextTarget = updatedTargets[nextIdx]\n                        if (!validTarget(nextTarget.distanceMeters, nextTarget.lookAngleDegrees, nextTarget.azimuthDegrees)) return@collect'),
('is SniperUiAction.UpdateDistance -> {','is SniperUiAction.UpdateDistance -> {\n                if (!validRange(action.distanceMeters)) return'),
('is SniperUiAction.UpdateLookAngle -> {','is SniperUiAction.UpdateLookAngle -> {\n                if (!action.degrees.isFinite()) return'),
('is SniperUiAction.UpdateAzimuthHeading -> {','is SniperUiAction.UpdateAzimuthHeading -> {\n                if (!action.degrees.isFinite()) return'),
('is SniperUiAction.AddRangeCardTarget -> {','is SniperUiAction.AddRangeCardTarget -> {\n                if (!validRange(action.distanceMeters) || !action.lookAngleDegrees.isFinite()) return'),
('is SniperUiAction.SelectRangeCardTarget -> {','is SniperUiAction.SelectRangeCardTarget -> {\n                val candidate = _uiState.value.rangeCardTargets.find { it.id == action.targetId }\n                if (candidate != null && !validTarget(candidate.distanceMeters, candidate.lookAngleDegrees, candidate.azimuthDegrees)) return'),
('is SniperUiAction.LoadMatchStageTargets -> {','is SniperUiAction.LoadMatchStageTargets -> {\n                if (action.targets.any { !validTarget(it.distanceMeters, it.inclinationDegrees, it.azimuthDegrees) }) return'),
('val newDist = (current + action.deltaMeters).coerceIn(10.0f, 3000.0f)','if (!current.isFinite() || !action.deltaMeters.isFinite()) return\n                val newDist = (current + action.deltaMeters).coerceIn(10.0f, 3000.0f)'),
('is SniperUiAction.SelectStageTarget -> {\r\n                val target = _uiState.value.stageTargets.find { it.id == action.targetId }','is SniperUiAction.SelectStageTarget -> {\r\n                val target = _uiState.value.stageTargets.find { it.id == action.targetId }\n                if (target != null && !validTarget(target.distanceMeters, target.lookAngleDegrees, target.azimuthHeadingDegrees)) return'),
('is SniperUiAction.AddStageTarget -> {','is SniperUiAction.AddStageTarget -> {\n                if (!validTarget(action.target.distanceMeters, action.target.lookAngleDegrees, action.target.azimuthHeadingDegrees)) return'),
('    private var stopwatchJob: Job? = null','    private fun validRange(distanceMeters: Float): Boolean = distanceMeters.isFinite() && distanceMeters > 0f\n\n    private fun validTarget(distanceMeters: Float, incline: Float, azimuth: Float): Boolean =\n        validRange(distanceMeters) && incline.isFinite() && azimuth.isFinite()\n\n    private var stopwatchJob: Job? = null')])
edit(base/'components/MultiTargetRangeCardView.kt',[
('import kotlin.math.roundToInt','import kotlin.math.roundToInt\nimport java.util.Locale'),
('''val distLabel = if (isMetric) {
                        "${target.distanceMeters.roundToInt()}m"
                    } else {
                        "${UnitConverterUtil.convertMetersToYards(target.distanceMeters).roundToInt()}yd"
                    }'''.replace('\n','\r\n'),'val distLabel = rangeLabel(target.distanceMeters, isMetric)'),
('                onAddTarget(nameInput, distMeters, angle)','                if (!rawDist.isFinite() || rawDist <= 0f || !distMeters.isFinite() || distMeters <= 0f || !angle.isFinite()) return@BallisticSpecDialog\n                onAddTarget(nameInput, distMeters, angle)')])
p=base/'components/MultiTargetRangeCardView.kt'
with p.open('ab') as f: f.write('''
private fun rangeLabel(distanceMeters: Float, isMetric: Boolean): String {
    val suffix = if (isMetric) "m" else "yd"
    if (!distanceMeters.isFinite() || distanceMeters <= 0f) return "\\u2014$suffix"
    val converted = if (isMetric) distanceMeters else UnitConverterUtil.convertMetersToYards(distanceMeters)
    if (converted.isFinite() && converted.toDouble() < Int.MAX_VALUE.toDouble()) {
        return "${converted.roundToInt()}$suffix"
    }
    val wide = if (isMetric) distanceMeters.toDouble() else distanceMeters.toDouble() / 0.9144
    return String.format(Locale.US, "%.3e%s", wide, suffix)
}
'''.encode())
edit(base/'components/SniperHudLayouts.kt',[('activeTargetId = uiState.activeStageTargetId','activeTargetId = uiState.activeTargetId')])
edit(base/'components/WindRoseDial.kt',[('avgSpeedMps, avgSpeedMps * 1.5f)','avgSpeedMps, windBracket.speedGustMps)')])
print('Four approved production files repaired')
