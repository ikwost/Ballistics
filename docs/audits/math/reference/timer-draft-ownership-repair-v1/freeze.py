"""Freeze corrected regression inputs before any native invocation; no application writes."""
from pathlib import Path
import hashlib, json, shutil
from datetime import datetime, timezone

root = Path(__file__).resolve().parents[5]
packet = Path(__file__).resolve().parent
paths = [
    'app/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftRoomIntegrationTest.kt',
    'app/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipRoomIntegrationFixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerAtomicDraftRoomTest.kt',
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareV2Test.kt',
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareV2Fixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingWaitAwareV2Test.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/PrimitiveShotTimerDaoWaitAwareFixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftRoomTest.kt',
]
paths += [p.relative_to(root).as_posix() for base in [
    root/'feature/shottimer/impl/src/main',
    root/'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase',
    root/'core/model/src/main/java',
] for p in base.rglob('*.kt')]
paths += ['core/data/src/main/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerRepository.kt',
          'core/data/src/main/java/com/eli/ballisticspec/data/dao/ShotTimerDao.kt',
          'core/data/src/main/java/com/eli/ballisticspec/data/entity/ShotTimerEntities.kt']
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
protected += [p for p in (root/'docs/audits/math/reference/timer-draft-wait-aware-reg-v1').rglob('*') if p.is_file()]
protected += [p for p in (root/'docs/audits/math/reference/timer-draft-wait-aware-reg-v2').rglob('*') if p.is_file()]
protected += [root/rel for rel in [
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareTest.kt',
    'feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/service/ShotTimerDraftOwnershipWaitAwareFixture.kt',
    'core/data/src/test/java/com/eli/ballisticspec/data/repository/OfflineFirstShotTimerDraftOrderingWaitAwareTest.kt']]
def record(p): return {'path':p.relative_to(root).as_posix(),'sha256':hashlib.sha256(p.read_bytes()).hexdigest()}
inputs=[record(p) for p in packet.glob('*') if p.is_file() and p.name not in ['protocol-manifest.json','preservation.json']]
for p in packet.glob('*'):
    if p.is_file() and p.name not in ['protocol-manifest.json','preservation.json']:
        dest=packet/'frozen-protocol'/(p.name+'.snapshot')
        dest.parent.mkdir(parents=True,exist_ok=True)
        shutil.copyfile(p,dest)
manifest={'frozenUtc':datetime.now(timezone.utc).isoformat(),'sources':records,'protocol':inputs,'protectedOriginals':[record(p) for p in protected]}
(packet/'protocol-manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print('Frozen sources:',len(records),'protected artifacts:',len(protected))
