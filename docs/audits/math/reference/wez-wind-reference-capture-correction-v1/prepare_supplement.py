"""One-time append-only capture correction preparation, no numerical execution."""
import argparse
from datetime import datetime,timezone
import difflib
import hashlib
import json
from pathlib import Path
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
V2=HERE.parent/'wez-wind-reference-convergence-v2'

def pin(path):
    raw=path.read_bytes();return {'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest().upper()}

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def main():
    p=argparse.ArgumentParser();p.add_argument('--prepare',action='store_true');a=p.parse_args()
    if not a.prepare:p.print_help();return
    assert pin(V2/'review-manifest.json')['sha256']=='1CCFA64146E3A179A852192CC459804C8AE9D420F1A433091AAC72B12D34FF6A'
    original=(V2/'independent_reference.py').read_bytes()
    assert hashlib.sha256(original).hexdigest().upper()=='8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7'
    new('executed-v2-independent_reference.py.snapshot',original)
    new('protocol.json',(V2/'protocol.json').read_bytes())
    new('source-register.json',(V2/'source-register.json').read_bytes())
    text=original.decode('utf-8')
    start=text.index("    channels={k:v for k,v in p['convergence_absolute'].items() if k!='zero_residual_m'}\n")
    end=text.index("    raw={'schema':",start)
    old_block=text[start:end]
    replacement="    residuals,maxima,all_pass,inventory_diagnostics=aggregate_modes(modes,p)\n"
    fixed=text[:start]+replacement+text[end:]
    fixed=fixed.replace('import platform\n','import platform\nfrom reference_aggregation import aggregate_modes\n',1)
    fixed=fixed.replace("    return raw,comparison\n","    if inventory_diagnostics:comparison['inventory_diagnostics']=inventory_diagnostics\n    return raw,comparison\n",1)
    fixed=fixed.replace("expected=ROOT/'docs/audits/math/reference/wez-wind-reference-convergence-v2'",
        "expected=ROOT/'docs/audits/math/reference/wez-wind-reference-capture-correction-v1'",1)
    assert fixed!=text
    new('independent_reference_fixed.py',fixed.encode())
    # Exact inverse validates extraction/binding/path changes only; no solver edit.
    inverse=fixed.replace('import platform\nfrom reference_aggregation import aggregate_modes\n','import platform\n',1)
    inverse=inverse.replace(replacement,old_block,1).replace("    if inventory_diagnostics:comparison['inventory_diagnostics']=inventory_diagnostics\n",'',1)
    inverse=inverse.replace("expected=ROOT/'docs/audits/math/reference/wez-wind-reference-capture-correction-v1'",
        "expected=ROOT/'docs/audits/math/reference/wez-wind-reference-convergence-v2'",1)
    assert inverse.encode()==original,'Non-aggregation numerical source changed'
    new('capture-only-generator.diff',''.join(difflib.unified_diff(text.splitlines(keepends=True),fixed.splitlines(keepends=True),fromfile='executed-v2',tofile='prospective-capture-fixed')).encode())
    records=[{'path':path.relative_to(ROOT).as_posix(),**pin(path)} for path in sorted(V2.iterdir()) if path.is_file()]
    old_register=json.loads((V2/'source-register.json').read_text())
    new('baseline.json',{'captured_utc':datetime.now(timezone.utc).isoformat(),'v2_records':records,
        'current_and_prior_protected_records':old_register['current_records']+old_register['protected_old_packet_records'],
        'executed_generator':pin(V2/'independent_reference.py'),'prospective_generator':pin(HERE/'independent_reference_fixed.py'),
        'exact_inverse_outside_aggregation_bindings_and_newleaf_guard':True,
        'qualification':'Original executed code/data/manifests unchanged; fixed code numerical generation and verify NOT_RUN'})
    status=subprocess.check_output(['git','status','--porcelain=v1','--untracked-files=all'],cwd=ROOT,stderr=subprocess.PIPE)
    new('baseline-status.txt',status)
    print(json.dumps({'protected_v2_files':len(records),'executed_pin':pin(V2/'independent_reference.py'),'prospective_pin':pin(HERE/'independent_reference_fixed.py'),'inverse':'PASS'}))

if __name__=='__main__':main()
