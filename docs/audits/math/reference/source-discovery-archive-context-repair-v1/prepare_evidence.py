"""Read-only comparison and scoped ordinary-index preparation."""
from pathlib import Path
import ast, collections, datetime, hashlib, importlib.util, json, sys
HERE=Path(__file__).resolve().parent; ROOT=HERE.parents[4]
def read(p): return json.loads(p.read_bytes())
def pin(p):
    b=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def write(n,d): (HERE/n).write_bytes((json.dumps(d,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode())
source=ROOT/'docs/audits/math/build_source_scan.py'; tests=ROOT/'scripts/agent/test_math_source_scan.py'
assert tests.read_bytes()==(HERE/'independent-tests.preimplementation.snapshot').read_bytes()
before=ast.parse((HERE/'build_source_scan.py.original.snapshot').read_bytes());after=ast.parse(source.read_bytes())
oldfunc={n.name:ast.dump(n,include_attributes=False) for n in before.body if isinstance(n,(ast.FunctionDef,ast.ClassDef))}
newfunc={n.name:ast.dump(n,include_attributes=False) for n in after.body if isinstance(n,(ast.FunctionDef,ast.ClassDef))}
assert oldfunc.keys()==newfunc.keys()
assert [name for name in oldfunc if oldfunc[name]!=newfunc[name]]==['production_path']
oldbody=next(n for n in before.body if isinstance(n,ast.FunctionDef) and n.name=='production_path').body
newbody=next(n for n in after.body if isinstance(n,ast.FunctionDef) and n.name=='production_path').body
assert [ast.dump(n) for n in oldbody]==[ast.dump(n) for n in newbody[1:]]
baseline=read(HERE/'baseline.json')
for rec in baseline['protected']: assert pin(ROOT/rec['path'])==rec,rec['path']
spec=importlib.util.spec_from_file_location('scope_scan',source);scan=importlib.util.module_from_spec(spec);spec.loader.exec_module(scan)
discovered=scan.enumerate_production_paths(scan.GitReader(ROOT))
previous=read(ROOT/'docs/audits/math/reference/final-reconciliation-recovery-v1/discovery-scope.json')['discovered']
removed=sorted(set(previous)-set(discovered)); assert removed==baseline['historicalCopies']
assert len(previous)==766 and len(removed)==320 and len(discovered)==446
routes=read(ROOT/'docs/audits/math/source-scan-routing.json');assert set(discovered)=={r['path'] for r in routes['routes']}
groups={prefix:sum(p.startswith(prefix) for p in removed) for prefix in scan.ARCHIVED_SOURCE_PREFIXES}
assert list(groups.values())==[9,6,4,96,7,7,95,96]
write('discovery-comparison.json',{'status':'PASS','before':previous,'after':discovered,'excludedHistoricalCopies':removed,'declaredContextCounts':groups,'beforeCount':766,'afterCount':446,'excludedCount':320,'currentRoutes':446,'lostCurrentRoutes':[],'newUnexpectedDiscoveries':sorted(set(discovered)-set(previous)),'statusPolicy':'Full Git status still participates in snapshot freshness; no directory-wide status exemption.'})
write('preservation.json',{'status':'PASS','protected':baseline['protected'],'protectedCount':len(baseline['protected']),'archivalCopies':320,'allPriorTestsRetained':41,'newTestsFrozenBeforeImplementation':6,'testFixtureSHA256':pin(tests)['sha256'],'changedFunctionOnly':'production_path','existingFunctionBodyTail':'unchanged AST','otherFunctionsAndClasses':'all unchanged AST','routingAndRecoveryAndCurrentPair':'unchanged byte pins','scope':'Exact eight root-relative archive contexts only; unknown modules and unfamiliar archive contexts remain eligible REVIEW.'})
report='''---
type: Reference
title: Source discovery archival context repair
description: Excludes eight exact frozen source-copy contexts from current production discovery while preserving full Git freshness.
tags: [audit, documentation, testing]
sources:
  - resource: preimplementation-oracles.json
  - resource: discovery-comparison.json
  - resource: preservation.json
status: draft
---

The scanner classified historical source copies as current production because their archived workspace paths still contain the literal src/main segments. The repair adds eight exact workspace-relative prefixes, each ending in a slash, and rejects those prefixes at the start of production_path. The previous literal src/main rule and build/.gradle exclusions remain unchanged. There is no module-root allowlist, blanket documentation exclusion, wildcard or directory-name exclusion.

The [independent test protocol](preimplementation-oracles.json) and complete test source were frozen before the implementation. The two named exclusion tests produced genuine assertion RED against the unchanged source: two tests, 48 subcase failures, zero errors, exit one. The [raw capture](baseline-red.stderr.log) preserves all failures. After the minimal change, the [full scanner suite](scanner-green.stderr.log) passes 47 tests, exit zero: all 41 prior regressions plus six frozen additions. No fixture changes occurred between RED and GREEN.

The new tests cover all eight literal contexts from cached, untracked, staged deletion and both rename endpoints; exact prefix boundaries and case; unknown real modules and unfamiliar archival contexts remaining REVIEW; archived route rejection and current-only inverse credit; and an archived Git status change still invalidating the full snapshot. Existing input/index/HEAD/source/output/staging/publication and strict binary caller-proof regressions remain intact. Tests use hermetic temporary workspaces; no production publication or application test was performed.

The [read-only discovery comparison](discovery-comparison.json) changes 766 discovered paths to exactly 446 current routes by removing exactly 320 preserved historical copies. Context counts are 9, 6, 4, 96, 7, 7, 95 and 96. No current route was lost. Every original archived source byte remains unchanged. All other scanner functions/classes and the preexisting production_path body remain structurally identical. Full Git status freshness is retained; excluded discovery is not excluded status.

The [preservation record](preservation.json) binds the prior recovery packet, its 446 routing rows, completed docgate evidence, historical generator/source scan, current scan pair and all 320 copies. Physical resource presentation remains separate REVIEW/AUDITED_OPEN; this scope fix grants no scientific, runtime, translation or performance approval. The current source-scan pair was not published. The final reconciliation matrix remains parent-owned.

Documentation verification is captured separately after valid metadata and ordinary deterministic indexes are ready. The general 573-assertion helper gate is NOT_RUN here: parent explicitly deferred it to final combined verification after all remaining Python tooling changes. Native application tests, benchmarks, device checks, installs and commits are NOT_RUN by scope.
'''
(HERE/'resolution-report.md').write_bytes(report.encode('utf-8'))
sys.path.insert(0,str(ROOT/'scripts/okf'));spec=importlib.util.spec_from_file_location('scope_okf',ROOT/'scripts/okf/okf.py');okf=importlib.util.module_from_spec(spec);sys.modules[spec.name]=okf;spec.loader.exec_module(okf)
issues,concepts=okf.inspect(ROOT/'docs',ROOT,'project')
assert not [str(i) for i in issues if 'source-discovery-archive-context-repair-v1' in str(i)]
reference=HERE.parent/'index.md'
if not (HERE/'reference-index.original.snapshot').exists(): (HERE/'reference-index.original.snapshot').write_bytes(reference.read_bytes())
for directory in (HERE,HERE.parent): (directory/'index.md').write_bytes(okf.render_index(ROOT/'docs',directory,concepts).encode('utf-8'))
print(json.dumps({'status':'PASS','before':766,'after':446,'preservedCopies':320,'protected':len(baseline['protected']),'source':pin(source),'tests':pin(tests)}))
