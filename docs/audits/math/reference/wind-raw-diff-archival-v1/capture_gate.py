import pathlib,json,subprocess,tempfile,hashlib,datetime,sys
r=pathlib.Path.cwd();p=r/'docs/audits/math/reference/wind-raw-diff-archival-v1'
name=sys.argv[1];script=sys.argv[2]
def source_pin(path):
 b=(r/path).read_bytes();return dict(path=path,bytes=len(b),sha256=hashlib.sha256(b).hexdigest().upper())
revision=None
if name.endswith('-final'):
 expected=json.loads((p/'publication-observations.json').read_bytes())['authored_sources']
 revision=[source_pin(x['path']) for x in expected]
 assert revision==expected, 'Final source revision changed before gate'

with tempfile.TemporaryDirectory(prefix='ballisticspec_wind_gate_') as d:
 out=pathlib.Path(d)/'stdout';err=pathlib.Path(d)/'stderr'
 start=datetime.datetime.now(datetime.timezone.utc).isoformat()
 cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-File',str(r/script)]
 with out.open('wb') as o,err.open('wb') as e: result=subprocess.run(cmd,stdout=o,stderr=e,cwd=r)
 def capture(src,suffix):
  b=src.read_bytes();f=p/(name+suffix);f.write_bytes(b);return dict(path=f.relative_to(r).as_posix(),bytes=len(b),sha256=hashlib.sha256(b).hexdigest().upper())
 row=dict(name=name,command=cmd,started_utc=start,finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),exit=result.returncode,outcome='PASS' if result.returncode==0 else 'FAIL',stdout=capture(out,'.stdout.txt'),stderr=capture(err,'.stderr.txt'))
 if revision is not None:
  row['source_revision']=revision
  row['source_unchanged_after']=[source_pin(x['path']) for x in revision]==revision
  assert row['source_unchanged_after'], 'Source changed during final gate'
 f=p/'gate-outcomes.json';rows=json.loads(f.read_bytes()) if f.exists() else [];rows.append(row);f.write_text(json.dumps(rows,indent=2)+'\n',encoding='utf-8');print(json.dumps(row))
