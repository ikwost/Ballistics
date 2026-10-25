"""Exactly two named normal-runner attempts; expected failure never means product PASS."""
import hashlib, json, subprocess, sys
from pathlib import Path

leaf=Path(__file__).resolve().parent
assert not (leaf/'red-pair-attempt2-execution.json').exists()
assert not (Path.cwd()/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/CooperativeCancellationCompatibilityCaptureTest.kt').exists()
fixture=Path.cwd()/'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json'
assert hashlib.sha256(fixture.read_bytes()).hexdigest().upper()=='804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31'
rows=[]
for attempt,selector in [('sniper-red-attempt2','SniperCooperativeCancellationTest'),
                         ('wez-red-attempt2','WezCooperativeCancellationTest')]:
    assert not any(leaf.glob(attempt+'-*'))
    proc=subprocess.run([sys.executable,'-B',str(leaf/'capture.py'),'run',attempt,selector],cwd=Path.cwd())
    path=leaf/(attempt+'-execution.json')
    row=json.loads(path.read_text()) if path.exists() else None
    rows.append(dict(attempt=attempt,selector=selector,capture_helper_exit=proc.returncode,
                     native_runner_exit=row['runner_exit'] if row else None,xml=row['xml'] if row else None))
    if proc.returncode!=0:break
result=dict(attempts=rows,product_pass='NOT_CLAIMED',meaning='Native runner exits/XML are authoritative; expected RED is defect evidence, not product success')
with (leaf/'red-pair-attempt2-execution.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(result,f,indent=2);f.write('\n')
print(json.dumps(result))
if len(rows)!=2 or any(x['capture_helper_exit']!=0 for x in rows):sys.exit(2)
