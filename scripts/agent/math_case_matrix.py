"""Validate recorded case evidence and render its deterministic Markdown view.

Import, default invocation and --check never write. --render writes only the
declared Markdown view after all evidence/source/discovery joins validate.
"""
from pathlib import Path
import argparse, hashlib, importlib.util, json, re, xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[2]
JSON_PATH='docs/audits/math/final-case-matrix.json'
MD_PATH='docs/audits/math/final-case-matrix.md'
STATUSES={'PASS','QUALIFIED','HISTORICAL','UNVERIFIED','OPEN','STOPPED3','WITHDRAWN','NOT_RUN','TODO_AFTER_SOFTWARE','FAIL_SOURCE_CONFIRMED','AUDITED_OPEN','REVIEW','REPAIRED_BOUNDED','MAPPED','EXCLUDED'}
AXES=('routing','reachability','correctness','science','performance')
V2_LEAF='docs/audits/math/reference/matrix-v2-tooling-v1/'
D='core/domain/src/main/java/com/eli/ballisticspec/domain/util/'
M='core/model/src/main/java/com/eli/ballisticspec/core/model/'
# Reviewed historical tracked dependencies; deliberately not a transitive graph.
PERFORMANCE_TABLE=[
    {'group':'trajectory_table','dependencies':[D+'BallisticTrajectoryMath.kt',D+'VectorBallisticsEngine.kt',M+'UnitConverterUtil.kt'],'ids':['B09','B10','B11','B23','B24','B25','B26','O01']},
    {'group':'sniper_solving','dependencies':[D+'SniperBallisticsSolver.kt',D+'VectorBallisticsEngine.kt',M+'UnitConverterUtil.kt'],'ids':['B14','B15','B16','B18','B19','O02']},
    {'group':'WEZ','dependencies':[D+'MonteCarloWezSimulator.kt',D+'WezSampleMoments.kt',D+'WezVarianceSummary.kt',D+'WezWilsonInterval.kt',M+'WezModels.kt'],'ids':['O03','W03','W04','W05','W06','W07','W08']},
    {'group':'group_size_scaling','dependencies':[D+'BallisticMath.kt',M+'UnitConverterUtil.kt'],'ids':['T08','T09','T10']},
    {'group':'audio_chunks','dependencies':['feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/ShotDetector.kt'],'ids':['A01','A02','A03','A04','A05']},
    {'group':'bitmap_warping','dependencies':['core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt'],'ids':['O04','T13','T14']},
]
W20_BASE='docs/audits/math/reference/'
W20_PREPARATIONS=[W20_BASE+p for p in ('w20-prepare.py','w20-prepare-recovery.py','w20-prepare-recovery-v3.py')]
W20_REPORT=W20_BASE+'final-case-matrix-v1/report.original.snapshot'

def strict(obj,fields,label):
    if type(obj) is not dict or set(obj)!=set(fields.split()):raise ValueError('Unexpected/missing '+label+' fields')

def v2_claim(obj,refs):
    if not isinstance(obj['reason'],str) or not obj['reason'].strip() or not obj['evidence_refs']:raise ValueError('V2 claim requires reason and evidence')
    refs(obj['evidence_refs'])

