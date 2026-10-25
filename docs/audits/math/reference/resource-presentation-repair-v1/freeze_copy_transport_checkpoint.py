"""Losslessly retain completed HIGH transport and current preparation; no implementation."""
from pathlib import Path
import re,json,hashlib
ROOT=Path(__file__).resolve().parents[5];OUT=Path(__file__).resolve().parent
def dump(name,data):
 with (OUT/name).open('x',encoding='utf-8',newline='\n') as f:json.dump(data,f,ensure_ascii=False,indent=2);f.write('\n')
lookup={}
for i in range(1,4):lookup.update(json.loads((OUT/f'copy-scale-part{i}.json').read_text(encoding='utf-8')))
for locale in ['values-en-rGB','values-en-rUS','values-fil','values-ko','values-tl','values-vi']:lookup[locale]=lookup['values']
for alias,canonical in [('values-in','values-id'),('values-iw','values-he'),('values-no','values-nb')]:lookup[alias]=lookup[canonical]
def new_turret(locale,old):
 n=old
 variants=[('0.25','≈0.26'),('0,25','≈0,26'),('০.২৫','≈০.২৬'),('۰.۲۵','≈۰.۲۶'),('०.२५','≈०.२६')]
 matched=[(a,b) for a,b in variants if a in n]
 assert len(matched)==1 and n.count(matched[0][0])==1
 n=n.replace(*matched[0])
 specific={'values-ja':('で1cm','で≈1cm'),'values-zh-rCN':('为 1 厘米','为 ≈1 厘米'),'values-zh-rTW':('為 1 公分','為 ≈1 公分'),'values-tr':('de 1 cm','de ≈1 cm'),'values-sw':('sentimita 1','sentimita ≈1')}
 if locale in specific:
  a,b=specific[locale];assert n.count(a)==1;n=n.replace(a,b)
 else:n=re.sub(r'\(([1১۱१])',r'(≈\1',n,count=1)
 assert n.count('≈')==2
 if locale=='values-lv':n=n.replace('miljons','MIL')
 if locale=='values-sr':n=n.replace('МИЛ','MIL').replace('МОА','MOA').replace('100 ид','100 yd')
 return n
pins=json.loads((OUT/'baseline-pins.json').read_text(encoding='utf-8'))
rows=[]
files=sorted((OUT/'before').glob('values*.strings.xml'))
assert len(files)==75
def node(text,key):
 matches=list(re.finditer(r'<string\b([^>]*\bname="'+key+r'"[^>]*)>(.*?)</string>',text,re.S))
 assert len(matches)==1
 m=matches[0];assert m.group(1).strip()=='name="'+key+'"'
 return m.group(2),m.group(1).strip()
