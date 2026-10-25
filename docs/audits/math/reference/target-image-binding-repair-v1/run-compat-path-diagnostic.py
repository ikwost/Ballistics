from pathlib import Path
import json,hashlib,zipfile,datetime,subprocess,xml.etree.ElementTree as ET,sys
R=Path.cwd();P=R/'docs/audits/math/reference/target-image-binding-repair-v1'
classes=[(':feature:target:impl','com.eli.ballisticspec.ui.target.TargetAnalysisViewModelTest',27),(':feature:target:impl','com.eli.ballisticspec.ui.target.TargetCropCompletionSupersessionTest',16),(':feature:target:impl','com.eli.ballisticspec.ui.target.TargetImportCompletionSupersessionTest',15),(':feature:target:impl','com.eli.ballisticspec.ui.target.TargetScannerManagerTest',8),(':feature:target:impl','com.eli.ballisticspec.ui.target.TargetDomainStateHolderTest',5),(':app','com.eli.ballisticspec.ui.target.TargetImageLaunchersSupersessionTest',30),(':app','com.eli.ballisticspec.ui.target.TargetImageCallerSupersessionTest',10),(':app','com.eli.ballisticspec.ui.target.TargetImageRegistrationRestorationTest',16),(':app','com.eli.ballisticspec.ui.target.TargetImageLaunchOccurrenceTest',7),(':core:domain','com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCaseTest',4),(':core:domain','com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCaseTest',2)]
def write(name,v):
 with (P/name).open('x',encoding='utf-8',newline='') as f:f.write(v)
for i,(module,cl,count) in enumerate(classes,1):
 label=f'compat-{i:02d}'
 command=f'& ./scripts/agent/run_test.ps1 -Class {cl}.* -Module {module}'
 plan=subprocess.run([r'C:\Windows\System32\WindowsPowerShell1.0\powershell.exe','-NoProfile','-Command',command+' -Plan'],capture_output=True,text=True)
 write(label+'-plan.json',plan.stdout); assert plan.returncode==0,plan.stdout+plan.stderr
 # A complete unchanged source/test archive is reserved independently for every invocation.
 paths=[R/x['path'] for x in json.loads((P/'tested-versions-1.json').read_text())]
 records=[]
 with zipfile.ZipFile(P/(label+'-versions.zip'),'x',zipfile.ZIP_DEFLATED) as z:
  for x in paths:
   n=x.relative_to(R).as_posix();b=x.read_bytes();z.writestr(n,b);records.append({'path':n,'sha256':hashlib.sha256(b).hexdigest().upper()})
 write(label+'-versions.json',json.dumps(records,indent=2))
 start=datetime.datetime.now(datetime.timezone.utc);write(label+'-start.txt',start.isoformat());write(label+'-command.txt',command+' -q')
 # PowerShell merges all renderer streams; this is not claimed native raw bytes.
 proc=subprocess.run([r'C:\Windows\System32\WindowsPowerShell1.0\powershell.exe','-NoProfile','-Command',command+' -q *>&1 | Out-String | Write-Output; exit $LASTEXITCODE'],capture_output=True,text=True)
 write(label+'-runner.txt',proc.stdout+proc.stderr);write(label+'-exit.txt',str(proc.returncode));write(label+'-end.txt',datetime.datetime.now(datetime.timezone.utc).isoformat())
 print(label,cl,'exit',proc.returncode,flush=True)
 xml=R/module.strip(':').replace(':','/')/'build/test-results/testDebugUnitTest'/('TEST-'+cl+'.xml')
 if not xml.exists():write(label+'-outcomes.json',json.dumps({'executed':False,'reason':'No XML','exit':proc.returncode},indent=2));sys.exit(1)
 raw=xml.read_bytes();e=ET.fromstring(raw);timestamp=datetime.datetime.fromisoformat(e.attrib['timestamp'].replace('Z','+00:00'))
 fresh=timestamp>start
 write(label+'-outcomes.json',json.dumps({'suite':e.attrib,'expectedCases':count,'suiteTimestampStrictlyAfterStart':fresh,'xmlPath':xml.relative_to(R).as_posix(),'xmlSha256':hashlib.sha256(raw).hexdigest().upper(),'exit':proc.returncode,'cases':[{'name':c.attrib['name'],'outcome':'FAIL' if c.find('failure') is not None or c.find('error') is not None else 'PASS'} for c in e.findall('testcase')]},indent=2))
 if fresh:
  (P/(label+'.xml')).write_bytes(raw)
  for n in ['system-out','system-err']:write(label+'-'+n+'-derived.txt',e.findtext(n,''))
 if not fresh or int(e.attrib['tests'])!=count or proc.returncode!=0:
  print(proc.stdout[-10000:]+proc.stderr[-1000:],flush=True);sys.exit(1)