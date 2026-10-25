from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
proof=json.loads((ref/'t17-tag-seam-review-packet.json').read_bytes())['proof']
changes=[]
for item in proof:
    path=root/item['path'];old=path.read_bytes();assert sha(old)==item['tagged_sha']
    glyphs=['RotateRight'] if '/canvas/' in item['path'] else ['ArrowBack','ArrowForward']
    if 'TurretDialTile' in item['path']:glyphs+=['RotateRight']
    new=old
    for glyph in glyphs:
        assert b'icons.automirrored.filled.'+glyph.encode() in new
        new=new.replace(b'icons.automirrored.filled.'+glyph.encode(),b'icons.filled.'+glyph.encode())
        new=new.replace(b'Icons.AutoMirrored.Filled.'+glyph.encode(),b'Icons.Filled.'+glyph.encode())
    inverse=new
    for glyph in glyphs:
        inverse=inverse.replace(b'icons.filled.'+glyph.encode(),b'icons.automirrored.filled.'+glyph.encode())
        inverse=inverse.replace(b'Icons.Filled.'+glyph.encode(),b'Icons.AutoMirrored.Filled.'+glyph.encode())
    assert inverse==old
    path.write_bytes(new)
    leaf=item['snapshot'].replace('-tagged','-repaired')
    create(leaf,new)
    create(leaf+'.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True),fromfile=item['path']+' tagged',tofile=item['path']+' repaired')).encode('utf-8'))
    changes.append(dict(path=item['path'],before_sha=sha(old),after_sha=sha(new),physical_glyphs=glyphs,inverse_exact=True,snapshot=leaf,diff=leaf+'.diff'))
test=root/'app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
old=test.read_bytes();assert old==(ref/'t17-native-capture3-pretest.kt.txt').read_bytes()
assert old.count(b't17-native-capture3-')==1
new=old.replace(b't17-native-capture3-',b't17-native-green-')
assert new.replace(b't17-native-green-',b't17-native-capture3-')==old
test.write_bytes(new)
create('t17-native-green-fixture.kt.txt',new)
create('t17-native-green-fixture-prefix.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True),fromfile='RED fixture',tofile='GREEN outputprefix only')).encode('utf-8'))
create('t17-native-green.init.gradle',(ref/'t17-native-capture3.init.gradle').read_bytes().replace(b't17-native-capture3',b't17-native-green'))
domain=(ref/'w07-moments-green.init.gradle').read_bytes()
for stage in ['rotate-compat','transform-compat']:
    create(f't17-{stage}.init.gradle',domain.replace(b'w07-moments-green',f't17-{stage}'.encode()))
create('t17-owned-repair-proof.json',(json.dumps(dict(source_changes=changes,fixture_prefix_only=True,fixture_before_sha=sha(old),fixture_after_sha=sha(new),policy='HIGH F194 glyph/import substitutions only; all other bytes preserved, including CCW scaleX, AutoMirroredUndo and user changes. No callbacks/math/layout alteration.'),indent=2)+'\n').encode('utf-8'))
print(json.dumps(changes))
