from pathlib import Path
p=Path('docs/audits/math/reference/w20-prepare-recovery.py')
s=p.read_text(encoding='utf-8').replace("nl='\\r\\n'","nl='\\r\\n' if '\\r\\n' in b.decode() else '\\n'")
exec(compile(s,str(p),'exec'))
