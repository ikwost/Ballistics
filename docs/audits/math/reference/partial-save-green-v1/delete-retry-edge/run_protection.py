"""Fixed 22-class protection continuation; stop at first non-PASS; parent owns native dispatch."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path
ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
FIXED = ['protection-SettingsViewModelTest', 'protection-SettingsScreenTest', 'protection-FavoritesViewModelTest', 'protection-AddEditProfileViewModelTest', 'protection-ProfileAsyncPublicationTest', 'protection-ProfileInitializationSaveEligibilityTest', 'protection-ProfileConstructorDefaultSaveCompatibilityTest', 'protection-ProfileImageCleanupLivenessTest', 'protection-ProfileDraftStabilityCoherenceTest', 'protection-SelectActiveProfileUseCaseTest', 'protection-SaveFavoriteProfileUseCaseTest', 'protection-DeleteFavoriteProfileUseCaseTest', 'protection-ResetUserSettingsUseCaseTest', 'protection-ChangeTargetMeasurementUnitUseCaseTest', 'protection-ChangeTargetDistanceUnitUseCaseTest', 'protection-ChangeTargetTurretIncrementUseCaseTest', 'protection-TargetAnalysisViewModelTest', 'protection-TargetDomainStateHolderTest', 'protection-TargetCalibrationMappersTest', 'protection-ShotTimerViewModelTest', 'protection-UnitSystemInvariantsIntegrationTest', 'protection-VelocityStringBoundaryTest']
prepared = json.loads((LEAF / 'protection-prepared4.json').read_text(encoding='utf-8'))
def verify(row):
    raw = (ROOT / row['path']).read_bytes()
    assert len(raw) == row['bytes'] and hashlib.sha256(raw).hexdigest().upper() == row['sha256'], row['path']
for row in prepared['source_pins']:
    verify(row)
for name in ['owned_pins', 'owned_archive', 'selectors', 'root_selectors', 'green_batch']:
    verify(prepared[name])
for row in json.loads((ROOT / prepared['owned_pins']['path']).read_text(encoding='utf-8')):
    verify(row)
selectors = json.loads((LEAF / 'protection-native-selectors.json').read_text(encoding='utf-8'))
assert list(selectors) == FIXED and len(FIXED) == 22
for key in FIXED:
    assert selectors[key]['stage'] == 'protection' and '*' not in selectors[key]['class'] and '?' not in selectors[key]['class']
    assert not any(LEAF.glob(key + '-green-attempt1-*')), 'Fresh labels required: ' + key
results = []
for key in FIXED:
    attempt = key + '-green-attempt1'
    proc = subprocess.run([sys.executable, '-B', str(LEAF / 'capture_prepared4.py'), 'run', attempt, key], cwd=ROOT, capture_output=True)
    for channel in ['stdout', 'stderr']:
        with (LEAF / (attempt + '-orchestrator.' + channel + '.txt')).open('xb') as out:
            out.write(getattr(proc, channel))
    path = LEAF / (attempt + '-execution.json')
    execution = json.loads(path.read_text(encoding='utf-8')) if path.is_file() else {}
    xml = execution.get('xml') or {}
    suite = xml.get('suite') or {}
    passed = (proc.returncode == 0 and execution.get('runner_exit') == 0 and execution.get('outcome') == 'PASS'
        and xml.get('fresh') is True and int(suite.get('tests', 0)) > 0
        and all(suite.get(k) == '0' for k in ['failures', 'errors', 'skipped'])
        and execution.get('source_pins_unchanged') is True and execution.get('preservation_pass') is True)
    row = dict(key=key, attempt=attempt, capture_exit=proc.returncode, runner_exit=execution.get('runner_exit'),
        outcome=execution.get('outcome'), fresh_xml=xml.get('fresh'), suite=suite,
        source_pins_unchanged=execution.get('source_pins_unchanged'), preservation_pass=execution.get('preservation_pass'), accepted=passed)
    results.append(row)
    print(json.dumps(row), flush=True)
    if not passed:
        with (LEAF / 'protection-batch-execution.json').open('x', encoding='utf-8', newline='\n') as out:
            json.dump(dict(outcome='NOT_PASS', stopped_at=key, results=results), out, indent=2)
            out.write('\n')
        sys.exit(1)
with (LEAF / 'protection-batch-execution.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(dict(outcome='PASS', classes=len(results), cases=sum(int(row['suite']['tests']) for row in results), results=results), out, indent=2)
    out.write('\n')
print('Protection: 22 named classes PASS; case count recorded from fresh XML.', flush=True)
