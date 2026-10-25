"""Bounded read-only raw-index search; preserve proven payloads only, never guess."""
import hashlib,json,subprocess,zipfile
from pathlib import Path
ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent;REL=LEAF.relative_to(ROOT).as_posix()+'/'
logical='docs/audits/math/reference/index.md'
manifest='docs/audits/math/reference/final-reconciliation-publication-v1/review-manifest.json'
data=json.loads((ROOT/manifest).read_text(encoding='utf-8'));expected=next(r for r in data['ordinaryIndexes'] if r['path']==logical)
def sha(b):return hashlib.sha256(b).hexdigest()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
names=sorted(set(subprocess.run(['git','ls-files','-c','-o','--exclude-standard','-z'],check=True,capture_output=True).stdout.decode().split('\0')))
files=[ROOT/n for n in names if n and not n.startswith(REL) and (ROOT/n).is_file() and not (ROOT/n).is_symlink()]
matched=[];sized=[];zip_checks=[];payloads={}
for p in files:
    if p.stat().st_size==expected['bytes']:
        row=pin(p);sized.append(row)
        if row['sha256']==expected['sha256'].lower():
            matched.append(dict(kind='physical_file',origin=row));payloads['physical/'+row['path']]=p.read_bytes()
    if p.suffix.lower()=='.zip':
        try:
            with zipfile.ZipFile(p) as z:
                infos=[i for i in z.infolist() if i.filename==logical]
                for info in infos:
                    b=z.read(info);row=dict(archive=pin(p),entry=logical,bytes=len(b),sha256=sha(b));zip_checks.append(row)
                    if len(b)==expected['bytes'] and sha(b)==expected['sha256'].lower():
                        matched.append(dict(kind='zip_entry',origin=row));payloads['zip/'+p.relative_to(ROOT).as_posix()+'/'+logical]=b
        except zipfile.BadZipFile:raise
archive=None
if payloads:
    target=LEAF/'historical-publication-index-raw.zip'
    with zipfile.ZipFile(target,'x',compression=zipfile.ZIP_DEFLATED) as z:
        for name,b in sorted(payloads.items()):z.writestr(name,b)
    archive=pin(target)
record=dict(status='FOUND_BYTE_EXACT_RAW' if matched else 'UNRESOLVED_HISTORICAL_IDENTITY',expected=expected,source_manifest=pin(ROOT/manifest),scope=dict(selection='All git tracked/untracked nonignored regular files outside current GREEN leaf; exact4362byte file candidates plus exact logical index entries in every selected ZIP',inventory_regular_files=len(files),physical_size_candidates=len(sized),zip_files=sum(p.suffix.lower()=='.zip' for p in files),exact_logical_zip_entries=len(zip_checks)),physical_candidates=sized,zip_entry_checks=zip_checks,matches=matched,payload_archive=archive,limits='No reconstructed guess, derived-view equality claim, original hash modification, or resolver exemption. Search does not inspect ignored files or differently named ZIP entries.')
with (LEAF/'historical-index-search.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(record,f,indent=2);f.write('\n')
print(json.dumps(dict(status=record['status'],scope=record['scope'],matches=len(matched))))
