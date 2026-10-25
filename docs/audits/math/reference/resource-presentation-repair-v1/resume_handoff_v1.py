"""Create-new final concrete preservation/evidence packet; no scan publication."""
from pathlib import Path
import json,hashlib,subprocess,xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[5];OUT=Path(__file__).resolve().parent
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def new(name,data):
    # Continue the interrupted packet: these four immutable leaves already exist.
    if name in {'resume-native-parity-v1.xml','resume-final-v1.diff','resume-final-v1.staged.diff','resume-final-v1.status'} and (OUT/name).exists():
        if name=='resume-native-parity-v1.xml':assert (OUT/name).read_bytes()==data
        return
    with (OUT/name).open('xb') as f:f.write(data)
def dump(name,data):new(name,(json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode('utf-8'))
baseline=json.loads((OUT/'baseline-pins.json').read_text())
patch=json.loads((OUT/'resume-patch-v1.json').read_text())
allowed={r['path']:r['after_sha256'] for r in patch['files_changed']}
assert len(allowed)==75
changed=[p for p,h in baseline.items() if not (ROOT/p).is_file() or sha(ROOT/p)!=h]
assert set(changed)==set(allowed),(set(changed)-set(allowed),set(allowed)-set(changed))
for p,h in allowed.items():assert sha(ROOT/p)==h,p
test=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
assert sha(test)==patch['test_sha256']
parity=ROOT/'app/src/test/java/com/eli/ballisticspec/util/AllLanguagesStringParityTest.kt'
assert parity.read_bytes()==(OUT/'before/AllLanguagesStringParityTest.kt').read_bytes()
result=ROOT/'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.util.AllLanguagesStringParityTest.xml'
s=ET.fromstring(result.read_bytes());assert s.attrib['failures']=='0' and s.attrib['errors']=='0'
new('resume-native-parity-v1.xml',result.read_bytes())
owned=json.loads((OUT/'checkpoint-owned-pins.json').read_text())
owned_changed=[p for p,h in owned.items() if not (ROOT/p).is_file() or sha(ROOT/p)!=h]
assert owned_changed==[str(test.relative_to(ROOT)).replace('\\','/')],owned_changed
for name,args in [('status',['status','--porcelain=v1','-uall']),('diff',['diff','--binary']),('staged',['diff','--cached','--binary'])]:
    data=subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.DEVNULL)
    new('resume-final-v1.'+('diff' if name=='diff' else 'staged.diff' if name=='staged' else 'status'),data)
bompaths=['compat-HitFactorScoreTest-runner.txt','compat-HitFactorTimeBoundaryTest-runner.txt','compat-HitFactorUseCasesTest-runner.txt','compat-HitFactorViewModelTest-runner.txt','green-runner.txt','red-normal-elevated-runner.txt','red-normal-runner.txt']
baseline_bom=[]
for name in bompaths:
    p='docs/audits/math/reference/hitfactor-share-long-v1/'+name
    assert sha(ROOT/p)==baseline[p]
    assert (ROOT/p).read_bytes().startswith((b'\xef\xbb\xbf',b'\xff\xfe',b'\xfe\xff'))
    baseline_bom.append({'path':p,'sha256':sha(ROOT/p),'inherited_unchanged':True})
dump('resume-completion-v1.json',{
 'status':'IMPLEMENTATION_COMPLETE_PENDING_FRESH_HIGH_REVIEW',
 'global_writer_released':True,
 'test_source_sha256':sha(test),
 'resource_named_nodes_changed':254,'resource_files_changed':75,
 'full_155_copy_oracle_cases':155,'serbian_typed_cases':64,'serbian_restored_nodes':99,
 'preexisting_xml_attributes_and_outside_node_bytes_preserved':True,
 'baseline_file_count':len(baseline),'baseline_unchanged_files':len(baseline)-len(changed),
 'baseline_changed_only_approved75_XML':changed,
 'checkpoint_owned99_changes_only_authorized_semantic_test':owned_changed,
 'existing_dirty_parity_test_preserved':True,
 'native_commands':[
 {'command':'& ./scripts/agent/run_test.ps1 -Class ResourcePresentationSemanticTest -Module :app -q','attempt':'sandbox prerequisite','tool_exit':1,'result':'NOT_RED; Gradle launch AccessDenied; no executed test XML'},
 {'command':'& ./scripts/agent/run_test.ps1 -Class ResourcePresentationSemanticTest -Module :app -q','attempt':'RED normal escalation','native_exit':1,'tests':7,'failures':6,'archive':'resume-native-red-v1.xml'},
 {'command':'& ./scripts/agent/run_test.ps1 -Class ResourcePresentationSemanticTest -Module :app -q','attempt':'GREEN same frozen test normal escalation','native_exit':0,'tests':7,'failures':0,'archive':'resume-native-green-v1.xml'},
 {'command':'& ./scripts/agent/run_test.ps1 -Class AllLanguagesStringParityTest -Module :app -q','native_exit':0,'suite':s.attrib,'archive':'resume-native-parity-v1.xml'},
 {'command':'& ./scripts/agent/verify_strings.ps1','native_exit':0,'files':75,'keys':760},
 {'command':'& ./scripts/agent/verify_docs.ps1','native_exit':1,'failures':7,'classification':'unchanged inherited BOM findings after capture-extension correction'}],
 'baseline_docs_BOM_failures':baseline_bom,
 'correction_chronology':[{'issue':'Fresh Git diff capture used .txt, leading docs scanner to treat embedded historical references as current documentation.','correction':'Renamed unchanged bytes to resume-before-v1.diff and resume-before-staged-v1.diff; retained failing first docs log; second docs gate only seven unchanged baseline BOM findings.'},{'issue':'Initial final packet attempt assumed inherited BOMs were UTF8; actual inherited log BOM is UTF16.','correction':'Preserved every inherited byte; adjusted evidence classification to detect UTF8/UTF16 BOMs; continued missing packet leaves without replacing already created snapshots.'}],
 'runner_output_limit':'Runner logs contain runner-returned output and last35 failing Gradle lines; full Gradle stdout/stderr NOT_AVAILABLE. Test-result XML archived verbatim.',
 'normal_native_harness':'No init scripts, DI bypass, emulator, ADB, installation, cache removal, commit, scan publication or attestation publication.',
 'scientific_device_accuracy':'UNVERIFIED','native_speaker_translation_quality':'UNVERIFIED',
 'real_hardware_validation':'TODO after software evidence; software compiled-resource/format checks do not establish rendering, bidi, IME or device accuracy.',
 'next':'Parent schedule fresh HIGH semantic whole75XML/allcaseIDs review; parent-owned documentation/localization recorder and current scan publication remain outstanding.'})
pins={str(p.relative_to(ROOT)).replace('\\','/'):sha(p) for p in OUT.rglob('*') if p.is_file()}
pins.update(allowed);pins[str(test.relative_to(ROOT)).replace('\\','/')]=sha(test)
dump('resume-owned-final-pins-v1.json',pins)
print('IMPLEMENTATION_COMPLETE_PENDING_FRESH_HIGH_REVIEW; writer released; baseline7114 unchanged/75approvedXML; checkpoint98 unchanged/test authorized; native semantic7GREEN/parity'+s.attrib['tests']+'GREEN; verify_stringsPASS75/760; docsFAIL1 seven inherited BOM.')
for name in ['resume-completion-v1.json','resume-owned-final-pins-v1.json','resume-native-red-v1.xml','resume-native-green-v1.xml','resume-native-parity-v1.xml']:
    print(name+' SHA256 '+sha(OUT/name))
