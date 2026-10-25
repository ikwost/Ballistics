"""Local S2 evidence extraction/preservation/index publication; no test reruns."""
import argparse
from datetime import datetime,timezone
import hashlib
import json
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
TEST='core/domain/src/test/java/com/eli/ballisticspec/domain/util/WezGaussianAcceptanceTest.kt'
RESOURCE='core/domain/src/test/resources/wez/s1-fixtures.json'

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2,allow_nan=False)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,stderr=subprocess.PIPE)

def main():
    p=argparse.ArgumentParser();p.add_argument('--finalize',action='store_true');a=p.parse_args()
    if not a.finalize:p.print_help();return
    execution=json.loads((HERE/'native-attempt1-execution.json').read_text())
    recovery=json.loads((HERE/'native-attempt2-execution.json').read_text())
    baseline=json.loads((HERE/'baseline.json').read_text())
    frozen=json.loads((HERE/'preexecution-pins.json').read_text())
    rows=[];repeats=[];zeros=[];testcases=[];suite=None
    xml=HERE/'native-attempt1-native.xml'
    if xml.exists():
        tree=ET.fromstring(xml.read_bytes());suite=tree.attrib
        for case in tree.findall('testcase'):
            failure=case.find('failure')
            testcases.append({'name':case.attrib['name'],'status':'FAIL' if failure is not None else 'PASS',
                'failure_type':failure.attrib.get('type') if failure is not None else None,
                'failure_message':failure.attrib.get('message') if failure is not None else None})
        for line in (HERE/'native-attempt1-system-out.txt').read_text().splitlines():
            if line.startswith('S2_GAUSSIAN '):rows.append(json.loads(line[len('S2_GAUSSIAN '):]))
            elif line.startswith('S2_REPEAT '):repeats.append(line)
            elif line.startswith('S2_ZERO '):zeros.append(line)
    fixture=json.loads((ROOT/RESOURCE).read_text())['gaussian_geometry']['cases']
    expected={(case['name'],seed) for case in fixture for seed in range(16)}
    actual=[(row['shape'],row['seed']) for row in rows]
    inventory_exact=len(rows)==64 and len(set(actual))==64 and set(actual)==expected
    invalid=[]
    shape_results=[]
    for case in fixture:
        selected=sorted((row for row in rows if row['shape']==case['name']),key=lambda row:row['seed'])
        band=case['future_S2_inclusive_hit_band']
        for row in selected:
            valid=row.get('valid') is True and row.get('n')==1000 and row.get('packedSize')==2000 and row.get('packedFinite') is True and row.get('withinBand') is True
            valid=valid and row.get('lowerInclusive')==band[0] and row.get('upperInclusive')==band[1] and band[0]<=row.get('hits',-1)<=band[1]
            if not valid:invalid.append(row)
        hits=[row['hits'] for row in selected if 'hits' in row]
        shape_results.append({'shape':case['name'],'inclusive_band':band,'observations':len(selected),
            'hits_by_seed':hits,'minimum_hits':min(hits) if hits else None,'maximum_hits':max(hits) if hits else None})
    passed=suite is not None and int(suite['tests'])==3 and all(int(suite[k])==0 for k in ('failures','errors','skipped'))
    passed=passed and inventory_exact and not invalid and len(repeats)==4 and len(zeros)==4
    new('observations.json',{'rows':rows,'inventory_exact_4x16':inventory_exact,'invalid_rows':invalid,'shapes':shape_results,
        'repeat_controls':repeats,'zero_controls':zeros,'scope':'Actual extracted native system-out, no rerun or population fitting'})
    new('result-summary.json',{'status':'PASS' if passed else 'FAIL_OR_NOT_EXECUTED','runner_exit':execution['runner_exit'],'testsuite':suite,
        'runner_exit_qualification':'Original native run runner exit UNKNOWN; interrupted PIPE capture. Recovery runner exit is a separate cached command outcome.',
        'recovery_runner_exit':recovery['runner_exit'],'recovery_fresh_xml':recovery['fresh_xml'],
        'testcases':testcases,'observations':len(rows),'literal_band_inventory_exact':inventory_exact,'invalid_observations':len(invalid),
        'repeat_shape_controls':len(repeats),'zero_shape_controls':len(zeros),'shapes':shape_results,
        'preexecution_pins_match':execution['preexecution_all_pins_match'],'postexecution_pins_unchanged':execution['postexecution_all_pins_unchanged'],
        'qualification':'PASS describes original observed fresh native XML only, not its unknown runner exit. Recovery cached command exit0 is separate. Conditional ideal-IID Gaussian diagnostics/fixed-seed wiring only, not calibrated exact PRNG familywise or empirical WEZ accuracy'})
    mismatch=[r['path'] for r in baseline['current_records']+baseline['protected_old_records'] if pin(ROOT/r['path'])['sha256']!=r['sha256']]
    frozen_match=all(pin(ROOT/r['path'])['sha256']==r['sha256'] for r in frozen['records'])
    fixture_exact=(ROOT/RESOURCE).read_bytes()==(ROOT/baseline['independent_oracle']['path']).read_bytes()
    prefix=HERE.relative_to(ROOT).as_posix()+'/'
    def filtered(raw):return [line for line in raw.decode().splitlines() if prefix not in line and not any(line.endswith(path) for path in (TEST,RESOURCE))]
    status_match=filtered(git('status','--porcelain=v1','--untracked-files=all'))==filtered((HERE/'baseline-status.txt').read_bytes())
    preservation={'checked_utc':datetime.now(timezone.utc).isoformat(),'current_source_count':len(baseline['current_records']),
        'protected_old_file_count':len(baseline['protected_old_records']),'mismatches':mismatch,'frozen_test_source_resource_pins_unchanged':frozen_match,
        'resource_byte_exact_independent_oracle':fixture_exact,'status_unchanged_excluding_exact_owned_paths':status_match,
        'head_unchanged':git('rev-parse','HEAD').decode().strip()==baseline['head'],
        'staged_diff_exact_unchanged':git('diff','--cached','--binary','--no-ext-diff')==(HERE/'baseline-index.diff').read_bytes(),
        'worktree_diff_exact_unchanged':git('diff','--binary','--no-ext-diff')==(HERE/'baseline-worktree.diff').read_bytes(),
        'raw_index_before':baseline['raw_index'],'raw_index_after':pin(ROOT/'.git/index'),
        'qualification':'Scoped preservation and raw-index observations apply to S2 interval only; no historical U06 attribution or physical/scientific completeness claim'}
    preservation['status']='PASS' if not mismatch and all(preservation[k] for k in ('frozen_test_source_resource_pins_unchanged','resource_byte_exact_independent_oracle','status_unchanged_excluding_exact_owned_paths','head_unchanged','staged_diff_exact_unchanged','worktree_diff_exact_unchanged')) else 'FAIL'
    new('preservation.json',preservation)
    import yaml
    docs=[]
    for path in HERE.glob('*.md'):
        if path.name!='index.md':docs.append((path,yaml.safe_load(path.read_text().split('---',2)[1])))
    lines=['# S2 Wez Gaussian Diagnostics V1','']
    for kind in sorted({doc['type'] for _,doc in docs},key=str.casefold):
        lines+=['## '+kind,'']
        for path,doc in sorted(docs,key=lambda row:row[0].name.casefold()):
            if doc['type']==kind:lines.append('* ['+doc['title']+']('+path.name+') - '+doc['description'])
        lines.append('')
    new('index.md',('\n'.join(lines).rstrip()+'\n').encode())
    errors=[]
    for path in HERE.iterdir():
        if not path.is_file():continue
        content=path.read_bytes()
        try:text=content.decode('utf-8')
        except UnicodeDecodeError:errors.append(path.name+': invalid UTF8');continue
        if content.startswith(b'\xef\xbb\xbf'):errors.append(path.name+': BOM')
        if path.suffix=='.json':json.loads(text)
        if path.suffix=='.md':
            if path.name!='index.md':
                assert text.startswith('---\n');front=yaml.safe_load(text.split('---',2)[1]);assert all(key in front for key in ('type','title','description','tags','status'))
            for link in re.findall(r'\]\(([^)]+)\)',text):
                if '://' not in link and not link.startswith('#') and not(path.parent/link.split('#')[0]).exists():errors.append(path.name+': missing '+link)
    new('local-validation.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS' if not errors else 'FAIL','errors':errors,
        'scope':'This new leaf only: UTF8/noBOM/JSON/frontmatter/local links/deterministic index and native-output extraction; no native rerun or broad gate',
        'preservation':preservation['status'],'native_diagnostic_status':'PASS' if passed else 'FAIL_OR_NOT_EXECUTED'})
    manifest={'schema':'ballisticspec.s2.gaussian-diagnostics.v1','frozen_utc':datetime.now(timezone.utc).isoformat(),
        'status':'NATIVE3_GAUSSIAN64_PASS_PENDING_HIGH_REVIEW' if passed else 'FAIL_OR_NOT_EXECUTED_PENDING_REVIEW',
        'records':[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(HERE.iterdir()) if path.is_file()],
        'current_owned_source_records':[{'path':path,**pin(ROOT/path)} for path in (TEST,RESOURCE)],
        'self_hash_policy':'Manifest and digest sidecar excluded; sidecar hashes complete manifest bytes.',
        'limits':'No production changes, app solver/use-case or point-mass acceptance, fixed-PRNG familywise/ES/field calibration, physical-device proof or release approval.'}
    new('review-manifest.json',manifest);digest=pin(HERE/'review-manifest.json')['sha256']
    new('review-manifest.sha256',(digest+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest_sha256':digest,'records':len(manifest['records']),'native_status':'PASS' if passed else 'FAIL_OR_NOT_EXECUTED',
        'preservation':preservation['status'],'local_errors':errors,'shapes':shape_results}))

if __name__=='__main__':main()
