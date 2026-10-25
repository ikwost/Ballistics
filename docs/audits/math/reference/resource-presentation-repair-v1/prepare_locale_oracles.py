"""Refine preparatory rows to Serbian decimal formatting before any RED execution."""
from pathlib import Path
import json,re
ROOT=Path(__file__).resolve().parents[5]; OUT=Path(__file__).resolve().parent
rows=json.loads((OUT/'frozen-typed64.json').read_text(encoding='utf-8'))
target=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
source=target.read_text(encoding='utf-8')
for row in rows:
 if any(s.endswith('f') for s in row['signature']):
  old=row['expected']; new=re.sub(r'(?<=\d)\.(?=\d)',',',old)
  line=next(line for line in source.splitlines() if 'Row("'+row['key']+'",' in line)
  changed=line.replace(json.dumps(old,ensure_ascii=False),json.dumps(new,ensure_ascii=False))
  assert changed!=line
  source=source.replace(line,changed)
  row['expected']=new
target.write_text(source,encoding='utf-8',newline='\n')
with (OUT/'prepared-typed64-serbian-decimals.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(rows,f,ensure_ascii=False,indent=2);f.write('\n')
print('Serbian comma decimal literals prepared; no tests executed and no resources mutated.')
