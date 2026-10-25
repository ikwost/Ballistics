from pathlib import Path
import hashlib,json
r=Path('docs/audits/math/reference');sha=lambda b:hashlib.sha256(b).hexdigest().upper()
p=Path('docs/audits/math/report.md');data=p.read_bytes();old=(r/'b18-b19-before-report.md.snapshot').read_bytes()
assert data[:len(old)]==old
suffix=data[len(old):].decode()
changes={'Eight actual native-zero invocations pass 99 tests':'Eight actual named invocations with exit0 pass 99 tests','four native routes each record nine':'four feature unit routes each record nine','Constant-size typed parsing/forwarding preserves solver complexity':'Existing string normalization and the added Boolean comparison leave solver integration work unchanged'}
for before,after in changes.items():assert suffix.count(before)==1;suffix=suffix.replace(before,after)
p.write_bytes(old+suffix.encode())
proof=json.loads((r/'b18-b19-resume-documentation-append-proof.json').read_bytes())
for entry in proof['proofs']:
    if entry['path']==p.as_posix():entry['new_sha256']=sha(p.read_bytes());entry['added_bytes']=len(p.read_bytes())-len(old)
proof['qualification']='HIGH requested only precise plain JUnit feature-route and string-normalization complexity wording in appended report; all old prefixes/source/test pins preserved; prior EB8D3780 packet retained historically.'
with (r/'b18-b19-resume-documentation-v2-append-proof.json').open('xb') as f:f.write((json.dumps(proof,indent=2)+'\n').encode())
print('three exact suffix substitutions')