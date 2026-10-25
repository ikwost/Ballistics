"""Build bounded writer results without replacing frozen protocol/checkpoint evidence."""
from pathlib import Path
from datetime import datetime, timezone
import hashlib, json, shutil
import xml.etree.ElementTree as ET

packet = Path(__file__).resolve().parent
root = packet.parents[4]
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def write(name, value):
    (packet/name).write_text(json.dumps(value, indent=2)+'\n', encoding='utf-8')
checkpoint = json.loads((packet/'writer-checkpoint.json').read_text())
protocol = json.loads((packet/'protocol-manifest.json').read_text())
labels = ['publication-green-1','save-snapshot-green-2','ownership-v2-green-1',
          'ordering-v2-green-1','app-room-green-1','atomic-room-green-1',
          'compat-repository-1','compat-viewmodel-1','compat-history-1',
          'compat-service-stats-1','compat-service-input-1','compat-splits-1']
results=[]
for label in labels + ['publication-red-escalated','save-snapshot-green-1']:
    info=json.loads((packet/(label+'-exit.json')).read_text())
    xml=packet/(label+'.tests.xml'); suite=ET.parse(xml).getroot()
    results.append({'label':label,'exit':info,'xml':xml.name,'xmlSha256':sha(xml),
        'tests':int(suite.attrib['tests']),'failures':int(suite.attrib['failures']),
        'errors':int(suite.attrib['errors']),'skipped':int(suite.attrib['skipped']),
        'cases':[{'name':case.attrib['name'],'failure':case.find('failure').attrib if case.find('failure') is not None else None} for case in suite.findall('testcase')],
        'classification': 'PASS' if label in labels else ('PRODUCT_RED' if label=='publication-red-escalated' else 'FIXTURE_TIMEOUT_FIRST_ORACLE_NOT_REACHED')})
sources=[]
extras=list((root/'feature/shottimer/impl/src/test').rglob('ShotTimerSaveSnapshotTest.kt'))+list((root/'feature/shottimer/impl/src/test').rglob('ShotTimerDraftPublicationTest.kt'))
paths=[row['path'] for row in checkpoint['sources']]+[p.relative_to(root).as_posix() for p in extras]
for rel in paths:
    source=root/rel; target=packet/'current-sources'/(hashlib.sha256(rel.encode()).hexdigest()[:16]+'.snapshot')
    target.parent.mkdir(exist_ok=True); shutil.copyfile(source,target)
    sources.append({'path':rel,'sha256':sha(source),'snapshot':target.relative_to(packet).as_posix()})
protected=[dict(row,currentSha256=sha(root/row['path']),unchanged=sha(root/row['path'])==row['sha256']) for row in protocol['protectedOriginals']]
outside=[dict(row,currentSha256=sha(root/row['path']),unchanged=sha(root/row['path'])==row['sha256']) for row in protocol['sources'] if row['path'] not in paths]
compat=[]
prior_path=root/'docs/audits/math/reference/timer-draft-ownership-reg-v1/baseline/all-files.json'
prior=json.loads(prior_path.read_text())
for name in ['OfflineFirstShotTimerRepositoryTest','ShotTimerViewModelTest','ShotTimerHistoryViewModelTest',
             'ShotTimerServiceDraftStatsTest','ShotTimerServiceInputBoundaryTest','CalculateShotSplitsUseCaseTest']:
    matches=[p for base in ['core/data/src/test','core/domain/src/test','feature/shottimer/impl/src/test'] for p in (root/base).rglob(name+'.kt')]
    for p in matches:
        rel=p.relative_to(root).as_posix()
        old=next((r for r in prior['files'] if r['path']==rel),None)
        compat.append({'class':name,'path':rel,'sha256':sha(p),
                       'capture':'Post-run current oracle hash; per-run pre-execution snapshot exists only where included in that run pins JSON.',
                       'earlierFrozenOracle':{'manifest':prior_path.relative_to(root).as_posix(),'manifestSha256':sha(prior_path),
                           'frozenUtc':prior['utc'],'record':old,'matchesCurrent':old['sha256'].lower()==sha(p)} if old else None})
green=[row for row in results if row['label'] in labels]
write('current-results.json',{'utc':datetime.now(timezone.utc).isoformat(),
    'status':'TARGETED_TESTS_PASS_PENDING_INDEPENDENT_FINAL_REVIEW',
    'greenTests':sum(r['tests'] for r in green),'greenInvocations':len(green),'runs':results,
    'sources':sources,'compatibilityOracleSupplement':compat,
    'protectedOriginals':protected,'outsideFrozenScope':outside,
    'protectedPass':all(r['unchanged'] for r in protected),'outsidePass':all(r['unchanged'] for r in outside),
    'notRun':['Hardware/physical microphone/sample-clock/foreground notification/process death','DI assembly','Documentation/OKF gates parent handoff'],
    'limitations':['No restoration guarantee for prior P after superseded A already entered and succeeded.',
       'Controlled Save snapshot supplement does not establish actual B service ownership or SQL behavior.',
       'Original cold pre-Clear timeout root cause remains unproven; approved unchanged baseline rerun reached actual NULL oracle and failed.',
       'A04/W11/W20 STOPPED3 protected; no retry. A07/A08 historical scientific/device qualifications preserved.']})