def validate_v2(policy,cases,sources,inputs,root,scan,refs,evidence):
    w=policy['w20_disposition']
    strict(w,'historical_preparation bounded_withdrawal current source_review additional_protection','W20 disposition')
    h=w['historical_preparation'];strict(h,'status attempts scripts report reason evidence_refs','W20 preparation')
    if h['status']!='STOPPED3' or type(h['attempts']) is not int or h['attempts']!=3 or h['scripts']!=W20_PREPARATIONS or h['report']!=W20_REPORT:raise ValueError('Lost W20 preparation history')
    for path in [*h['scripts'],h['report']]:
        if path not in inputs:raise ValueError('Unpinned W20 preparation history')
    b=w['bounded_withdrawal'];strict(b,'status packet xml native_exit tested_source frozen_test tests reason evidence_refs','W20 withdrawal')
    expected=[W20_BASE+p for p in ('w20-source-review-packet-v2.json','w20-native-green-v1.xml','w20-native-green-v2-exit.json')]
    if [b['packet'],b['xml'],b['native_exit']]!=expected or b['status']!='QUALIFIED' or type(b['tests']) is not int or b['tests']!=6:raise ValueError('W20 withdrawal is six bounded native tests')
    packet=json.loads(inputs[b['packet']]);native=json.loads(inputs[b['native_exit']]);xml=inputs[b['xml']];suite=ET.fromstring(xml)
    for key in ('tests','failures','errors','skipped'):
        value=6 if key=='tests' else 0
        if suite.get(key)!=str(value) or type(native[key]) is not int or native[key]!=value or packet['green'][key]!=value:raise ValueError('W20 GREEN XML/native counts differ')
    if len(suite.findall('testcase'))!=6 or suite.findall('.//failure') or suite.findall('.//error') or suite.findall('.//skipped'):raise ValueError('W20 GREEN test records differ')
    if type(native['native_exit_code']) is not int or native['native_exit_code']!=0 or packet['green']['native_exit_code']!=0 or native['xml_sha256'].lower()!=digest(xml) or packet['green']['xml_sha256'].lower()!=digest(xml):raise ValueError('W20 GREEN native exit/XML binding differs')
    for field,key in [('tested_source','source_sha256'),('frozen_test','frozen_test_sha256')]:
        pin=b[field];strict(pin,'path bytes sha256','W20 historical source pin');pinned(root,pin,scan)
        if pin['path'] not in inputs or digest(inputs[pin['path']])!=pin['sha256'].lower() or any(obj[key].lower()!=pin['sha256'].lower() for obj in (packet,packet['green'],native)):raise ValueError('W20 historical tested source differs')
    c=w['current'];strict(c,'status reason evidence_refs','W20 current')
    if c['status']!='QUALIFIED_OPEN' or 'W20' not in cases or cases['W20']['disposition']!=c['status']:raise ValueError('W20 current disposition differs')
    review=w['source_review'];strict(review,'artifact_count meaning reason evidence_refs','W20 source review')
    if type(review['artifact_count']) is not int or review['artifact_count']!=38 or review['meaning']!='source_artifacts':raise ValueError('38 source artifacts are not 38 tests')
    extra=w['additional_protection'];strict(extra,'status reason evidence_refs','W20 additional protection')
    if extra['status']!='UNVERIFIED':raise ValueError('W20 additional protection lacks independent receipt')
    for obj in (h,b,c,review,extra):v2_claim(obj,refs)
    # Each claim must cite the pinned authority it actually describes.
    for obj,paths in [(h,[*h['scripts'],h['report']]),(b,expected)]:
        if not set(paths)<={evidence[k]['path'] for k in obj['evidence_refs']}:raise ValueError('W20 claim omits its authority references')
    p=policy['performance_applicability'];strict(p,'reviewed_table source_continuity groups','performance applicability')
    pin=p['reviewed_table'];strict(pin,'path bytes sha256','reviewed performance table pin')
    if pin['path']!=V2_LEAF+'reviewed-performance-table.json' or pin['path'] not in inputs:raise ValueError('Missing reviewed performance table authority')
    table=json.loads(pinned(root,pin,scan))
    if table!={'provenance':['final_plan_high_fresh','prior_consolidation_high_preflight'],'scope':'historically tracked 12 dependencies; not full transitive certification or native performance','groups':PERFORMANCE_TABLE}:raise ValueError('Reviewed performance table drift')
    historical=json.loads(inputs[policy['performance_record']])['part1']['current_source_sha256']
    expected_paths={path for g in PERFORMANCE_TABLE for path in g['dependencies']}
    rows=p['source_continuity']
    if type(rows) is not list or len(rows)!=12 or {r['path'] for r in rows}!=expected_paths or set(historical)!=expected_paths:raise ValueError('Performance continuity must cover exact 12 historical paths')
    continuity={}
    for row in rows:
        strict(row,'path historical_sha256 current_sha256 status reason evidence_refs','performance continuity')
        path=row['path']
        if row['historical_sha256']!=historical[path].lower() or path not in sources or row['current_sha256']!=sources[path]['sha256'].lower():raise ValueError('Performance continuity hash differs from authority')
        status='EXACT' if row['historical_sha256']==row['current_sha256'] else 'CHANGED'
        if row['status']!=status:raise ValueError('False performance source continuity')
        v2_claim(row,refs);continuity[path]=status
    groups=p['groups']
    if type(groups) is not list or len(groups)!=6 or {g['group'] for g in groups}!={g['group'] for g in PERFORMANCE_TABLE}:raise ValueError('Performance applicability group set differs')
    for group in groups:
        strict(group,'group dependencies ids current_status reason evidence_refs','performance group')
        reviewed=next(g for g in PERFORMANCE_TABLE if g['group']==group['group'])
        if any(group[k]!=reviewed[k] for k in ('dependencies','ids')):raise ValueError('Reviewed performance dependencies/IDs drift')
        changed=any(continuity[path]=='CHANGED' for path in group['dependencies'])
        if group['current_status']!=('NOT_RUN' if changed else 'QUALIFIED'):raise ValueError('Performance applicability exceeds continuity')
        v2_claim(group,refs)
        for id in group['ids']:
            if id not in cases:raise ValueError('Reviewed performance case missing')
            axis=cases[id]['performance']
            if changed and (axis['status']!='HISTORICAL' or axis.get('current_status')!='NOT_RUN'):raise ValueError('Changed performance case requires HISTORICAL/current NOT_RUN')
            if not changed and (axis['status'] in ('PASS','MAPPED','REPAIRED_BOUNDED') or axis.get('current_status','QUALIFIED') not in ('QUALIFIED','NOT_RUN','UNVERIFIED')):raise ValueError('Historical performance never confers current PASS')

