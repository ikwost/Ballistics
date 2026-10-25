"""Create-new resume capture and compiled literal copy oracle before native RED."""
from pathlib import Path
import hashlib, json, subprocess, re, html
ROOT = Path(__file__).resolve().parents[5]
OUT = Path(__file__).resolve().parent
def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def new(name, data):
    with (OUT/name).open('xb') as f: f.write(data)
def dump(name, data): new(name, (json.dumps(data, ensure_ascii=False, indent=2)+'\n').encode('utf-8'))
baseline=json.loads((OUT/'baseline-pins.json').read_text(encoding='utf-8'))
owned=json.loads((OUT/'checkpoint-owned-pins.json').read_text(encoding='utf-8'))
bad=[p for p,h in {**baseline,**owned}.items() if not (ROOT/p).is_file() or sha(ROOT/p)!=h]
assert not bad, bad
dump('resume-before-pins-v1.json', {p:sha(ROOT/p) for p in sorted(set(baseline)|set(owned))})
for name,args in [('status',['status','--porcelain=v1','-uall']),('diff',['diff','--binary']),('staged',['diff','--cached','--binary'])]:
    new('resume-before-'+name+'-v1.txt',subprocess.check_output(['git',*args],cwd=ROOT))
rows=json.loads((OUT/'COPY_EXPANSION_V1_155.json').read_text(encoding='utf-8'))['rows']
assert len(rows)==155
def compiled(value):
    # Android string syntax: escaped apostrophes/quotes/backslashes and whitespace.
    value=html.unescape(value)
    value=re.sub(r'\\u([0-9a-fA-F]{4})',lambda m:chr(int(m[1],16)),value)
    value=re.sub(r'\\([\\\'"nt])',lambda m:{'n':'\n','t':'\t'}.get(m[1],m[1]),value)
    return value
def literal(value): return json.dumps(value,ensure_ascii=False).replace('$','\\$')
lines=[]
for row in rows:
    locale=Path(row['path']).parent.name
    tag='en-US' if locale=='values' else locale.removeprefix('values-').replace('-r','-')
    lines.append('            CopyRow('+literal(locale)+', '+literal(tag)+', R.string.'+row['key']+', '+literal(compiled(row['new_value']))+')')
block='''
    private data class CopyRow(val locale: String, val tag: String, val id: Int, val expected: String)
    @Test fun all155ApprovedCopyNodesMatchCompiledLocaleResources() {
        val cases = listOf(
'''+',\n'.join(lines)+'''
        )
        assertEquals(155, cases.size)
        assertEquals(75, cases.map { it.locale }.toSet().size)
        val failures = cases.mapNotNull { row ->
            val actual = context(row.tag).getString(row.id)
            if (actual == row.expected) null else "${row.locale}/${row.id}: expected=${row.expected}; actual=$actual"
        }
        assertEquals(emptyList<String>(), failures)
    }
'''
test=ROOT/'app/src/test/java/com/eli/ballisticspec/util/ResourcePresentationSemanticTest.kt'
raw=test.read_bytes(); source=raw.decode('utf-8')
assert source.endswith('}\r\n') or source.endswith('}\n')
end='\r\n' if '\r\n' in source else '\n'
source=source.rstrip()[:-1]+block.replace('\n',end)+'}'+end
test.write_bytes(source.encode('utf-8'))
new('resume-frozen-test-v1.kt.snapshot',test.read_bytes())
dump('resume-frozen-test-v1.json',{'sha256':sha(test),'cases':155,'baseline_files_verified':len(baseline),'owned_files_verified':len(owned),'native_execution':'NOT_RUN','xml_mutation':False})
print('Resume baseline7189/owned99 matched; full155 compiled oracle frozen SHA256 '+sha(test)+'; XML unchanged.')
