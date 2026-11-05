"""Check bounded HTML path/selector inventory; prose still requires human review."""
import argparse
import json
import re
import subprocess
from pathlib import Path
PAGES=('docs/interactive-guide.html','docs/decision-tree-flow.html','docs/doc-skills-matrix.html')
PATH=re.compile(r'''(?:file|path|contract):\s*["']((?:docs/|\.agents/|scripts/|app/|core/|feature/)[^"'\n<>]+)["']''')
SELECTOR=re.compile(r'''-Class\s+["']?([A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*)''')

def inventory(repo):
    result={}
    for name in PAGES:
        text=(repo/name).read_text(encoding='utf-8')
        result[name]={'paths':sorted(set(PATH.findall(text))), 'selectors':sorted(set(SELECTOR.findall(text)))}
    return result

def check(repo, registered, tracked):
    errors=[]; current=inventory(repo)
    if registered!={'schema':1,'pages':current}: errors.append('HTML inventory drift: review changes, then regenerate --update')
    for page,data in current.items():
        for path in data['paths']:
            if not (repo/path).is_file(): errors.append(f'{page}: missing canonical path {path}')
        for selector in data['selectors']:
            matches=[p for p in tracked if p.startswith(('app/','core/','feature/')) and '/src/' in p and ('/test/' in p or '/androidTest/' in p) and Path(p).stem==selector.split('.')[-1]]
            if len(matches)!=1: errors.append(f'{page}: selector {selector} resolves to {len(matches)} test filenames')
    return errors

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--repo-root',default='.');p.add_argument('--update',action='store_true');a=p.parse_args()
    repo=Path(a.repo_root).resolve();path=repo/'scripts/agent/html-guide-inventory.json'
    if a.update:
        path.write_text(json.dumps({'schema':1,'pages':inventory(repo)},indent=2)+'\n',encoding='utf-8')
    tracked=subprocess.run(['git','ls-files','-z'],cwd=repo,capture_output=True,check=True).stdout.decode().split('\0')
    errors=check(repo,json.loads(path.read_text(encoding='utf-8')),tracked)
    for error in errors: print(error)
    if not errors:print('PASS: HTML inventoried paths and test filenames; prose, runner execution and browser behavior are separate')
    return 1 if errors else 0
if __name__=='__main__':raise SystemExit(main())
