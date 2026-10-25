from pathlib import Path
import hashlib,json,zipfile,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
paths=[
'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoder.kt',
'core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt',
'feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoderTest.kt',
'core/data/src/test/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtilTest.kt',
'app/src/androidTest/java/com/eli/ballisticspec/ui/target/PerspectiveWarpDeviceTest.kt']
sources=[]
for path in paths:
    b=(root/path).read_bytes();leaf='t13-before-'+Path(path).name+'.snapshot';create(leaf,b)
    sources.append(dict(path=path,sha256=sha(b),snapshot=leaf,test_methods=b.count(b'@Test') if '/test/' in path or '/androidTest/' in path else None))
jar=next((Path('C:/Users/ikwos/.gradle/caches/modules-2/files-2.1/androidx.exifinterface/exifinterface/1.4.2')).rglob('*-sources.jar'))
with zipfile.ZipFile(jar) as z:
    member=next(n for n in z.namelist() if n.endswith('/ExifInterface.java'));data=z.read(member)
create('t13-cached-ExifInterface.java.snapshot',data)
cached=[dict(path=str(jar),sha256=sha(jar.read_bytes()),member=member,member_sha256=sha(data),purpose='Configured1.4.2 primary source; no new artifact download')]
runtime=Path('C:/Users/ikwos/.m2/repository/org/robolectric/android-all-instrumented')
sdk_cache=[str(p.relative_to(runtime)) for p in runtime.rglob('*.jar')]
cases=[dict(orientation=n,manual_cw_degrees=0,width=w,height=h,quadrant_order=q) for n,w,h,q in [
(1,400,300,['R','G','Y','B']),(2,400,300,['G','R','B','Y']),(3,400,300,['B','Y','G','R']),(4,400,300,['Y','B','R','G']),
(5,300,400,['R','Y','G','B']),(6,300,400,['Y','R','B','G']),(7,300,400,['B','G','Y','R']),(8,300,400,['G','B','R','Y'])]]
cases.extend([dict(orientation=1,manual_cw_degrees=90,width=300,height=400,quadrant_order=['Y','R','B','G']),dict(orientation=2,manual_cw_degrees=90,width=300,height=400,quadrant_order=['B','G','Y','R'])])
primary=[dict(url='https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface',accessed='2026-10-10',claim='Orientation5 is main-diagonal reflection;7 anti-diagonal. getRotationDegrees assumes horizontal flip before clockwise rotation. Official API plus cached1.4.2 source support semantics.'),dict(url='https://developer.android.com/reference/android/graphics/Matrix',accessed='2026-10-10',claim='postRotate left-multiplies existing matrix by rotation; postScale left-multiplies by scale.'),dict(url='https://robolectric.org/compatibility_table/',accessed='2026-10-10',claim='Official runtime compatibility reference; actualSDK27 native execution still NOT_RUN.'),dict(url='https://robolectric.org/javadoc/4.17/org/robolectric/annotation/GraphicsMode.html',accessed='2026-10-10',claim='Configured4.17 native annotation; no claim a codec or SDK executes until actual test results.')]
policy=dict(status='T13 read-only planning/reference freeze; HIGH planning required before fixtures/tests/repair',sources=sources,cached_primary=cached,primary_sources=primary,
 actual_source_finding='Display legacy/fallback and warp BitmapFactory branches both map onlyEXIF3/6/8 to rotation; reflections2/4/5/7 fall through0. Source finding, not actual numerical/pixel RED yet.',
 fixture='Encoded400x300 JPEG100 asymmetric redTL/greenTR/yellowBL/blueBR; save EXIF tag with configured1.4.2, read tag back before decode. NativeSDK27 actual public decoder plus actual public warp, separate named classes10 methods each. Warp full oriented canvas quad, magicColorfalse; output JPEG85 alreadyexisting. Literal dimension+quadrant centers25%/75%, channel abs tolerance40 predeclared beforeoutputs.',cases=cases,
 supported_attempt='Existing minSDK26 and Robolectric4.17 configured. SDK27 runtime not currentlycached in inspected .m2; standard named invocation may resolve configuredSDK runtime. No app dependency/build edit/install. If runtime/native codec unavailable, record NOT_RUN and freeze before considering separately reviewed source-equivalent fallback seam; never claimSDK27 fromSDK34.',sdk_cache_inventory=sdk_cache,
 scope='Only confirmed legacy/fallback EXIF reflection normalization in BOTH active paths after actualRED/HIGH. Preserve modern ImageDecoder path/downsampling2048/manualrotationafterEXIF/ownership/recycle/warp output100..2048/cancellation/publicsignatures. No extraction or production edits now.',
 device='No emulator/device; actualAPI26-27 physical codec parity deferredTODO after remainingwork, reasondesktopSDK/native cannot certify hardwarecodec/contentprovider/camera behavior.')
create('t13-predeclared-planning.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
status=subprocess.run(['git','status','--porcelain=v1','-z','--untracked-files=all'],cwd=root,capture_output=True);assert status.returncode==0
create('t13-before-worktree-status.raw',status.stdout)
diff=subprocess.run(['git','diff','--',*paths],cwd=root,capture_output=True);assert diff.returncode==0
create('t13-before-owned-source-diff.txt',diff.stdout)
protected=[]
for name in ['t05-final-source-review-packet.json','t05-documentation-review-packet.json','t17-final-source-review-packet.json']:
    packet=json.loads((ref/name).read_bytes())
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha((ref/name).read_bytes()),pins_checked=len(packet['pinned_files']),mismatches=0))
names=[s['snapshot'] for s in sources]+['t13-cached-ExifInterface.java.snapshot','t13-predeclared-planning.json','t13-before-worktree-status.raw','t13-before-owned-source-diff.txt','t13-freeze-planning.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.extend(dict(path=s['path'],sha256=s['sha256']) for s in sources)
create('t13-planning-review-packet.json',(json.dumps(dict(status='HIGH planning review pending; execution/extraction/repair NOT_RUN',protected=protected,pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t13-planning-review-packet.json').read_bytes()),len(pins),sources)
