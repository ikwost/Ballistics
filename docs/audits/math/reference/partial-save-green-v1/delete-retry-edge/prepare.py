"""Prepare isolated deletion retry evidence; no native execution or production writes."""
import json
import runpy
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
PARENT = LEAF.parent
GREEN_REL = PARENT.relative_to(ROOT).as_posix() + '/'
# Reuse capture definitions without running its command dispatcher.
namespace = {'__file__': str(PARENT / 'capture.py')}
source = (PARENT / 'capture.py').read_text(encoding='utf-8').split("mode = sys.argv[1]")[0]
exec(compile(source, str(PARENT / 'capture.py'), 'exec'), namespace)
namespace['LEAF'] = LEAF
namespace['REL'] = GREEN_REL
save, pin = namespace['save'], namespace['pin']
baseline = namespace['preservation']('baseline')
old = [pin(p) for p in sorted(PARENT.rglob('*')) if p.is_file() and LEAF not in p.parents]
save('baseline.json', dict(**baseline, inherited_green_pins=old))
print('Baseline:', len(baseline['inventory']), 'outside GREEN;', len(old), 'inherited GREEN artifacts')
