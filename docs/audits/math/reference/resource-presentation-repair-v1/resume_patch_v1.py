"""Apply only 254 exact source-bound named XML node contents after executed RED."""
from pathlib import Path
import json, hashlib, re, xml.etree.ElementTree as ET
ROOT=Path(__file__).resolve().parents[5]; OUT=Path(__file__).resolve().parent
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def dump(name,data):
    with (OUT/name).open('x',encoding='utf-8',newline='\n') as f:json.dump(data,f,ensure_ascii=False,indent=2);f.write('\n')
result=ROOT/'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.util.ResourcePresentationSemanticTest.xml'
suite=ET.fromstring(result.read_bytes())
assert suite.attrib['tests']=='7' and suite.attrib['failures']=='6',suite.attrib
test=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
frozen=json.loads((OUT/'resume-frozen-test-v1.json').read_text())
assert sha(test)==frozen['sha256']
with (OUT/'resume-native-red-v1.xml').open('xb') as f:f.write(result.read_bytes())
baseline=json.loads((OUT/'baseline-pins.json').read_text())
bad=[p for p,h in baseline.items() if not (ROOT/p).is_file() or sha(ROOT/p)!=h]
assert not bad,bad
rows=json.loads((OUT/'COPY_EXPANSION_V1_155.json').read_text(encoding='utf-8'))['rows']
sr=ROOT/'core/common/src/main/res/values-sr/strings.xml'
for line in (OUT/'SR99_DESIRED_VALUES_V1.txt').read_text(encoding='utf-8').splitlines():
    key,value=line.split('=',1)
    pattern=re.compile(r'(<string\b[^>]*\bname="'+re.escape(key)+r'"[^>]*>)(.*?)(</string>)',re.S)
    matches=list(pattern.finditer(sr.read_text(encoding='utf-8'))); assert len(matches)==1,key
    rows.append({'path':str(sr.relative_to(ROOT)).replace('\\','/'),'key':key,'old_value':matches[0][2],'new_value':value})
assert len(rows)==254 and len({(r['path'],r['key']) for r in rows})==254
byfile={}
for row in rows:byfile.setdefault(row['path'],[]).append(row)
manifest=[]
for path,changes in byfile.items():
    file=ROOT/path; before=file.read_bytes();assert sha(file)==baseline[path]
    text=before.decode('utf-8'); patches=[]
    for row in changes:
        pattern=re.compile(r'(<string\b[^>]*\bname="'+re.escape(row['key'])+r'"[^>]*>)(.*?)(</string>)',re.S)
        matches=list(pattern.finditer(text));assert len(matches)==1,(path,row['key'])
        m=matches[0];assert m[2]==row['old_value'],(path,row['key'])
        patches.append((m.start(2),m.end(2),row['new_value'],row['key']))
    for start,end,value,key in sorted(patches,reverse=True):text=text[:start]+value+text[end:]
    after=text.encode('utf-8');ET.fromstring(after)
    # Reconstruct original by replacing only approved node spans in reverse direction.
    check=text
    for row in changes:
        p=re.compile(r'(<string\b[^>]*\bname="'+re.escape(row['key'])+r'"[^>]*>)(.*?)(</string>)',re.S)
        m=p.search(check);assert m[2]==row['new_value'];check=check[:m.start(2)]+row['old_value']+check[m.end(2):]
    assert check.encode('utf-8')==before
    file.write_bytes(after)
    manifest.append({'path':path,'before_sha256':hashlib.sha256(before).hexdigest(),'after_sha256':sha(file),'keys':[r['key'] for r in changes],'outside_node_bytes_preserved':True})
dump('resume-patch-v1.json',{'nodes':254,'files':len(manifest),'test_sha256':sha(test),'native_red_exit':1,'red_tests':7,'red_failures':6,'files_changed':manifest})
print('Executed native RED7/6; changed254 exact named XML contents across75 files; attributes/outside bytes preserved; test unchanged '+sha(test))
