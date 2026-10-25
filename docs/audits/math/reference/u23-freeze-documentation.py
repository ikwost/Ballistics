from pathlib import Path
import hashlib
import json

root = Path.cwd()
ref = root / 'docs/audits/math/reference'
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def write_new(name, value):
    with (ref/name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value,stream,indent=2);stream.write('\n')

append = json.loads((ref/'u23-doc-append-proof.json').read_text(encoding='utf-8'))
doc_paths = {row['path']: row for row in append['records']}
for relative,row in doc_paths.items():
    current=(root/relative).read_bytes();before=(root/row['before_snapshot']).read_bytes()
    assert current.startswith(before) and sha(root/relative)==row['after_sha256']
    assert sha(root/row['before_snapshot'])==row['before_sha256']
    assert not current.startswith(b'\xef\xbb\xbf')
gates=json.loads((ref/'u23-doc-gates.json').read_text(encoding='utf-8'))
assert gates=={'verify_docs_exit':0,'git_diff_check_exit':0}

hygiene={row['path']:row for row in json.loads((ref/'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
ui={row['path']:row['sha256'] for row in json.loads((ref/'w08-ui-final-review-packet.json').read_text(encoding='utf-8'))['pinned_files']}
protected=[]
for name in ['u23-final-source-review-packet.json','o05-final-source-review-packet.json','o05-documentation-corrected-review-packet.json','w08-ui-final-review-packet.json','w08-final-source-review-packet.json']:
    packet=json.loads((ref/name).read_text(encoding='utf-8'))
    exceptions=[]
    for pin in packet['pinned_files']:
        path=root/pin['path'];current=sha(path)
        if current==pin['sha256']:continue
        if pin['path'] in doc_paths:
            row=doc_paths[pin['path']]
            assert row['before_sha256']==pin['sha256']
            exceptions.append({'path':pin['path'],'reason':'Authorized append; exact prior prefix retained'})
        elif pin['path'] in hygiene:
            row=hygiene[pin['path']]
            assert current==row['current_sha256'] and sha(root/row['archive'])==pin['sha256']
            exceptions.append({'path':pin['path'],'reason':'Previously approved UTF8 hygiene; exact historical raw archive retained'})
        elif name=='w08-final-source-review-packet.json' and path.name=='WezSimulationSheet.kt':
            assert current==ui[pin['path']]
            exceptions.append({'path':pin['path'],'reason':'Previously approved W08 UI source counterpart'})
        else:raise AssertionError(pin['path'])
    protected.append({'packet':name,'sha256':sha(ref/name),'pins_checked':len(packet['pinned_files']),'approved_exceptions':exceptions,'other_mismatches':0})
proof={'status':'U23 append-only documentation frozen; high review pending. Source review has high PASS.','six_prefixes':append['records'],'protected':protected,'gates':gates,'verify_summary':(ref/'u23-doc-verify-output.txt').read_text(encoding='utf-8'),'current_case_count':102,'application_tests_resources_build':'Read-only in this phase; no test reruns, source/resource/build changes or device execution.'}
write_new('u23-documentation-proof.json',proof)
paths=[ref/'u23-documentation-stage.py',ref/'u23-freeze-documentation.py',ref/'u23-doc-append-proof.json',ref/'u23-doc-gates.json',ref/'u23-doc-verify-output.txt',ref/'u23-doc-diff-output.txt',ref/'u23-documentation-proof.json']
for row in append['records']:paths += [root/row['path'],root/row['before_snapshot'],root/row['diff']]
pins=[{'path':p.relative_to(root).as_posix(),'sha256':sha(p)} for p in sorted(set(paths))]
write_new('u23-documentation-review-packet.json',{'status':proof['status'],'proof':'u23-documentation-proof.json','protected':protected,'pinned_files':pins})
print(sha(ref/'u23-documentation-review-packet.json'),len(pins))
