"""Explicit root-authorized append and bounded deterministic index rendering."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def pin(path):
    raw = path.read_bytes()
    return {'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest().upper()}

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--publish',action='store_true')
    a = p.parse_args()
    if not a.publish:
        p.print_help()
        return
    parent_index = HERE.parent/'index.md'
    progress = HERE.parent/'nondevice-continuation-v1/progress-checklist.md'
    records = []
    for path,name in [(parent_index,'reference-index-before.md.snapshot'),(progress,'nondevice-progress-before.md.snapshot')]:
        with (HERE/name).open('xb') as f:
            f.write(path.read_bytes())
        records.append({'path': path.relative_to(ROOT).as_posix(), 'before': pin(path), 'snapshot': name})
    supplement = '''\n\n## S1 WEZ and wind independent reference checkpoint\n\n[Independent S1 references](../wez-wind-scientific-acceptance-v1/report.md) freeze source/context/tolerances before any app comparison. Wilson, Gaussian geometry and wind moments meet their independent numerical agreement limits, pending HIGH assumption/fixture acceptance. Point-mass normal/strict speed difference2.0249731846888608e-6m/s exceeds the frozen1e-6m/s limit: reference NOT_READY, generation/verification native1, raw arrays and warning retained. No tolerance or app-output tuning occurred; S2 app tests remain NOT_RUN and physical work DEFERRED. Root reports fresh-thread service cap; reused-context HIGH review must retain its provenance and the fresh-review requirement stays open.\n\nRoot relays U06 evidence-correction HIGH APPROVE: historical raw Git-index identity stays NOT_ESTABLISHED; unchanged staged diff/HEAD and native21/21 PASS remain separately qualified with no rerun. This receipt does not extend U06 scope or scientific approval. Routing/matrix/current-pair reconciliation and broad gates remain parent-owned.\n'''
    with progress.open('a',encoding='utf-8',newline='\n') as f:
        f.write(supplement)
    sys.path.insert(0,str(ROOT/'scripts/okf'))
    import okf
    bundle = ROOT/'docs'
    issues,concepts = okf.inspect(bundle,ROOT,'project')
    rendered = []
    for directory in (HERE, HERE.parent, progress.parent):
        target = directory/'index.md'
        expected = okf.render_index(bundle,directory,concepts)
        if not target.exists() or target.read_text(encoding='utf-8') != expected:
            target.write_text(expected,encoding='utf-8',newline='\n')
            rendered.append(target.relative_to(ROOT).as_posix())
        assert target.read_text(encoding='utf-8') == expected
    for record in records:
        record['after'] = pin(ROOT/record['path'])
    output = {'published_utc': datetime.now(timezone.utc).isoformat(), 'root_authorization': 'U06 HIGH evidence-correction APPROVE signal released ancestor hold before publication',
              'records': records, 'rendered_indexes': rendered,
              'selected_index_freshness': 'PASS',
              'qualification': 'Exact old bytes archived for these intentionally changed live navigation/progress views; no blanket old-manifest unchanged-live claim or validator exemption.'}
    with (HERE/'parent-change-register.json').open('x',encoding='utf-8',newline='\n') as f:
        json.dump(output,f,indent=2)
        f.write('\n')
    print(json.dumps(output))

if __name__ == '__main__':
    main()
