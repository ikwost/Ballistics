from pathlib import Path
import subprocess,json,datetime
R=Path.cwd();H=R/'docs/audits/math/reference';P='b10-horizon-support-'
start=datetime.datetime.now(datetime.timezone.utc).isoformat()
with (H/(P+'reference-stdout-v1.txt')).open('xb') as out, (H/(P+'reference-stderr-v1.txt')).open('xb') as err:
    result=subprocess.run([str(R/'.venv-math/Scripts/python.exe'),'-B',str(H/(P+'reference-v1.py'))],stdout=out,stderr=err)
with (H/(P+'reference-native-exit-v1.json')).open('x',encoding='utf-8') as f:
    json.dump({'native_exit':result.returncode,'started':start,'completed':datetime.datetime.now(datetime.timezone.utc).isoformat(),'stdout':'COMPLETE REDIRECTED native stdout bytes','stderr':'COMPLETE REDIRECTED native stderr bytes'},f,indent=2);f.write('\n')
print('reference native exit',result.returncode)
raise SystemExit(result.returncode)
