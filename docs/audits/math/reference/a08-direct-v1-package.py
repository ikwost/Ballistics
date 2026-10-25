"""Create immutable prefix/history/byte proofs and the combined HIGH-review packet."""
from pathlib import Path
import hashlib, json, subprocess, re
root=Path.cwd(); ref=root/'docs/audits/math/reference'; prefix='a08-direct-v1'
def sha(data): return hashlib.sha256(data).hexdigest().upper()
def new(name,data):
    with (ref/name).open('xb') as file: file.write(data)
def jnew(name,value): new(name,(json.dumps(value,indent=2)+'\n').encode())
baseline=json.loads((ref/(prefix+'-baseline-pins.json')).read_text())
workspace=json.loads((ref/(prefix+'-workspace-history-pins.json')).read_text())
allowed={item['path'] for item in baseline[:3]+baseline[5:]}
changed=[]
for item in workspace:
    path=root/item['path']; assert path.is_file(),item['path']
    if sha(path.read_bytes())!=item['sha256']: changed.append(item['path'])
assert set(changed)==allowed,(set(changed)-allowed,allowed-set(changed))
prefix_proofs=[]
for item in baseline[5:]:
    original=(root/item['snapshot']).read_bytes(); current=(root/item['path']).read_bytes()
    assert current.startswith(original)
    prefix_proofs.append({'path':item['path'],'original_bytes':len(original),'before_sha256':sha(original),
        'after_sha256':sha(current),'prior_prefix_byte_identical':True,'append_bytes':len(current)-len(original)})
source=json.loads((ref/(prefix+'-execution-results.json')).read_text())['source_proofs']
for item in source: assert sha((root/item['path']).read_bytes())==item['after']
for item in json.loads((ref/(prefix+'-test-freeze.json')).read_text())['tests']:
    assert sha((root/item['path']).read_bytes())==item['sha256']
current_diff=subprocess.run(['git','diff','--no-ext-diff'],capture_output=True,check=True).stdout
new(prefix+'-after-full.diff',current_diff)
new(prefix+'-after-status.snapshot',subprocess.run(['git','status','--short'],capture_output=True,check=True).stdout)
def unrelated(data):
    parts=re.split(rb'(?=^diff --git )',data,flags=re.M)
    return b''.join(part for part in parts if not any(part.startswith(('diff --git a/'+path+' b/'+path).encode()) for path in allowed)).rstrip(b'\r\n')
before_diff=(ref/(prefix+'-before-full.diff')).read_bytes()
assert unrelated(before_diff)==unrelated(current_diff),'Unrelated inherited diff changed'
new(prefix+'-unrelated-before.diff',unrelated(before_diff))
new(prefix+'-unrelated-after.diff',unrelated(current_diff))
oldpaths={item['path'] for item in workspace}
newpaths=subprocess.run(['git','ls-files','--others','--exclude-standard'],capture_output=True,check=True).stdout.decode().splitlines()
unexpected=[path for path in newpaths if path not in oldpaths and prefix not in path]
assert not unexpected,unexpected
preservation={'six_document_prefixes':prefix_proofs,'source_exact_replacements':source,'all_baseline_files_checked':len(workspace),
    'historical_reference_files_byte_identical':sum(item['path'].startswith('docs/audits/math/reference/') for item in workspace),
    'only_baseline_changed_paths':changed,'unrelated_inherited_diff_byte_identical':True,
    'unrelated_diff_sha256':sha(unrelated(current_diff)),'unexpected_new_untracked_paths':unexpected,
    'nearzero_fresh_HIGH_packet_sha256':sha((ref/'b10-nearzero-execution-review-packet-v2.json').read_bytes()),
    'case_matrix_history':'original99/current102 unchanged; no historical rows edited; six full prefixes and every frozen historical file checked',
    'readonly_config_VM':'fresh baseline hashes retained','frozen_test_sources_unchanged':True,'fixture_corrections':[]}
assert preservation['nearzero_fresh_HIGH_packet_sha256']=='7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4'
jnew(prefix+'-preservation.json',preservation)
gates={}
for name in ['docs','okf']:
    data=json.loads((ref/(prefix+'-'+name+'-exit.json')).read_text()); gates[name]=data
    assert data['exit']==0
pin_paths=[path for path in ref.glob(prefix+'*') if path.is_file()]
pin_paths+=[root/item['path'] for item in baseline]
pin_paths+=[root/item['path'] for item in json.loads((ref/(prefix+'-test-freeze.json')).read_text())['tests']]
pins={str(path.relative_to(root)).replace('\\','/'):sha(path.read_bytes()) for path in pin_paths}
packet={'status':'bounded source/test/docs complete; fresh combined HIGH review pending; writer lease released on FINAL',
    'plan':'fresh HIGH timer_guard_source_plan PASS; three exact source pins matched before writes',
    'results':prefix+'-execution-results.json','preservation':prefix+'-preservation.json','gates':gates,
    'source_allowed_scope':'seven exact replacements across par dialog, two service entry guards and existing detector setters only; outside bytes identical',
    'native_results':'genuineRED53/36fail/17 baseline controls; unchangedGREEN53 plus compatibility31=84 PASS across nine final native exits0; no errors/skips',
    'not_executed':'sandbox denied and compiler validation attempts retained; no fresh XML, not RED',
    'fixtures':'unchanged; no corrections; no output-derived oracle or tolerance tuning',
    'clock_authority':'explicit ShadowSystemClock paired with bounded coroutine scheduler; no advanceUntilIdle; MAX5s then cancellation; strict inactivity>180000ms separate unchanged; modelMAX algebra separate from service nanoseconds',
    'no_new_deadline':'existing parMs-minus-monotonic-elapsed unchanged; no par+300 deadline/watchdog or A06 policy changes',
    'cost':'O(1) entry/setter guards; O(input length) decimal work outside PCM, no additional PCM traversal; measured performance/allocation NOT_RUN',
    'limits':'DI correctness under invocation-only conditional bypass NOT_RUN; physical device capture/foreground/notification/IME/cursor/lifecycle and empirical acoustic accuracy NOT_RUN, crucial device parity TODO after software; A04 STOPPED3/inactive/fullclass excluded; A06 policies OPEN; B10 apex-origin OPEN; final current-source reconciliation NOT_RUN',
    'historical_preservation':'six full byte prefixes, all baseline files/history and unrelated inherited diff verified; nearzero106PASS/HIGH packet7988184B intact; original99/current102 retained',
    'no_actions':'No emulator/ADB/ARTEMIS/install/reset/cache deletion/shared process kill/commit',
    'pins':pins}
jnew(prefix+'-combined-review-packet.json',packet)
print(json.dumps({'packet_sha256':sha((ref/(prefix+'-combined-review-packet.json')).read_bytes()),'pins':len(pins),'preservation':preservation},indent=2))
