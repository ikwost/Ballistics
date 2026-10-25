"""Pin the reviewed two-file implementation and prepare four named GREEN routes only."""
import ast
import json
import zipfile
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
PARENT = LEAF.parent
base = (LEAF / 'capture.py').read_text(encoding='utf-8')
namespace = {'__file__': str(LEAF / 'capture.py')}
exec(compile(base.split("mode = sys.argv[1]")[0], str(LEAF / 'capture.py'), 'exec'), namespace)
save, pin = namespace['save'], namespace['pin']
selectors = json.loads((LEAF / 'native-selectors.json').read_text(encoding='utf-8'))
parent_selectors = json.loads((PARENT / 'native-selectors.json').read_text(encoding='utf-8'))
selectors.update({key: parent_selectors[key] for key in ['selection', 'delete', 'delete-pending']})
save('green-native-selectors.json', selectors)
text = base.replace("'native-selectors.json'", "'green-native-selectors.json'")
text = text.replace("'implementation-source-pins.json'", "'implementation-source-pins-prepared2.json'")
text = text.replace("edge-", "green-")
text = text.replace("    selected.add(LEAF / 'baseline.json')", "    selected.add(LEAF / 'baseline.json')\n    selected.add(LEAF / 'prepared2.json')")
ast.parse(text)
with (LEAF / 'capture_prepared2.py').open('x', encoding='utf-8', newline='\n') as out:
    out.write(text)
baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
prepared = namespace['preservation']('prepared2')
old = {p['path']: p for p in baseline['inventory']}
new = {p['path']: p for p in prepared['inventory']}
changed = [p for p in old if old[p] != new.get(p)]
added = [p for p in new if p not in old]
expected_changed = [
    'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileUseCase.kt',
    'core/model/src/main/java/com/eli/ballisticspec/core/model/ProfileDeleteFailure.kt'
]
assert changed == expected_changed, changed
edge_test = 'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileRetryEdgeTest.kt'
assert added == [edge_test], added
assert pin(ROOT / edge_test)['sha256'] == '93E6EFFC4258C20637E4FBD515A70FE861169A8EE73CD6C1BB49055F33AB15D9'
assert all(pin(ROOT / row['path']) == row for row in baseline['inherited_green_pins'])
assert pin(ROOT / '.git/index') == baseline['state']['index']
assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == baseline['state']['shared_indexes']
for key in ['head', 'staged']:
    assert (ROOT / prepared['state'][key]['path']).read_bytes() == (ROOT / baseline['state'][key]['path']).read_bytes()
owned = json.loads((PARENT / 'implementation-source-pins-prepared3.json').read_text(encoding='utf-8'))
owned_paths = sorted({row['path'] for row in owned} | {edge_test})
owned_pins = [pin(ROOT / path) for path in owned_paths]
save('implementation-owned-source-pins-prepared2.json', owned_pins)
with zipfile.ZipFile(LEAF / 'implementation-owned-sources-prepared2.zip', 'x', zipfile.ZIP_DEFLATED) as archive:
    for path in owned_paths:
        archive.write(ROOT / path, path)
namespace2 = {'__file__': str(LEAF / 'capture_prepared2.py')}
exec(compile(text.split("mode = sys.argv[1]")[0], str(LEAF / 'capture_prepared2.py'), 'exec'), namespace2)
source_pins = [pin(p) for p in namespace2['sources']()]
save('implementation-source-pins-prepared2.json', source_pins)
save('prepared2.json', dict(**prepared, baseline_changed=changed, baseline_added=added,
    test_oracles_unchanged=True, inherited_green_unchanged=True, head_index_shared_staged_unchanged=True,
    owned_sources=pin(LEAF / 'implementation-owned-source-pins-prepared2.json'),
    owned_archive=pin(LEAF / 'implementation-owned-sources-prepared2.zip'), source_pins=source_pins,
    retained_red=pin(LEAF / 'edge-red-attempt1-execution.json'),
    scope='Sequential intervening selection/clear identity snapshots only; same-ID reselection, null-to-null changes, arbitrary concurrent mutations and observation read failures are not guaranteed.',
    native='NOT_RUN; parent dispatches native captures'))
print('Prepared2: exactly two production changes plus one new test;', len(owned_pins), 'owned source pins; historical GREEN unchanged')
