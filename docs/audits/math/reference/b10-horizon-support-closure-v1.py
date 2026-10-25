"""Append-only documentary closure; never execute math generators or Gradle."""
from pathlib import Path
import hashlib, json, subprocess, difflib, sys

R=Path.cwd(); H=R/'docs/audits/math/reference'; P='b10-horizon-support-'; C=P+'closure-'
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def put(n,b):
    with (H/(C+n)).open('xb') as f: f.write(b)
def save(n,o): put(n,(json.dumps(o,indent=2)+'\n').encode('utf-8'))
def get(n): return json.loads((H/n).read_bytes())
B=get(P+'baseline-pins-v1.json'); I=get(C+'inherited-pins-v1.json')
docs=list(B['docs'])

def verify(stage):
    result={}
    for kind in ['production','tests','history']:
        failures=[p for p,s in B[kind].items() if not (R/p).is_file() or sha(R/p)!=s]
        result[kind]={'count':len(B[kind]),'failures':failures}
    failures=[p for p,s in I.items() if not (R/p).is_file() or sha(R/p)!=s]
    result['inherited_artifacts']={'count':len(I),'failures':failures}
    prefixes={}
    for p in docs:
        old=(H/(P+'prefix-'+Path(p).stem+'-v1.snapshot')).read_bytes()
        current=(R/p).read_bytes()
        prefixes[p]={'prefix_bytes':len(old),'exact_prefix':current.startswith(old),'added_bytes':len(current)-len(old)}
    result['prefixes']=prefixes
    frozen=get(P+'execution-freeze-v1.json')
    result['execution_freeze']={'generator':sha(H/(P+'reference-v1.py'))==frozen['generator'],
        'protocol':sha(H/(P+'protocol-v1.json'))==frozen['protocol'],
        'tests':{p:sha(R/p)==s for p,s in frozen['test'].items()},
        'frozen_test_bytes':(H/(P+'frozen-test-v1.snapshot')).read_bytes()==(R/next(iter(frozen['test']))).read_bytes()}
    def unrelated(b):
        sections=b.split(b'diff --git ')
        return b'diff --git '.join([sections[0]]+[s for s in sections[1:] if s.split(b'\n',1)[0].decode('utf-8').split(' b/',1)[-1] not in docs])
    fresh=subprocess.check_output(['git','diff','--binary'],stderr=subprocess.DEVNULL)
    result['unrelated_dirty_diff_exact']=unrelated(fresh)==unrelated((H/(C+'initial-raw-v1.diff')).read_bytes())
    result['status']='PASS' if all(not result[k]['failures'] for k in ['production','tests','history','inherited_artifacts']) and all(x['exact_prefix'] for x in prefixes.values()) and all(result['execution_freeze']['tests'].values()) and result['execution_freeze']['generator'] and result['execution_freeze']['protocol'] and result['execution_freeze']['frozen_test_bytes'] and result['unrelated_dirty_diff_exact'] else 'FAIL'
    save(stage+'-preservation-v1.json',result)
    assert result['status']=='PASS', result
    return result

