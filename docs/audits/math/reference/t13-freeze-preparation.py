from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET,re
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
results=[]
for stage,n,fail,exitcode in [('warp-red',10,5,1),('warp-probe-before',1,0,0),('decoder-red',10,5,1)]:
    data=(ref/f't13-{stage}.xml').read_bytes();x=ET.fromstring(data)
    assert (int(x.attrib['tests']),int(x.attrib['failures']),int(x.attrib['errors']))==(n,fail,0)
    assert json.loads((ref/f't13-{stage}-exit.json').read_bytes())['native_helper_exit']==exitcode
    compiler=[]
    for p in ref.iterdir():
        if p.is_file() and p.name.startswith(f't13-{stage}-executed') and p.suffix=='.json':
            j=json.loads(p.read_bytes());assert j['incremental'] is False;compiler.append(p.name)
    failures=[dict(method=t.attrib['name'],message=t.find('failure').attrib['message']) for t in x.findall('testcase') if t.find('failure') is not None]
    output=x.findtext('system-out') or ''
    if stage=='decoder-red':assert 'actualSdk=27' in output
    if stage=='warp-red':assert 'actualSdk=34' in output
    results.append(dict(stage=stage,tests=n,failures=fail,errors=0,timestamp=x.attrib['timestamp'],native_helper_exit=exitcode,actual_doFirst_false=len(compiler),first_failures=failures))
probe=ET.fromstring((ref/'t13-warp-probe-before.xml').read_bytes()).findtext('system-out')
match=re.search(r'samples_ns=([0-9,]+)',probe);samples=[int(v) for v in match.group(1).split(',')];assert len(samples)==9
ordered=sorted(samples)
perf=dict(samples_ns_unsorted=samples,median_ms=ordered[4]/1e6,lower_p90_index7_ms=ordered[7]/1e6,min_ms=min(samples)/1e6,max_ms=max(samples)/1e6,environment_output=probe,native_allocations='NOT_RUN',scope='Normal source orientation; full decode/warp/encode wall-clock onSDK34 desktop; not reflection-specific/hardware throughput or causal evidence')
create('t13-before-performance-summary.json',(json.dumps(perf,indent=2)+'\n').encode('utf-8'))
protected=[]
for name in ['t13-planning-review-packet.json','t13-pretest-review-packet.json','t05-final-source-review-packet.json','t05-documentation-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=sorted(p.name for p in ref.iterdir() if p.is_file() and (p.name.startswith('t13-warp-red') or p.name.startswith('t13-warp-probe-before') or p.name.startswith('t13-decoder-red') or p.name in ['t13-before-performance-summary.json','t13-pretest-policy.json','t13-freeze-preparation.py']))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
for p in json.loads((ref/'t13-predeclared-planning.json').read_bytes())['sources']:pins.append(dict(path=p['path'],sha256=p['sha256']))
for p in json.loads((ref/'t13-pretest-policy.json').read_bytes())['tests']:pins.append(dict(path=p['path'],sha256=p['sha256']))
pins.append(json.loads((ref/'t13-pretest-review-packet.json').read_bytes())['pinned_files'][-1])
packet=dict(status='T13 actual preparation freeze; HIGH required before production reflection repair',results=results,performance=perf,
 attribution='Each actual public class10/5 has five genuine first-assertion failures: EXIF2/4/2+manual90 quadrant0 channel; EXIF5/7 firstwidth300vs400. Five normal/rotation controls alreadyPASS. Laterheight/channel assertions in5/7 and laterchannels/corners afterfirstcolorfail not independentlyRED.',
 runtime='ActualSDK27 native decoder executed and printed27; standard approved named invocation succeeded in runningcontrols despite initiallyuncached runtime. No manual dependency install/build change/fallback seam orSDK34as27claim. Warp actualSDK34 alwaysBitmapFactory/all-SDK path.',
 future_scope='Only both currentBitmapFactory EXIF reflection spans after HIGH: horizontalflip before baseclockwise rotation then manualrotation; preserve normal3/6/8 and all modernImageDecoder/downsample2048/ownership/warpgeometry/cancellation/outputpolicy/publicAPI. No source change yet.',
 cost='Fresh byte-identical existing3warm9sample normal-path probe BEFORE only; native allocations/hardware/device parity NOT_RUN. After counterpart onlyafterapproved repair.',protected=protected,pinned_files=pins)
create('t13-preparation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t13-preparation-review-packet.json').read_bytes()),len(pins),results,perf['median_ms'])