def scanner(root):
    spec=importlib.util.spec_from_file_location('matrix_source_scan',root/'docs/audits/math/build_source_scan.py')
    module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module);return module

def digest(data): return hashlib.sha256(data).hexdigest()

def pinned(root,record,scan):
    path=scan.validate_destination(root,record['path'])
    data=path.read_bytes()
    if digest(data)!=record['sha256'].lower() or len(data)!=record['bytes']: raise ValueError('Stale evidence/source pin: '+record['path'])
    return data

def validate(data,root=ROOT,discovered=None):
    root=Path(root);scan=scanner(ROOT)
    if type(data.get('schema_version')) is not int or data['schema_version'] not in (1,2): raise ValueError('Unsupported matrix schema')
    required={'schema_version','recorded_at','recorder','inputs','sources','routes','evidence','cases','findings','hardware_todos','historical_packet_resolution','validation'}
    if set(data)!=required: raise ValueError('Unexpected/missing matrix fields')
    inputs={}
    for record in data['inputs']:
        if record['path'] in inputs or record['path'] in (JSON_PATH,MD_PATH) or 'source-scan-current.' in record['path'] or record['path'].endswith('/final-case-matrix-v1/review-manifest.json'): raise ValueError('Duplicate/cyclic input')
        inputs[record['path']]=pinned(root,record,scan)
    policy=data['validation']
    for path in policy.get('review_packets',[]):
        packet=json.loads(inputs[path])
        for record in packet['artifacts']:pinned(root,record,scan)
    ids=scan.parse_inventory(inputs[policy['inventory_path']])
    cases={c['id']:c for c in data['cases']}
    if len(cases)!=len(data['cases']) or set(cases)!=set(ids): raise ValueError('Case set must equal dynamic inventory')
    routing=scan.load_routing(inputs[policy['routing_path']],ids)
    if data['routes']!=routing['routes']: raise ValueError('Routes differ from current authority')
    paths={r['path'] for r in routing['routes']}
    actual=scan.enumerate_production_paths(scan.GitReader(root)) if discovered is None else discovered
    if set(actual)!=paths or len(actual)!=len(paths): raise ValueError('Current discovery differs from routing')
    if policy['current_discovery']!=len(actual):raise ValueError('Stale current discovery count')
    historical=policy['historical_discovery'];capture=json.loads(inputs[historical['record']])
    archived=set(capture['historicalCopies']);current=set(capture['applicationRoots'])
    if current&archived or set(capture['discovered'])!=current|archived or (len(current),len(archived),len(capture['discovered']))!=(historical['current'],historical['archival'],historical['total']):raise ValueError('Invalid historical discovery partition')
    if any(not p.startswith(scan.ARCHIVED_SOURCE_PREFIXES) for p in archived):raise ValueError('Unknown historical archive context')
    preservation=json.loads(inputs[historical['preservation_record']])
    archivepins={r['path']:r for r in preservation['protected'] if r['path'] in archived}
    if set(archivepins)!=archived:raise ValueError('Historical archive pins missing')
    for record in archivepins.values():pinned(root,record,scan)
    sources={s['path']:s for s in data['sources']}
    if len(sources)!=len(data['sources']) or set(sources)!=paths: raise ValueError('Source set differs from routes')
    texts={}
    for path,record in sources.items():
        raw=pinned(root,record,scan)
        try:texts[path]=raw.decode('utf-8',errors='strict')
        except UnicodeError:texts[path]=''
    scan.capture_review_proofs(root,routing)
    for route in routing['routes']:
        if sources[route['path']]['sha256']!=route['reviewed_source_sha256']:raise ValueError('Reviewed source is stale')
        if route.get('decision')=='reviewed-mapping' and any(a not in texts[route['path']] for a in route['anchors']):raise ValueError('Reviewed anchor missing')
    evidence={e['key']:e for e in data['evidence']}
    if len(evidence)!=len(data['evidence']):raise ValueError('Duplicate evidence key')
    for record in evidence.values():
        if record['path'] not in inputs or record['sha256']!=digest(inputs[record['path']]) or not record.get('origin') or not record.get('qualification'):raise ValueError('Evidence missing pinned authority/attribution')
    def refs(values):
        if not isinstance(values,list) or any(v not in evidence for v in values):raise ValueError('Unknown evidence reference')
    findings={f['key']:f for f in data['findings']}; hardware={h['key']:h for h in data['hardware_todos']}
    if len(findings)!=len(data['findings']) or len(hardware)!=len(data['hardware_todos']):raise ValueError('Duplicate finding/hardware key')
    for obj in [*findings.values(),*hardware.values()]:
        if not set(obj['ids'])<=set(ids) or not obj['ids']:raise ValueError('Unknown finding/hardware ID')
        refs(obj['evidence_refs'])
    for h in hardware.values():
        if h['status']!='TODO_AFTER_SOFTWARE' or any(not h.get(k) for k in ('steps','expected_observation','indispensable_physical_evidence','software_prerequisites')):raise ValueError('Incomplete physical checklist')
    for case in cases.values():
        inverse=sorted(r['path'] for r in routing['routes'] if case['id'] in r['ids'])
        if case['route_refs']!=inverse or not inverse:raise ValueError('Case inverse differs from routes')
        refs(case['initial_review']['evidence_refs'])
        for axis in AXES:
            value=case[axis]
            if value['status'] not in STATUSES or not value.get('scope'):raise ValueError('Unsupported/empty axis')
            refs(value['evidence_refs'])
            if value['status'] in ('PASS','MAPPED','REPAIRED_BOUNDED') and not value['evidence_refs']:raise ValueError('PASS requires bounded evidence')
            if value['status']!='PASS' and (not value.get('reason') or not value.get('next_action')):raise ValueError('NonPASS requires reason and next action')
        if any(f not in findings or case['id'] not in findings[f]['ids'] for f in case['finding_refs']):raise ValueError('Invalid finding join')
        if any(h not in hardware or case['id'] not in hardware[h]['ids'] for h in case['hardware_refs']):raise ValueError('Invalid hardware join')
        for key in ('repairs','regressions','independent_reviews'):
            for item in case[key]:
                refs(item['evidence_refs'])
                if key=='regressions' and item.get('XMLpin'):
                    record=item['XMLpin'];raw=inputs.get(record['path'])
                    if raw is None or digest(raw)!=record['sha256'] or len(raw)!=record['bytes']:raise ValueError('Regression XML pin differs from authority')
                    suite=ET.fromstring(raw).attrib
                    if item['suite']!=suite or item['class'] not in (suite.get('name','UNAVAILABLE'),suite.get('name','UNAVAILABLE').split('.')[-1]):raise ValueError('Regression suite/class differs from XML')
                if key=='regressions' and item.get('native_exit') is not None:
                    authority=item.get('native_exit_authority')
                    if not authority or json.loads(inputs[authority['path']])[authority['field']]!=item['native_exit']:raise ValueError('Unbound regression native exit')
        if not case.get('disposition') or not case.get('allowed_next_action'):raise ValueError('Missing final disposition')
    for objects,field in [(findings,'finding_refs'),(hardware,'hardware_refs')]:
        for key,obj in objects.items():
            if set(obj['ids'])!={id for id,c in cases.items() if key in c[field]}:raise ValueError('Finding/hardware inverse incomplete')
    limits=policy['retained_limits']
    for id in ('A04','W11','W20'):
        disposition='QUALIFIED_OPEN' if data['schema_version']==2 and id=='W20' else 'STOPPED3'
        if id in cases and (limits.get(id,{}).get('status')!='STOPPED3' or cases[id]['disposition']!=disposition):raise ValueError('Dropped STOPPED3 boundary')
    for name in ('A06_OVERFLOW_WITHDRAWN','BRYAN_LITZ_2_OF_5_FAILURES','APP02','APP16'):
        if not limits.get(name):raise ValueError('Dropped protected limitation')
    resource=policy['resource_review']
    if resource['physical_status']!='AUDITED_OPEN' or resource['generator_physical_status']!='REVIEW' or (resource['typed_reachable'],resource['resource_only'])!=(64,35):raise ValueError('Resource qualification lost')
    groups=policy['performance_groups']
    if {g['group'] for g in groups}!={'trajectory_table','sniper_solving','WEZ','group_size_scaling','audio_chunks','bitmap_warping'} or not policy.get('performance_part2_correction'):raise ValueError('Lost performance group/correction')
    performance=json.loads(inputs[policy['performance_record']])
    if groups!=performance['sixGroups'] or policy['performance_part2_correction']!=performance['authoritativeCorrection']:raise ValueError('Performance qualifications differ from literal receipt')
    if data['schema_version']==2:
        if not {'w20_disposition','performance_applicability'}<=set(policy):raise ValueError('Missing v2 applicability/disposition')
        validate_v2(policy,cases,sources,inputs,root,scan,refs,evidence)
    elif 'part1' in performance:
        for path,value in performance['part1']['current_source_sha256'].items():
            if path not in sources or sources[path]['sha256']!=value.lower():raise ValueError('Performance current-source continuity changed')
    if not data['historical_packet_resolution'].get('qualification'):raise ValueError('Packet history must remain separate')
    return {'cases':len(cases),'routes':len(paths),'sources':len(sources),'inputs':len(inputs),'evidence':len(evidence)}

