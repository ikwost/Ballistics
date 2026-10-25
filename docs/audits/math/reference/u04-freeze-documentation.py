from pathlib import Path
import hashlib,json
root=Path.cwd();ref=root/'docs/audits/math/reference'
def sha(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def write_new(name,value):
    with (ref/name).open('x',encoding='utf-8',newline='\n') as stream:json.dump(value,stream,indent=2);stream.write('\n')
append=json.loads((ref/'u04-doc-append-proof.json').read_text(encoding='utf-8'))
docs={row['path']:row for row in append['records']}
for relative,row in docs.items():
    path=root/relative;before=(root/row['before_snapshot']).read_bytes();current=path.read_bytes()
    assert current.startswith(before) and sha(path)==row['after_sha256'] and sha(root/row['before_snapshot'])==row['before_sha256']
    assert not current.startswith(b'\xef\xbb\xbf');current.decode('utf-8')
gates=json.loads((ref/'u04-doc-gates.json').read_text(encoding='utf-8'));assert gates=={'verify_docs_exit':0,'git_diff_check_exit':0}
log=(ref/'u04-doc-verify-output.txt').read_text(encoding='utf-8');assert 'Docs: 150; references: 1318' in log and '33 concepts, 0 failures' in log
sourcepacket=ref/'u04-final-source-review-packet.json'
assert sha(sourcepacket)=='7A3AE5D6BE815C55F7CF568F456C9A2214D8E6C8097BA0EF90F8C699E00CA27D'
source=json.loads(sourcepacket.read_text(encoding='utf-8'))
for pin in source['pinned_files']:assert sha(root/pin['path'])==pin['sha256']
spans={row['path']:row for row in json.loads((ref/'u04-final-source-proof.json').read_text(encoding='utf-8'))['spans']}
hygiene={row['path']:row for row in json.loads((ref/'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
protected=[]
for group in source['protected']:
    packetpath=ref/group['packet'];assert sha(packetpath)==group['sha256']
    packet=json.loads(packetpath.read_text(encoding='utf-8'));exceptions=[]
    for pin in packet['pinned_files']:
        current=sha(root/pin['path'])
        if current==pin['sha256']:continue
        if pin['path'] in docs:
            row=docs[pin['path']];assert pin['sha256']==row['before_sha256'];exceptions.append({'path':pin['path'],'reason':'Authorized append; exact prior prefix retained'})
        elif pin['path'] in spans:
            row=spans[pin['path']];assert current==row['after_sha256'] and pin['sha256']==row['before_sha256'];exceptions.append({'path':pin['path'],'reason':'Previously high-approved U04 current source counterpart'})
        else:
            row=hygiene[pin['path']];assert current==row['current_sha256'] and sha(root/row['archive'])==pin['sha256'];exceptions.append({'path':pin['path'],'reason':'Previously approved historical log encoding archive'})
    protected.append({'packet':group['packet'],'sha256':group['sha256'],'pins_checked':len(packet['pinned_files']),'approved_exceptions':exceptions,'other_mismatches':0})
proof={'status':'U04 bounded velocity documentation frozen; final high review pending. Source/test high PASS.','source_packet_sha256':sha(sourcepacket),'source50_pins':'All unchanged','prefixes':append['records'],'protected':protected,'gates':gates,'all_stream_summary':log,'current_case_count':102,'scope':'Bounded velocity helpers/form actions only; distance parsing/storage meanings and entire audit remain open. No application/test/resource/build edits or reruns during docs.'}
write_new('u04-documentation-proof.json',proof)
paths=[ref/'u04-documentation-stage.py',ref/'u04-freeze-documentation.py',ref/'u04-doc-append-proof.json',ref/'u04-doc-gates.json',ref/'u04-doc-verify-output.txt',ref/'u04-doc-diff-output.txt',ref/'u04-documentation-proof.json']
for row in append['records']:paths += [root/row['path'],root/row['before_snapshot'],root/row['diff']]
write_new('u04-documentation-review-packet.json',{'status':proof['status'],'proof':'u04-documentation-proof.json','protected':protected,'pinned_files':[{'path':p.relative_to(root).as_posix(),'sha256':sha(p)} for p in sorted(set(paths))]})
print(sha(ref/'u04-documentation-review-packet.json'),len(set(paths)))
