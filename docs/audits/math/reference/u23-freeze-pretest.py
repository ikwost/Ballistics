"""Freeze U23 actual native expectations before observing unchanged production."""
from pathlib import Path
import hashlib
import json
import subprocess
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
sha = lambda p: hashlib.sha256(p.read_bytes()).hexdigest().upper()
expected = {
'core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt': '14CED6EAFCF01DDB68FDC75454D55E5CAD0DA1C9B638AEB1E38DCC44FA065542',
'core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticSpecTextField.kt': '6C188454C0666BA725F8D8CB79B444CF23AA13854D5E3DEC8A5810E5D1F8A76A',
'feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/components/BallisticTableSetupCard.kt': 'C19FBFBBCE809D82EC36F8C1AAB4241BA763275CA60BEDEAB93CCBED01C03495'}
for relative, digest in expected.items():
    path=root/relative; assert sha(path)==digest, relative
    with (ref/('u23-before-'+path.name+'.snapshot')).open('xb') as stream: stream.write(path.read_bytes())
delta=subprocess.run(['git','diff','--',*expected],capture_output=True,check=True)
with (ref/'u23-baseline-owned-targets.diff').open('xb') as stream: stream.write(delta.stdout)
status=subprocess.run(['git','status','--porcelain=v1','-uno'],capture_output=True,check=True)
with (ref/'u23-baseline-tracked-status.txt').open('xb') as stream: stream.write(status.stdout)
tests=['app/src/test/java/com/eli/ballisticspec/ui/fields/BallisticUnitTextFieldBoundaryTest.kt',
       'app/src/test/java/com/eli/ballisticspec/ui/fields/BallisticSetupUnitBoundaryTest.kt']
for relative in tests:
    path=root/relative
    with (ref/('u23-predeclared-'+path.name+'.snapshot')).open('xb') as stream: stream.write(path.read_bytes())
for name in ['u23-field-red','u23-setup-red']:
    template=(ref/'w07-native-resumption-red.init.gradle').read_bytes()
    with (ref/(name+'.init.gradle')).open('xb') as stream: stream.write(template.replace(b'w07-native-resumption-red',name.encode('ascii')))
plan={'status':'U23 regression-only predeclared before outputs; production frozen.', 'source_expected':expected,
      'field_fixture':'SDK34 mdpi NATIVE; three separate finite typed25 imperial conversions returning NaN/+Inf/-Inf: no emission/raw25 retained/validateDisplay observed/canonical10 retained/recover26. First old callback rejection assertion precedes later raw/recovery; report first-failure attribution.',
      'field_controls':'German25,5 -> raw25.5 exact finite callback; minus/multiple dot no callback; 2. canonical echo retains dot; reset/externalcanonical/unit replacement format without callback; externalNaN/+Inf/-Inf separate display/validator controls; typedNaN/Infinity letters filtered empty not nonfinite canonical RED. No new cursor/state/reset policy.',
      'setup_fixture':'Actual BallisticTableSetupCard advanced route/callback actions, LocaleUS %.0f: 800.25mps canonicalbits retained, display800metric/2625fps, no UpdateMV on mount/actualunit toggles; finite metric801.5 emits exact801.5mps; imperial2800fps emits literal853.44f mps bits under existing .3048f coefficient. Independent literal/rounding controls, not new conversion accuracy.',
      'tests':[{'path':p,'sha256':sha(root/p)} for p in tests],
      'preservation':'UnitText/externally changed SpecText/Setup/U20 converter, API/schema/resources/build unchanged; targeted dirty baseline recorded without restoring edits. No emulator/device; initial reference coverage controls may PASS.',
      'harness':'Same invocation-only early incremental=false and conditional already applied appKoin safety bypass, fresh CREATE_NEW leaves. Actual doFirst required; DI safety NOT_RUN. Logs explicit UTF8 no BOM, XML original byte copies immediately.'}
with (ref/'u23-predeclared-plan.json').open('xb') as stream: stream.write((json.dumps(plan,indent=2)+'\n').encode('utf-8'))
print('U23 predeclared plan and unchanged source snapshots frozen.')
