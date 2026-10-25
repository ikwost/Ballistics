"""Apply only reviewed byte replacements; retain newline encoding and all outside bytes."""
from pathlib import Path
import hashlib, json

ROOT = Path.cwd()
REF = ROOT / 'docs/audits/math/reference'
BASE = 'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/'
operations = []
def patch(relative, expected_hash, edits):
    path = ROOT / relative
    original = path.read_bytes()
    assert hashlib.sha256(original).hexdigest().upper() == expected_hash
    newline = '\r\n' if b'\r\n' in original else '\n'
    current = original
    for old, new in edits:
        old_bytes = old.replace('\n', newline).encode('utf-8')
        new_bytes = new.replace('\n', newline).encode('utf-8')
        assert current.count(old_bytes) == 1, (relative, old)
        current = current.replace(old_bytes, new_bytes, 1)
        operations.append({'path':relative, 'old':old, 'new':new})
    path.write_bytes(current)

patch(BASE+'ui/components/ParTimeDialog.kt', '48CB78A56101E7149B6754421C2FAFCAF631C424AE3A8ECD2032FCC5192FBE85', [
    ('import java.util.Locale', 'import java.math.BigDecimal\nimport java.math.RoundingMode\nimport java.util.Locale'),
    ('mutableStateOf(if (currentParTimeMillis != null) String.format(Locale.US, "%.2f", currentParTimeMillis / 1000.0) else "")',
     'mutableStateOf(currentParTimeMillis?.let(::formatParSeconds) ?: "")'),
    ('        onConfirm = {\n            val cleaned = textValue.replace(\',\', \'.\').trim()\n            val parsed = cleaned.toDoubleOrNull()\n            val parMs = if (parsed != null && parsed > 0.0) (parsed * 1000).toLong() else null',
     '        confirmEnabled = textValue.isBlank() || parseParMillis(textValue) != null,\n        onConfirm = confirm@ {\n            val parMs = if (textValue.isBlank()) null else parseParMillis(textValue) ?: return@confirm'),
    ('@Preview(name = "Light Mode", showBackground = true)',
     'private fun formatParSeconds(millis: Long): String =\n    BigDecimal.valueOf(millis, 3).stripTrailingZeros().toPlainString()\n\nprivate fun parseParMillis(raw: String): Long? = try {\n    val millis = BigDecimal(raw.trim().replace(\',\', \'.\')).movePointRight(3)\n    if (millis < BigDecimal.ONE || millis > BigDecimal.valueOf(Long.MAX_VALUE)) null\n    else millis.setScale(0, RoundingMode.DOWN).longValueExact()\n} catch (_: NumberFormatException) {\n    null\n} catch (_: ArithmeticException) {\n    null\n}\n\n@Preview(name = "Light Mode", showBackground = true)')
])
patch(BASE+'service/ShotTimerService.kt', '9ADD4E7BC66783CC127E3196B0C329304230F164EB6FDD123BEBA0A07897B40D', [
    ('    fun startSensitivityMonitoring(sensitivity: Float) {\n        shotDetector.sensitivityThreshold = sensitivity',
     '    fun startSensitivityMonitoring(sensitivity: Float) {\n        if (!sensitivity.isFinite()) return\n        shotDetector.sensitivityThreshold = sensitivity'),
    ('    ) {\n        stageJob?.cancel()\n        shotsList.clear()',
     '    ) {\n        if (!sensitivity.isFinite() || lockoutMs < 0 || (parTimeMs != null && parTimeMs < 0L)) return\n        stageJob?.cancel()\n        shotsList.clear()')
])
patch(BASE+'audio/ShotDetector.kt', '880D1732A62400961F5BEA021764970F31C3E4FD0263B3A2069F44141C62D4AF', [
    ('    @Volatile var sensitivityThreshold: Float = 0.80f\n    @Volatile var echoLockoutMs: Int = 100',
     '    @Volatile var sensitivityThreshold: Float = 0.80f\n        set(value) {\n            if (value.isFinite()) field = value\n        }\n    @Volatile var echoLockoutMs: Int = 100\n        set(value) {\n            if (value >= 0) field = value\n        }')
])
with (REF/'a08-direct-v1-exact-operations.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(operations, out, indent=2); out.write('\n')
