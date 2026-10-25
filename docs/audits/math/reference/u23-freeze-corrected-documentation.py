from pathlib import Path
import hashlib,json
root=Path.cwd();ref=root/'docs/audits/math/reference'
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def write_new(name,value):
    with (ref/name).open('x',encoding='utf-8',newline='\n') as stream:json.dump(value,stream,indent=2);stream.write('\n')
oldpacket=ref/'u23-documentation-review-packet.json'
assert sha(oldpacket)=='3E48CE4596859A4959970CF1946B038F75C14FE553EE4CC29327E831DDF1CF1B'
old=json.loads(oldpacket.read_text(encoding='utf-8'))
archive=ref/'u23-doc-stage1-evidence.md.snapshot'
for pin in old['pinned_files']:
    path=root/pin['path']
    if pin['path']=='docs/audits/math/evidence.md':assert sha(archive)==pin['sha256']
    else:assert sha(path)==pin['sha256'],pin['path']
append=json.loads((ref/'u23-doc-append-proof.json').read_text(encoding='utf-8'))
for row in append['records']:assert (root/row['path']).read_bytes().startswith((root/row['before_snapshot']).read_bytes())
hygiene={row['path']:row for row in json.loads((ref/'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
ui={row['path']:row['sha256'] for row in json.loads((ref/'w08-ui-final-review-packet.json').read_text(encoding='utf-8'))['pinned_files']}
for group in old['protected']:
    packetpath=ref/group['packet'];assert sha(packetpath)==group['sha256']
    packet=json.loads(packetpath.read_text(encoding='utf-8'))
    for pin in packet['pinned_files']:
        path=root/pin['path'];current=sha(path)
        if current==pin['sha256']:continue
        matches=[row for row in append['records'] if row['path']==pin['path']]
        if matches:assert matches[0]['before_sha256']==pin['sha256']
        elif pin['path'] in hygiene:
            row=hygiene[pin['path']];assert current==row['current_sha256'] and sha(root/row['archive'])==pin['sha256']
        elif group['packet']=='w08-final-source-review-packet.json' and path.name=='WezSimulationSheet.kt':assert current==ui[pin['path']]
        else:raise AssertionError(pin['path'])
gates=json.loads((ref/'u23-doc-corrected-gates.json').read_text(encoding='utf-8'))
assert gates=={'verify_docs_exit':0,'git_diff_check_exit':0}
log=(ref/'u23-doc-corrected-verify-output.txt').read_text(encoding='utf-8')
assert 'Docs: 139; references: 1304' in log and '33 concepts, 0 failures' in log
proof={'status':'Corrected U23 documentation frozen; high review pending.','prior_packet_sha256':sha(oldpacket),'prior25':'Unchanged except current evidence wording; exact stage1 evidence archived. All six original prefixes remain byte-exact.','protected':old['protected'],'gates':gates,'all_stream_verify_summary':log,'initial_gate':'Exit 0 retained; old full summary was tool-console observed/unarchived. Original thin log/exit JSON unchanged.','application_tests_resources_build':'No changes or reruns in correction phase.'}
write_new('u23-doc-corrected-final-proof.json',proof)
names=['u23-doc-correction-stage.py','u23-doc-correction-proof.json','u23-doc-stage1-evidence.md.snapshot','u23-doc-corrected-evidence.diff','u23-doc-corrected-verify-output.txt','u23-doc-corrected-diff-output.txt','u23-doc-corrected-gates.json','u23-doc-corrected-final-proof.json','u23-freeze-corrected-documentation.py','u23-documentation-review-packet.json']
paths=[ref/name for name in names]+[root/'docs/audits/math/evidence.md']
write_new('u23-documentation-corrected-review-packet.json',{'status':proof['status'],'proof':'u23-doc-corrected-final-proof.json','protected':old['protected'],'pinned_files':[{'path':p.relative_to(root).as_posix(),'sha256':sha(p)} for p in paths]})
print(sha(ref/'u23-documentation-corrected-review-packet.json'),len(paths))
