from pathlib import Path
import hashlib,json,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
old=(ref/'w11-preparation-review-packet.json').read_bytes()
for p in json.loads(old)['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
r=E.parse(ref/'w11-preset-native-before.xml').getroot();assert r.attrib['tests']=='1' and r.attrib['failures']=='0' and r.attrib['skipped']=='0'
records=[]
for p in sorted(ref.glob('w11-preset-native-before-executed*.json')):
    data=json.loads(p.read_bytes());assert data['incremental'] is False;records.append(dict(path='docs/audits/math/reference/'+p.name,sha256=sha(p.read_bytes()),actual_doFirst=data))
policy=dict(status='HIGHfinalprep pending; proposalsunchanged',preset=dict(summary=r.attrib,method=r.find('testcase').attrib['name'],qualification='FIRST actual existing-preset HUD508 integration PASS beforemath/displayrepair, not repairedCustom500 or addedphysical calibration. Actual actionorder508thenhide asserted; Custom preservedUNVERIFIED.'),actual_compilers=records,selected_is_not_execution=True,DI='NOT_RUN under temporaryappKoincompileSafetyfalse')
create('w11-preparation-preset-results.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-preparation-review-packet.json','w11-preset-native-before.xml','w11-preset-native-before-helper-output.txt','w11-preset-native-before-selected.json','w11-preset-native-before-koin-diagnostic.json','w11-preparation-preset-results.json','w11-freeze-preparation-preset.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=x['path'],sha256=x['sha256'])for x in records]
create('w11-preparation-preset-review-packet.json',(json.dumps(dict(status='HIGHprep finalpresetproof pending; original24pinsallmatch',original_sha=sha(old),pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-preparation-preset-review-packet.json').read_bytes()),len(pins))