def render(data):
    lines=['---','type: Audit Report','title: Recorded final case reconciliation matrix','description: Separates current source routing from recorded software, scientific, performance and physical evidence.','tags: [audit, math, evidence]','sources:','  - resource: final-case-matrix.json','  - resource: inventory.md','status: draft','---','','# Recorded case reconciliation','','This is a documentation and tooling reconciliation. Current source mapping does not establish universal mathematical, scientific, runtime or hardware correctness. Historical bounded successes and confirmed findings retain their scopes. No application or benchmark was rerun.','','| Case | Current routing | Correctness | Science | Performance | Disposition |','| --- | --- | --- | --- | --- | --- |']
    for c in sorted(data['cases'],key=lambda c:c['id']):lines.append('| '+ ' | '.join([c['id'],c['routing']['status'],c['correctness']['status'],c['science']['status'],c['performance']['status'],c['disposition']])+' |')
    lines+=['','## Remaining physical checklist','','Device availability: '+data['validation']['device_availability_summary'],'']
    for h in sorted(data['hardware_todos'],key=lambda h:h['key']):
        lines+=['### '+h['key']+' ('+', '.join(h['ids'])+')','',h['output']+' Status: '+h['status']+'.','', 'Software prerequisites: '+h['software_prerequisites'],'','Steps: '+'; '.join(h['steps']),'','Expected: '+h['expected_observation'],'','Physical evidence required: '+h['indispensable_physical_evidence'],'']
    lines+=['## Per-case evidence and next actions','']
    for c in sorted(data['cases'],key=lambda c:c['id']):
        lines+=['### '+c['id']+' — '+c['name'],'', 'Initial review (historical): '+c['initial_review']['summary'],'', 'Correctness: '+c['correctness']['reason'],'','Science: '+c['science']['reason'],'','Performance: '+c['performance']['reason'],'','Next action: '+c['allowed_next_action'],'', 'Current source routes: '+str(len(c['route_refs']))+'. Recorded chronology/repair entries: '+str(len(c['repairs']))+'. Regression records: '+str(len(c['regressions']))+'.','']
        if c['repairs']:lines+=['Recorded bounded chronology: '+'; '.join(dict.fromkeys(r['scope'] for r in c['repairs']))+'.','']
        for key in c['finding_refs']:
            finding=next(f for f in data['findings'] if f['key']==key)
            lines+=['Finding '+key+': '+finding['status']+'. '+finding['next_action'],'']
        for review in c['independent_reviews']:
            lines+=['Attributed bounded review: '+review['scope'],'']
    lines+=['## Preserved limits','','A04, W11 and W20 remain STOPPED3. The A06 overflow claim is withdrawn. Bryan Litz historical failures, APP02/APP16 policies, resource AUDITED_OPEN/generator REVIEW and all six qualified performance groups remain explicit in the authoritative JSON. Initial99 Astra reviews and11 later initial reviews are attributed history, not renewed correctness approval.','','Historical166/57 packet counts are not asserted current. Existing packet-resolution contracts are separate from application defects. Current source-scan publication is parent-owned after all final writes and HIGH review.','']
    if data['schema_version']==2:
        lines=[line.replace('A04, W11 and W20 remain STOPPED3.','A04 and W11 remain STOPPED3. W20 retains three historical STOPPED3 preparation failures; its current disposition is QUALIFIED_OPEN after the bounded six-test withdrawal.').replace('all six qualified performance groups','all six historical performance groups') for line in lines]
        w=data['validation']['w20_disposition']
        lines+=['## W20 historical and current boundaries','',
            'Historical preparation: STOPPED3; three inverse-restoration preparation failures, distinct from native execution. '+w['historical_preparation']['reason'],'',
            'Bounded withdrawal: six GREEN XML tests, native exit 0; historical tested source is pinned independently of current routing. '+w['bounded_withdrawal']['reason'],'',
            'Current disposition: QUALIFIED_OPEN. '+w['current']['reason'],'',
            'Historical source review: 38 source artifacts; this is not a 38-test receipt. '+w['source_review']['reason'],'',
            'Additional protection: UNVERIFIED. '+w['additional_protection']['reason'],'',
            '## Performance applicability at current sources','',
            'Historical distributions, six-group qualifications and authoritative correction remain literal recorded evidence. This table covers only the reviewed historically tracked dependencies; it is not a full transitive certification or a native performance rerun.','',
            '| Group | Current applicability | Reason |','| --- | --- | --- |']
        for g in data['validation']['performance_applicability']['groups']:
            lines.append('| '+g['group']+' | '+g['current_status']+' | '+g['reason'].replace('|','\\|').replace('\n',' ')+' |')
        lines+=['','Affected cases retain HISTORICAL performance with explicit current NOT_RUN; unchanged groups retain at most QUALIFIED applicability and their original caveats.','']
        for c in sorted(data['cases'],key=lambda c:c['id']):
            if c['performance'].get('current_status')=='NOT_RUN':lines+=['- '+c['id']+': performance '+c['performance']['status']+'; current NOT_RUN.']
        lines+=['']
    return '\n'.join(lines)

def main(argv=None):
    parser=argparse.ArgumentParser(); group=parser.add_mutually_exclusive_group(required=True);group.add_argument('--check',action='store_true');group.add_argument('--render',action='store_true');args=parser.parse_args(argv)
    try:
        data=json.loads(scanner(ROOT).validate_destination(ROOT,JSON_PATH).read_bytes());result=validate(data,ROOT);text=render(data).encode('utf-8')
        if args.render:scanner(ROOT).validate_destination(ROOT,MD_PATH).write_bytes(text)
        elif scanner(ROOT).validate_destination(ROOT,MD_PATH).read_bytes()!=text:raise ValueError('Rendered matrix is stale')
        print('PASS: '+json.dumps(result,sort_keys=True));return 0
    except (OSError,ValueError,KeyError,TypeError,ET.ParseError) as exc:print('FAIL: '+str(exc));return 1

if __name__=='__main__':raise SystemExit(main())
