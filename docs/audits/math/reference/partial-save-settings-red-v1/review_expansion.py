"""Preserve inherited source and prior Settings RED artifacts before expanded native runs."""
from pathlib import Path
import json
import zipfile

root=Path.cwd()
leaf=Path(__file__).resolve().parent
ctx={'__file__':str(leaf/'expanded_capture.py')}
exec((leaf/'expanded_capture.py').read_text(encoding='utf-8').split('mode = sys.argv[1]')[0],ctx)
baseline=json.loads((leaf/'expansion-baseline.json').read_text(encoding='utf-8'))
old={p['path']:p for p in baseline['inherited_regular_files']}
now={p['path']:p for p in ctx['inventory']()}
changed=[p for p in old if now.get(p)!=old[p]]
added=sorted(set(now)-set(old))
allowed=sorted([v['source'] for v in ctx['TESTS'].values()]+[
    'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/PartialProfileWriteFixture.kt'])
prior_changed=[p['path'] for p in baseline['prior_leaf_files'] if ctx['pin'](root/p['path'])!=p]
state=ctx['state']('expansion-prepared')
git_checks={k:(leaf/('expansion-baseline-'+k+suffix)).read_bytes()==(leaf/('expansion-prepared-'+k+suffix)).read_bytes()
    for k,suffix in [('head','.txt'),('staged','.patch'),('unstaged','.patch')]}
git_checks.update(index=state['index']==baseline['state']['index'],shared_indexes=state['shared_indexes']==baseline['state']['shared_indexes'])
paths=ctx['sources']()
archive=leaf/'expansion-prepared-sources.zip'
with zipfile.ZipFile(archive,'x',compression=zipfile.ZIP_DEFLATED) as out:
    for p in paths: out.write(p,p.relative_to(root).as_posix())
result=dict(inherited_file_count=len(old),changed_inherited=changed,added_paths=added,allowed_paths=allowed,
    prior_settings_artifacts_changed=prior_changed,git_checks=git_checks,
    source_archive=ctx['pin'](archive),source_pins=[ctx['pin'](p) for p in paths],native_tests_executed=False,
    outcome='PASS' if not changed and added==allowed and not prior_changed and all(git_checks.values()) else 'FAIL')
ctx['save']('expansion-prepared-review.json',result)
print(json.dumps({k:v for k,v in result.items() if k!='source_pins'}))
assert result['outcome']=='PASS'
