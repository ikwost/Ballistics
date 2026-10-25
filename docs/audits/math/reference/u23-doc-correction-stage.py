from pathlib import Path
import hashlib,json,difflib
root=Path.cwd();ref=root/'docs/audits/math/reference';path=root/'docs/audits/math/evidence.md'
before=path.read_bytes()
old=b'runtime/allocation, device/IME and field behavior are NOT_RUN'
new=b'runtime/allocation and physical-device/IME field behavior are NOT_RUN'
assert before.count(old)==1
with (ref/'u23-doc-stage1-evidence.md.snapshot').open('xb') as stream:stream.write(before)
after=before.replace(old,new)
assert path.read_bytes()==before
path.write_bytes(after)
with (ref/'u23-doc-corrected-evidence.diff').open('x',encoding='utf-8',newline='\n') as stream:
    stream.writelines(difflib.unified_diff(before.decode().splitlines(True),after.decode().splitlines(True),fromfile='stage1/evidence.md',tofile='corrected/evidence.md'))
proof={'only_delta':'runtime/allocation and physical-device/IME field behavior are NOT_RUN','stage1_sha256':hashlib.sha256(before).hexdigest().upper(),'current_sha256':hashlib.sha256(after).hexdigest().upper(),'prior_gate_qualification':'First verify_docs exit 0 is retained. Full 137 docs/1304 references summary was observed in tool console, not archived in the thin output file; it retained only OKF 33/0. New all-stream gate is authoritative retained output.'}
with (ref/'u23-doc-correction-proof.json').open('x',encoding='utf-8',newline='\n') as stream:json.dump(proof,stream,indent=2);stream.write('\n')
print('Only requested evidence wording corrected; stage1 bytes archived.')
