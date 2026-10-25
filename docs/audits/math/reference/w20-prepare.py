from pathlib import Path
import subprocess, hashlib, json, difflib
r=Path('docs/audits/math/reference'); sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def new(p,b):
    p=Path(p); p.parent.mkdir(parents=True,exist_ok=True)
    with p.open('xb') as f:f.write(b if isinstance(b,bytes) else b.encode('utf-8'))
docs=['docs/audits/math/report.md','docs/audits/math/inventory.md','docs/audits/math/evidence.md','docs/audit-remediation.md','docs/architecture/implementation-status.md','docs/features/sniper-mode.md']
src=Path('feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt')
history=[{'path':str(p).replace('\\','/'),'sha256':sha(p.read_bytes())} for p in r.rglob('*') if p.is_file()]
tracked=subprocess.check_output(['git','ls-files','-z']).decode().split('\0')
untracked=subprocess.check_output(['git','ls-files','--others','--exclude-standard','-z']).decode().split('\0')
pins=[{'path':p,'sha256':sha(Path(p).read_bytes())} for p in sorted(set(tracked+untracked)) if p and Path(p).is_file() and not p.startswith('docs/audits/math/reference/')]
new(r/'w20-baseline-pins.json',json.dumps({'files':pins,'history':history,'docs':docs},indent=2)+'\n')
new(r/'w20-baseline-status.txt',subprocess.check_output(['git','status','--short']))
new(r/'w20-baseline.diff',subprocess.check_output(['git','diff','--binary']))
for d in docs:new(r/('w20-before-'+Path(d).name+'.snapshot'),Path(d).read_bytes())
b=src.read_bytes();new(r/'w20-before-turret.kt.snapshot',b)
s=b.decode(); nl='\r\n' if '\r\n' in s else '\n'
remove='    val clicksPerRev = if (isMil) 100 else 60 // 10 MIL/rev (0.1 MIL clicks) or 15 MOA/rev (1/4 MOA clicks)\n    val elevRevs = abs(elevClicks) / clicksPerRev\n    val elevRemainder = abs(elevClicks) % clicksPerRev\n'.replace('\n',nl)
assert s.count(remove)==1;s=s.replace(remove,'')
old='revLabel = if (elevRevs > 0) "REV $elevRevs + $elevRemainder clk" else "REV 0 ($elevRemainder clk)",'
assert s.count(old)==1;s=s.replace(old,'revLabel = "",')
old='                val primaryColor = MaterialTheme.colorScheme.primary'+nl
assert s.count(old)==1;s=s.replace(old,'')
a=s.index('                        // Progress arc indicating fraction of revolution'); z=s.index('                    }',a)
arc=s[a:z];s=s[:a]+s[z:]
old='            Text(\n                text = revLabel,\n                style = MaterialTheme.typography.labelSmall.withTabularDigits(),\n                fontWeight = FontWeight.SemiBold,\n                color = MaterialTheme.colorScheme.onSurfaceVariant\n            )'.replace('\n',nl)
assert s.count(old)==1
newspan=('            if (revLabel.isNotEmpty()) {\n'+''.join('    '+line+'\n' for line in old.replace(nl,'\n').splitlines())+'            }').replace('\n',nl)
s=s.replace(old,newspan)
new(r/'w20-proposed-turret.kt.snapshot',s)
new(r/'w20-production-only.diff',''.join(difflib.unified_diff(b.decode().splitlines(True),s.splitlines(True),fromfile=str(src),tofile=str(src))))
# Mechanical inverse is frozen separately and proves preservation of every other source byte.
t=s.replace('revLabel = "",',old if False else 'revLabel = if (elevRevs > 0) "REV $elevRevs + $elevRemainder clk" else "REV 0 ($elevRemainder clk)",',1)
t=t.replace('    // Windage metrics',remove+nl+'    // Windage metrics',1).replace(nl+nl+nl+'    // Windage metrics',nl+nl+'    // Windage metrics',1)
t=t.replace('                val outlineColor = MaterialTheme.colorScheme.outlineVariant','                val primaryColor = MaterialTheme.colorScheme.primary'+nl+'                val outlineColor = MaterialTheme.colorScheme.outlineVariant',1)
anchor='                        // 12 Knurled Gripping Grooves'; end=t.index('                    }',t.index(anchor))
t=t[:end]+arc+t[end:];t=t.replace(newspan,old,1)
assert t.encode()==b,'inverse must exactly restore baseline'
new(r/'w20-production-inverse-proof.json',json.dumps({'before':sha(b),'proposed':sha(s.encode()),'inverse_exact':True},indent=2)+'\n')
for phase in ['red','green','compat']:
    template=(r/'w13-native-red.init.gradle').read_text(encoding='utf-8').replace('w13-native-red','w20-native-'+phase)
    new(r/('w20-native-'+phase+'.init.gradle'),template)
