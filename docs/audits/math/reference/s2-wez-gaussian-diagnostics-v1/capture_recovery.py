"""Explicit file-backed recovery only; import/default performs no writes."""
import argparse
from datetime import datetime, timezone
import json
import os
from pathlib import Path
import subprocess
import tempfile
import xml.etree.ElementTree as ET
from packet_tools import HERE, ROOT, pin, new

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--run',action='store_true')
    args=parser.parse_args()
    if not args.run:parser.print_help();return
    frozen=json.loads((HERE/'preexecution-pins.json').read_text())['records']
    extra=[HERE/'capture_recovery.py',HERE/'capture-recovery-protocol.md']
    records=frozen+[{'path':p.relative_to(ROOT).as_posix(),**pin(p)} for p in extra]
    assert all(pin(ROOT/r['path'])=={k:r[k] for k in ('bytes','sha256')} for r in records)
    old=json.loads((HERE/'native-attempt1-prelaunch.json').read_text())
    command=old['command_argv']
    xml=ROOT/'core/domain/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.domain.util.WezGaussianAcceptanceTest.xml'
    before=pin(xml)
    temp_root=Path(tempfile.gettempdir()).resolve()
    paths=[];handles=[]
    for suffix in ('stdout','stderr'):
        fd,name=tempfile.mkstemp(prefix='ballisticspec-s2-recovery-',suffix='-'+suffix+'.live',dir=temp_root)
        path=Path(name).resolve()
        assert path.parent==temp_root
        paths.append(str(path));handles.append(os.fdopen(fd,'wb'))
    started=datetime.now(timezone.utc).isoformat()
    new('native-attempt2-prelaunch.json',{'started_utc':started,'command_argv':command,'working_directory':str(ROOT),'pins':records,'xml_before':before,'live_temp_paths':paths,'exclusive_create':True})
    try:
        process=subprocess.Popen(command,cwd=ROOT,stdout=handles[0],stderr=handles[1])
        code=process.wait()
    finally:
        for handle in handles:handle.close()
    ended=datetime.now(timezone.utc).isoformat()
    for suffix,path in zip(('stdout','stderr'),paths):new('native-attempt2-runner-'+suffix+'.txt',Path(path).read_bytes())
    after=pin(xml);fresh=after!=before
    raw=xml.read_bytes();new('native-attempt2-observed.xml',raw)
    tree=ET.fromstring(raw)
    for tag in ('system-out','system-err'):
        element=tree.find(tag)
        new('native-attempt2-'+tag+'.txt',(''.join(element.itertext()) if element is not None else '').encode())
    unchanged=all(pin(ROOT/r['path'])=={k:r[k] for k in ('bytes','sha256')} for r in records)
    result={'started_utc':started,'ended_utc':ended,'command_argv':command,'runner_exit':code,'preexecution_all_pins_match':True,'postexecution_all_pins_unchanged':unchanged,'xml_before':before,'xml_after':after,'fresh_xml':fresh,'native_status':'FRESH_XML' if fresh else 'NO_NEW_NATIVE_EXECUTION_ESTABLISHED','observed_suite':tree.attrib,'live_temp_paths':paths,'capture_scope':'Complete runner stream bytes snapshotted at runner exit; later descendant writes remain outside frozen artifacts. Full Gradle streams suppressed by existing runner: UNAVAILABLE. Live temp files retained; no cleanup.'}
    new('native-attempt2-execution.json',result)
    print(json.dumps(result))
    raise SystemExit(code if unchanged else 2)

if __name__=='__main__':main()
