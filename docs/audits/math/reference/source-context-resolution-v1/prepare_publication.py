"""Archive affected navigation, qualify exact old aliases, render two indexes."""
from pathlib import Path
import hashlib
import json
import sys
import zipfile

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def dump(name,value):
    with (HERE/name).open('x',encoding='utf-8',newline='\n') as f:json.dump(value,f,indent=2);f.write('\n')
ref=HERE.parent/'index.md'
before=pin(ref)
baseline=json.loads((HERE/'baseline-input-pins.json').read_bytes())
assert before==next(r for r in baseline if r['path']==before['path'])
with zipfile.ZipFile(HERE/'navigation-before.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
    entry=zipfile.ZipInfo(before['path'],date_time=(2026,10,17,0,0,0));z.writestr(entry,ref.read_bytes())
aliases=[]
for name,archive,expected in (
    ('s2-wind-preparation-v1',HERE.parent/'s2-wind-execution-v1/navigation-before.zip','1E1C5B2786B136119769D4F8BBDA872ADEE2290721C42F65E08AE77A13B3908A'),
    ('s2-wind-execution-v1',HERE/'navigation-before.zip','B865F7CF1B813905294565B312ED9A08974D43C306D92D346308DAEAE764D429')):
    manifest=HERE.parent/name/'review-manifest.json'
    assert sha(manifest.read_bytes())==expected
    rows=[r for r in json.loads(manifest.read_bytes())['records'] if r['path']==before['path']]
    assert len(rows)==1
    with zipfile.ZipFile(archive) as z:
        assert z.namelist().count(before['path'])==1
        b=z.read(before['path']);assert len(b)==rows[0]['bytes'] and sha(b)==rows[0]['sha256']
    aliases.append(dict(source_manifest=pin(manifest),historical_record=rows[0],archive=pin(archive),entry=before['path'],
        scope='exact archived external index identity only; current logical view differs'))
progress=ROOT/'docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md'
execution=json.loads((HERE.parent/'s2-wind-execution-v1/review-manifest.json').read_bytes())
assert pin(progress)==next(r for r in execution['records'] if r['path']==progress.relative_to(ROOT).as_posix())
dump('historical-navigation-aliases.json',dict(aliases=aliases,unchanged_native_progress=pin(progress)))
dump('focused-attempt1-launch-failure-relayed.json',dict(status='NOT_EXECUTED',
    provenance='transcribed from tool-observed Python traceback, not original stderr bytes',
    error='FileNotFoundError [WinError 2]: powershell.exe not on child PATH',
    stdout_bytes=0,stderr_bytes=0,correction='resolve existing SystemRoot/System32/WindowsPowerShell/v1.0/powershell.exe'))
sys.path.insert(0,str(ROOT/'scripts/okf'))
import okf
issues,concepts=okf.inspect(ROOT/'docs',ROOT,'project')
local=[v for values in issues.values() for v in values if v['path'].startswith('audits/math/reference/source-context-resolution-v1/')]
assert not local,local
for directory in (HERE,HERE.parent):
    b=okf.render_index(ROOT/'docs',directory,concepts).encode('utf-8')
    if directory==HERE:
        with (directory/'index.md').open('xb') as f:f.write(b)
    else:
        assert pin(ref)==before;ref.write_bytes(b)
dump('publication-preflight.json',dict(local_metadata='PASS',reference_before=before,reference_after=pin(ref),
    discovery_renderer='existing okf.render_index, two affected indexes only',context='not historical target certification'))
print('PASS: navigation archived, two historical aliases verified, two indexes rendered')
