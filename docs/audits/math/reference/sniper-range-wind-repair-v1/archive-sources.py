from pathlib import Path
import json,zipfile,hashlib,sys
p=Path(__file__).parent; attempt=sys.argv[1]
pins=json.loads((p/(attempt+'-pins.json')).read_text(encoding='utf-8'))
with zipfile.ZipFile(p/(attempt+'-sources.zip'),'w',zipfile.ZIP_DEFLATED) as z:
    for r in pins['files']:
        b=Path(r['path']).read_bytes()
        assert hashlib.sha256(b).hexdigest().upper()==r['sha256']
        z.writestr(r['path'],b)
print('Archived pinned raw sources',attempt)
