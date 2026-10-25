from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path.cwd();ref=root/'docs/audits/math/reference'
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def write_new(name,value):
    with (ref/name).open('x',encoding='utf-8',newline='\n') as stream:json.dump(value,stream,indent=2);stream.write('\n')
sources=json.loads((ref/'u04-source-baseline.json').read_text(encoding='utf-8'))
for pin in sources:assert sha(root/pin['path'])==pin['sha256']
suites=[]
for name in ['u04-converter-red.xml','u04-vm-final-red.xml']:
    suite=ET.parse(ref/name).getroot()
    suites.append({'archive':name,'attributes':suite.attrib,'failed_cases':[{'method':case.attrib['name'],'message':case.find('failure').attrib.get('message','')} for case in suite.findall('testcase') if case.find('failure') is not None]})
assert suites[0]['attributes']['tests']=='14' and suites[0]['attributes']['failures']=='10'
assert suites[1]['attributes']['tests']=='77'
compiler=[]
for prefix in ['u04-converter-red','u04-vm-red','u04-vm-corrected-red','u04-vm-final-red']:
    count=0
    for path in ref.iterdir():
        if path.name.startswith(prefix+'-executed_') and path.suffix=='.json':
            value=json.loads(path.read_text(encoding='utf-8'));assert value['incremental'] is False;count+=1
    assert count
    compiler.append({'prefix':prefix,'doFirst_false_records':count,'first_vm_compile_only':prefix=='u04-vm-red'})
hygiene={row['path']:row for row in json.loads((ref/'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
protected=[]
for name in ['u23-final-source-review-packet.json','u23-documentation-corrected-review-packet.json','o05-final-source-review-packet.json','w08-ui-final-review-packet.json']:
    packet=json.loads((ref/name).read_text(encoding='utf-8'));exceptions=[]
    for pin in packet['pinned_files']:
        current=sha(root/pin['path'])
        if current!=pin['sha256']:
            row=hygiene[pin['path']];assert current==row['current_sha256'] and sha(root/row['archive'])==pin['sha256'];exceptions.append(pin['path'])
    protected.append({'packet':name,'sha256':sha(ref/name),'pins_checked':len(packet['pinned_files']),'historical_log_exceptions':exceptions,'other_mismatches':0})
proof={'status':'U04 regression-only preparation; production unchanged; high review pending.','sources':sources,'suites':suites,'compiler':compiler,'protected':protected,'policy':'Parsed nonfinite or numerically nonrepresentable conversion returns empty from helper, and VM retains raw/source tag/error. Malformed/unparseable and blank retain prior empty/new-tag policy. No positivity/cap or ongoing settings collector added. ToggleMetricSystem is local form action.','reference':'Independent exact represented Float products and Kotlin2.4 API contracts, fixed before tests; strict near-ten<2.5 policy retained.','history':'First VM invocation failed fixture compilation; copied Oct8 57-case XML is stale historical only. Quote loss in own added block and own LF->CRLF conversion corrected mechanically before actual VM tests. First actual77/16 has eight genuine FPS failures and eight mps initial wrong-resource fixture failures. High-approved initial expected resource correction only; final baseline retains all behavior expectations. Original57-test prefix is now byte-exact; no application repair occurred. Runtime NaN exceptions count as suite failures, not assertion failures. Later recovery/no-writes assertions after first failing retention assertions are not independently RED.','cost':'O(1) helper guards and existing form processing; latency/allocation/device/DI not measured or certified.'}
write_new('u04-preparation-proof.json',proof)
paths=[p for p in ref.iterdir() if p.is_file() and p.name.startswith('u04-') and p.name!='u04-preparation-review-packet.json']
paths += [root/pin['path'] for pin in sources]
paths += [root/'core/model/src/test/java/com/eli/ballisticspec/core/model/VelocityStringBoundaryTest.kt',root/'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt']
write_new('u04-preparation-review-packet.json',{'status':proof['status'],'proof':'u04-preparation-proof.json','protected':protected,'pinned_files':[{'path':p.relative_to(root).as_posix(),'sha256':sha(p)} for p in sorted(set(paths))]})
print(sha(ref/'u04-preparation-review-packet.json'),len(set(paths)))
