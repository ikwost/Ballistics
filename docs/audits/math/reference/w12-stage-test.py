from pathlib import Path
import sys
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
stage,kind=sys.argv[1:3]
template='w11-viewmodel-final-compat' if kind=='vm' else 'w11-display-final-green'
b=(ref/(template+'.init.gradle')).read_text(encoding='utf-8').split('// Explicit HIGH-approved exclusion:')[0].replace(template,stage)
with(ref/(stage+'.init.gradle')).open('x',encoding='utf-8',newline='\n') as f:f.write(b)
print(stage)
