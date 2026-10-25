"""Build a task-local normal-runner capture and record test-only prepared state."""
import json
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
parent = LEAF.parent
text = (parent / 'capture.py').read_text(encoding='utf-8')
text = text.replace("REL = LEAF.relative_to(ROOT).as_posix() + '/'", "REL = LEAF.parent.relative_to(ROOT).as_posix() + '/'")
text = text.replace("expanded2-", "edge-")
with (LEAF / 'capture.py').open('x', encoding='utf-8', newline='\n') as out:
    out.write(text)
namespace = {'__file__': str(LEAF / 'capture.py')}
exec(compile(text.split("mode = sys.argv[1]")[0], str(LEAF / 'capture.py'), 'exec'), namespace)
save, pin = namespace['save'], namespace['pin']
source_pins = [pin(p) for p in namespace['sources']()]
save('implementation-source-pins.json', source_pins)
prepared = namespace['preservation']('prepared')
baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
old = {p['path']: p for p in baseline['inventory']}
new = {p['path']: p for p in prepared['inventory']}
changed = [p for p in old if old[p] != new.get(p)]
added = [p for p in new if p not in old]
assert changed == [], changed
assert added == ['core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/DeleteFavoriteProfileRetryEdgeTest.kt'], added
inherited = baseline['inherited_green_pins']
assert all(pin(ROOT / p['path']) == p for p in inherited)
save('prepared.json', dict(**prepared, source_pins=source_pins, baseline_changed=changed,
                          baseline_added=added, inherited_green_unchanged=True))
print('Prepared test-only source pins:', len(source_pins), '; inherited GREEN unchanged')
