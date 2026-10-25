"""Explicit local preservation/format checks; no native or device tests."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import re
import subprocess

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def git(*args):
    return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def encoded(value):
    return (json.dumps(value,indent=2,allow_nan=False)+'\n').encode('utf-8')

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--capture',action='store_true')
    p.add_argument('--label',default='')
    a = p.parse_args()
    if not a.capture:
        p.print_help()
        return
    baseline = json.loads((HERE/'baseline-pins.json').read_text(encoding='utf-8'))
    navigation = json.loads((HERE/'parent-change-register.json').read_text(encoding='utf-8'))
    aliases = {r['path']: r for r in navigation['records']}
    changed = []
    archived_views = []
    for r in baseline['records']:
        path = ROOT/r['path']
        if path.is_file() and sha(path) == r['sha256']:
            continue
        alias = aliases.get(r['path'])
        if alias and alias['before']['sha256'] == r['sha256'] and sha(HERE/alias['snapshot']) == r['sha256'] and sha(path) == alias['after']['sha256']:
            archived_views.append(r['path'])
        else:
            changed.append(r['path'])
    prefix = HERE.relative_to(ROOT).as_posix()+'/'
    def filtered(raw):
        return [line for line in raw.decode('utf-8').splitlines() if prefix not in line and not any(line.endswith(name) for name in aliases)]
    def filtered_diff(raw):
        blocks = raw.split(b'diff --git ')
        return b'diff --git '.join([blocks[0]]+[block for block in blocks[1:] if not any(block.startswith(('a/'+name+' b/'+name+'\n').encode()) for name in aliases)])
    status = git('status','--porcelain=v1','--untracked-files=all')
    outcomes = {'checked_utc': datetime.now(timezone.utc).isoformat(),
                'baseline_record_count': len(baseline['records']), 'changed_preexisting_paths_without_exact_archival_resolution': changed,
                'intentionally_changed_live_views_with_exact_archived_originals': archived_views,
                'head_unchanged': git('rev-parse','HEAD').decode().strip() == baseline['head'],
                'raw_git_index_sha256_initial': baseline['index_sha256'],
                'raw_git_index_sha256_current': sha(ROOT/'.git/index'),
                'staged_diff_exact_unchanged': git('diff','--cached','--binary','--no-ext-diff') == (HERE/'baseline-index.diff').read_bytes(),
                'worktree_diff_exact_unchanged': git('diff','--binary','--no-ext-diff') == (HERE/'baseline-worktree.diff').read_bytes(),
                'unrelated_worktree_diff_exact_unchanged': filtered_diff(git('diff','--binary','--no-ext-diff')) == filtered_diff((HERE/'baseline-worktree.diff').read_bytes()),
                'status_unchanged_excluding_exact_owned_paths': filtered(status) == filtered((HERE/'baseline-status.txt').read_bytes())}
    outcomes['raw_git_index_unchanged'] = outcomes['raw_git_index_sha256_initial'] == outcomes['raw_git_index_sha256_current']
    # Index stat/cache bytes can refresh during read-only Git queries: disclose rather than conflate with staged diff.
    format_errors = []
    import yaml
    for path in HERE.iterdir():
        if not path.is_file():
            continue
        raw = path.read_bytes()
        try:
            value = raw.decode('utf-8')
            if raw.startswith(b'\xef\xbb\xbf'):
                format_errors.append(path.name+': BOM')
        except UnicodeDecodeError:
            format_errors.append(path.name+': invalid UTF-8')
            continue
        if path.suffix == '.json':
            json.loads(value)
        if path.suffix == '.md' and path.name != 'index.md':
            assert value.startswith('---\n'), path.name
            front = yaml.safe_load(value.split('---',2)[1])
            for key in ('type','title','description','tags','status'):
                assert key in front, (path.name,key)
        if path.suffix == '.md':
            for target in re.findall(r'\]\(([^)]+)\)',value):
                if '://' not in target and not target.startswith('#'):
                    if not (path.parent/target.split('#')[0]).exists():
                        format_errors.append(path.name+': missing link '+target)
    outcomes['local_format_reference_errors'] = format_errors
    outcomes['preservation_status'] = 'PASS' if not changed and outcomes['head_unchanged'] and outcomes['staged_diff_exact_unchanged'] and outcomes['unrelated_worktree_diff_exact_unchanged'] and outcomes['status_unchanged_excluding_exact_owned_paths'] else 'FAIL'
    outcomes['local_format_status'] = 'PASS' if not format_errors else 'FAIL'
    fixture = json.loads((HERE/'fixtures.json').read_text(encoding='utf-8'))
    protocol = json.loads((HERE/'protocol.json').read_text(encoding='utf-8'))
    residuals = []
    for n,s in zip(fixture['point_mass']['normal']['cases'],fixture['point_mass']['strict']['cases'],strict=True):
        values = {key: {'signed_normal_minus_strict': n[key]-s[key],
                        'abs_difference': abs(n[key]-s[key]), 'absolute_limit': bound,
                        'status': 'PASS' if abs(n[key]-s[key]) <= bound else 'FAIL'}
                  for key,bound in protocol['point_mass']['convergence_absolute'].items() if key != 'zero_residual_m'}
        residuals.append({'name': n['name'], 'residuals': values})
    assert not a.label or a.label.isalnum()
    leaf = 'preservation-local-checks'+('-'+a.label if a.label else '')+'.json'
    for name,value in [(leaf,outcomes),('convergence-residuals.json',residuals)]:
        if (HERE/name).exists():
            assert name == 'convergence-residuals.json' and (HERE/name).read_bytes() == encoded(value), 'Refuse overwrite'
            continue
        with (HERE/name).open('xb') as f:
            f.write(encoded(value))
    print(json.dumps(outcomes))
    raise SystemExit(0 if outcomes['preservation_status'] == outcomes['local_format_status'] == 'PASS' else 1)

if __name__ == '__main__':
    main()
