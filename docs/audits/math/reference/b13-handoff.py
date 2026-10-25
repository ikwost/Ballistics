from pathlib import Path
import hashlib,json,difflib,subprocess,xml.etree.ElementTree as E
from datetime import datetime,timezone

ref=Path('docs/audits/math/reference')
sha=lambda p:hashlib.sha256(Path(p).read_bytes()).hexdigest().upper()
write=lambda name,data:(ref/name).write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
paths=json.loads((ref/'b13-baseline-paths.json').read_text())
new_test='core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/MvTemperatureDormancyBoundaryTest.kt'
source_tests=paths[:4]+paths[10:]+[new_test]
diff=[]
for i,p in enumerate(paths):
 if i in range(4,10):continue
 before=(ref/f'b13-before-{i:02d}.snapshot').read_text(encoding='utf-8').splitlines(keepends=True)
 after=Path(p).read_text(encoding='utf-8').splitlines(keepends=True)
 diff.extend(difflib.unified_diff(before,after,fromfile='baseline/'+p,tofile='current/'+p))
diff.extend(difflib.unified_diff([],Path(new_test).read_text(encoding='utf-8').splitlines(keepends=True),fromfile='/dev/null',tofile='current/'+new_test))
(ref/'b13-task-current-rawdiff.diff').write_text(''.join(diff),encoding='utf-8')
baseline=json.loads((ref/'b13-baseline-hashes.json').read_text())
allowed=set(source_tests)
unexpected=[]
for p,h in baseline.items():
 if p in allowed:continue
 if not Path(p).is_file() or sha(p).lower()!=h.lower():unexpected.append(p)
assert not unexpected,unexpected
doc_exact={p:Path(p).read_bytes()==(ref/f'b13-before-{i:02d}.snapshot').read_bytes() for i,p in enumerate(paths) if 4<=i<10}
assert all(doc_exact.values())
frozen={}
for manifest in ['b13-frozen-test-hashes.json','b13-frozen-first-coverage-hashes.json']:
 frozen[manifest]={p:sha(p).lower()==h.lower() for p,h in json.loads((ref/manifest).read_text()).items()}
 assert all(frozen[manifest].values())
results=[]
for p in sorted(ref.glob('b13-*.xml')):
 tree=E.parse(p).getroot()
 failures=[{'test':t.attrib['name'],'message':t.find('failure').attrib.get('message'),'trace':t.find('failure').text} for t in tree.findall('testcase') if t.find('failure') is not None]
 results.append({'xml':p.as_posix(),'sha256':sha(p),'suite':tree.attrib,'helper_native_exit':1 if int(tree.attrib['failures'])+int(tree.attrib['errors']) else 0,'failures':failures})
