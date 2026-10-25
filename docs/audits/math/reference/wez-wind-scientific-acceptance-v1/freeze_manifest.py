"""Explicit final S1 evidence inventory; no default/import writes."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def record(path):
    raw = path.read_bytes()
    return {'path': path.relative_to(ROOT).as_posix(), 'bytes': len(raw),
            'sha256': hashlib.sha256(raw).hexdigest().upper()}

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--freeze',action='store_true')
    a = p.parse_args()
    if not a.freeze:
        p.print_help()
        return
    targets = [HERE/'review-manifest.json', HERE/'review-manifest.sha256']
    assert not any(path.exists() for path in targets), 'Refuse overwrite'
    files = sorted((p for p in HERE.iterdir() if p.is_file()),key=lambda p:p.name)
    register = json.loads((HERE/'parent-change-register.json').read_text(encoding='utf-8'))
    output = {'schema': 'ballisticspec.s1.review-manifest.v1', 'frozen_utc': datetime.now(timezone.utc).isoformat(),
              'scope': 'S1 independent scientific reference evidence only; application/native comparisons NOT_RUN',
              'status': {'analytical_controls': 'NUMERICAL_AGREEMENT_PASS_HIGH_ACCEPTANCE_PENDING',
                         'point_mass': 'NOT_READY_CONVERGENCE_FAIL', 'S2': 'NOT_RUN',
                         'local_check': 'FAIL_STOPPED3_SEQUENCING', 'preservation': 'PASS_S1_INTERVAL',
                         'fresh_independent_HIGH_review': 'PENDING_SERVICE_CAP'},
              'records': [record(path) for path in files],
              'owned_external_views': [record(ROOT/r['path']) for r in register['records']],
              'self_hash_policy': 'Manifest excludes itself and digest sidecar; sidecar hashes complete manifest bytes.',
              'historical_evidence': 'Old packet pins immutable; exactly two changed live views resolve to archived originals via parent-change-register. No validator exemption or blanket unchanged-live claim.'}
    raw = (json.dumps(output,indent=2)+'\n').encode('utf-8')
    with targets[0].open('xb') as f:
        f.write(raw)
    digest = hashlib.sha256(raw).hexdigest().upper()
    with targets[1].open('x',encoding='utf-8',newline='\n') as f:
        f.write(digest+'  review-manifest.json\n')
    print(json.dumps({'manifest_sha256': digest, 'records': len(files), 'owned_external_views': output['owned_external_views'], 'status': output['status']}))

if __name__ == '__main__':
    main()
