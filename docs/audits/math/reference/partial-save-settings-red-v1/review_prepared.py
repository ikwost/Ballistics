"""Verify every inherited byte and Git metadata; archive prepared source inputs."""
from pathlib import Path
import json
import zipfile
import sys

root = Path.cwd()
leaf = Path(__file__).resolve().parent
context = {'__file__': str(leaf / 'capture.py')}
exec((leaf / 'capture.py').read_text(encoding='utf-8').split('mode = sys.argv[1]')[0], context)
baseline = json.loads((leaf / 'baseline.json').read_text(encoding='utf-8'))
current = context['inventory']()
old = {p['path']: p for p in baseline['inherited_regular_files']}
now = {p['path']: p for p in current}
changed = [p for p in old if now.get(p) != old[p]]
added = sorted(set(now) - set(old))
allowed = [context['TESTS']['settings']['source']]
label = sys.argv[1] if len(sys.argv) > 1 else 'prepared'
assert label.replace('-', '').isalnum()
state = context['state'](label)
git_checks = dict(head=(leaf / 'baseline-head.txt').read_bytes() == (leaf / (label + '-head.txt')).read_bytes(),
    staged=(leaf / 'baseline-staged.patch').read_bytes() == (leaf / (label + '-staged.patch')).read_bytes(),
    unstaged=(leaf / 'baseline-unstaged.patch').read_bytes() == (leaf / (label + '-unstaged.patch')).read_bytes(),
    index=baseline['state']['index'] == state['index'],
    shared_indexes=baseline['state']['shared_indexes'] == state['shared_indexes'])
paths = context['sources']()
archive = leaf / (label + '-sources.zip')
with zipfile.ZipFile(archive, 'x', compression=zipfile.ZIP_DEFLATED) as out:
    for path in paths:
        out.write(path, path.relative_to(root).as_posix())
result = dict(inherited_file_count=len(old), changed_inherited=changed, added_paths=added,
    only_authorized_test_added=added == allowed, git_checks=git_checks,
    source_pins=[context['pin'](p) for p in paths], source_archive=context['pin'](archive),
    native_tests_executed=False, outcome='PASS' if not changed and added == allowed and all(git_checks.values()) else 'FAIL')
context['save'](label + '-review.json', result)
print(json.dumps({k:v for k,v in result.items() if k != 'source_pins'}))
assert result['outcome'] == 'PASS'