write('b13-runtime-results.json',results)
callgraph=[
 {'path':'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt','lines':[138,141],'behavior':'invoke saves profile, then successful branch invokes selectActiveProfile(profile)'},
 {'path':'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SelectActiveProfileUseCase.kt','lines':[28,29],'behavior':'nonnull profile is saved again, then setActiveShootingProfile(profile)'},
 {'path':'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt','lines':[1125,1146],'behavior':'frozen recovery assertions expected one save; actual existing call graph produces two. No source or fixture correction applied after output; pending fresh HIGH review.'}
]
for item in callgraph:item['sha256']=sha(item['path'])
write('b13-recovery-callgraph.json',callgraph)
write('b13-preservation.json',{'unrelated_baseline_leaf_count':len(baseline)-len(allowed.intersection(baseline)), 'unexpected_changes':unexpected,'six_docs_byte_exact':doc_exact,'frozen_tests_unchanged':frozen,'prepare_source_sha256':sha('core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PrepareProfileDraftUseCase.kt'),'old_W20_closure_packet_sha256':sha(ref/'w20-doc-gate-repair-review-packet-v1.json')})
(ref/'b13-current-status.txt').write_bytes(subprocess.check_output(['git','status','--short']))
packet={
 'scope':'B13 dormant interpolation and temperature-node guards; incomplete handoff before source-derived recovery fixture review',
 'utc':datetime.now(timezone.utc).isoformat(),
 'implementation_attempts':1,
 'actual_original_RED':{'interpolator':'12 tests, 6 failures','save':'14 tests, 1 grouped first failure','viewmodel':'81 tests, 3 failures; actual NaN JsonEncodingException for Add and unrelated edit of stored nonfinite nodes'},
 'repair_results':{'interpolator':'PASS 12/12','save':'PASS 14/14','validator':'first coverage PASS 14/14, not original RED','dormancy':'first coverage PASS 1/1, not a defect RED','viewmodel':'first GREEN attempt FAIL: 81 tests, 2 recovery counter failures; expected one repository save, actual two'},
 'freeze_chronology':'Numerical expectations were predeclared by the approved HIGH plan and represented by frozen tests before any numerical output. Interpolator/save tests frozen before original outputs. Final VM matrix additions were frozen before the first VM output, after earlier class outputs. Internal validator method coverage added after repair to avoid noncompilable original baseline and frozen before its first output. No frozen assertion or tolerance changed after its output.',
 'remaining':'Fresh HIGH review must inspect independent source call graph before authorizing minimal recovery fixture counter corrections; then fresh MEDIUM executes approved correction, final VM GREEN, six chronological doc appends and gates, then fresh HIGH combined source/docs review.',
 'guard_contract':'Finite node Celsius, positive finite FPS, exact duplicate temperatures rejected including +/-0, empty/single valid. Shared internal domain predicate; internal validator delegate; save guard independent of enabled flag before profile/write/activate. Feature private equivalent guards Add, JSON persistence and save entry. No new error/validator public API.',
 'interpolation_contract':'Require finite query/sensitivity and positive finite fallback plus all valid nodes. Sort copy, represented equality instead of .001 snap, Double differences/ratio/result with one final Float conversion requiring finite positive. Celsius/FPS/FPS per F; empty baseline15C, single node own baseline, signed sensitivity permitted, multi enclosing/endpair extrapolation. No caps/clamp/discard/dedupe/fallback-on-invalid.',
 'reference_limits':'Independent elementary piecewise affine fixtures and exact represented Float boundaries establish bounded mathematical/software conformance, not empirical thermal/chronograph accuracy or a physical temperature operating range.',
 'unmodified_behavior':'Live ambient/powder solver path remains unchanged; real profile CalculateSniperSolutionUseCase dormancy test compares all four empty/nonempty x flag combinations. Profile/public types/PrepareDraft/JSON schema/UI state/string resources unchanged.',
 'open':'Live node consumption, ambient-versus-powder context/full zero-temperature handoff, node-specific user feedback, empirical thermal calibration and atomic title/save/selection remain open.',
 'performance':'Expected validation O(n) with O(n) set; multi interpolation sort-copy O(n log n). Timing/allocation/device/hardware NOT_RUN.',
 'prohibited_actions':'No emulator, ADB, ARTEMIS, commit/reset/clean/cache deletion/shared daemon kill or unfiltered Gradle tests used.',
 'harness':'Existing reviewed W03-style invocation-only incremental=false and conditional Koin compileSafety=false. Actual doFirst JSONs prove compiler execution separately from selected metadata. DI correctness NOT_RUN. Sandbox denied first launcher; authorized escalation ran actual named tests.',
 'documentation':'Six required chronological docs still byte-exact per root instruction to defer appends until recovery fixture approval and final GREEN. verify_docs/verify_okf/index freshness NOT_RUN in this partial handoff; no resources changed so strings gates not applicable.',
 'scoped_diff_check':'git diff --check across the eight changed existing source/test paths: PASS exit 0; only ordinary CRLF normalization warnings.',
 'history':'Current 102 inventory/original 99 matrices and old packets untouched. W20 historical source HIGH 7CEDB6FF... remains 38 original live + exact rawdiff archive; doc HIGH C7153518... is a historical 66 live + archive record, not a new claim that all old live docs hashes match future appends. Existing final closure HIGH packet 98F73C666D849D5D0CDE251941DA49EA57EA105D6A254BBC765EEC6C9F2379C0 has its historical 29 pins/docs0/308/OKF0/34 preserved.',
 'evidence':['b13-runtime-results.json','b13-recovery-callgraph.json','b13-preservation.json','b13-task-current-rawdiff.diff','b13-baseline-rawdiff.diff','b13-frozen-viewmodel-original.snapshot'],
 'writer_lease':'RELEASE; FINISH after bounded handoff, no further writes until a fresh MEDIUM task is assigned',
 'current_source_test_pins':[{'path':p,'sha256':sha(p)} for p in source_tests],
 'artifact_pins':[{'path':p.as_posix(),'sha256':sha(p)} for p in sorted(ref.glob('b13-*')) if p.is_file() and p.name!='b13-review-packet.json']
}
write('b13-review-packet.json',packet)
print(json.dumps({'unrelated_changes':unexpected,'six_docs_unchanged':all(doc_exact.values()),'frozen_tests_unchanged':all(all(d.values()) for d in frozen.values()),'results':[(r['xml'],r['suite']['tests'],r['suite']['failures']) for r in results]},indent=2))
