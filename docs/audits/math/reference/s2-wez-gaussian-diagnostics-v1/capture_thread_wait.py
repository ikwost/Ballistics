"""Explicit root-authorized local JDK thread diagnostic, no test/build restart."""
import argparse
from datetime import datetime,timezone
import json
from pathlib import Path
import subprocess

HERE=Path(__file__).resolve().parent

def new(name,value):
    raw=value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode()
    with (HERE/name).open('xb') as f:f.write(raw)

def main():
    p=argparse.ArgumentParser();p.add_argument('--pid',choices=['15180','33300']);p.add_argument('--label');a=p.parse_args()
    if not a.pid:p.print_help();return
    assert a.label and a.label.replace('-','').isalnum()
    for suffix in ('-stdout.txt','-stderr.txt','-execution.json'):
        assert not(HERE/(a.label+suffix)).exists(),'Refuse overwrite'
    executable=Path('C:/Users/ikwos/.gradle/jdks/eclipse_adoptium-21-amd64-windows.2/bin/jcmd.exe')
    command=[str(executable),a.pid,'Thread.print']
    started=datetime.now(timezone.utc).isoformat()
    if executable.is_file():
        try:
            result=subprocess.run(command,stdout=subprocess.PIPE,stderr=subprocess.PIPE,check=False)
            stdout,stderr,exit_code=result.stdout,result.stderr,result.returncode
        except OSError as error:
            stdout,stderr,exit_code=b'',str(error).encode(),None
    else:stdout,stderr,exit_code=b'',b'Observed JDK sibling jcmd.exe unavailable',None
    new(a.label+'-stdout.txt',stdout);new(a.label+'-stderr.txt',stderr)
    lines=stdout.decode('utf-8',errors='replace').splitlines()
    groups=[]
    for line in lines:
        if line.startswith('"'):groups.append([line])
        elif groups:groups[-1].append(line)
    summaries=[]
    for group in groups:
        if any(name in group[0].lower() for name in ('main','worker','daemon','http','test','connection')):
            selected=[line.strip() for line in group[1:] if 'java.lang.Thread.State:' in line or line.lstrip().startswith('at ') or 'locked' in line]
            summaries.append({'thread':group[0],'state_and_top_frames':selected[:10]})
    outcome={'command_argv':command,'started_utc':started,'ended_utc':datetime.now(timezone.utc).isoformat(),'exit_code':exit_code,
        'stdout':a.label+'-stdout.txt','stderr':a.label+'-stderr.txt','selected_thread_summaries':summaries,
        'scope':'Local root-observed test/build Java PID only; complete thread snapshot retained, selected tops printed; no kill/restart/network/test/native rerun'}
    new(a.label+'-execution.json',outcome)
    def priority(row):
        header=row['thread'].lower()
        return (0 if 'daemon worker' in header else 1 if 'execution worker' in header else 2 if header.startswith('"main"') else 3,header)
    bounded=sorted(summaries,key=priority)[:8]
    print(json.dumps({key:value for key,value in outcome.items() if key!='selected_thread_summaries'}))
    print(json.dumps({'bounded_thread_tops':bounded,'full_snapshot_and_all_selected_summaries_retained':True}))
    raise SystemExit(exit_code if exit_code is not None else 1)

if __name__=='__main__':main()
