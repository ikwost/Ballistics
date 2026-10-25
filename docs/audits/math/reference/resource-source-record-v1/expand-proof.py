"""Expand explicit completed-review transport against exact historical bytes."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/resource-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
def put(n,v):(D/n).write_bytes((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode())
m=json.loads((D/'audit-start-manifest.json.snapshot').read_bytes());frozen={r['path']:r for r in m['sources']}
raw=lambda n:(D/f'transport-part{n}.snapshot').read_text(encoding='utf-8')
provenance='Parent-authorized MEDIUM recording of DIRECT completed initial HIGH /root/resource_math_reconciliation transport. Exact historical startmanifest raw bytes recovered from retained predecessor packet; explicit dictionaries and member/order selectors mechanically expanded. No scientific/translation/runtime PASS inferred.'
rows={}
for line in raw(2).splitlines()[1:]:
 prefix,rest=line.split(' ',1);suffix,h,role,anchors,reason=rest.split('|')
 p={'A':'app/src/main/','C':'core/common/src/main/res/'}[prefix]+suffix
 rows[p]=dict(path=p,source_sha256=h,reviewer_role=role,role='cosmetic' if role=='cosmetic' else 'resource',ids=[],anchors=anchors.split(';'),reason=reason,disposition='APPROVED_EXACT_NONMATH_EXCLUSION',source_correctness='BOUNDED_NONMATH_PASS',science='NOT_APPLICABLE',full_review='ALL_TEXT',decision='reviewed-exclusion',dictionary='N',caller_evidence=reason)
for suffix,h,w,hgt in re.findall(r'(mipmap-[^|; ]+\.webp)\|([0-9a-f]{64})\|(\d+)x(\d+)',raw(4)):
 p='app/src/main/res/'+suffix;round_='_round' in suffix
 caller='app/src/main/AndroidManifest.xml:'+('25 android:roundIcon=@mipmap/ic_launcher_round' if round_ else '23 android:icon=@mipmap/ic_launcher')
 rows[p]=dict(path=p,source_sha256=h,reviewer_role='cosmetic',role='cosmetic',ids=[],anchors=[],reason='Individually viewed Android robot launcher artwork; exact raw hash/dimensions; verified manifest-only nonphysical cosmetic caller use.',disposition='APPROVED_EXACT_COSMETIC_EXCLUSION',source_correctness='BOUNDED_NONMATH_PASS',science='NOT_APPLICABLE',full_review='ALL_RAWHASH_AND_IMAGE',decision='reviewed-exclusion',dictionary='B',width=int(w),height=int(hgt),individually_viewed=True,image_evidence='Green/grid Android robot; VP8X,ALPH,VP8 chunks; no EXIF/XMP/audio/animation/calibration/physical scale.',caller_use=caller,caller_source_sha256=frozen['app/src/main/AndroidManifest.xml']['sha256'],nonphysical_cosmetic_caller_use_verified=True,caller_search='Completed exhaustive search found no additional R.mipmap/getIdentifier consumption; no target image/warp/reticle/calculation consumption.')
suffixes=raw(3).split('Explicit75 suffixes in frozen order: ')[1].split('. Every suffix')[0].split(',')
assert len(suffixes)==75
for suffix in suffixes:
 p='core/common/src/main/res/'+suffix+'/strings.xml';sr=suffix=='values-sr'
 rows[p]=dict(path=p,source_sha256=frozen[p]['sha256'],reviewer_role='physical-presentation',role='resource',ids=['U19'],anchors=['format_inches_val','exp_scale_influence','mv_temp_controlled_badge'],reason='Completed full resource presentation audit: U19 AUDITED_OPEN; structural comparison only, shared wording failures unresolved; translation semantics and physical claims UNVERIFIED.',disposition='AUDITED_OPEN',source_correctness='SOURCE_FAIL_SENTINELS99' if sr else 'STRUCTURAL_BOUNDED_PASS_WITH_SHARED_WORDING_FINDINGS_OPEN',science='UNVERIFIED',translation_semantics='UNVERIFIED',full_review='allrawUTF8bytes/all760XMLvaluesandattributes/exhaustivecomparisons',decision='reviewed-exclusion',dictionary='S99' if sr else 'S',caller_proof='81 exact caller closure; not all99 Serbian keys reachable')
ordered=[rows[r['path']] for r in m['sources'] if r['path'] in rows];assert len(rows)==len(ordered)==98
checks=[]
for r in ordered:
 data=Path(r['path']).read_bytes();assert sha(data)==r['source_sha256']==frozen[r['path']]['sha256'],r['path']
 if r['dictionary']!='B':assert all(a in data.decode('utf-8') for a in r['anchors']),r['path']
 r.update(runtime='NOT_RUN',performance_allocation='NOT_RUN',hardware='NOT_RUN',crucial_device='TODO_AFTER_SOFTWARE',app_gates_tests='NOT_RUN_BY_INSTRUCTION')
 checks.append(dict(path=r['path'],sha256=sha(data),literal_anchors=len(r['anchors'])))
cohort=sha(''.join(r['path']+'\0'+r['source_sha256'].lower()+'\n' for r in ordered).encode());assert cohort=='509101ae065a95f1dc0df9438002bda2f80a743026b2d050994ab8b85aa9dbe8'
put('physical-resource-review-table.json',dict(schema_version=1,provenance=provenance,cohort_sha256=cohort,rows=ordered,classification_counts=dict(S=74,S99=1,N=13,B=10),initial_resource_audit='COMPLETE_BOUNDED',science_pass_claimed=False,translation_semantics='UNVERIFIED',generator_physical_text_review='REVIEW remains unchanged; independent table is the completed presentation audit record.'))
put('registration-mechanical-validation.json',dict(source_rows=98,counts=dict(strings=75,other_text=13,binary=10),cohort_sha256=cohort,rows=checks,native_exit_code=0))
print('Expanded98 explicit reviews;75 AUDITED_OPEN,13 nonmath,10 viewed cosmetic')
caller_paths=['app/src/main/java/com/eli/ballisticspec/ui/components/navigation/AppNavigationDrawer.kt']
groups=[('core/ui/src/main/java/com/eli/ballisticspec/core/ui/', 'AppSnackbar.kt;components/BallisticPhotoAttachmentHeader.kt;components/chart/BallisticTrajectoryChart.kt;components/grid/BallisticDataGrid.kt;components/picker/BallisticCustomValueBottomSheet.kt;components/picker/BallisticMultiSelectBottomSheet.kt;components/picker/BallisticPickerBottomSheet.kt;components/picker/ParameterExplanation.kt;components/picker/ParameterExplanationContentView.kt;mapper/ModelMappers.kt'),('feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/','BallisticTableExporter.kt;BallisticTableScreen.kt;components/BallisticCustomDistanceSection.kt;components/BallisticSummaryCard.kt;components/BallisticTableHeader.kt;components/BallisticTableSetupCard.kt'),('feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/','AddEditProfileViewModel.kt;AddProfileScreen.kt;FavoritesScreen.kt;ProfileSaveErrorExtensions.kt;ProfileValidationErrorExtensions.kt;components/BallisticAmmunitionBallisticsSection.kt;components/BallisticDistanceSection.kt;components/BallisticFirearmPlatformSection.kt;components/BallisticNotesSection.kt;components/BallisticOpticsMountingSection.kt;components/BallisticSectionExplanationBottomSheet.kt;components/BallisticSniperZeroSection.kt;util/ProfileImageLaunchers.kt'),('feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/','HitFactorScreen.kt;components/HitFactorHeroCard.kt;components/HitFactorPenaltiesCard.kt;components/HitFactorScoringCard.kt;components/HitFactorStageTimeCard.kt;components/HitFactorTacticalCard.kt'),('feature/settings/impl/src/main/java/com/eli/ballisticspec/ui/settings/','SettingsScreen.kt;components/LanguagePickerBottomSheet.kt;components/SettingsAppearanceCard.kt;components/SettingsCanvasCard.kt;components/SettingsSystemCard.kt;components/SettingsTopBarCard.kt;components/SettingsUnitsCard.kt;components/TopBarCustomizationBottomSheet.kt'),('feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/','service/ShotTimerService.kt;ui/ShotTimerScreen.kt;ui/components/DelayModeDialog.kt;ui/components/DrillPresetsDialog.kt;ui/components/LockoutDialog.kt;ui/components/OperatingModeDialog.kt;ui/components/ParTimeDialog.kt;ui/components/ProfileSelectionDialog.kt;ui/components/RangeEnvDialog.kt;ui/components/SaveSessionDialog.kt;ui/components/SensitivityDialog.kt;ui/components/ShotSplitTable.kt;ui/components/ShotTimerControlsBar.kt;ui/components/ShotTimerLiveDisplay.kt;ui/components/ShotTimerRifleCard.kt;ui/components/ShotTimerSetupBar.kt;ui/history/ShotTimerHistoryScreen.kt'),('feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/','MovingTargetSpeedDialog.kt;SniperElevationWindCard.kt;SniperLargeTurretDialView.kt;TrajectoryTruingDialog.kt;WezSimulationSheet.kt'),('feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/','BallisticAnalysisModeSegmentedRow.kt;BallisticArcBanner.kt;BallisticParametersRow.kt;DigitalCoachBanner.kt;ModeInstructionBanner.kt;MultiGroupTabBar.kt;TargetAnalysisTopBar.kt;TargetGroupStatsCard.kt;TurretDialTile.kt;TurretZeroedBanner.kt;canvas/TargetCanvasActionSidebar.kt;canvas/TargetCanvasBitmapDecoder.kt;canvas/TargetCanvasEmptyState.kt;canvas/TargetCanvasOverlay.kt;canvas/TargetCanvasScannerControls.kt')]
for prefix,ss in groups:caller_paths += [prefix+s for s in ss.split(';')]
assert len(caller_paths)==len(set(caller_paths))==81
callers=[]
for i,p in enumerate(caller_paths,1):
 h=frozen[p]['sha256'];assert sha(Path(p).read_bytes())==h
 callers.append(dict(index=i,path=p,source_sha256=h,existing_inventory_ids=frozen[p]['ids'],qualification='Explicit completed-review caller closure member; frozen IDs are historical existing-case pointers only, not scientific approval.'))
ch=sha(''.join(r['path']+'\0'+r['source_sha256'].lower()+'\n' for r in callers).encode());assert ch=='a32d424f478f80880c07caaaba3c0bab355b379955a6fa0bc9936f1373eb28f4'
put('caller-source-pins.json',dict(provenance=provenance,count=81,cohort_sha256=ch,rows=callers))
import xml.etree.ElementTree as ET
basep='core/common/src/main/res/values/strings.xml';srp='core/common/src/main/res/values-sr/strings.xml'
base=Path(basep).read_bytes();sr=Path(srp).read_bytes()
for name,data in [('base-strings.xml.snapshot',base),('serbian-strings.xml.snapshot',sr)]: (D/name).write_bytes(data)
bm={e.attrib['name']:e for e in ET.fromstring(base)};sm={e.attrib['name']:e for e in ET.fromstring(sr)}
serbian=[]
for n in [7,8,9]:
 for line in raw(n).splitlines()[1:]:
  if '|' not in line:continue
  key,ln,tokens,occ=line.split('|');assert key in bm and key in sm
  sl=sr.decode().splitlines()[int(ln)-1];assert f'name="{key}"' in sl
  match=re.search(r'<string\s+name="'+key+r'"[^>]*>(.*?)</string>',base.decode(),re.S);assert match
  smatch=re.search(r'<string\s+name="'+key+r'"[^>]*>(.*?)</string>',sr.decode(),re.S);assert smatch and 'КСИЗ00' in smatch[1]
  occurrences=[]
  if occ!='[]':
   for item in occ.split(','):
    ci,cl=map(int,item.split(':'));c=callers[ci-1];text=Path(c['path']).read_text(encoding='utf-8').splitlines()[cl-1];assert 'R.string.'+key in text,(key,c,cl)
    occurrences.append(dict(caller_index=ci,path=c['path'],source_sha256=c['source_sha256'],line=cl,exact_source_line=text))
  serbian.append(dict(key=key,serbian_line=int(ln),base_raw_inner_xml=match[1],serbian_raw_inner_xml=smatch[1],base_attributes=bm[key].attrib,serbian_attributes=sm[key].attrib,exact_format_tokens=[] if tokens=='[]' else tokens.split(','),direct_caller_occurrences=occurrences,source_correctness='SOURCE_FAIL_SENTINELS99',qualification='Static exact caller evidence; empty occurrences do not establish dormancy or reachability; generic string argument dimensions require caller context.'))
assert len(serbian)==len({r['key'] for r in serbian})==99
put('serbian-sentinel-findings.json',dict(provenance=provenance,source=srp,source_sha256=sha(sr),base=basep,base_sha256=sha(base),rows=serbian,count=99,qualification='Literal percent in 50% RH is not a format argument; %% is escaped literal percent. Not all99 keys are claimed live.'))
put('wording-findings-and-audit-limits.json',dict(provenance=provenance,confirmed_findings_and_qualified_leads=raw(11),full_scope_and_range_evidence=raw(10),references_schema_and_final_accounting=raw(12),science='UNVERIFIED',translation_semantics='UNVERIFIED',repairs='OPEN',new_cases=0))
v=json.loads((D/'registration-mechanical-validation.json').read_bytes());v.update(caller_rows=81,caller_cohort_sha256=ch,serbian_keys=99,serbian_direct_occurrences=sum(len(r['direct_caller_occurrences']) for r in serbian),transport_parts=12,new_cases=0);put('registration-mechanical-validation.json',v)
print('Expanded81 exact caller pins and99 Serbian keys with verified literal caller lines')
