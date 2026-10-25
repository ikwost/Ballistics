from pathlib import Path
import hashlib,json,difflib,zipfile
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    if (ref/n).exists():
        assert (ref/n).read_bytes()==b,n
        return
    with (ref/n).open('xb') as f:f.write(b)
jar=Path('C:/Users/ikwos/.gradle/caches/modules-2/files-2.1/androidx.compose.material/material-icons-extended-android/1.7.8/fd5e20a9a49831a8c9ce04b7012d1ea5ff755a7c/material-icons-extended-android-1.7.8-sources.jar')
assert sha(jar.read_bytes())=='77B7E782A519A3E074FC91E09D59334AC1B815EDD87D2E89C0C9CA7C95678E93'
with zipfile.ZipFile(jar) as z:
    auto=z.read('commonMain/androidx/compose/material/icons/automirrored/filled/RotateRight.kt')
    fixed=z.read('commonMain/androidx/compose/material/icons/filled/RotateRight.kt')
create('t17-cached-auto-rotate-right.kt.txt',auto);create('t17-cached-fixed-rotate-right.kt.txt',fixed)
span=lambda b:b[b.index(b'            materialPath {'):b.index(b'        return _rotateRight!!')]
assert span(auto)==span(fixed)
core=Path('C:/Users/ikwos/.gradle/caches/modules-2/files-2.1/androidx.compose.material/material-icons-core-android/1.7.8/1a531b2b075ae0d42a724108153e0021ebd69f52/material-icons-core-android-1.7.8-sources.jar')
with zipfile.ZipFile(core) as z:icons=z.read('commonMain/androidx/compose/material/icons/Icons.kt')
create('t17-cached-icons-builder.kt.txt',icons)
primary=dict(cached_not_new_download=True,extended_jar=str(jar),extended_sha=sha(jar.read_bytes()),core_jar=str(core),core_sha=sha(core.read_bytes()),material_path_bytes_exact=True,
 auto_flag='autoMirror=true',fixed_flag='omitted; materialIcon default false forwarded to ImageVector.Builder',
 official_api='https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/vector/ImageVector',accessed='2026-10-10')
create('t17-cached-icon-primary-proof.json',(json.dumps(primary,indent=2)+'\n').encode('utf-8'))
test='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
old=(ref/'t17-native-capture2-pretest.kt.txt').read_bytes();new=(root/test).read_bytes()
create('t17-native-capture3-pretest.kt.txt',new)
create('t17-native-capture3-test.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True),fromfile='capture2 fixture',tofile='source-token capture3 fixture')).encode('utf-8'))
create('t17-native-capture3.init.gradle',(ref/'t17-native-red.init.gradle').read_bytes().replace(b't17-native-red',b't17-native-capture3'))
policy=dict(status='Third/final bounded render-oracle hypothesis frozen BEFORE execution; old tagged application glyphs unchanged',
 density='xhdpi: Compose density2 and actual capture dimensions asserted',dp_glyphs_unchanged=True,
 capture_pixels=dict(full18dp=36,badge11dp=22,compact12dp=24,sidebar48dp=96),
 backgrounds=dict(full='source Surface(surfaceContainerHigh,tonalElevation2dp) then centered28dp Box Red.alpha.18',badge='same elevated outer Surface then Surface(surfaceContainerHighest.alpha.5)',compact='Surface(surfaceContainerHigh,0dp) then Surface(secondary.alpha.12)',sidebar='48/24dp black unchanged'),
 oracle='Fixed Filled forcedLTR; CW direct, CCW explicit horizontal mirror; widths measured from actual captures; expected asymmetric glyph versus its mirror must differ by >2 pixels BEFORE product comparisons',
 mask='unchanged red>.65/green<.25/blue<.25; minimum8 pixels; maximum2 mismatches',
 chronology='First mdpi12/7 then capture-before-click mdpi12/7 have fixture limitations. Compact reference6 belowmin8, spin mirror difference2 false-negative; full source background differs from prior black reference. No seven-defect baseline claim.',
 stop='If third oracle fails independent controls, stop this hypothesis; no fourth attempt and no source glyph repair',
 callbacks='Actual full confirms; sidebar invokes existing public rotate with positive100x100. All numerical literals/expectations unchanged.',primary=primary)
create('t17-native-capture3-predeclared-policy.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
names=['t17-capture-diagnostic-review-packet.json','t17-native-capture3-pretest.kt.txt','t17-native-capture3-test.diff','t17-native-capture3.init.gradle','t17-native-capture3-predeclared-policy.json','t17-cached-auto-rotate-right.kt.txt','t17-cached-fixed-rotate-right.kt.txt','t17-cached-icons-builder.kt.txt','t17-cached-icon-primary-proof.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=test,sha256=sha(new)))
create('t17-native-capture3-pretest-review-packet.json',(json.dumps(dict(status='Pretest3 frozen; high review pending before execution',policy=policy,pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-native-capture3-pretest-review-packet.json').read_bytes()),len(pins))
