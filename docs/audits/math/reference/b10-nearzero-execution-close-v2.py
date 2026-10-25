"""Append the bounded checkpoint and package actual outcomes, without rewriting history."""
import hashlib,json,subprocess,sys,xml.etree.ElementTree as ET,difflib,struct,re
from pathlib import Path
R=Path(__file__).resolve().parents[4]; H=Path(__file__).parent
def sha(b): return hashlib.sha256(b).hexdigest().upper()
def write(n,b):
    with (H/n).open('xb') as f: f.write(b)
def jw(n,v): write(n,(json.dumps(v,indent=2)+'\n').encode())
docs=['docs/audits/math/'+n+'.md' for n in ['report','evidence','inventory']]+['docs/features/ballistic-table.md','docs/architecture/implementation-status.md','docs/audit-remediation.md']
math='core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt'
if sys.argv[1]=='append':
    exits={p.name:json.loads(p.read_text()) for p in H.glob('b10-nearzero-*-v2-exit.json')}
    green=[v for k,v in exits.items() if ('green' in k or 'compat-' in k or 'downstream-' in k) and 'baseline' not in k]
    assert len(green)==12,(len(green),exits.keys())
    assert all(v['native_exit']==0 and len(v['fresh_xml'])==1 and v['fresh_xml'][0]['failures']=='0' and v['fresh_xml'][0]['errors']=='0' for v in green)
    total=sum(int(v['fresh_xml'][0]['tests']) for v in green)
    assert total==106,total
    red=exits['b10-nearzero-interpolation-red-access-v2-exit.json']
    assert red['native_exit']==1 and red['fresh_xml'][0]['failures']=='8'
    compiled=list(H.glob('b10-nearzero-*-v2-executed*.json'))
    assert all(json.loads(p.read_text())['incremental'] is False for p in compiled)
    summary=f'''\n\n## B10 near-zero interpolation checkpoint, 2026-10-12

The bounded near-zero endpoint subset is repaired after the preceding fresh HIGH mechanical/source/science/docs PASS. The immutable [mechanical packet](PLACEHOLDERb10-nearzero-review-packet-v1.json) remains historical; its pinned endpoint source is the archived snapshot, while the current math source intentionally advances. The [execution freeze](PLACEHOLDERb10-nearzero-execution-freeze-v2.json) records the three test sources and unchanged reference inputs/bounds before any app output. The independent NORMAL/STRICT DOP853 + Brent reference already passed four integrations with one near/apex/far event each and no convergence violations. Neither those generators nor old point-mass oracles were rewritten or rerun.

Fresh named seam RED is 14 tests / 8 genuine first-assertion failures / 6 controls, exit 1; the analytical 10.8 m crossing previously returned 12 m. The initial sandbox access-denied exit 5 has no fresh XML and is not numerical RED. Unchanged seam GREEN is 14/14; frozen strict physical 100/200 m and imperial equivalents are 4/4. Four full-trajectory snapshots preserve every result/parameter/row/dense field and exact Float bits except nearZeroDistance, through a separately frozen capture fixture (baseline 1 PASS, GREEN 1 PASS). Grouped assertions after an initial failed assertion, including remaining nonfinite inputs, are GREEN-only evidence.

Only the internal primitive helper changes: all five inputs must be finite; previous y is negative, current y nonnegative, and x advances. Double affine interpolation precedes one Float conversion; the represented crossing must remain finite and satisfy the old strict >0.5 m and <farZeroMeters-1 m exclusions. Both eligibility decisions use the crossing rather than the endpoint. Finite intermediate overflow cases pass. The existing null-only caller guard, public interfaces/model/schema, stored units, Locale.US, bore solve, Float semi-implicit main integration (dt .00025 s), Double RK4 zero integration (max step .001 s, .0005 m residual, 1e-7 rad width), drag/constants, and apex update remain byte-identical outside this helper. No per-step arrays or collections are introduced by source.

Named domain compatibility is 7 Math + 2 prior Reference + 1 Unreachable + 10 Energy + 5 Calculate use case + 12 BallisticMath = 37 PASS. Downstream is 34 ViewModel + 7 Exporter + 9 Robolectric Compose Screen = 50 PASS. Together the twelve final named classes are {total} PASS with twelve native exits 0 and no errors/skips; baseline capture is separately counted. There are {len(compiled)} actual incremental=false compiler doFirst records across the test invocations; selected records alone are not execution. Native downstream calls use the reviewed invocation-only conditional Koin compileSafety bypass: DI correctness is NOT_RUN. Runner logs retain emitted summaries/failure excerpts, not complete Gradle stdout/stderr; fresh XML is archived before subsequent class execution.

The frozen engineering bounds are near100 <=1 m / near200 <=.25 m, apex distance <=1 m, apex height and far ordinate <=.002 m, with exact requested tagged-Float far metadata; imperial distances/bounds divide by .9144 and heights by .0254. Passing these two model fixtures does not establish universal or empirical field accuracy. Runtime timing/allocation, hardware/device lifecycle and current-source final reconciliation are NOT_RUN. Crucial device near-zero/table/units/export parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Apex-origin omission remains a separate OPEN B10 subset; A08 and the wider queue remain unfinished. Original 99/current 102 case matrices and historical findings are preserved. Earlier Astra history and the user's later Sol 6.1 HIGH-review/MEDIUM-implementation policy remain chronological history; no retrospective approval is claimed.

This append closes only the confirmed endpoint/interpolation subset. Fresh combined HIGH review is pending; documentation/OKF native exits and preservation proofs are separately pinned in the [combined execution packet](PLACEHOLDERb10-nearzero-execution-review-packet-v2.json).
'''
    # Counts are fixed by the actual XML; do not silently substitute if they differ.
    expected={'BallisticTableViewModelTest':34,'BallisticTableExporterTest':7,'BallisticTableScreenTest':9}
    for v in green:
        if v['class'] in expected: assert int(v['fresh_xml'][0]['tests'])==expected[v['class']],v
    for p in docs:
        file=R/p; prefix=(H/('b10-nearzero-prefix-'+file.stem+'-v2.snapshot')).read_bytes()
        assert file.read_bytes()==prefix,p
        link='reference/' if '/audits/math/' in p else '../audits/math/reference/' if '/features/' in p or '/architecture/' in p else 'audits/math/reference/'
        with file.open('ab') as f: f.write(summary.replace('PLACEHOLDER',link).encode())
    jw('b10-nearzero-execution-results-v2.json',{'green_total':total,'green_class_count':len(green),'red':red,'outcomes':exits,'actual_compiler_records':len(compiled),'bounds_unchanged':True})
    print('Appended six checkpoint documents; final selected PASS',total)
