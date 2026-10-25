"""Fixed two-class GREEN pair; run protection only after both authoritative results pass."""
import json,subprocess,sys
from pathlib import Path
LEAF=Path(__file__).resolve().parent
assert not (LEAF/'green-pair-execution.json').exists()
rows=[]
for attempt,selector in [('sniper-green-attempt1','SniperCooperativeCancellationTest'),
                         ('wez-green-attempt1','WezCooperativeCancellationTest')]:
    assert not any(LEAF.glob(attempt+'-*'))
    process=subprocess.run([sys.executable,'-B',str(LEAF/'capture.py'),'run',attempt,selector],cwd=Path.cwd())
    p=LEAF/(attempt+'-execution.json');row=json.loads(p.read_text()) if p.exists() else None
    rows.append(dict(attempt=attempt,selector=selector,helper_exit=process.returncode,execution=row))
    if process.returncode!=0:break
passed=len(rows)==2 and all(r['helper_exit']==0 and r['execution']['outcome']=='PASS' for r in rows)
with (LEAF/'green-pair-execution.json').open('x',encoding='utf-8',newline='\n') as f:
    json.dump(dict(outcome='PASS' if passed else 'NOT_PASS',attempts=rows,scope='14 actual work cessation cases + 2 pre-repair exact-bit compatibility observations; no performance/scientific claim'),f,indent=2);f.write('\n')
print(json.dumps(dict(outcome='PASS' if passed else 'NOT_PASS',attempts=[dict(attempt=r['attempt'],helper_exit=r['helper_exit'],native_exit=r['execution']['runner_exit'] if r['execution'] else None) for r in rows])))
if not passed:sys.exit(1)
