from pathlib import Path
import hashlib,json
r=Path('docs/audits/math/reference');sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def new(p,s):
    with p.open('xb') as f:f.write(s.encode('utf-8'))
b=(r/'w20-before-turret.kt.snapshot').read_bytes();s=(r/'w20-proposed-turret.kt.snapshot').read_bytes().decode();nl='\r\n'
before=b.decode();a=before.index('    val clicksPerRev');z=before.index('    // Windage metrics',a)
s=s.replace('    // Windage metrics',before[a:z]+'    // Windage metrics',1).replace(nl+nl+nl+'    val clicksPerRev',nl+nl+'    val clicksPerRev',1)
s=s.replace('revLabel = "",','revLabel = if (elevRevs > 0) "REV $elevRevs + $elevRemainder clk" else "REV 0 ($elevRemainder clk)",',1)
s=s.replace('                val outlineColor','                val primaryColor = MaterialTheme.colorScheme.primary'+nl+'                val outlineColor',1)
a=before.index('                        // Progress arc');z=before.index('                    }',a)
pos=s.index(nl+'                    }'+nl+nl+'                    Column')+len(nl)
s=s[:pos]+before[a:z]+s[pos:]
a=s.index('            if (revLabel.isNotEmpty())');z=s.index(nl+'            }',a)+len(nl+'            }')
x=before.index('            Text('+nl+'                text = revLabel');y=before.index(nl+'            )',x)+len(nl+'            )')
s=s[:a]+before[x:y]+s[z:]
assert s.encode()==b,'exact inverse'
new(r/'w20-production-inverse-proof-v2.json',json.dumps({'before':sha(b),'proposed':sha((r/'w20-proposed-turret.kt.snapshot').read_bytes()),'inverse_exact':True,'first_preparation':'Inverse assertion failed before execution/application; wrong loop insertion anchor; prior artifacts retained'},indent=2)+'\n')
for phase in ['red','green','compat']:
    template=(r/'w13-native-red.init.gradle').read_text(encoding='utf-8').replace('w13-native-red','w20-native-'+phase)
    new(r/('w20-native-'+phase+'.init.gradle'),template)
