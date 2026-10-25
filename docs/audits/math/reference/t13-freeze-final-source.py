from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET,re,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t13-owned-repair-proof.json').read_bytes());allowed={p['path']:(p['before_sha'],p['after_sha']) for p in proof['source_changes']}
protected=[]
for name in ['t13-preparation-review-packet.json','t13-planning-review-packet.json','t13-pretest-review-packet.json','t05-final-source-review-packet.json','t05-documentation-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in allowed and (p['sha256'],current)==allowed[p['path']]
        exceptions.append(dict(path=p['path'],reason='HIGH-approved BitmapFactory orientation span counterpart; inverse fullbytes exact'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
results=[]
for stage,n in [('warp-green',10),('decoder-green',10),('warp-compat',9),('decoder-compat',6),('warp-probe-after',1)]:
    x=ET.fromstring((ref/f't13-{stage}.xml').read_bytes())
    assert (int(x.attrib['tests']),int(x.attrib['failures']),int(x.attrib['errors']),int(x.attrib.get('skipped','0')))==(n,0,0,0)
    assert json.loads((ref/f't13-{stage}-exit.json').read_bytes())['native_helper_exit']==0
    actual=[]
    for p in ref.iterdir():
        if p.is_file() and p.name.startswith(f't13-{stage}-executed') and p.suffix=='.json':
            j=json.loads(p.read_bytes());assert j['incremental'] is False;actual.append(p.name)
    results.append(dict(stage=stage,tests=n,failures=0,errors=0,skipped=0,timestamp=x.attrib['timestamp'],native_helper_exit=0,actual_doFirst_false=len(actual)))
for p in proof['source_changes']:assert sha((root/p['path']).read_bytes())==p['after_sha']
for p in json.loads((ref/'t13-pretest-policy.json').read_bytes())['tests']:assert sha((root/p['path']).read_bytes())==p['sha256']
probe_path=json.loads((ref/'t13-pretest-policy.json').read_bytes())['probe']['path'];assert sha((root/probe_path).read_bytes())==json.loads((ref/'t13-pretest-policy.json').read_bytes())['probe']['sha256']
performance=[]
for stage in ['warp-probe-before','warp-probe-after']:
    output=ET.fromstring((ref/f't13-{stage}.xml').read_bytes()).findtext('system-out')
    samples=[int(v) for v in re.search(r'samples_ns=([0-9,]+)',output).group(1).split(',')];assert len(samples)==9
    ordered=sorted(samples)
    performance.append(dict(stage=stage,raw_unsorted_ns=samples,median_ms=ordered[4]/1e6,lower_p90_index7_ms=ordered[7]/1e6,min_ms=min(samples)/1e6,max_ms=max(samples)/1e6,environment_output=output,native_allocations='NOT_RUN'))
create('t13-final-performance-summary.json',(json.dumps(dict(distributions=performance,scope='Normal2048 source/2047 quad only; full decode-warp-encode SDK34desktop wall-clock; same source/protocol/mode. No reflected-image cost/nativeallocation/hardware or causal latency claim.'),indent=2)+'\n').encode('utf-8'))
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t13-final-source-diff-output.txt',diff.stdout+diff.stderr)
create('t13-final-source-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'));assert diff.returncode==0
prefixes=['t13-warp-green','t13-decoder-green','t13-warp-compat','t13-decoder-compat','t13-warp-probe-after','t13-repaired-','t13-owned-','t13-final-source-diff-']
names=sorted(p.name for p in ref.iterdir() if p.is_file() and (any(p.name.startswith(s) for s in prefixes) or p.name in ['t13-final-performance-summary.json','t13-freeze-owned-repair.py','t13-freeze-final-source.py']))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
for p in proof['source_changes']:pins.append(dict(path=p['path'],sha256=p['after_sha']))
for p in json.loads((ref/'t13-pretest-policy.json').read_bytes())['tests']:pins.append(dict(path=p['path'],sha256=p['sha256']))
for p in json.loads((ref/'t13-predeclared-planning.json').read_bytes())['sources']:
    if '/test/' in p['path'] or '/androidTest/' in p['path']:pins.append(dict(path=p['path'],sha256=p['sha256']))
pins.append(dict(path=probe_path,sha256=sha((root/probe_path).read_bytes())))
packet=dict(status='T13 bounded source/test/performance freeze; HIGH source review pending',results=results,functional_PASS=35,performance_class_PASS=1,
 source_scope='Exactly two BitmapFactory matrix orientation spans; flipH first for2/4/5/7, base0/180/270/90, then existing manualrotation. Normal3/6/8, modernImageDecoder prefix,2048sampling,ownership/recycle/cancellation/warpgeometry/outputExif/API unchanged by exact full-file inverse.',
 attribution='Each actualSDK27decoder and all-SDKwarpSDK34 class10/5 first-failure RED ->10GREEN; five controls eachalreadyPASS. Laterwidth/height/channel assertions only reached GREEN, not independentlyRED. Frozen fixtures and oldcompatibilityclasses/probe bytes unchanged.',
 mechanical_history='One owned final LF removed by apply_patch was recovered BEFORE tests; exact outside-span proof restored. No numerical hypothesis/tolerance/test change.',
 performance=performance,cost='Orientation dispatch/matrix assembly constant source arithmetic; actual bitmap transform and decode/encode/image I/O image-dependent. Normalpath rawprobe observations only; reflection-specific processing cost/nativeallocation/device parity NOT_RUN.',
 device_TODO='After remaining software tasks, physicalAPI26-27/contentprovider/camera codec parity; desktopSDK27 actualnative execution does not establish hardware behavior. No emulator.',protected=protected,pinned_files=pins)
create('t13-final-source-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t13-final-source-review-packet.json').read_bytes()),len(pins),results,[(p['median_ms'],p['lower_p90_index7_ms']) for p in performance])
