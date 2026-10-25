"""Freeze bounded recording after data validation; no scanner publication."""
import datetime, hashlib, importlib.util, json, sys
from pathlib import Path
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
def read(p): return json.loads(p.read_bytes())
def pin(p):
    data=p.read_bytes(); return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(data),'sha256':hashlib.sha256(data).hexdigest()}
def write(name,value): (HERE/name).write_bytes((json.dumps(value,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode('utf-8'))
baseline=read(HERE/'baseline.json')
protected=baseline['protected']+read(HERE/'old-proof-pins.json')['proofs']
for record in protected: assert pin(ROOT/record['path'])==record,record['path']
performance=read(HERE/'performance-part-1.json')['current_source_sha256']
for path,value in performance.items(): assert pin(ROOT/path)['sha256']==value.lower(),path
assert len(performance)==12
proposed=HERE/'source-scan-routing.proposed.json'; routing=ROOT/'docs/audits/math/source-scan-routing.json'
assert pin(routing)==baseline['routing'] or routing.read_bytes()==proposed.read_bytes(),'Routing changed since captured baseline'
routing.write_bytes(proposed.read_bytes())
write('preparation-outcomes.json',{'status':'PASS after bounded preparation corrections','corrections':['Original content blocks use input_text; extractor corrected without changing archived raw bytes.','Derived JSON reparsed with explicit UTF8 after exploratory Windows default-encoding decode; original raw and complete payload bytes unchanged.','Expected95/3/348 row-delta assertion failed with actual94/3/349; exact EngagementRangeCard comparison proves reason already correct. Rejected mojibake lead; no change to that route.'],'attempts':'One assertion failure for expected delta; no product, gate or native failure claimed.','gates':'NOT_RUN by bounded data-recording instruction; no helper/application changes.','authority':'Prior reviews are recorded with original locators or attributed direct transport. Recorder has not granted fresh HIGH approval.'})
report='''---
type: Reference
title: Final reconciliation literal evidence recovery
description: Records complete prior review receipts and the bounded current source-routing projection.
tags: [audit, provenance, documentation]
sources:
  - resource: raw-recovery-locators.json
  - resource: routing-validation.json
  - resource: direct-transport-provenance.json
status: draft
---

This packet records prior completed reviews; it grants no new scientific, translation, runtime, hardware or performance approval. Original raw selected transcript records and complete payloads were archived before mechanical projection. Historical proof files and completed docgate packets remain unchanged.

The [resource proof](resource-current-proof.json) expands all 75 literal rows using the original field/default contract and exact pinned selector: 254 unique path/key pairs. Both original JSON blocks and every qualification remain available in the [complete answer](resource-complete-answer.txt). U19 remains AUDITED_OPEN; generator physical review remains REVIEW. Serbian evidence establishes 64 typed reachable keys and 35 resource-only keys, with linguistic and scientific correctness unverified. Historical 98-row proof and caller continuity assertions remain historical.

The [recovered Kotlin proof](recovered-kotlin-current-proof.json) records 14 rows from complete Favorites, Sniper, Shared and Target receipts. SHA hexadecimal case is normalized for the existing join. Target's explicit reviewer_decision APPROVE supplies the proof decision; original route-decision spelling and literal rows remain preserved. Seven [Timer rows](timer-direct-literal-proof.json) and one [H04 row](h04-direct-literal-proof.json) use attributed direct HIGH transport of prior approvals. Saved JSONL locators for those direct messages are unavailable; recorder serialization is not original message-byte evidence. The own-query search hit is explicitly nonauthoritative and excluded. Old H01 approval is historical and is not recertified.

All 97 current proof rows match local source hashes and anchors. The [routing comparison](routing-validation.json) records 94 existing changes, three explicit new helper routes and 349 unchanged routes, for 446 total. EngagementRangeCard's reason already matches its pinned attestation exactly; the proposed mojibake repair lead was rejected. Existing evidence references remain alongside new proof references.

The [performance record](performance-recovered-record.json) preserves both complete parts, all six groups and the mandatory part-two correction. Its 12 current source hashes match. Table evidence is current-only; sniper measured-span continuity has the recorded outside-span exceptions; WEZ tested CRLF/current LF equivalence is qualified. Group and audio baseline JVMs are unmatched. Audio covers quiet armed input only. Bitmap evidence is normal desktop and allocation is NOT_RUN. Table and T13 record native exit zero; other groups' native exits remain unavailable despite passing XML. These are prior measurements, with no new runs or causal speedup, device or scientific claim.

The unchanged scanner currently discovers [766 paths](discovery-scope.json), including 320 historical source copies outside application roots. The 446 application-root paths join the approved routing. Discovery coverage remains pending separate HIGH scanner disposition. No scanner code, historical source copies or current source-scan pair were changed or published by this task. No final matrix is claimed.

The [prior docgate HIGH approval](docgate-high-prior-approval.json) remains a timestamped bounded approval at its original pins: helper 573 assertions, named determinism one test, documentation 823 documents/2038 references, OKF 72 concepts. Those captures were not rerun here. Preparation corrections are disclosed in [outcomes](preparation-outcomes.json). Targeted data joins, UTF8 decoding, current pins, preservation and deterministic ordinary indexes are this task's checks. Application/native tests, broad helper gates and benchmarks are NOT_RUN by scope.
'''
(HERE/'resolution-report.md').write_bytes(report.encode('utf-8'))
index=ROOT/'docs/audits/math/reference/index.md'
if not (HERE/'reference-index.original.snapshot').exists(): (HERE/'reference-index.original.snapshot').write_bytes(index.read_bytes())
sys.path.insert(0,str(ROOT/'scripts/okf'))
spec=importlib.util.spec_from_file_location('recovery_okf',ROOT/'scripts/okf/okf.py');okf=importlib.util.module_from_spec(spec);sys.modules[spec.name]=okf;spec.loader.exec_module(okf)
issues,concepts=okf.inspect(ROOT/'docs',ROOT,'project')
# Only this new concept is checked here; existing unrelated findings remain parent-owned.
own_issues=[str(i) for i in issues if 'final-reconciliation-recovery-v1' in str(i)]
assert not own_issues,own_issues
for directory in (HERE,HERE.parent):
    expected=okf.render_index(ROOT/'docs',directory,concepts).encode('utf-8')
    (directory/'index.md').write_bytes(expected)
    assert (directory/'index.md').read_bytes()==expected
for record in protected: assert pin(ROOT/record['path'])==record,record['path']
for p in HERE.iterdir():
    if p.is_file() and p.suffix in ('.json','.py','.md','.txt'): p.read_bytes().decode('utf-8',errors='strict');assert not p.read_bytes().startswith(b'\xef\xbb\xbf')
write('preservation.json',{'status':'PASS','protected':protected,'protectedCount':len(protected),'routingBefore':baseline['routing'],'routingAfter':pin(routing),'ordinaryReferenceIndexBefore':pin(HERE/'reference-index.original.snapshot'),'ordinaryReferenceIndexAfter':pin(index),'performanceCurrentSources':12,'currentProofRows':97,'ordinaryIndexes':'PASS exact unchanged renderer; only new leaf and reference/index written','currentSourceScanPair':'UNCHANGED; not published','verification':'Targeted data validation only; no gates, native runs or benchmarks'})
write('review-manifest.json',{'schemaVersion':1,'frozenUtc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'scope':'Literal evidence recovery and bounded source routing recording; HIGH recording review pending','sourceRouting':pin(routing),'ordinaryReferenceIndex':pin(index),'artifacts':[pin(p) for p in sorted(HERE.iterdir()) if p.is_file() and p.name!='review-manifest.json']})
print(json.dumps({'status':'PASS','preserved':len(protected),'routing':pin(routing),'reviewManifest':pin(HERE/'review-manifest.json')}))
