"""Explicit local evidence finalization; no Gradle, app/device or broad gate runs."""
import argparse
from datetime import datetime, timezone
import difflib
import hashlib
import json
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
PROD='feature/shottimer/impl/src/main/java/com/eli/ballisticspec/shottimer/audio/BuzzerPlayer.kt'
TESTROOT='feature/shottimer/impl/src/test/java/com/eli/ballisticspec/shottimer/audio/'

def pin(path):
    raw=path.read_bytes()
    return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode('utf-8')
    with (HERE/name).open('xb') as f: f.write(raw)

def git(*args):
    return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def main():
    p=argparse.ArgumentParser()
    p.add_argument('--finalize',action='store_true')
    a=p.parse_args()
    if not a.finalize:
        p.print_help(); return
    records=[]
    for label in ('cancellation-red-attempt2','duration-red-attempt1'):
        tree=ET.fromstring((HERE/(label+'-native.xml')).read_bytes())
        rows=[]
        for case in tree.findall('testcase'):
            failure=case.find('failure')
            rows.append({'name':case.attrib['name'],'status':'FAIL' if failure is not None else 'PASS',
                         'failure_type':failure.attrib.get('type') if failure is not None else None,
                         'failure_message':failure.attrib.get('message') if failure is not None else None})
        records.append({'label':label,'testsuite':tree.attrib,'cases':rows})
    new('result-summary.json',{'native_groups':records,'total_tests':18,'failures':12,'passing_controls':6,
                               'errors':0,'skipped':0,'production_bug_repair':'NOT_IMPLEMENTED'})
    baseline=json.loads((HERE/'baseline.json').read_text())
    frozen=json.loads((HERE/'preexecution-pins.json').read_text())
    frozen_match=all(pin(ROOT/r['path'])['sha256']==r['sha256'] and pin(HERE/r['snapshot'])['sha256']==r['sha256'] for r in frozen['records'])
    unexpected=[]; archived=[]
    for r in baseline['records']:
        path=ROOT/r['path']
        if r['path']==PROD: continue
        if path.exists() and pin(path)['sha256']==r['sha256']: continue
        if '/build/test-results/' in r['path'] and pin(HERE/'baseline-service-native.xml.snapshot')['sha256']==r['sha256']:
            archived.append({'path':r['path'],'baseline_sha256':r['sha256'],'archive':'baseline-service-native.xml.snapshot'})
        else: unexpected.append(r['path'])
    owned=[PROD]+[TESTROOT+name for name in ('BuzzerBoundaryFixture.kt','BuzzerPlayerCancellationTest.kt','BuzzerPlayerDurationBoundaryTest.kt')]
    prefix=HERE.relative_to(ROOT).as_posix()+'/'
    def status_filtered(raw):
        return [line for line in raw.decode('utf-8').splitlines() if prefix not in line and not any(line.endswith(name) for name in owned)]
    def diff_filtered(raw):
        chunks=raw.split(b'diff --git ')
        marker=('a/'+PROD+' b/'+PROD+'\n').encode()
        return b'diff --git '.join([chunks[0]]+[c for c in chunks[1:] if not c.startswith(marker)])
    preservation={'checked_utc':datetime.now(timezone.utc).isoformat(),'baseline_count':len(baseline['records']),
                  'unexpected_changed_baseline_paths':unexpected,'generated_xml_turnover_exact_archives':archived,
                  'frozen_source_test_protocol_pins_match':frozen_match,
                  'head_unchanged':git('rev-parse','HEAD').decode().strip()==baseline['head'],
                  'staged_diff_exact_unchanged':git('diff','--cached','--binary','--no-ext-diff')==(HERE/'baseline-index.diff').read_bytes(),
                  'unrelated_worktree_diff_exact_unchanged':diff_filtered(git('diff','--binary','--no-ext-diff'))==diff_filtered((HERE/'baseline-worktree.diff').read_bytes()),
                  'status_unchanged_excluding_exact_owned_paths':status_filtered(git('status','--porcelain=v1','--untracked-files=all'))==status_filtered((HERE/'baseline-status.txt').read_bytes()),
                  'raw_index_before':baseline['raw_index'],'raw_index_after':pin(ROOT/'.git/index'),
                  'qualification':'Raw index identities apply to this A05 interval only; no U06 historical index claim.'}
    preservation['status']='PASS' if not unexpected and all(preservation[k] for k in ('frozen_source_test_protocol_pins_match','head_unchanged','staged_diff_exact_unchanged','unrelated_worktree_diff_exact_unchanged','status_unchanged_excluding_exact_owned_paths')) else 'FAIL'
    new('preservation.json',preservation)
    for name in ('BuzzerBoundaryFixture.kt','BuzzerPlayerCancellationTest.kt','BuzzerPlayerDurationBoundaryTest.kt'):
        path=ROOT/TESTROOT/name
        text=path.read_text(encoding='utf-8').splitlines(keepends=True)
        new(name+'.diff',''.join(difflib.unified_diff([],text,fromfile='/dev/null',tofile='b/'+TESTROOT+name)).encode())
    import yaml
    docs=[]
    for path in HERE.glob('*.md'):
        if path.name=='index.md':continue
        raw=path.read_text(encoding='utf-8')
        front=yaml.safe_load(raw.split('---',2)[1])
        docs.append((path,front))
    lines=['# A05 Buzzer Regression V1','']
    for kind in sorted({front['type'] for _,front in docs},key=str.casefold):
        lines.extend(['## '+kind,''])
        for path,front in sorted(docs,key=lambda row:row[0].name.casefold()):
            if front['type']==kind:
                lines.append('* ['+front['title']+']('+path.name+') - '+front['description'])
        lines.append('')
    new('index.md',('\n'.join(lines).rstrip()+'\n').encode())
    errors=[]
    for path in HERE.iterdir():
        if not path.is_file(): continue
        raw=path.read_bytes()
        try: text=raw.decode('utf-8')
        except UnicodeDecodeError: errors.append(path.name+': invalid UTF8');continue
        if raw.startswith(b'\xef\xbb\xbf'):errors.append(path.name+': BOM')
        if path.suffix=='.json':json.loads(text)
        if path.suffix=='.md':
            for link in re.findall(r'\]\(([^)]+)\)',text):
                if '://' not in link and not link.startswith('#') and not (path.parent/link.split('#')[0]).exists():errors.append(path.name+': missing '+link)
    new('local-validation.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS' if not errors else 'FAIL',
                                 'errors':errors,'scope':'Local UTF8/noBOM/JSON/Markdown links and explicit leaf index rendering only; no ordinary broad gates',
                                 'preservation':preservation['status']})
    manifest={'schema':'ballisticspec.a05.regression.v1','frozen_utc':datetime.now(timezone.utc).isoformat(),
              'status':'ACTUAL_RED_PENDING_HIGH_REPAIR_REVIEW','source_review_context':'Reused Medium executor; fresh High review not claimed',
              'native_tests':18,'actual_failures':12,'passing_controls':6,
              'records':[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(HERE.iterdir()) if path.is_file()],
              'current_owned_source_records':[{'path':name,**pin(ROOT/name)} for name in owned],
              'self_hash_policy':'Manifest and digest excluded; sidecar hashes complete manifest bytes.'}
    new('review-manifest.json',manifest)
    digest=pin(HERE/'review-manifest.json')['sha256']
    new('review-manifest.sha256',(digest+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest_sha256':digest,'preservation':preservation['status'],'local_errors':errors,'records':len(manifest['records'])}))

if __name__=='__main__':main()
