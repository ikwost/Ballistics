"""Author-only preparation checks; NOT independent HIGH join or native tests."""
from pathlib import Path
import ast
import contextlib
import hashlib
import io
import json
import runpy
import struct
import subprocess
from unittest.mock import patch

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]
def sha(b): return hashlib.sha256(b).hexdigest().upper()
def save(name, data):
    with (HERE/name).open('xb') as f: f.write(data)
def main():
    extractor = HERE/'extract_strict_fixture.py'
    ast.parse(extractor.read_text('utf-8'))
    env = runpy.run_path(str(extractor))
    for malformed in ('{"x":1,"x":2}', '{"x":NaN}', '{"x":Infinity}', '{"x":1e999}'):
        try: env['load'](malformed)
        except ValueError: pass
        else: raise AssertionError('malformed JSON accepted')
    target = ROOT/'core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json'
    data = target.read_bytes()
    fixture = env['load'](data)
    leaves = {}
    def walk(value, pointer):
        if isinstance(value, dict):
            for k,v in value.items(): walk(v,pointer+'/'+k)
        elif isinstance(value, list):
            for i,v in enumerate(value): walk(v,pointer+'/'+str(i))
        else: leaves[pointer] = value
    for k,v in fixture.items():
        if k not in ('metadata','pointer_map'): walk(v,'/'+k)
    assert set(leaves) == set(fixture['pointer_map'])
    roundtrip = env['load'](json.dumps(fixture,allow_nan=False))
    def same(a,b):
        assert type(a) is type(b)
        if isinstance(a,float): assert struct.pack('>d',a) == struct.pack('>d',b)
        elif isinstance(a,dict):
            assert a.keys() == b.keys()
            for k in a: same(a[k],b[k])
        elif isinstance(a,list):
            assert len(a) == len(b)
            for x,y in zip(a,b): same(x,y)
        else: assert a == b
    same(fixture,roundtrip)
    # Exercise final extractor and newly explicit input guards without publishing.
    captured = io.BytesIO()
    class RetainedBytes(io.BytesIO):
        def close(self): pass
    captured = RetainedBytes()
    old_open = Path.open
    def intercepted(p,*args,**kwargs):
        if p == target and args == ('xb',): return captured
        return old_open(p,*args,**kwargs)
    stdout = io.StringIO()
    with patch.object(Path,'open',intercepted), contextlib.redirect_stdout(stdout): env['main']()
    assert captured.getvalue() == data
    # A real repeated publication must fail closed without touching the oracle.
    try:
        with target.open('xb'): pass
    except FileExistsError: pass
    else: raise AssertionError('exclusive-create protection absent')
    pins = json.loads((HERE/'baseline-source-pins.json').read_bytes())
    for row in pins:
        b=(ROOT/row['path']).read_bytes()
        assert len(b)==row['bytes'] and sha(b)==row['sha256']
    checkpoint = ROOT/'docs/audits/math/reference/nondevice-review-checkpoint-v2/review-manifest.json'
    assert sha(checkpoint.read_bytes()) == 'DEBB8294834EF6B06B54D0D6E8F0077C2AB55805027CF160F543B9957DC7C762'
    manifest=json.loads(checkpoint.read_bytes())
    for row in manifest['records']:
        b=(ROOT/row['path']).read_bytes()
        assert len(b)==row['bytes'] and sha(b)==row['sha256'],row['path']
    for name,args in [('post-tracked-diff.patch',['git','diff','--binary']),
                      ('post-index-diff.patch',['git','diff','--cached','--binary'])]:
        b=subprocess.check_output(args,stderr=subprocess.PIPE)
        save(name,b)
        baseline=HERE/('baseline-diff.patch' if 'tracked' in name else 'baseline-index-diff.patch')
        assert b==baseline.read_bytes(),name
    save('preparation-checks.json',(json.dumps({
        'status':'PASS','scope':'author structural checks only; not independent join',
        'extractor_ast':'PASS','duplicate_nonfinite_rejection':'PASS',
        'pointer_map_leaf_coverage':len(leaves),'json_type_binary64_roundtrip':'PASS',
        'final_extractor_in_memory_byte_reproduction':'PASS',
        'exclusive_create_refusal':'PASS','five_source_pins_unchanged':'PASS',
        'checkpoint_manifest_and_all_records_unchanged':'PASS',
        'tracked_and_staged_diffs_byte_unchanged':'PASS',
        'resource_bytes':len(data),'resource_sha256':sha(data),
        'native':'NOT_RUN','kotlin_compile':'NOT_RUN','independent_high_join':'NOT_RUN',
        'first_extractor_attempt':'exit1 wrong status assertion; no publication',
        'successful_extraction':json.loads(stdout.getvalue())},indent=2)+'\n').encode())
    print('PASS: author preparation checks; native, Kotlin compile and independent HIGH join NOT_RUN')
if __name__=='__main__': main()
