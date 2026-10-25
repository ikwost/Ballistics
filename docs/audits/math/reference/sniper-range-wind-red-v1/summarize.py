from pathlib import Path
import json, hashlib, xml.etree.ElementTree as ET
packet=Path(__file__).parent
out=[]
for capture in sorted(packet.glob('*-exit.json')):
    run=json.loads(capture.read_text(encoding='utf-8'))
    if 'class' not in run: continue
    cases=[]
    for row in run['xml']:
        if not row['fresh']: continue
        tree=ET.parse(packet/row['archive'])
        for c in tree.getroot().findall('testcase'):
            failure=c.find('failure'); error=c.find('error'); problem=failure if failure is not None else error
            cases.append({'name':c.attrib['name'],'outcome':'FAIL' if problem is not None else 'PASS',
                'first_failure_type':problem.attrib.get('type') if problem is not None else None,
                'first_failure_message':problem.attrib.get('message') if problem is not None else None,
                'failure_trace':problem.text if problem is not None else None})
    out.append({'attempt':capture.name.removesuffix('-exit.json'),**run,'case_outcomes':cases})
(packet/'case-outcomes.json').write_text(json.dumps(out,indent=2)+'\n',encoding='utf-8')
for r in out:
    print(r['attempt'],r['nativeExit'],'tests',len(r['case_outcomes']),'failures',sum(c['outcome']=='FAIL' for c in r['case_outcomes']))