stub=packet/'repair-report-pre-run.snapshot'
write('repair-report-alias.json',{'utc':datetime.now(timezone.utc).isoformat(),
    'originalProtocolRecord':next(r for r in protocol['protocol'] if r['path'].endswith('/repair-report.md')),
    'originalSnapshot':stub.name,'originalSha256':sha(stub),
    'qualification':'Original protocol report pin resolves only to archived pre-run snapshot; current report is a separately derived execution account, not unchanged frozen bytes.'})
rows='\n'.join(f"| {r['label']} | {r['tests']} | {r['failures']} | {r['errors']} | {r['skipped']} | {r['exit']['nativeExit']} |" for r in green)
report='''---
type: Reference
title: Timer draft ownership and Room repair evidence
description: Records bounded timer ownership, persistence order, parent identity and actual SQL atomic replacement evidence.
tags: [timer, persistence, repair]
sources:
  - resource: protocol.md
  - resource: current-results.json
  - resource: repair-report-alias.json
status: stable
---

# Timer draft ownership and Room repair evidence

Targeted software verification passes; independent final HIGH source/results review is pending at this writer checkpoint. Current sources, fresh XML, native exits, UTC starts and limits are bound in [current results](current-results.json). Original/V1/V2 tests and evidence remain unchanged; the original report stub is preserved through the [explicit report alias](repair-report-alias.json). Original protocol source pins describe the pre-repair baseline, not current production bytes.

The seven-path implementation uses weak referential repository ownership, synchronous validated Start/Reset fences, one immutable service Stop writer, repeated-Stop suppression, Reset suppression, shared serialized admitted persistence that settles across coroutine lifetime cancellation, and observer authorization immediately before restoration. Save copies authoritative controller splits (or unbound retained state), computes matching metrics and retains the existing shot parent without rewriting shot IDs; an old successful Save cannot clear/reset a newer owner. Repository admission precedes IO locking, successful draft order is separate from unrelated saved sessions, same-parent promotion stamps are bounded to pending drafts, and draft replacement Clear is inside the existing DAO transaction. No schema/interface/constructor/Gradle/resource/DI redesign occurred.

The initial current-owner publication supplement reproduced a genuine failure: draft emitted before successful return left an existing unbound VM Idle. The paired Reset control passed (2 tests,1 failure,0 errors/skips,native1). A private domain revision stream now causes latest-draft re-evaluation only after owner-current successful eligibility; the atomic final restoration guard remains. Both unchanged supplementary publication cases pass. The Save snapshot supplement first encountered a test quiescence timeout after Save/Clear completed: persistent rebind collectors were counted as operations, so its first payload oracle was NOT_REACHED. Reviewed test-only drain/cleanup correction preserves the exact payload assertions and passes both cases. It proves controlled controller capture/fallback, not actual B service ownership or SQL.

The actual service/VM-to-Room pre-repair integration baseline had three behavioral first failures (two Stop writers, four repeated-Stop writers, Save parent mismatch despite SQL Success) and one cold pre-Clear quiescence timeout, NOT_REACHED. The approved unchanged Clear-method rerun reached the final NULL assertion and failed with old A retained. Its cold-timeout root cause remains unproven. No empty saved relation was asserted: that earlier concern remains source inference. The atomic Room baseline had two failures (profile-FK replacement loses prior; malformed mixed parents lose prior) and one matched promotion PASS. Historical baseline XML remains intact. The unchanged current atomic cases prove rollback/preservation and valid promotion in the real Room harness.

| Named run | Tests | Failures | Errors | Skips | Native exit |
| :--- | ---: | ---: | ---: | ---: | ---: |
'''+rows+f'''

Final selected total: {sum(r['tests'] for r in green)} passing tests across {len(green)} named native invocations. The two compatibility expectation edits were independently reviewed before invocation; the repository compound DAO mock does not substitute for actual SQL proof. Per-run source snapshots cover the repair and frozen regression inputs. History and service-statistics compatibility sources were omitted from individual pre-run archives; their current hashes independently match exact records in the older original regression baseline/all-files.json (2026-10-14T15:15:35.242501+00:00, manifest SHA579812C76F5CEF581DD0441565C9166ACA0F42FB7F3EC2673FAC5B09FC2950DD). The post-run supplement records those earlier pins and their actual provenance; no per-run capture is backdated. Harness logs are rendered summaries/excerpts, not complete Gradle output. One blocked sandbox launch executed no tests; the same named harness was rerun with required escalation. Earlier path-length/shell-discovery preparation failures were pre-native and are recorded separately.

No prior-P restoration claim is made for a superseded already-entered successful A. A committed valid draft survives starting B; current-owner accepted drafts restore across VM recreation. Hardware acoustic/sample-clock accuracy, OS foreground/notification/background/process-death behavior and DI assembly remain NOT_RUN. No emulator/ADB/ARTEMIS/install/commit/reset/cache deletion/process kill occurred. A04/W11/W20 STOPPED3 remain protected; A07/A08 mathematical/DSP and historical qualifications remain unchanged. Documentation/OKF gates and broader report/ledger/source-routing updates are parent-owned follow-up; they do not derive PASS from these application tests.
'''
(packet/'repair-report.md').write_text(report,encoding='utf-8')
print('GREEN tests',sum(r['tests'] for r in green),'runs',len(green),'protected',all(r['unchanged'] for r in protected),'outside',all(r['unchanged'] for r in outside))
