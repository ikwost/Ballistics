"""Only two authorized U23 named classes; explicit UTF8 logs and immediate XML archive."""
from pathlib import Path
import json
import subprocess
import sys
import time
root=Path.cwd(); ref=root/'docs/audits/math/reference'
phase=sys.argv[1]
classes={'field':'BallisticUnitTextFieldBoundaryTest','setup':'BallisticSetupUnitBoundaryTest'}
name=classes[phase]; prefix='u23-'+phase+'-red'
xml=root/('app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.ui.fields.'+name+'.xml')
start=time.time()
cmd=['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/run_test.ps1','-Module',':app','-Class',name,'-q','-InitScript','docs/audits/math/reference/'+prefix+'.init.gradle','-NoConfigurationCache']
result=subprocess.run(cmd,capture_output=True)
fresh=xml.exists() and xml.stat().st_mtime >= start
if fresh:
    with (ref/(prefix+'.xml')).open('xb') as stream: stream.write(xml.read_bytes())
text=(result.stdout+result.stderr).decode('utf-8',errors='strict')
with (ref/(prefix+'-helper-output.txt')).open('xb') as stream: stream.write(text.encode('utf-8'))
with (ref/(prefix+'-outcome.json')).open('xb') as stream: stream.write((json.dumps({'native_exit':result.returncode,'fresh_XML_archived':fresh,'class':name,'invocation':cmd,'helper_output':'Captured helper output, failure excerpt only; not full Gradle stdout/stderr.'},indent=2)+'\n').encode('utf-8'))
print(text[-1800:]); print('Native exit:',result.returncode,'Fresh XML:',fresh)
raise SystemExit(result.returncode)
