"""Sequential nondevice gates with closed raw streams in SYSTEMTEMP."""
from pathlib import Path
import datetime,hashlib,json,os,subprocess,sys,tempfile,zipfile
ROOT=Path(__file__).resolve().parents[5];HERE=Path(__file__).resolve().parent
def pin(p):
 raw=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def dump(p,obj):p.write_bytes((json.dumps(obj,indent=2,sort_keys=True)+'\n').encode('utf-8'))
def run(name,command):
 if (HERE/(name+'-exit.json')).exists():raise RuntimeError('Capture already exists')
 streams=[]
 with tempfile.TemporaryDirectory(prefix='ballistic-final-v2-') as tmp:
  out=Path(tmp)/'stdout.raw';err=Path(tmp)/'stderr.raw';start=datetime.datetime.now(datetime.timezone.utc).isoformat()
  with out.open('xb') as stdout,err.open('xb') as stderr:
   result=subprocess.run(command,cwd=ROOT,stdout=stdout,stderr=stderr)
  with zipfile.ZipFile(HERE/(name+'-raw.zip'),'x',zipfile.ZIP_DEFLATED) as archive:
   for p in (out,err):
    raw=p.read_bytes();archive.writestr(p.name,raw)
    encoding='utf-16' if raw.startswith((b'\xff\xfe',b'\xfe\xff')) else 'utf-8'
    try:text=raw.decode(encoding,errors='strict');qualification='Strict decoded view; not raw-byte identity.'
    except UnicodeError:text=raw.decode('cp1252',errors='strict');encoding='cp1252';qualification='Strict Windows codepage view; raw bytes independently retained.'
    view=HERE/(name+'-'+p.stem+'-view.txt');view.write_bytes(text.encode('utf-8'))
    streams.append({'entry':p.name,'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest(),'encoding':encoding,'view':pin(view),'qualification':qualification})
  record={'command':command,'started_at':start,'ended_at':datetime.datetime.now(datetime.timezone.utc).isoformat(),'native_exit':result.returncode,'status':'PASS' if result.returncode==0 else 'FAIL','streams':streams,'archive':pin(HERE/(name+'-raw.zip')),'qualification':'Closed subprocess streams retained after exit; no native app execution. SYSTEMTEMP files removed only after archival.'}
 dump(HERE/(name+'-exit.json'),record);return record
if __name__=='__main__':
 python=str(ROOT/'.venv-docs/Scripts/python.exe');ps=os.path.join(os.environ['SystemRoot'],'System32/WindowsPowerShell/v1.0/powershell.exe')
 commands={'source-regression':[python,'-B','scripts/agent/test_math_source_scan.py'],'matrix-regression':[python,'-B','scripts/agent/test_math_case_matrix.py'],'matrix-check':[python,'-B','scripts/agent/math_case_matrix.py','--check'],'docs':[ps,'-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/verify_docs.ps1'],'okf':[ps,'-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/verify_okf.ps1'],'helpers':[ps,'-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/test_agent_tools.ps1']}
 name=sys.argv[1];label=sys.argv[2] if len(sys.argv)>2 else name
 record=run(label,commands[name]);print(label,record['status'],record['native_exit']);raise SystemExit(record['native_exit'])
