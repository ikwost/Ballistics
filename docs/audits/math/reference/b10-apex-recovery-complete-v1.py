"""Append-only disposition and immutable preservation packet. Never rewrites history."""
from pathlib import Path
import hashlib,json,subprocess,sys,xml.etree.ElementTree as ET
R=Path.cwd(); H=R/'docs/audits/math/reference'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(p,b):
    with p.open('xb') as f:f.write(b)
def save(n,o):put(H/n,(json.dumps(o,indent=2)+'\n').encode())
base=json.loads((H/'b10-apex-recovery-baseline-pins-v1.json').read_text())
test='core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryApexOriginReachabilityTest.kt'
ref='core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryNearZeroReferenceTest.kt'
freeze=json.loads((H/'b10-apex-recovery-execution-freeze-v1.json').read_text())
def checks(group):
    changes=[p for p,s in base[group].items() if sha(R/p)!=s]
    return {'status':'PASS' if not changes else 'FAIL','count':len(base[group]),'changed':changes}
if sys.argv[1]=='docs':
    assert checks('production')['status']==checks('history')['status']=='PASS'
    assert sha(R/test)==freeze['candidate'];assert sha(R/ref)==freeze['reference_test']
    outcomes={}
    for label,count in [('apex-access',16),('reference',4)]:
        prefix='b10-apex-recovery-'+label+'-v1'
        out=json.loads((H/(prefix+'-exit.json')).read_text())
        assert out['native_exit']==0 and len(out['fresh_xml'])==1
        suite=ET.parse(H/(prefix+'-testDebugUnitTest.xml')).getroot()
        assert int(suite.attrib['tests'])==count and all(int(suite.attrib[k])==0 for k in ['failures','errors','skipped'])
        actual=list(H.glob(prefix+'-executed*.json'))
        assert actual and all(json.loads(p.read_text())['incremental'] is False for p in actual)
        selected=json.loads((H/(prefix+'-selected.json')).read_text())['selected_compilers']
        assert all(p['incremental'] is False for p in selected)
        outcomes[label]={'native_exit':0,'tests':count,'failures':0,'errors':0,'skipped':0,
                         'compiler_doFirst_records':[p.name for p in actual],
                         'selected_compilers':selected,'stdout':suite.findtext('system-out') or ''}
    save('b10-apex-recovery-execution-results-v1.json',{
        'classification':'FIRST_CORRECTED_COVERAGE; NO_REPRODUCTION in bounded successful cohort',
        'outcomes':outcomes,'total_selected_tests':20,'production_changes':False,
        'failed_launch':'apex-v1 native5/no fresh XML, NOT_EXECUTED',
        'original_fixture':'11/2 fixture-control FAIL/9 PASS retained; default IMPERIAL invalidated metre-cohort claim',
        'metric_cohorts_success':['normal100','normal200','slow_high_bc','fast_high_bc','high_sight'],
        'metric_cohorts_guarded':['fast_low_bc','slow_low_bc'],
        'reference':'frozen independent seven NORMAL/STRICT pairs converged; six interior/one high-sight boundary/zero origin maxima; no generator rerun',
        'reference_stdout':'NOT_RUN dedicated complete raw stdout missing; tool-observed native0/raw JSON/trials/environment retained',
        'all_input_transfer_bound':'NOT_RUN: no rigorous Double/RK4 -> Float theta -> semi-implicit table bound over all accepted successful inputs',
        'di_correctness':'NOT_RUN under invocation-only conditional Koin bypass',
        'runtime_allocation_field_device_final_reconciliation':'NOT_RUN'})
    prose='''

## B10 apex-origin evidence recovery, 2026-10-12

The literal table initializer omission remains an **UNVERIFIED_SOURCE_LEAD**: maxDevMeters starts at -999f and the first recorded origin is not a maximum candidate. No reachable successful wrong apex output has been demonstrated, so production is unchanged. Supported table clamps remain velocity 50..2000 m/s, G1 BC .01..1.5 and sight .1..10 inches; bore zero supports .001..3000 m with .0005 m residual. Sniper's separate solver already seeds its signed maximum from the represented origin. Continuous ascent reasoning does not establish a rigorous transfer through Double/RK4 bore search, Float theta and the Float semi-implicit table loop for every accepted successful input. That all-input transfer bound is NOT_RUN; this disposition does not assert universal unreachability or accuracy.

The fresh HIGH exact-candidate fixture review passed before this MEDIUM test/doc-only recovery. The [correction manifest](@REF@b10-apex-recovery-correction-manifest-v1.json), approved diff and execution freeze were created before new application outputs. Exact candidate SHA54A27655D0A1B61432080962D9CA0C2F144B0F1ECB594BC347BC7C465ED8D299 explicitly selects METRIC and separates controls into16 methods. Original SHA C9DADDE3CE1754900B36F1514BBF9681E42A3E008FC890B535E82CD14402A984 and original11 tests /2 fixture-control failures /9 PASS remain archived; source-default IMPERIAL prevented the original labelled metre cohort from establishing metric coverage. This corrects source-derived fixture assumptions only: no numerical oracle or tolerance changed. Low finite raw/clamped extremes compare the same fixed exception class/message and literal supported-bracket guard; .001 m passes the table minimum then hits the bore bracket guard. High finite extremes and raw zero sight retain successful exact equality controls.

Fresh [execution results](@REF@b10-apex-recovery-execution-results-v1.json) are16/16 apex fixture plus unchanged4/4 strict physical reference, two executed named-class native exits0, no errors/skips. This is **FIRST_CORRECTED_COVERAGE**, not a retrospective RED-to-GREEN numerical repair. Metric normal100/200, slow_high_bc, fast_high_bc and high_sight succeeded with signed apex at least the represented origin; fast_low_bc and slow_low_bc hit the existing trajectory reachability guard. Both imperial normal equivalents succeeded. Separate short/high-sight/low-long/custom request guards and six nonfinite rejections passed. No signed-apex failure was reproduced in these finite successful cohorts (**NO_REPRODUCTION**); guard outcomes are not apex-defect evidence. The initial native5 sandbox access denial has no fresh XML and is NOT_EXECUTED. Archived fresh XML precedes subsequent class execution; selected incremental=false compiler diagnostics and actual doFirst execution records remain distinct. Conditional invocation-only existing Koin compileSafety bypass leaves DI correctness NOT_RUN; runner summaries/excerpts are not complete Gradle stdout/stderr.

The previously frozen independent seven NORMAL/STRICT DOP853/Brent pairs converged: six interior maxima, one high-sight terminal boundary maximum, zero origin maxima. Their window is origin to first forward far-zero boundary, distinct from the table's extended maxDist+denseStep+1+step-overshoot or12-second horizon. The high-sight boundary cannot validate whole-table apex accuracy. Raw JSON, root trials, environment and tool-observed reference native0 are retained; dedicated complete reference stdout is NOT_RUN because it was not redirected. No old writing generator/compatibility capture class was imported or rerun. Unchanged normal100/200 engineering bounds remain apex distance1 m, apex height/far ordinate .002 m, near1/.25 m, with imperial conversions .9144/.0254; these two model fixtures confer no universal or field accuracy.

All750 production/configuration pins,5999 prior history pins, original test archive, six exact prephase doc prefixes and unrelated dirty diff are preserved. Original99/current102 matrices and Astra/Sol chronology remain historical. The protected near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4 and A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30) are immutable; earlier pending-review statements are chronological. A04 STOPPED3/inactive, A06 timing policies, runtime/allocation, empirical field accuracy, device lifecycle and final current-source reconciliation remain separate OPEN/NOT_RUN. Crucial device parity remains TODO after software; no emulator/ADB/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. Fresh combined HIGH review must close this recovery evidence; no production apex repair or universal PASS is claimed.
'''
    for p,s in base['docs'].items():
        path=R/p; assert sha(path)==s
        prefix=(H/('b10-apex-recovery-prefix-'+path.stem+'-v1.snapshot')).read_bytes()
        assert prefix==path.read_bytes()
        relative=Path(__import__('os').path.relpath(H,path.parent)).as_posix()+'/'
        with path.open('ab') as f:f.write(prose.replace('@REF@',relative).encode())
    print('Append complete: six exact prefixes preserved,20 selected PASS')
