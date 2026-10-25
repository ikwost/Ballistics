from pathlib import Path
import hashlib,json,difflib,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
test='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
old=(ref/'t17-native-pretest.kt.txt').read_bytes();current=(root/test).read_bytes()
create('t17-native-capture2-pretest.kt.txt',current)
create('t17-native-capture2-test.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),current.decode('utf-8').splitlines(True),fromfile='initial fixture',tofile='capture-before-click fixture')).encode('utf-8'))
create('t17-native-capture2.init.gradle',(ref/'t17-native-red.init.gradle').read_bytes().replace(b't17-native-red',b't17-native-capture2'))
x=ET.fromstring((ref/'t17-native-red.xml').read_bytes())
results=[dict(name=t.attrib['name'],first_failure=t.find('failure').attrib.get('message') if t.find('failure') is not None else None) for t in x.findall('testcase')]
policy=json.loads((ref/'t17-predeclared-native-policy.json').read_bytes())
policy.update(chronology='High fixture advice arrived after original invocation launch. Original first 12/7 result preserved, not seven certified application defects. Refinements applied after first execution, before corrected execution.',
 fixture_refinements=['Capture actual glyph before bounce/ripple click, then assert callback before comparing saved mask','Undo RTL must equal horizontal mirror of actual LTR under unchanged tolerance','CREATE_NEW actual/reference PNG capture before masks/assertions; count/dimensions diagnostic only'],
 first_result=dict(tests=x.attrib['tests'],failures=x.attrib['failures'],errors=x.attrib['errors'],timestamp=x.attrib['timestamp'],cases=results),
 mask_unchanged=True, callbacks_and_literals_unchanged=True)
create('t17-native-capture2-predeclared-policy.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
names=['t17-native-pretest-review-packet.json','t17-native-pretest.kt.txt','t17-native-red.xml','t17-native-red-helper-output.txt','t17-native-red-exit.json','t17-native-capture2-pretest.kt.txt','t17-native-capture2-test.diff','t17-native-capture2.init.gradle','t17-native-capture2-predeclared-policy.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=test,sha256=sha(current)))
create('t17-native-capture2-pretest-review-packet.json',(json.dumps(dict(status='Corrected capture protocol frozen before second invocation; production tagged source unchanged',pins=pins,policy=policy),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-native-capture2-pretest-review-packet.json').read_bytes()))
