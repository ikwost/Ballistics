"""Freeze evidence after actual documentation gates; no gate/model invocation."""
from pathlib import Path
import hashlib
import json
import re
import subprocess
import sys
import zipfile

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def dump(name,value):
    with (HERE/name).open('x',encoding='utf-8',newline='\n') as f:json.dump(value,f,indent=2);f.write('\n')
def save(name,data):
    with (HERE/name).open('xb') as f:f.write(data)
def main():
    assert not (HERE/'review-manifest.json').exists()
    chosen=['focused-attempt3','links-attempt1','helpers-attempt2','docs-attempt2']
    results={n:json.loads((HERE/(n+'-exit.json')).read_bytes()) for n in chosen}
    assert {n:r['exit'] for n,r in results.items()}=={
        'focused-attempt3':0,'links-attempt1':0,'helpers-attempt2':1,'docs-attempt2':1},results
    docs_stdout=(HERE/'docs-attempt2-stdout.txt').read_text('utf-8')
    helper_stdout=(HERE/'helpers-attempt2-stdout.txt').read_text('utf-8')
    assert docs_stdout.splitlines()[-1]=='Documentation checks failed: 46'
    assert 'OKF project:' not in docs_stdout
    helper_line=next(line for line in helper_stdout.splitlines() if re.match(r'^1 failures across 575 assertions$',line))
    dump('gate-outcomes.json',dict(final=results,history={
        'focused-attempt1':'NOT_EXECUTED launcher PATH WinError2; relayed failure record',
        'focused-attempt2':json.loads((HERE/'focused-attempt2-exit.json').read_bytes()),
        'docs-attempt1':json.loads((HERE/'docs-attempt1-exit.json').read_bytes()),
        'helpers-attempt1':json.loads((HERE/'helpers-attempt1-exit.json').read_bytes())},
        separate_outcomes=dict(documentation='FAIL46:2 hygiene plus44 missing references in two frozen wind diff TXT files',
            okf_project='NOT_RUN: ordinary documentation gate exited before verify_okf',
            deterministic_index_check='NOT_RUN via full gate; separate two-index author check recorded in preservation',helper_assertions=helper_line,
            ordinary_resolver_assertions=43,source_context_assertions=83),
        application_native='NOT_RUN (not in scope)',independent_high='PENDING'))
    allowed={'scripts/agent/common.ps1','scripts/agent/verify_docs.ps1','scripts/agent/documentation.psd1',
             'scripts/agent/test_agent_tools.ps1','scripts/agent/test_document_source_contexts.ps1',
             'docs/agent-workflows.md','docs/audits/math/reference/index.md'}
    baseline=json.loads((HERE/'baseline-input-pins.json').read_bytes())
    changed=[];unchanged=0
    for record in baseline:
        current=pin(ROOT/record['path'])
        if current!=record:
            assert record['path'] in allowed,record['path']
            changed.append(dict(before=record,after=current))
        else:unchanged+=1
    assert subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT)==(HERE/'baseline-head.txt').read_bytes()
    def chunks(b):return {v.splitlines()[0]:v for v in re.split(rb'(?=^diff --git )',b,flags=re.M) if v}
    work=subprocess.run(['git','diff','--binary'],cwd=ROOT,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=True)
    old=chunks((HERE/'baseline-worktree.diff').read_bytes());new=chunks(work.stdout)
    for key in old.keys()|new.keys():
        if old.get(key)!=new.get(key):
            assert any(key==f'diff --git a/{s} b/{s}'.encode() for s in allowed),key
    staged=subprocess.check_output(['git','diff','--cached','--binary'],cwd=ROOT)
    assert staged==(HERE/'baseline-index.diff').read_bytes()
    save('final-worktree.diff',work.stdout);save('final-worktree.stderr.txt',work.stderr);save('final-index.diff',staged)
    status=subprocess.check_output(['git','status','--porcelain=v1','--untracked-files=all'],cwd=ROOT)
    save('final-status.txt',status)
    prefix=HERE.relative_to(ROOT).as_posix()
    def outside_status(b):
        return {line for line in b.decode('utf-8').splitlines() if not line[3:].startswith(prefix+'/') and line[3:] not in allowed}
    assert outside_status(status)==outside_status((HERE/'baseline-status.txt').read_bytes())
    aliases=json.loads((HERE/'historical-navigation-aliases.json').read_bytes())
    for alias in aliases['aliases']:
        assert pin(ROOT/alias['archive']['path'])==alias['archive']
        assert pin(ROOT/alias['source_manifest']['path'])==alias['source_manifest']
        with zipfile.ZipFile(ROOT/alias['archive']['path']) as z:
            b=z.read(alias['entry']);assert len(b)==alias['historical_record']['bytes'] and sha(b)==alias['historical_record']['sha256']
    assert pin(ROOT/aliases['unchanged_native_progress']['path'])==aliases['unchanged_native_progress']
    sys.path.insert(0,str(ROOT/'scripts/okf'))
    import okf
    issues,concepts=okf.inspect(ROOT/'docs',ROOT,'project')
    local=[v for values in issues.values() for v in values if v['path'].startswith('audits/math/reference/source-context-resolution-v1/')]
    assert not local,local
    for directory in (HERE,HERE.parent):
        assert (directory/'index.md').read_text('utf-8')==okf.render_index(ROOT/'docs',directory,concepts)
    with zipfile.ZipFile(HERE/'authored-files.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
        for s in sorted(allowed):
            info=zipfile.ZipInfo(s,date_time=(2026,10,17,0,0,0));z.writestr(info,(ROOT/s).read_bytes())
    dump('preservation-checks.json',dict(status='PASS',baseline_unchanged_count=unchanged,
        authorized_changed_inputs=changed,head_unchanged=True,index_diff_unchanged=True,
        unaffected_tracked_diff_chunks_and_status_unchanged=True,old_wind_and_u06_packets='unchanged all captured files',
        historical_external_index_aliases='verified exact archived identities, not unchanged current live view',
        progress_checklist='unchanged native pin',two_index_freshness='PASS',local_metadata='PASS',
        application_native='NOT_RUN'))
    for path in HERE.rglob('*'):
        if not path.is_file():continue
        if path.suffix not in ('.zip',):
            b=path.read_bytes();assert not b.startswith(b'\xef\xbb\xbf'),path;b.decode('utf-8')
    records=[pin(p) for p in sorted(HERE.rglob('*')) if p.is_file()]
    records += [pin(ROOT/s) for s in sorted(allowed)]
    dump('review-manifest.json',dict(schema='ballisticspec.document-source-context-resolution.v1',
        status='SCOPED_REPAIR_PASS_BROADER_GATES_FAIL_PENDING_HIGH',scope='exactly-one relative-link-parent mapping; no application work',
        records=records))
    h=sha((HERE/'review-manifest.json').read_bytes())
    save('review-manifest.sha256',(h+'  review-manifest.json\n').encode())
    print(json.dumps(dict(manifest_sha256=h,records=len(records),focused='PASS83',links='PASS43',helpers='FAIL1/575',docs='FAIL46',okf='NOT_RUN',application_native='NOT_RUN')))
if __name__=='__main__':main()
