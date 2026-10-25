"""Publish local capture-correction checks and manifest; no test/model execution."""
import argparse
import ast
from datetime import datetime,timezone
import hashlib
import json
from pathlib import Path
import re
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
V2=HERE.parent/'wez-wind-reference-convergence-v2'

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2,allow_nan=False)+'\n').encode('utf-8')
    with (HERE/name).open('xb') as f:f.write(raw)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--finalize',action='store_true');args=parser.parse_args()
    if not args.finalize:parser.print_help();return
    baseline=json.loads((HERE/'baseline.json').read_text())
    frozen=json.loads((HERE/'preexecution-pins.json').read_text())
    execution=json.loads((HERE/'stub-tests-execution.json').read_text())
    assert execution['native_exit_code']==0 and execution['preexecution_pins_unchanged']
    assert b'Ran 5 tests' in (HERE/'stub-tests-stderr.txt').read_bytes() and (HERE/'stub-tests-stderr.txt').read_text().rstrip().endswith('OK')
    assert pin(HERE/'stub-tests-stdout.txt')==execution['stdout_pin'] and pin(HERE/'stub-tests-stderr.txt')==execution['stderr_pin']
    executed=(HERE/'executed-v2-independent_reference.py.snapshot').read_bytes()
    assert executed==(V2/'independent_reference.py').read_bytes()
    assert pin(HERE/'executed-v2-independent_reference.py.snapshot')['sha256']=='8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7'
    text=executed.decode();fixed=(HERE/'independent_reference_fixed.py').read_text()
    start=text.index("    channels={k:v for k,v in p['convergence_absolute'].items() if k!='zero_residual_m'}\n")
    end=text.index("    raw={'schema':",start)
    replacement="    residuals,maxima,all_pass,inventory_diagnostics=aggregate_modes(modes,p)\n"
    inverse=fixed.replace('import platform\nfrom reference_aggregation import aggregate_modes\n','import platform\n',1)
    inverse=inverse.replace(replacement,text[start:end],1).replace("    if inventory_diagnostics:comparison['inventory_diagnostics']=inventory_diagnostics\n",'',1)
    inverse=inverse.replace("expected=ROOT/'docs/audits/math/reference/wez-wind-reference-capture-correction-v1'",
        "expected=ROOT/'docs/audits/math/reference/wez-wind-reference-convergence-v2'",1)
    assert inverse.encode()==executed
    old_functions={node.name:ast.dump(node,include_attributes=False) for node in ast.parse(text).body if isinstance(node,ast.FunctionDef)}
    new_functions={node.name:ast.dump(node,include_attributes=False) for node in ast.parse(fixed).body if isinstance(node,ast.FunctionDef)}
    unchanged=[name for name in old_functions if name not in ('compute','main')]
    assert all(old_functions[name]==new_functions[name] for name in unchanged)
    test_tree=ast.parse((HERE/'test_reference_aggregation.py').read_text())
    imports=[]
    for node in ast.walk(test_tree):
        if isinstance(node,ast.Import):imports.extend(alias.name for alias in node.names)
        if isinstance(node,ast.ImportFrom):imports.append(node.module)
    allowed={'copy','hashlib','json','pathlib','unittest','reference_aggregation'}
    assert set(imports)<=allowed
    provenance={'checked_utc':datetime.now(timezone.utc).isoformat(),
        'executed_scientific_generator':{'path':(V2/'independent_reference.py').relative_to(ROOT).as_posix(),**pin(V2/'independent_reference.py'),'numerical_execution':'Original frozen V2 generation+verification native0; not rerun'},
        'executed_snapshot':pin(HERE/'executed-v2-independent_reference.py.snapshot'),
        'prospective_fixed_generator':{'path':(HERE/'independent_reference_fixed.py').relative_to(ROOT).as_posix(),**pin(HERE/'independent_reference_fixed.py'),'numerical_execution':'NOT_RUN'},
        'aggregation_helper':pin(HERE/'reference_aggregation.py'),'exact_executed_source_inverse_outside_approved_capture_spans':True,
        'unchanged_function_ASTs':unchanged,'test_imports':imports,'test_scope':'Stdlib helper/publication stubs only; scientific generator not imported',
        'frozen_V2_manifest':pin(V2/'review-manifest.json'),'scientific_protocol_copy':pin(HERE/'protocol.json'),
        'old_raw_reference':pin(V2/'reference-raw.json'),'old_comparison':pin(V2/'comparison.json')}
    new('provenance.json',provenance)
    records=baseline['v2_records']+baseline['current_and_prior_protected_records']
    mismatches=[r['path'] for r in records if not(ROOT/r['path']).is_file() or pin(ROOT/r['path'])['sha256']!=r['sha256']]
    frozen_match=all(pin(HERE/r['path'])['sha256']==r['sha256'] for r in frozen['pins'])
    copies_match=all((HERE/name).read_bytes()==(V2/name).read_bytes() for name in ('protocol.json','source-register.json'))
    prefix=HERE.relative_to(ROOT).as_posix()+'/'
    def filtered(raw):return [line for line in raw.decode('utf-8').splitlines() if prefix not in line]
    status=subprocess.check_output(['git','status','--porcelain=v1','--untracked-files=all'],cwd=ROOT,stderr=subprocess.PIPE)
    unchanged_status=filtered(status)==filtered((HERE/'baseline-status.txt').read_bytes())
    preservation={'checked_utc':datetime.now(timezone.utc).isoformat(),'original_V2_file_count':len(baseline['v2_records']),
        'reused_current_and_prior_pin_count':len(baseline['current_and_prior_protected_records']),'mismatches':mismatches,
        'preexecution_pins_unchanged':frozen_match,'historical_protocol_and_register_copies_exact':copies_match,
        'status_unchanged_excluding_exact_new_leaf':unchanged_status,
        'status':'PASS' if not mismatches and frozen_match and copies_match and unchanged_status else 'FAIL',
        'scope':'Original V2 including raw42MB/captures/manifests; inherited current inputs, old S1/A05 packets and held shared views; no broader physical or historical Git-index inference.'}
    new('preservation.json',preservation)
    import yaml
    docs=[]
    for path in HERE.glob('*.md'):
        if path.name!='index.md':docs.append((path,yaml.safe_load(path.read_text().split('---',2)[1])))
    lines=['# Wez Wind Reference Capture Correction V1','']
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
        try:value=content.decode('utf-8')
        except UnicodeDecodeError:errors.append(path.name+': invalid UTF8');continue
        if content.startswith(b'\xef\xbb\xbf'):errors.append(path.name+': BOM')
        if path.suffix=='.json':json.loads(value)
        if path.suffix=='.md':
            if path.name!='index.md':
                assert value.startswith('---\n');doc=yaml.safe_load(value.split('---',2)[1]);assert all(key in doc for key in ('type','title','description','tags','status'))
            for link in re.findall(r'\]\(([^)]+)\)',value):
                if '://' not in link and not link.startswith('#') and not(path.parent/link.split('#')[0]).exists():errors.append(path.name+': missing '+link)
    new('local-validation.json',{'checked_utc':datetime.now(timezone.utc).isoformat(),'status':'PASS' if not errors else 'FAIL','errors':errors,
        'scope':'New-leaf UTF8/noBOM/JSON/frontmatter/links/static inverse and bindings/deterministic leaf index only; no test rerun/scientific/old-checker/broad gate execution',
        'preservation':preservation['status'],'actual_stub_tests':{'tests':5,'passed':5,'native_exit':0}})
    manifest={'schema':'ballisticspec.s1.capture-correction.v1','frozen_utc':datetime.now(timezone.utc).isoformat(),
        'status':'STDLIB_CAPTURE5_PASS_PENDING_HIGH_SUPPLEMENT_REVIEW','executed_scientific_code':'8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7',
        'fixed_code':pin(HERE/'independent_reference_fixed.py'),'fixed_numerical_execution':'NOT_RUN','stub_tests':5,
        'records':[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(HERE.iterdir()) if path.is_file()],
        'self_hash_policy':'Manifest and digest sidecar excluded; sidecar hashes complete manifest bytes.',
        'limits':'Append-only prospective capture correction; no original V2/S1/A05/shared mutation, no numerical rerun or empirical/app acceptance; required fresh-context review remains open.'}
    new('review-manifest.json',manifest);digest=pin(HERE/'review-manifest.json')['sha256']
    new('review-manifest.sha256',(digest+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest_sha256':digest,'records':len(manifest['records']),'preservation':preservation['status'],'local_errors':errors,
        'old_V2_files':len(baseline['v2_records']),'prior_current_pins':len(baseline['current_and_prior_protected_records']),'stub_tests':5,'fixed_numerical_execution':'NOT_RUN'}))

if __name__=='__main__':main()