elif sys.argv[1]=='package':
    before=(H/'b10-nearzero-execution-before-math-v2.snapshot').read_bytes(); after=(R/math).read_bytes()
    marker=b'    internal fun nearZeroCrossingMeters('; end=b'    /**\n     * Solves initial elevation angle'
    # Original source uses LF; split exactly, with no normalization.
    pre,b=before.split(marker,1); old,suf=b.split(end,1)
    pre2,b=after.split(marker,1); new,suf2=b.split(end,1)
    assert pre==pre2 and suf==suf2
    write('b10-nearzero-execution-after-math-v2.snapshot',after)
    write('b10-nearzero-execution-source-v2.diff',''.join(difflib.unified_diff(before.decode().splitlines(True),after.decode().splitlines(True),fromfile='reviewed endpoint seam',tofile=math)).encode())
    preservation={'source_prefix_exact':True,'source_suffix_exact':True,'before_helper_sha256':sha(old),'after_helper_sha256':sha(new),'doc_prefixes':{},'baseline5488':{},'history5371':{}}
    for p in docs:
        base=(H/('b10-nearzero-prefix-'+Path(p).stem+'-v2.snapshot')).read_bytes(); current=(R/p).read_bytes()
        assert current.startswith(base),p
        preservation['doc_prefixes'][p]={'bytes':len(base),'sha256':sha(base),'exact':True}
    allowed=set(docs+[math,'docs/audits/math/index.md','docs/audits/math/reference/index.md'])
    for filename,key in [('b10-nearzero-baseline-inventory-v1.json','baseline5488'),('b10-nearzero-execution-history-pins-v2.json','history5371')]:
        pins=json.loads((H/filename).read_text()); changes={}; missing=[]
        for p,expected in pins.items():
            path=R/p
            if not path.exists(): missing.append(p)
            elif sha(path.read_bytes())!=expected: changes[p]={'before':expected,'after':sha(path.read_bytes()),'authorized':p in allowed}
        assert not missing and all(v['authorized'] for v in changes.values()),(key,missing,changes)
        preservation[key]={'count':len(pins),'changed':changes,'missing':missing,'all_others_exact':True}
    freeze=json.loads((H/'b10-nearzero-execution-freeze-v2.json').read_text())
    for n,s in freeze['tests'].items(): assert sha((R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util'/n).read_bytes())==s,n
    captures=[]
    for p in H.glob('b10-nearzero-full-*-baseline-v2.snapshot'):
        q=Path(str(p).replace('-baseline-v2.snapshot','-green-v2.snapshot'))
        b=p.read_text(); g=q.read_text(); assert b.split('STABLE\n')[1]==g.split('STABLE\n')[1]
        captures.append({'baseline':p.name,'green':q.name,'every_non_near_field_exact':True,'baseline_near_bits':re.search(r'nearZeroDistance=FloatBits:([0-9a-f]+)',b).group(1),'green_near_bits':re.search(r'nearZeroDistance=FloatBits:([0-9a-f]+)',g).group(1)})
    assert len(captures)==4
    preservation['full_trajectory_captures']=captures
    jw('b10-nearzero-execution-preservation-v2.json',preservation)
    write('b10-nearzero-execution-final-v2.diff',subprocess.check_output(['git','diff','--binary','HEAD'],cwd=R,stderr=subprocess.DEVNULL))
    write('b10-nearzero-execution-final-status-v2.txt',subprocess.check_output(['git','status','--porcelain=v1','--untracked-files=all'],cwd=R))
    def unrelated(raw):
        parts=re.split(rb'(?=^diff --git )',raw,flags=re.M)
        return b''.join(part for part in parts if not any(part.startswith(('diff --git a/'+p+' b/'+p+'\n').encode()) for p in allowed))
    baseline_diff=(H/'b10-nearzero-execution-baseline-v2.diff').read_bytes()
    final_diff=(H/'b10-nearzero-execution-final-v2.diff').read_bytes()
    assert unrelated(baseline_diff)==unrelated(final_diff),'unrelated inherited tracked diff changed'
    jw('b10-nearzero-execution-unrelated-diff-v2.json',{'exact':True,'baseline_sha256':sha(unrelated(baseline_diff)),'final_sha256':sha(unrelated(final_diff)),'excluded_authorized_paths':sorted(allowed)})
    pins={p.relative_to(R).as_posix():sha(p.read_bytes()) for p in H.glob('b10-nearzero-*') if p.is_file() and ('v2' in p.name or 'v3' in p.name)}
    for p in docs+[math,'docs/audits/math/reference/index.md','docs/audits/math/index.md']:
        pins[p]=sha((R/p).read_bytes())
    for n in freeze['tests']:
        p='core/domain/src/test/java/com/eli/ballisticspec/domain/util/'+n; pins[p]=sha((R/p).read_bytes())
    previous=json.loads((H/'b10-nearzero-review-packet-v1.json').read_text())
    # Old packet source entries remain historical: current math intentionally differs.
    for p,s in previous['pins'].items():
        if p==math: continue
        if p=='docs/audits/math/reference/index.md': continue
        assert sha((R/p).read_bytes())==s,p
        pins[p]=s
    pins['docs/audits/math/reference/b10-nearzero-review-packet-v1.json']=sha((H/'b10-nearzero-review-packet-v1.json').read_bytes())
    gates={n:json.loads((H/n).read_text()) for n in ['b10-nearzero-final-docs-exit-v3.json','b10-nearzero-final-okf-exit-v3.json']}
    assert all(v['exit']==0 for v in gates.values()),gates
    jw('b10-nearzero-execution-review-packet-v2.json',{'status':'bounded implementation/test/doc complete; fresh combined HIGH review pending; writer lease released on FINAL','reviewer_prerequisite':freeze['preceding_fresh_HIGH_review'],'results':'b10-nearzero-execution-results-v2.json','preservation':'b10-nearzero-execution-preservation-v2.json','gates':gates,'historical_math_pin_mapping':{'old_packet_current_source_pin':previous['pins'][math],'immutable_archive':'docs/audits/math/reference/b10-nearzero-after-BallisticTrajectoryMath.kt.snapshot','authorized_current_source':sha(after)},'open':['B10 apex origin omission','A08','final current-source reconciliation','device parity','field accuracy','performance/allocation','DI correctness'], 'pins':pins})
    print('Combined immutable review packet written; pins',len(pins))
else: raise ValueError(sys.argv[1])
