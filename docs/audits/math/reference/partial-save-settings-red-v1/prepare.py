"""Capture inherited workspace before adding the assigned regression source."""
from pathlib import Path
import datetime

root = Path.cwd()
original = root / 'docs/audits/math/reference/countdown-elapsed-v1/capture.py'
source = original.read_text(encoding='utf-8').split('mode = sys.argv[1]')[0]
context = {'__file__': str(Path(__file__).resolve().parent / 'capture.py')}
exec(source, context)
context['save']('baseline.json', dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    inherited_regular_files=context['inventory'](), state=context['state']('baseline')))
