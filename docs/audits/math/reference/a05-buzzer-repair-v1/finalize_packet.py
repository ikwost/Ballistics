"""Explicit bounded repair publication; no test execution or broad gates."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
OLD=HERE.parent/'a05-buzzer-regression-v1'
PROD='feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt'
DURATION='feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayerDurationBoundaryTest.kt'

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def main():
    p=argparse.ArgumentParser();p.add_argument('--finalize',action='store_true');a=p.parse_args()
    if not a.finalize:p.print_help();return
    groups=[]
    for label,expected in [('cancellation-green-attempt1',5),('duration-green-attempt1',13)]:
        tree=ET.fromstring((HERE/(label+'-native.xml')).read_bytes())
        assert int(tree.attrib['tests'])==expected
        assert all(int(tree.attrib[k])==0 for k in ('failures','errors','skipped'))
        assert json.loads((HERE/(label+'-execution.json')).read_text())['runner_exit']==0
        groups.append({'label':label,'testsuite':tree.attrib,'cases':[{'name':c.attrib['name'],'status':'PASS'} for c in tree.findall('testcase')]})
    new('result-summary.json',{'groups':groups,'tests':18,'failures':0,'errors':0,'skipped':0,'native_exits':[0,0]})
    baseline=json.loads((HERE/'baseline.json').read_text())
    frozen=json.loads((HERE/'preexecution-pins.json').read_text())
    old_manifest=json.loads((OLD/'review-manifest.json').read_text())
    aliases=[]
    for r in old_manifest['current_owned_source_records']:
        archive=OLD/('frozen-'+Path(r['path']).name+'.snapshot')
        if r['path'] in (PROD,DURATION):
            assert pin(archive)['sha256']==r['sha256']
            aliases.append({'historical_source':r,'resolution':'unchanged frozen snapshot','archive':archive.relative_to(ROOT).as_posix(),**pin(archive)})
        else:
            assert pin(ROOT/r['path'])['sha256']==r['sha256']
            aliases.append({'historical_source':r,'resolution':'unchanged live file','current':pin(ROOT/r['path'])})
    new('historical-external-aliases.json',{'source_manifest':{'path':(OLD/'review-manifest.json').relative_to(ROOT).as_posix(),**pin(OLD/'review-manifest.json')},
        'records':aliases,'qualification':'Historical identities only; no old manifest edit or validator exemption.'})
    unchanged_old=all((ROOT/r['path']).is_file() and pin(ROOT/r['path'])['sha256']==r['sha256'] for r in baseline['regression_packet_records'])
    unexpected=[r['path'] for r in baseline['records'] if r['path'] not in (PROD,DURATION) and pin(ROOT/r['path'])['sha256']!=r['sha256']]
    frozen_match=all(pin(ROOT/r['path'])['sha256']==r['sha256'] and pin(HERE/r['snapshot'])['sha256']==r['sha256'] for r in frozen['records'])
    prefix=HERE.relative_to(ROOT).as_posix()+'/'
    def filtered_status(raw):return [line for line in raw.decode().splitlines() if prefix not in line and not any(line.endswith(p) for p in (PROD,DURATION))]
    def filtered_diff(raw):
        parts=raw.split(b'diff --git ')
        return b'diff --git '.join([parts[0]]+[part for part in parts[1:] if not part.startswith(('a/'+PROD+' b/'+PROD+'\n').encode())])
    preservation={'checked_utc':datetime.now(timezone.utc).isoformat(),'old_regression_file_count':len(baseline['regression_packet_records']),
        'all_old_regression_files_unchanged':unchanged_old,'unexpected_baseline_changes':unexpected,'frozen_candidate_test_protocol_unchanged':frozen_match,
        'head_unchanged':git('rev-parse','HEAD').decode().strip()==baseline['head'],
        'staged_diff_exact_unchanged':git('diff','--cached','--binary','--no-ext-diff')==(HERE/'baseline-index.diff').read_bytes(),
        'unrelated_worktree_diff_exact_unchanged':filtered_diff(git('diff','--binary','--no-ext-diff'))==filtered_diff((HERE/'baseline-worktree.diff').read_bytes()),
        'status_unchanged_excluding_exact_owned_paths':filtered_status(git('status','--porcelain=v1','--untracked-files=all'))==filtered_status((HERE/'baseline-status.txt').read_bytes()),
        'raw_index_before':baseline['raw_index'],'raw_index_after':pin(ROOT/'.git/index'),
        'qualification':'Raw-index comparison applies to A05 repair interval only, not historical U06 identity; two changed historical source records resolve by explicit exact snapshots.'}
    preservation['status']='PASS' if not unexpected and all(preservation[k] for k in ('all_old_regression_files_unchanged','frozen_candidate_test_protocol_unchanged','head_unchanged','staged_diff_exact_unchanged','unrelated_worktree_diff_exact_unchanged','status_unchanged_excluding_exact_owned_paths')) else 'FAIL'
    new('preservation.json',preservation)
    import yaml
    docs=[]
    for path in HERE.glob('*.md'):
        if path.name!='index.md':docs.append((path,yaml.safe_load(path.read_text().split('---',2)[1])))
    lines=['# A05 Buzzer Repair V1','']
    for kind in sorted({d['type'] for _,d in docs},key=str.casefold):
        lines+=['## '+kind,'']
        for path,doc in sorted(docs,key=lambda r:r[0].name.casefold()):
            if doc['type']==kind:lines.append('* ['+doc['title']+']('+path.name+') - '+doc['description'])
        lines.append('')
    new('index.md',('\n'.join(lines).rstrip()+'\n').encode())
    errors=[]
    for path in HERE.iterdir():
        if not path.is_file():continue
        raw=path.read_bytes()
        try:text=raw.decode('utf-8')
        except UnicodeDecodeError:errors.append(path.name+': invalid UTF8');continue
        if raw.startswith(b'\xef\xbb\xbf'):errors.append(path.name+': BOM')
        if path.suffix=='.json':json.loads(text)
        if path.suffix=='.md':
            for link in re.findall(r'\]\(([^)]+)\)',text):
                if '://' not in link and not link.startswith('#') and not (path.parent/link.split('#')[0]).exists():errors.append(path.name+': missing '+link)
    new('local-validation.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS' if not errors else 'FAIL','errors':errors,
        'scope':'Local UTF8/noBOM/JSON/links and deterministic leaf rendering only; ordinary broad gates NOT_RUN','preservation':preservation['status']})
    manifest={'schema':'ballisticspec.a05.repair.v1','frozen_utc':datetime.now(timezone.utc).isoformat(),'status':'NATIVE18_GREEN_PENDING_WHOLE_FILE_HIGH',
        'review_provenance':'Root-relayed reused-context HIGH plan approval; separate repair review pending',
        'records':[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(HERE.iterdir()) if path.is_file()],
        'current_owned_source_records':[{'path':r['path'],**pin(ROOT/r['path'])} for r in frozen['records'] if r['path'] in (PROD,DURATION) or r['path'].endswith('BuzzerPlayerCancellationTest.kt') or r['path'].endswith('BuzzerBoundaryFixture.kt')],
        'self_hash_policy':'Manifest and digest sidecar excluded; digest hashes full manifest bytes.'}
    new('review-manifest.json',manifest)
    digest=pin(HERE/'review-manifest.json')['sha256'];new('review-manifest.sha256',(digest+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest_sha256':digest,'records':len(manifest['records']),'old_packet_files_unchanged':unchanged_old,'preservation':preservation['status'],'local_errors':errors,'source_pins':manifest['current_owned_source_records']}))

if __name__=='__main__':main()
