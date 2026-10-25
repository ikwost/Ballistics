from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
records=[]
for path,oldmarker,newmarker,endmarker in [
('feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoder.kt',b'            val baseDegrees = when (exifOrientation)',b'            val flipHorizontally = exifOrientation',b'                val rotatedBitmap = Bitmap.createBitmap('),
('core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt',b'                    val exifRotation = when (orientation)',b'                    val flipHorizontally = orientation',b'                        val currentSource = requireNotNull(sourceBitmap)')]:
    leaf=Path(path).name;old=(ref/('t13-before-'+leaf+'.snapshot')).read_bytes();new=(root/path).read_bytes()
    a=old.index(oldmarker);b=old.index(endmarker,a);c=new.index(newmarker);d=new.index(endmarker,c)
    if old[:a]==new[:c] and old[b:]==new[d:]+b'\n':
        # apply_patch removed one pre-existing final LF; repair only that owned mechanical loss.
        create('t13-owned-eof-recovery.json',(json.dumps(dict(path=path,before_recovery_sha=sha(new),reason='One final LF removed by owned patch; no tests executed on these bytes',old_suffix_sha=sha(old[b:]),suffix_plus_LF_exact=True))+'\n').encode('utf-8'))
        new+=b'\n';(root/path).write_bytes(new)
    assert old[:a]==new[:c] and old[b:]==new[d:] and new[:c]+old[a:b]+new[d:]==old
    create('t13-repaired-'+leaf+'.snapshot',new)
    create('t13-owned-'+leaf+'.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True))).encode('utf-8'))
    records.append(dict(path=path,before_sha=sha(old),after_sha=sha(new),prefix_bytes=a,suffix_bytes=len(old)-b,inverse_whole_file_exact=True,span='Only BitmapFactory reflection/rotation matrix assembly'))
for p in json.loads((ref/'t13-pretest-policy.json').read_bytes())['tests']:assert sha((root/p['path']).read_bytes())==p['sha256']
create('t13-owned-repair-proof.json',(json.dumps(dict(source_changes=records,fixtures_unchanged=True,modern_decoder_prefix_exact=True,ownership_sampling_warp_geometry_suffix_exact=True),indent=2)+'\n').encode('utf-8'))
print(records)
