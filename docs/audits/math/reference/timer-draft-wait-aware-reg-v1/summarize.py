from pathlib import Path
import hashlib, json, shutil
import xml.etree.ElementTree as ET
from datetime import datetime, timezone
packet=Path(__file__).resolve().parent
root=packet.parents[4]
source=root/'core/data/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.data.repository.OfflineFirstShotTimerDraftRoomTest.xml'
shutil.copyfile(source,packet/'room-baseline.tests.xml')
manifest=json.loads((packet/'protocol-manifest.json').read_text())
preservation=[]
for row in manifest['sources']+manifest['protectedOriginals']:
    now=hashlib.sha256((root/row['path']).read_bytes()).hexdigest()
    preservation.append(dict(row,currentSha256=now,unchanged=now==row['sha256']))
(packet/'preservation.json').write_text(json.dumps(preservation,indent=2)+'\n',encoding='utf-8')
runs=[]
for tag,runname in [('feature','feature-baseline-elevated'),('ordering','ordering-baseline'),('room','room-baseline')]:
    run=json.loads((packet/(runname+'-exit.json')).read_text())
    xml=packet/(tag+'-baseline.tests.xml'); suite=ET.parse(xml).getroot()
    stamp=xml.stat()
    runs.append({'run':run,'xml':xml.name,'xmlSha256':hashlib.sha256(xml.read_bytes()).hexdigest(),
                 'freshTimestampAfterStart':datetime.fromisoformat(suite.attrib['timestamp'].replace('Z','+00:00')) >= datetime.fromisoformat(run['startUtc'].replace('Z','+00:00')),
                 'suite':suite.attrib,'cases':[{'name':c.attrib['name'],'failure':c.find('failure').attrib if c.find('failure') is not None else None} for c in suite.findall('testcase')]})
(packet/'execution-results.json').write_text(json.dumps({'runs':runs,'initialAccessDenied':'feature-baseline-exit.json','preservationPass':all(r['unchanged'] for r in preservation)},indent=2)+'\n',encoding='utf-8')
print('Source/original preservation:',all(r['unchanged'] for r in preservation))
print([(r['suite']['tests'],r['suite']['failures'],r['freshTimestampAfterStart']) for r in runs])