base=(OUT/'before/values.strings.xml').read_text(encoding='utf-8')
for file in files:
 locale=file.name.removesuffix('.strings.xml');path='core/common/src/main/res/'+locale+'/strings.xml'
 raw=file.read_bytes();sha=hashlib.sha256(raw).hexdigest()
 assert sha==pins[path] and raw==(ROOT/path).read_bytes()
 if locale.startswith('values-ar-'):lookup[locale]=lookup['values-ar']
 for key in ['exp_scale_influence','exp_turret_tips']:
  old,attrs=node(raw.decode('utf-8'),key)
  if key=='exp_scale_influence':
   new=lookup[locale];reason='Withdraw unsupported fixed-precision promise; preserve inch/cm calibration and group/MOA/MRAD calculation; accuracy depends on photograph, calibration reference and impact marking.';classification='SOURCE_BOUND_ACCURACY_WORDING_REPAIR'
  else:
   new=new_turret(locale,old);reason='Correct quarter-MOA displacement at 100 yd from .25 to approximately .26 inch (analytical .26179938826065785); retain quarter-MOA angle, .1 MIL, 100 m, 1 cm, 100 yd and surrounding prose; mark 1 cm as approximate too.';classification='SOURCE_BOUND_ANGULAR_EXAMPLE_REPAIR'
   if locale=='values-lv':reason+=' Replace erroneous million translation with technical MIL.'
   if locale=='values-sr':reason+=' Restore technical MIL/MOA/yd tokens while preserving Serbian prose.'
  assert old!=new
  rows.append(dict(path=path,before_raw_sha=sha,key=key,old_value=old,new_value=new,reason=reason,existing_English_fallback=locale!='values' and old==node(base,key)[0],placeholderattrs=attrs,classification=classification))
 for key in (['turret_half_tenth_mil'] if locale=='values-lv' else ['ammo_preset_blk_300_super','ammo_preset_blk_300_sub','ammo_preset_creedmoor_65','ammo_preset_rimfire_22lr'] if locale=='values-sk' else []):
  old,attrs=node(raw.decode('utf-8'),key)
  if locale=='values-lv':
   assert old=='0,05\u00a0milj';new='0,05\u00a0MIL';reason='Replace Latvian million abbreviation with technical MIL; preserve 0,05 and NBSP.';classification='DISTINCT_SOURCE_UNIT_LABEL_CORRECTION'
  else:new=re.sub(r'(\d+) g\b',r'\1 gr',old,count=1);reason='Optional dormant ammunition label hygiene: grain abbreviation gr replaces gram g; preserve quantities and cartridge text; no live conversion defect demonstrated.';classification='OPTIONAL_DORMANT_SOURCE_LABEL_HYGIENE'
  assert new!=old
  rows.append(dict(path=path,before_raw_sha=sha,key=key,old_value=old,new_value=new,reason=reason,existing_English_fallback=False,placeholderattrs=attrs,classification=classification))
assert len(rows)==155
dump('COPY_EXPANSION_V1_155.json',dict(provenance='DIRECT completed HIGH /root/resource_copy_expansion_plan transport; lossless lookup/code reconstruction only, not new review.',native_language_quality='UNVERIFIED',science_device_accuracy='UNVERIFIED',tests_runtime='NOT_RUN',rows=rows))
test=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
with (OUT/'checkpoint-prepared-test.kt.snapshot').open('xb') as f:f.write(test.read_bytes())
source=test.read_text(encoding='utf-8');matrix=[]
pattern=re.compile(r'Row\("([^"]+)", R.string.\w+, ("(?:[^"\\]|\\.)*"), arrayOf<Any>\((.*?)\)\),?$')
for line in source.splitlines():
 m=pattern.search(line)
 if m:matrix.append(dict(key=m[1],expected=json.loads(m[2]),arguments=json.loads('['+m[3]+']')))
assert len(matrix)==64 and len({json.dumps(r['arguments'],ensure_ascii=False) for r in matrix})==64
dump('checkpoint-current-typed64.json',matrix)
changed=[p for p,h in pins.items() if not (ROOT/p).is_file() or hashlib.sha256((ROOT/p).read_bytes()).hexdigest()!=h]
assert changed==[],changed
dump('checkpoint-preservation.json',dict(inherited_files_rechecked=len(pins),changed_inherited_files=changed,resource_XML_mutated=False,tests_executed=False,global_writer_released=True))
owned={str(p.relative_to(ROOT)).replace('\\','/'):hashlib.sha256(p.read_bytes()).hexdigest() for p in OUT.rglob('*') if p.is_file()}
owned[str(test.relative_to(ROOT)).replace('\\','/')]=hashlib.sha256(test.read_bytes()).hexdigest()
dump('checkpoint-owned-pins.json',owned)
print('Checkpoint transport retained155 rows, 64 current distinct tuples;7189 inherited files byte-identical; no XML/native tests. Writer released.')
for name in ['COPY_EXPANSION_V1_155.json','SR99_DESIRED_VALUES_V1.txt','checkpoint-current-typed64.json','checkpoint-prepared-test.kt.snapshot','baseline-pins.json']:
 print(name+' '+hashlib.sha256((OUT/name).read_bytes()).hexdigest())
print('ResourcePresentationSemanticTest.kt '+hashlib.sha256(test.read_bytes()).hexdigest())