elif sys.argv[1]=='packet':
    preservation={'production':checks('production'),'history':checks('history'),
      'docs_prefix':{p:(R/p).read_bytes().startswith((H/('b10-apex-recovery-prefix-'+Path(p).stem+'-v1.snapshot')).read_bytes()) for p in base['docs']},
      'candidate_exact':sha(R/test)==freeze['candidate'],'reference_test_unchanged':sha(R/ref)==freeze['reference_test']}
    prior=json.loads((H/'b10-apex-review-packet-v1.json').read_text())
    resolved={}
    for p,s in prior['pins'].items():
        target=(H/'b10-apex-recovery-original-test-v1.snapshot') if p==test else ((R/p) if '/' in p else H/p)
        resolved[p]={'target':target.relative_to(R).as_posix(),'expected':s,'actual':sha(target),'matched':sha(target)==s,
                     'resolution':'archived original test; corrected live test intentionally changed' if p==test else 'immutable live history'}
    preservation['prior_packet_pin_resolution']={'count':len(resolved),'all_match':all(x['matched'] for x in resolved.values()),'pins':resolved}
    # Compare only unrelated tracked dirty hunks; six docs intentionally append.
    raw=(H/'b10-apex-recovery-baseline-raw-v1.diff').read_bytes()
    parts=raw.split(b'diff --git ')
    filtered=b''.join(b'diff --git '+x for x in parts[1:] if not any(x.startswith(('a/'+p+' ').encode()) for p in base['docs']))
    now=subprocess.check_output(['git','diff','--binary','--','.']+[':!'+p for p in base['docs']],stderr=subprocess.DEVNULL)
    preservation['unrelated_tracked_dirty_diff']={'status':'PASS' if filtered==now else 'FAIL'}
    put(H/'b10-apex-recovery-final-task-v1.diff',subprocess.check_output(['git','diff','--binary','--']+list(base['docs']),stderr=subprocess.DEVNULL))
    save('b10-apex-recovery-preservation-v1.json',preservation)
    assert preservation['production']['status']==preservation['history']['status']=='PASS'
    assert all(preservation['docs_prefix'].values()) and preservation['unrelated_tracked_dirty_diff']['status']=='PASS'
    assert preservation['prior_packet_pin_resolution']['all_match'] and preservation['candidate_exact'] and preservation['reference_test_unchanged']
    files=list(H.glob('b10-apex-recovery-*'))
    pins={p.relative_to(R).as_posix():sha(p) for p in files}
    pins.update({p:sha(R/p) for p in base['docs']});pins[test]=sha(R/test);pins[ref]=sha(R/ref)
    refs=['b10-apex-normal-raw-v1.json','b10-apex-strict-raw-v1.json','b10-apex-root-trials-v1.json','b10-apex-reference-environment-v1.json','b10-apex-reference-outcome-v1.json','b10-apex-protocol-v1.json','b10-apex-review-packet-v1.json']
    pins.update({(H/p).relative_to(R).as_posix():sha(H/p) for p in refs})
    save('b10-apex-recovery-review-packet-v1.json',{'status':'COMPLETE_EVIDENCE_AWAITS_FRESH_HIGH','writer_lease':'RELEASED at final handoff',
      'disposition':'UNVERIFIED_SOURCE_LEAD; finite-cohort NO_REPRODUCTION, no production patch',
      'coverage':'FIRST_CORRECTED_COVERAGE16 plus unchanged4 reference =20 PASS, two native exits0',
      'all_input_bound':'NOT_RUN; no rigorous transfer for every accepted successful input',
      'dedicated_reference_stdout':'NOT_RUN; missing capture acknowledged, retained tool/native0 and raw JSON',
      'original_fixture':'11/2 fixture failures/9 PASS historical and archived; no retcon',
      'production_changes':False,'pins':pins,'preservation':preservation,
      'remaining':'Fresh HIGH combined review; device/field/runtime/allocation/DI/current-source reconciliation NOT_RUN;A04/A06 separate'})
    print('PACKET',sha(H/'b10-apex-recovery-review-packet-v1.json'), '750 production/5999 history/41 prior pins preserved')
