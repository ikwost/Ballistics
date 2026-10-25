from pathlib import Path
import hashlib,json,subprocess,re
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
proof=json.loads((ref/'w11-documentation-append-proof.json').read_bytes());docs={p['path']:p for p in proof['records']}
for path,p in docs.items():
    before=(ref/p['before']).read_bytes();current=(root/path).read_bytes()
    assert sha(before)==p['before_sha'] and sha(current)==p['after_sha'] and current.startswith(before)
    assert not current.startswith(b'\xef\xbb\xbf')
protected=[]
for name in ['w11-final-source-review-packet.json','t15-final-source-review-packet.json','t15-documentation-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for pin in packet['pinned_files']:
        current=(root/pin['path']).read_bytes()
        if sha(current)==pin['sha256']:continue
        assert name=='t15-documentation-review-packet.json' and pin['path'] in docs and docs[pin['path']]['before_sha']==pin['sha256']
        assert current.startswith((ref/docs[pin['path']]['before']).read_bytes())
        exceptions.append(dict(path=pin['path'],reason='Authorized W11 append; exact approved prior bytes retained'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
assert protected[0]['sha256']=='2DB9FF93ADFEDB84280FB6F6622D0DCA62241BE3BFCD9549CFC73598AC26161E'
assert protected[1]['sha256']=='BBCB4DD4CF2EB1AF6FE76EF9D8C45604F0DA9069EF957204E64CD41F7F190957'
assert protected[2]['sha256']=='B527E1CCEAC8BC0E491952EB3E244C52A6CC21CA1CC403ED46FBE7E1A1D20D52'
assert json.loads((ref/'w11-doc-verify-exit.json').read_bytes())['native_exit']==0
log=(ref/'w11-doc-verify-output.txt').read_text(encoding='utf-8')
counts=re.search(r'Docs: (\d+); references: (\d+)',log);okf=re.search(r'OKF project: (\d+) concepts, (\d+) failures',log)
assert counts and okf and okf[2]=='0'
owned=list(docs)+['docs/audits/math/reference/w11-append-documentation.py','docs/audits/math/reference/w11-freeze-documentation.py']
diff=subprocess.run(['git','diff','--check','--',*owned],cwd=root,capture_output=True)
create('w11-doc-diff-output.txt',diff.stdout+diff.stderr);create('w11-doc-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode,scope=owned))+'\n').encode());assert diff.returncode==0
names=['w11-doc-baseline-status.txt','w11-doc-baseline-diff.patch','w11-documentation-append-proof.json','w11-append-documentation.py','w11-freeze-documentation.py','w11-doc-verify-output.txt','w11-doc-verify-exit.json','w11-doc-diff-output.txt','w11-doc-diff-exit.json']
for p in docs.values():names.extend([p['before'],p['diff']])
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=p,sha256=r['after_sha'])for p,r in docs.items())
packet=dict(status='W11 bounded documentation frozen; HIGH review pending',source_high=protected[0]['sha256'],source_high_reviewer='/root/moving_review',prior_documentation_high=protected[2]['sha256'],current_cases=102,original_cases=99,append_only_documents=6,verification=dict(documents=int(counts[1]),references=int(counts[2]),okf_concepts=int(okf[1]),okf_failures=int(okf[2]),native_exit=0,diff_exit=0,full_all_stream_utf8_no_bom=True),final_selected_tests=dict(helper=27,display=21,display_total_methods=22,viewmodel=33,total=81,actual_incremental_false=[9,22,9]),unverified='Native public Custom input/callback/IME/layout STOPPED after3desktop hypotheses. Exact sole method exclusion retained. Device/physicalopticalaccuracy/DI/timingallocation NOT_RUN; no full22/full40/Dialog GREEN.',source_tests_resources='Read-only throughout documentation; no application/build/schema/resource/test writes',protected=protected,pinned_files=pins)
create('w11-documentation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode())
print(sha((ref/'w11-documentation-review-packet.json').read_bytes()),len(pins),packet['verification'])

