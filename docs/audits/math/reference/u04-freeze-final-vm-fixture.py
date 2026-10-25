from pathlib import Path
import json,hashlib
root=Path.cwd();ref=root/'docs/audits/math/reference'
path=root/'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt'
before=(ref/'u04-unit-error-fixture-AddEditProfileViewModelTest.kt.snapshot').read_bytes();after=path.read_bytes()
old=b'assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_velocity, original.velocityErrorResId)'
new=b'assertEquals(if (mps) com.eli.ballisticspec.core.common.R.string.err_invalid_velocity_mps else com.eli.ballisticspec.core.common.R.string.err_invalid_velocity, original.velocityErrorResId)'
assert before.replace(old,new)==after
with (ref/'u04-final-vm-fixture.kt.snapshot').open('xb') as stream:stream.write(after)
stage='u04-vm-final-red'
with (ref/(stage+'.init.gradle')).open('xb') as stream:stream.write((ref/'w07-moments-green.init.gradle').read_bytes().replace(b'w07-moments-green',stage.encode()))
with (ref/'u04-vm-unit-error-correction.json').open('x',encoding='utf-8',newline='\n') as stream:
    json.dump({'only_delta':'Initial expected existing validation resource conditional on source unit. Behavior assertions unchanged.','before_sha256':hashlib.sha256(before).hexdigest().upper(),'after_sha256':hashlib.sha256(after).hexdigest().upper(),'prior77_16':'Eight FPS genuine runtime/assertion failures; eight mps first assertion fixture error. New actual baseline required; no production change.'},stream,indent=2);stream.write('\n')
print('Unit-specific expected resource correction frozen before fresh baseline.')
