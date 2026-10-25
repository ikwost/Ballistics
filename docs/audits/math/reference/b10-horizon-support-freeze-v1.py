"""Freeze all numerical criteria and exact new test before any outputs."""
from pathlib import Path
import hashlib,json,subprocess
R=Path.cwd();H=R/'docs/audits/math/reference';P='b10-horizon-support-'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f:f.write(b)
base=json.loads((H/(P+'baseline-pins-v1.json')).read_bytes())
for group in ['production','tests','history','docs']:assert all(sha(R/p)==s for p,s in base[group].items()),group
test=R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryTableHorizonBoundaryTest.kt'
put(H/(P+'frozen-test-v1.snapshot'),test.read_bytes())
out={'before_any_reference_or_app_outputs':True,'review_authorization':'Parent handoff: fresh HIGH horizon_support_plan PASS; not reviewer-authored artifact','generator':sha(H/(P+'reference-v1.py')),'protocol':sha(H/(P+'protocol-v1.json')),'test':{str(test.relative_to(R)).replace('\\','/'):sha(test)},'harness':sha(H/(P+'boundary-v1.init.gradle')),'baseline_manifest':sha(H/(P+'baseline-pins-v1.json')),'production_changes':False,'tests':'Two independent exact exception class/message assertions through original full path; FIRST_COVERAGE/compatibility, never RED-to-GREEN','representation':'Nominal versus binary32 velocity/BC/sight/zero and Float inches*2.54f/100f sight normalization are separate independent references; no simulated Float trajectory states','application_metadata':{'unitSystem':'METRIC','riserHeightInches':'0f','customDistances':[],'defaultPreset':'NATO_556_M855','bulletWeightGrains':'62f (defaultGrain=62)'},'strict_reference_4':'Previously fresh PASS unchanged; no rerun required absent concern','optional_usecase_recovery':'NOT_RUN; exact original utility guard supplies scoped coverage, no duplicated usecase suite','terminal_capture':'NOT_RUN; not required for wide-gap bounded model classification','di_correctness':'NOT_RUN invocation-only conditional existing Koin bypass','protected_packet_pins':{p:s for p,s in base['history'].items() if s in ['7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4','A1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E','C0AE2DEC4D534ABFAE0650F2775CC3D1AC25A9FC561049FB6AF7DC3955E36EC7']}}
assert len(out['protected_packet_pins'])==3
put(H/(P+'execution-freeze-v1.json'),(json.dumps(out,indent=2)+'\n').encode('utf-8'))
print('COLD FREEZE',out['generator'],out['protocol'],out['test'])
