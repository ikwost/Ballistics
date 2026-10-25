from pathlib import Path
import json,hashlib,xml.etree.ElementTree as ET
root=Path.cwd();ref=root/'docs/audits/math/reference'
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def write_new(name,value):
    with (ref/name).open('x',encoding='utf-8',newline='\n') as stream:json.dump(value,stream,indent=2);stream.write('\n')
sources=json.loads((ref/'u04-source-baseline.json').read_text(encoding='utf-8'))
changed={sources[0]['path'],sources[1]['path']}
span_proofs=[]
for pin in sources:
    path=root/pin['path'];old=(ref/('u04-before-'+path.name+'.snapshot')).read_bytes();current=path.read_bytes()
    assert hashlib.sha256(old).hexdigest().upper()==pin['sha256']
    if pin['path'] not in changed:assert sha(path)==pin['sha256'];continue
    start,end=(b'    fun fpsToMpsString(',b'    fun formatDistanceValue(') if path.name=='UnitConverterUtil.kt' else (b'    fun onVelocityUnitToggled(',b'    fun onDistanceChanged(')
    assert old[:old.index(start)]==current[:current.index(start)] and old[old.index(end):]==current[current.index(end):]
    span_proofs.append({'path':pin['path'],'before_sha256':pin['sha256'],'after_sha256':sha(path),'outside_authorized_span':'byte-exact'})
prep=json.loads((ref/'u04-preparation-review-packet.json').read_text(encoding='utf-8'))
for pin in prep['pinned_files']:
    if pin['path'] not in changed:assert sha(root/pin['path'])==pin['sha256'],pin['path']
hygiene={row['path']:row for row in json.loads((ref/'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
protected=[]
for group in prep['protected']:
    packetpath=ref/group['packet'];assert sha(packetpath)==group['sha256']
    packet=json.loads(packetpath.read_text(encoding='utf-8'));exceptions=[]
    for pin in packet['pinned_files']:
        current=sha(root/pin['path'])
        if current==pin['sha256']:continue
        if pin['path'] in changed:
            before=next(p for p in sources if p['path']==pin['path']);assert before['sha256']==pin['sha256'];exceptions.append({'path':pin['path'],'reason':'Authorized U04 current source counterpart; original snapshot retained'})
        else:
            row=hygiene[pin['path']];assert current==row['current_sha256'] and sha(root/row['archive'])==pin['sha256'];exceptions.append({'path':pin['path'],'reason':'Previously approved log encoding archive'})
    protected.append({'packet':group['packet'],'sha256':group['sha256'],'pins_checked':len(packet['pinned_files']),'approved_exceptions':exceptions,'other_mismatches':0})
suites=[];compiler=[]
for stage,expected in [('u04-converter-green',14),('u04-vm-green',77),('u04-prepare-compat',None),('u04-validation-compat',None)]:
    suite=ET.parse(ref/(stage+'.xml')).getroot();assert suite.attrib['failures']=='0' and suite.attrib['errors']=='0'
    if expected:assert int(suite.attrib['tests'])==expected
    assert json.loads((ref/(stage+'-native-exit.json')).read_text(encoding='utf-8'))['helper_native_exit']==0
    count=0
    for path in ref.iterdir():
        if path.name.startswith(stage+'-executed_') and path.suffix=='.json':
            record=json.loads(path.read_text(encoding='utf-8'));assert record['incremental'] is False and record['compiler_execution']=='doFirst reached';count+=1
    assert count
    compiler.append({'stage':stage,'actual_doFirst_false_records':count})
    suites.append({'archive':stage+'.xml','attributes':suite.attrib,'helper_native_exit':0})
gates=json.loads((ref/'u04-final-source-diff-exit.json').read_text(encoding='utf-8'));assert gates['git_diff_check_exit']==0
proof={'status':'U04 bounded source/test repair frozen; high source review pending.','spans':span_proofs,'prep78':'All unchanged except two authorized current production sources; fixture bytes exact.','protected':protected,'suites':suites,'compiler':compiler,'gates':gates,'behavior':'Finite converted Float within exact Double Int bounds before original rounding. Manual numeric failure retains raw/tag/error; local ToggleMetricSystem updates other form units while retaining failed velocity pair/error. Malformed and blank retain old empty/new-tag policy; finite negative/zero and strict near-ten<2.5 rounding unchanged.','attribution':'Core14/10 and final VM77/16 genuine RED -> unchanged GREEN. NaN runtime exceptions are JUnit failures, not assertion RED. Later no-write/recovery assertions only executed GREEN, not separately baseline RED. Four core and61 VM controls already passed. Initial compile/staleXML and resource expectation history preserved.','not_run':'Timing/allocation, device/IME/process lifecycle and DI graph validation. No simulator/physics accuracy or actual external settings-flow synchronization claim.','interfaces_schema_resources_build_PrepareDraft_validators':'unchanged'}
write_new('u04-final-source-proof.json',proof)
paths=[ref/'u04-final-source-proof.json',ref/'u04-freeze-final-source.py',ref/'u04-preparation-review-packet.json',ref/'u04-final-source-diff-output.txt',ref/'u04-final-source-diff-exit.json']
paths += [root/pin['path'] for pin in sources]
paths += [root/'core/model/src/test/java/com/eli/ballisticspec/core/model/VelocityStringBoundaryTest.kt',root/'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt']
paths += [p for p in ref.iterdir() if p.is_file() and (p.name.startswith('u04-repair-') or any(p.name.startswith(stage) for stage in ['u04-converter-green','u04-vm-green','u04-prepare-compat','u04-validation-compat']))]
write_new('u04-final-source-review-packet.json',{'status':proof['status'],'proof':'u04-final-source-proof.json','protected':protected,'pinned_files':[{'path':p.relative_to(root).as_posix(),'sha256':sha(p)} for p in sorted(set(paths))]})
print(sha(ref/'u04-final-source-review-packet.json'),len(set(paths)))
