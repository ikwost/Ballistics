"""Freeze inherited bytes and prepare a bounded native capture; never executes native tests."""
from pathlib import Path
import datetime
import json

root = Path.cwd()
leaf = Path(__file__).resolve().parent
original = root / 'docs/audits/math/reference/countdown-characterization-v1/capture.py'
source = original.read_text(encoding='utf-8')
source = source[:source.index('mode = sys.argv[1]')]
source = source.replace('LEAF = Path(__file__).resolve().parent', 'LEAF = ROOT / "docs/audits/math/reference/countdown-elapsed-v1"')
context = {'__file__': str(original)}
exec(source, context)
context['state']('baseline')
context['save']('baseline.json', dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    inherited_regular_files=context['inventory'](), git_index=context['pin'](root / '.git/index')))
