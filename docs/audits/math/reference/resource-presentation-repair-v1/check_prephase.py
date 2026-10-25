from pathlib import Path
import json,hashlib
ROOT=Path(__file__).resolve().parents[5];OUT=Path(__file__).resolve().parent
proof=json.loads((ROOT/'docs/audits/math/reference/resource-source-record-v1/physical-resource-review-table.json').read_text(encoding='utf-8'))
rows=[]
for row in proof['rows']:
 if row['path'].startswith('core/common/src/main/res/values') and row['path'].endswith('/strings.xml'):
  actual=hashlib.sha256((ROOT/row['path']).read_bytes()).hexdigest()
  rows.append({'path':row['path'],'historical':row['source_sha256'],'current':actual,'match':actual==row['source_sha256']})
assert len(rows)==75
assert all(r['match'] for r in rows),rows
with (OUT/'prephase75-historical-source-check.json').open('x',encoding='utf-8') as f:json.dump(rows,f,indent=2);f.write('\n')
print('75/75 resource prephase raw hashes match historical HIGH pins.')
