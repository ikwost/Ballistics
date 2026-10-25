"""Freeze this one-writer PREPARATION packet; never invokes Gradle or a model."""
from pathlib import Path
import hashlib
import json
import sys
import zipfile

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[4]
def sha(b): return hashlib.sha256(b).hexdigest().upper()
def save(name,b):
    with (HERE/name).open('xb') as f:f.write(b)
def record(path):
    b=path.read_bytes()
    return {'path':path.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':sha(b)}
def dump(name,value): save(name,(json.dumps(value,indent=2)+'\n').encode('utf-8'))
def main():
    assert not (HERE/'review-manifest.json').exists()
    # Reconstruct the failed source revision from the exactly recorded edits.
    current=(HERE/'extract_strict_fixture.py').read_text('utf-8')
    failed=current.replace("assert raw['strict']['zero_status'] == 'PASS'", "assert raw['strict']['zero_status'] == 'CONVERGED'")
    extra="""        position = i % 7
        assert c['range_m'] == (100,800,1000)[i // 7]
        assert c['wind_speed_mps'] == (0.0 if position == 0 else 4.47 if position <= 3 else 30)
        assert c['clock'] == (None if position == 0 else (0,3,9)[(position-1) % 3])
"""
    assert extra in failed
    failed=failed.replace(extra,'')
    save('failed-extractor-source-reconstructed.py',failed.encode('utf-8'))
    save('failed-extractor-diagnostic-relayed.txt',(
        'Tool-observed extraction attempt1: native Python exit1; no resource was published.\n'
        'Transcribed final traceback frames (not a raw stderr capture):\n'
        'extract_strict_fixture.py:108 <module> -> main()\n'
        'extract_strict_fixture.py:73 main -> assert raw[\'strict\'][\'zero_status\'] == \'CONVERGED\'\n'
        'AssertionError\n'
        'The retained failed source is reconstructed from the exact tool edit history,\n'
        'not an original pre-edit filesystem snapshot. No numerical model was run.\n').encode())
    authored=[ROOT/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperWindAcceptanceTest.kt',
        ROOT/'core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json']
    ref=HERE.parent/'index.md'
    with zipfile.ZipFile(HERE/'authored-and-navigation-before.zip','x',compression=zipfile.ZIP_DEFLATED) as z:
        for path in authored+[ref]:
            info=zipfile.ZipInfo(path.relative_to(ROOT).as_posix(),date_time=(2026,10,17,0,0,0))
            z.writestr(info,path.read_bytes())
    dump('authored-preregistration-pins.json',[record(p) for p in authored])
    before=record(ref)
    sys.path.insert(0,str(ROOT/'scripts/okf'))
    import okf
    bundle=ROOT/'docs'
    issues,concepts=okf.inspect(bundle,ROOT,'project')
    local=[v for values in issues.values() for v in values if v['path'].startswith('audits/math/reference/s2-wind-preparation-v1/')]
    assert not local,local
    for directory in (HERE,HERE.parent):
        p=directory/'index.md'
        b=okf.render_index(bundle,directory,concepts).encode('utf-8')
        if directory==HERE:
            with p.open('xb') as f:f.write(b)
        else:
            assert record(p)==before
            p.write_bytes(b)
    dump('local-document-checks.json',{'local_metadata':'PASS','local_issues':local,
        'discovery_render':'PASS (existing okf.render_index; two affected indexes only)',
        'reference_navigation_before':before,'reference_navigation_after':record(ref),
        'ordinary_verify_docs':'NOT_RUN (inherited FAIL38; no repair in scope)',
        'independent_join':'NOT_RUN','native':'NOT_RUN'})
    pins=json.loads((HERE/'baseline-source-pins.json').read_bytes())
    for row in pins:
        assert record(ROOT/row['path'])==row
    dump('final-source-pins.json',pins)
    # Every owned live text file must decode strictly and contain no BOM.
    for p in HERE.iterdir():
        if p.suffix!='.zip':
            b=p.read_bytes(); assert not b.startswith(b'\xef\xbb\xbf'),p
            b.decode('utf-8')
    records=[record(p) for p in sorted(HERE.iterdir()) if p.is_file()]
    records += [record(p) for p in authored+[ref]]
    manifest={'schema':'ballisticspec.s2.wind-preparation.v1','status':'PREPARED_PENDING_FRESH_HIGH_JOIN_AND_CODE_REVIEW',
        'native':'NOT_RUN','compilation':'NOT_RUN','independent_source_join':'NOT_RUN',
        'scope':'Fixed-bounds preregistration; no application outputs, production edits or tolerance tuning',
        'records':records}
    dump('review-manifest.json',manifest)
    save('review-manifest.sha256',(sha((HERE/'review-manifest.json').read_bytes())+'  review-manifest.json\n').encode())
    print(json.dumps({'manifest':record(HERE/'review-manifest.json'),'records':len(records),'native':'NOT_RUN'}))
if __name__=='__main__':main()