if sys.argv[1]=='append':
    verify('before')
    text='''

## B10 two-fixture horizon support classification, 2026-10-12

The frozen [horizon protocol]({ref}b10-horizon-support-protocol-v1.json) extends the earlier zero-only independent references to the requested stations and 12-second window. Both METRIC fixtures use G1 BC .01, sight .1 inches, riser0, default preset/62 grains and no custom distances. Fast2000 m/s requests25/45.5/50/100/200/300 m; slow50 m/s requests1.2/25/50/100/200/300 m. The prior zero-only roots established zero solvability, not whole-table reachability or a whole-table apex oracle. The table extends its apex window to maxDist+denseStep+1 (303.5 m here), subject to12 seconds and last-step overshoot;303.5 m is not a requested station.

The [independent outcome]({ref}b10-horizon-support-reference-outcome-v1.json) passes all four NORMAL/STRICT pairs: two nominal and two separately solved binary32-represented input cohorts. DOP853/Brent uses the pinned G1 table, rho1.225 kg/m3, sound340.29 m/s, gravity9.80665 m/s2 and BC-unit703.0695796391593 kg/m2, with frozen provenance, roots and convergence limits. All states remain finite with positive forward velocity and finite nonnegative drag; no convergence violations occur. STRICT nominal fast x(12)=269.41773435415496 m (30.58226564584504 m below300), represented269.41772903455524 m; both reach25/45.5/50/100/200, not300 m. STRICT nominal slow x(12)=103.57332356232234 m, represented103.57332187338842 m; both reach their represented zero/25/50/100, not200/300 m. All have terminal time12 s and wide separation from the frozen299 m classification boundary. Complete redirected native reference stdout/stderr, native exit0, environment, root trials and raw NORMAL/STRICT arrays are retained; no generator or tolerance was rewritten or rerun during documentation closure.

Fresh original full-path [application execution]({ref}b10-horizon-support-boundary-access-v1-exit.json) is2/2 PASS, native0, no failures/errors/skips, XML timestamp2026-10-12T12:07:28.422Z. The previously frozen BallisticTrajectoryTableHorizonBoundaryTest source asserts exact java.lang.IllegalStateException and message "Trajectory did not reach every requested distance within 12 seconds" for each fixture. Bore solving returns; the final all-target check fails before result/apex publication. This is FIRST_COVERAGE/compatibility of existing guards, not RED-to-GREEN or a production repair. Initial access-denied native5/no fresh XML remains NOT_EXECUTED. Three actual incremental=false compiler doFirst records establish execution; selected diagnostics are separately preserved. Invocation-only conditional existing Koin compileSafety bypass leaves DI correctness NOT_RUN. Runner logs contain summaries/emitted excerpts, not complete Gradle stdout/stderr.

This closes only the two-fixture support lead as bounded independent nominal-model horizon nonreachability with represented-input corroboration, consistent with the observed application guards. It does not prove permanent physical impossibility, reproduce the Float terminal state or establish the causal Float guard boundary. Application terminal capture and optional use-case recovery are NOT_RUN. The apex-origin omission and rigorous all-accepted-input Double/RK4-to-Float transfer remain UNVERIFIED_SOURCE_LEAD; no successful wrong apex is demonstrated and production is unchanged. Original99/current102 matrices, near-zero106 PASS/HIGH packet7988184BA99CC796FCA8E28E5D02377DCDCB20DED3253A5CA548022243F5ACA4, A08 HIGH closed packetA1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E (original84 plus stable30), and apex-recovery packetC0AE2DEC4D534ABFAE0650F2775CC3D1AC25A9FC561049FB6AF7DC3955E36EC7 remain immutable chronological history. Six old doc prefixes,750 production/config pins,215 existing test pins and6032 historical leaves are preserved; historical packet document pins resolve to exact byte archives, not rewritten packets.

Fresh combined HIGH closure review is pending. Wider all-case/current-source reconciliation, performance/timing/allocation, empirical field accuracy and device lifecycle remain unfinished/NOT_RUN. A04 STOPPED3/inactive and A06 timing policies remain separate. Crucial device near-zero/table/units/export and other repaired software parity remains TODO after software work. No emulator/ADB/device/ARTEMIS/install/reset/whole-file restore/cache deletion/shared process kill/unfiltered Gradle/commit ran. This is bounded science/evidence disposition, not universal accuracy or complete audit closure. Final gate outcomes/preservation and the immutable review packet will be separate new artifacts after archives are complete.
'''
    additions={}
    for p in docs:
        relative=Path(__import__('os').path.relpath(H,(R/p).parent)).as_posix()+'/'
        addition=text.format(ref=relative).encode('utf-8')
        with (R/p).open('ab') as f: f.write(addition)
        additions[p]=sha(R/p)
        put('final-'+Path(p).stem+'-v1.snapshot',(R/p).read_bytes())
    delta=''
    for p in docs:
        before=(H/(P+'prefix-'+Path(p).stem+'-v1.snapshot')).read_bytes().decode('utf-8')
        after=(R/p).read_bytes().decode('utf-8')
        delta+=''.join(difflib.unified_diff(before.splitlines(True),after.splitlines(True),fromfile=p+' (frozen prefix)',tofile=p))
    put('doc-append-v1.diff',delta.encode('utf-8'))
    save('final-doc-pins-v1.json',additions)
    verify('after')
    # Historical document/source pins may refer to prior authorized epochs.
    lookup={}
    for p,s in I.items(): lookup.setdefault(s,[]).append(p)
    resolutions={}
    for packet in get(P+'execution-freeze-v1.json')['protected_packet_pins']:
        data=json.loads((R/packet).read_bytes()); rows=[]
        for p,s in data['pins'].items():
            current=(R/p).is_file() and sha(R/p)==s
            archives=[] if current else [a for a in lookup.get(s,[]) if sha(R/a)==s]
            rows.append({'path':p,'sha256':s,'current_exact':current,'exact_archives':archives})
        resolutions[packet]={'pin_count':len(rows),'unresolved':[x for x in rows if not x['current_exact'] and not x['exact_archives']],'pins':rows}
    save('old-packet-resolution-v1.json',resolutions)
    assert all(not x['unresolved'] for x in resolutions.values()), 'unresolved old packet pins'
    print('APPENDED',len(docs),'PRESERVATION PASS; old packet pin counts', {p:x['pin_count'] for p,x in resolutions.items()})
