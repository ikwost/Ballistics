"""Freeze corrected regression inputs before any native invocation; no application writes."""
from pathlib import Path
import hashlib, json, shutil
from datetime import datetime, timezone

root = Path(__file__).resolve().parents[5]
packet = Path(__file__).resolve().parent
paths = [
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareTest.kt',
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareFixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingWaitAwareTest.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/DeferredShotTimerDaoFixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftRoomTest.kt',
]
paths += [p.relative_to(root).as_posix() for base in [
    root/'feature/shottimer/impl/src/main',
    root/'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase',
    root/'core/model/src/main/java',
] for p in base.rglob('*.kt')]
paths += ['core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt',
          'core/data/src/main/java/com/eli/ballisticspec/data/dao/ShotTimerDao.kt',
          'core/data/src/main/java/com/eli/ballisticspec/data/mapper/ShotTimerMappers.kt']
records=[]
for rel in sorted(set(paths)):
    path=root/rel
    if not path.exists(): continue
    target=packet/'frozen-sources'/rel
    target.parent.mkdir(parents=True,exist_ok=True)
    shutil.copyfile(path,target)
    records.append({'path':rel,'sha256':hashlib.sha256(path.read_bytes()).hexdigest()})
old = root/'docs/audits/math/reference/timer-draft-ownership-reg-v1'
protected = [p for p in old.rglob('*') if p.is_file()]
protected += [root/'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service'/n for n in ['ShotTimerDraftOwnershipTest.kt','ShotTimerDraftOwnershipFixture.kt']]
protected += [root/'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingTest.kt']
def record(p): return {'path':p.relative_to(root).as_posix(),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()}
inputs=[record(p) for p in packet.glob('*') if p.is_file() and p.name not in ['protocol-manifest.json','preservation.json']]
manifest={'frozenUtc':datetime.now(timezone.utc).isoformat(),'sources':records,'protocol':inputs,'protectedOriginals':[record(p) for p in protected]}
(packet/'protocol-manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print('Frozen sources:',len(records),'protected artifacts:',len(protected))
