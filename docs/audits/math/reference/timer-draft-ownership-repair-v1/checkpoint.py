from pathlib import Path
import hashlib, json, shutil
from datetime import datetime, timezone
import xml.etree.ElementTree as ET

packet=Path(__file__).resolve().parent
root=packet.parents[4]
owned=[
 'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ShotTimerDraftOwnership.kt',
 'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/ShotTimerUseCases.kt',
 'core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt',
 'core/data/src/main/java/com/eli/ballisticspec/data/dao/ShotTimerDao.kt',
 'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/service/ShotTimerService.kt',
 'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModel.kt',
 'feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/ui/state/ShotTimerServiceCoordinator.kt',
 'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepositoryTest.kt',
 'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/ui/ShotTimerViewModelTest.kt',
]
def pin(p): return hashlib.sha256(p.read_bytes()).hexdigest()
records=[]
for rel in owned:
    source=root/rel; target=packet/'writer-checkpoint-sources'/(rel+'.snapshot')
    target.parent.mkdir(parents=True,exist_ok=True); shutil.copyfile(source,target)
    records.append({'path':rel,'sha256':pin(source),'snapshot':target.relative_to(packet).as_posix()})
frozen=json.loads((packet/'protocol-manifest.json').read_text())
protected=[dict(row,currentSha256=pin(root/row['path']),unchanged=pin(root/row['path'])==row['sha256']) for row in frozen['protectedOriginals']]
outside=[dict(row,currentSha256=pin(root/row['path']),unchanged=pin(root/row['path'])==row['sha256']) for row in frozen['sources'] if row['path'] not in owned]
runs=[]
for tag in ['integration-baseline','atomic-room-baseline','integration-clear-baseline-rerun']:
    info=json.loads((packet/(tag+'-exit.json')).read_text())
    xml=packet/(tag+'.tests.xml'); suite=ET.parse(xml).getroot()
    fresh=datetime.fromisoformat(suite.attrib['timestamp'].replace('Z','+00:00')) >= datetime.fromisoformat(info['startUtc'].replace('Z','+00:00'))
    cases=[{'name':c.attrib['name'],'failure':c.find('failure').attrib if c.find('failure') is not None else None} for c in suite.findall('testcase')]
    runs.append({'run':info,'suite':suite.attrib,'xml':xml.name,'xmlSha256':pin(xml),'freshAfterStart':fresh,'cases':cases})
result={'utc':datetime.now(timezone.utc).isoformat(),'state':'UNCOMPILED_UNTESTED_UNREVIEWED_INITIAL_PATCH',
        'postPatchTestInvocations':0,'sources':records,'protectedOriginals':protected,'frozenOutsideProductionScope':outside,'baselineRuns':runs,
        'protectedPass':all(r['unchanged'] for r in protected),'outsidePass':all(r['unchanged'] for r in outside)}
(packet/'writer-checkpoint.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print('Protected original/V1/V2:',result['protectedPass'],'Outside source scope:',result['outsidePass'])
print('Baselines:',[(r['suite']['tests'],r['suite']['failures'],r['freshAfterStart']) for r in runs])