elif sys.argv[1]=='packet':
    preservation=verify('final')
    put('final-status-v1.snapshot',subprocess.check_output(['git','status','--short']))
    put('final-raw-v1.diff',subprocess.check_output(['git','diff','--binary'],stderr=subprocess.DEVNULL))
    gates={k:get(C+k+'-gate-exit-v1.json') for k in ['docs','okf']}
    outcome=get(P+'reference-outcome-v1.json'); application=get(P+'boundary-access-v1-exit.json')
    records=list(H.glob(P+'boundary-access-v1-executed_*.json'))
    assert len(records)==3 and all(json.loads(p.read_bytes())['incremental'] is False for p in records)
    results={'classification':'Two-fixture bounded independent nominal-model horizon nonreachability with represented-input corroboration; application guard consistency only',
        'reference':{'native_exit':get(P+'reference-native-exit-v1.json')['native_exit'],'pairs':len(outcome['comparisons']),'violations':outcome['violations'],'complete_stdout_stderr':True},
        'application':application,'compiler_actual_doFirst_incremental_false':len(records),
        'production_changes':False,'preservation':preservation,'gates':gates,
        'not_run':['Float terminal-state/causal boundary capture','all-accepted-input transfer bound','optional use-case recovery','DI correctness','performance/timing/allocation','empirical field accuracy','device lifecycle/parity','final all-case/current-source reconciliation'],
        'historical_protected_packets':get(P+'execution-freeze-v1.json')['protected_packet_pins'],
        'scope':'No references or application tests rerun; no production/config/existing tests modified'}
    save('execution-results-v1.json',results)
    pins={str(p.relative_to(R)).replace('\\','/'):sha(p) for p in H.iterdir() if p.is_file() and p.name.startswith(P)}
    pins.update({p:sha(R/p) for p in docs})
    pins.update(get(P+'execution-freeze-v1.json')['test'])
    packet={'status':'COMPLETE_EVIDENCE_AWAITS_FRESH_HIGH','writer_lease':'RELEASED on final handoff','results':C+'execution-results-v1.json',
        'classification':results['classification'],'gates':gates,'coverage':'four independent NORMAL/STRICT pairs; original-path2 PASS/native0; FIRST_COVERAGE, never RED-to-GREEN',
        'open':'apex-origin/all-input transfer UNVERIFIED_SOURCE_LEAD; wider all-case/current-source reconciliation, performance/allocation, field and device evidence remain unfinished',
        'pins':pins,'self_hash':'Excluded by design; caller records packet SHA separately'}
    save('review-packet-v1.json',packet)
    print('PACKET',C+'review-packet-v1.json','SHA',sha(H/(C+'review-packet-v1.json')),'PINS',len(pins),'GATES',gates)
