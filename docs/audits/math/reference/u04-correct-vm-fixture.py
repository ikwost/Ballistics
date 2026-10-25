from pathlib import Path
import json,hashlib
root=Path.cwd();ref=root/'docs/audits/math/reference'
path=root/'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt'
failed=path.read_bytes()
with (ref/'u04-compile-failed-AddEditProfileViewModelTest.kt.snapshot').open('xb') as stream:stream.write(failed)
old=(ref/'u04-before-AddEditProfileViewModelTest.kt.snapshot').read_bytes()
addition='''
    private fun initVelocityBoundary(raw: String, mps: Boolean) {
        val p = latitudeProfile().copy(velocityFps = raw,
            unitSymbol = if (mps) "CENTIMETERS" else "INCHES",
            distanceUnitName = if (mps) com.eli.ballisticspec.core.model.DistanceUnit.METERS.name else com.eli.ballisticspec.core.model.DistanceUnit.YARDS.name,
            velocityUnitName = if (mps) com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name else com.eli.ballisticspec.core.model.VelocityUnit.FEET_PER_SECOND.name)
        repository.addSync(p)
        viewModel.onAction(AddEditProfileUiAction.InitWithProfile(p.id))
        testDispatcher.scheduler.advanceUntilIdle()
    }
    private fun invalidVelocityUnitRetention(raw: String, system: Boolean, mps: Boolean = false) {
        initVelocityBoundary(raw, mps)
        val original = viewModel.uiState.value
        assertEquals(mps, original.isVelocityMps)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_invalid_velocity, original.velocityErrorResId)
        if (system) viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        else viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(!mps))
        val rejected = viewModel.uiState.value
        assertEquals(raw, rejected.velocityValue)
        assertEquals(mps, rejected.isVelocityMps)
        assertEquals(original.velocityErrorResId, rejected.velocityErrorResId)
        if (system) {
            assertTrue(rejected.isMetric != original.isMetric)
            assertEquals(if (mps) com.eli.ballisticspec.core.model.DistanceUnit.YARDS else com.eli.ballisticspec.core.model.DistanceUnit.METERS, rejected.selectedDistanceUnit)
        }
        assertFalse(rejected.isSaveEnabled)
        viewModel.onAction(AddEditProfileUiAction.SaveProfile)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, repository.saveWrites)
        assertEquals(0, repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(if (mps) "800" else "3000"))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(!mps))
        assertEquals(if (mps) "2625" else "914", viewModel.uiState.value.velocityValue)
        assertEquals(!mps, viewModel.uiState.value.isVelocityMps)
        assertNull(viewModel.uiState.value.velocityErrorResId)
        assertTrue(viewModel.uiState.value.isSaveEnabled)
    }
'''
for mps in [False,True]:
    for system in [False,True]:
        for name,raw in [('NaN','NaN'),('PositiveInfinity','Infinity'),('NegativeInfinity','-Infinity'),('FiniteOverflow','1e30')]:
            route='FormSystem' if system else 'Manual'
            prefix='Mps' if mps else ''
            addition+=f'    @Test fun u04{route}{prefix}{name}RetainsInvalidVelocityAndRecovers() {{ invalidVelocityUnitRetention("{raw}", {str(system).lower()}, {str(mps).lower()}) }}\n'
addition+='''
    @Test fun u04ManualMalformedKeepsExistingEmptyNewTag() {
        initVelocityBoundary("bad", false)
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
    }
    @Test fun u04FormSystemMalformedKeepsExistingEmptyNewTag() {
        initVelocityBoundary("bad", false)
        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertTrue(viewModel.uiState.value.isMetric)
    }
    @Test fun u04ManualBlankTakesRequestedTagWithoutInventedValue() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(""))
        viewModel.onAction(AddEditProfileUiAction.VelocityUnitToggled(true))
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertFalse(viewModel.uiState.value.isSaveEnabled)
    }
    @Test fun u04FormSystemBlankTakesRequestedTagAndOtherUnits() {
        viewModel.onAction(AddEditProfileUiAction.VelocityChanged(""))
        viewModel.onAction(AddEditProfileUiAction.ToggleMetricSystem)
        assertEquals("", viewModel.uiState.value.velocityValue)
        assertTrue(viewModel.uiState.value.isVelocityMps)
        assertTrue(viewModel.uiState.value.isMetric)
        assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, viewModel.uiState.value.selectedDistanceUnit)
    }
'''
index=old.rfind(b'}')
current=old[:index]+addition.encode('utf-8')+old[index:]
assert current[:index]==old[:index]
path.write_bytes(current)
with (ref/'u04-final-predeclared-AddEditProfileViewModelTest.kt.snapshot').open('xb') as stream:stream.write(current)
proof={'status':'Mechanical test-only correction before first actual VM execution. Production unchanged.','history':'First VM compile failed; copied XML57/0 timestamp2026-10-08T06:24:32.101Z is stale history, not new execution or RED.','delta':'Only owned added test block corrected quote loss; own prior LF-to-CRLF normalization reversed. Original57-test prefix now byte-exact. Fixed numeric expectations and malformed/blank policy unchanged.','expected_tests':77,'test_sha256':hashlib.sha256(current).hexdigest().upper()}
with (ref/'u04-vm-fixture-correction-proof.json').open('x',encoding='utf-8',newline='\n') as stream:json.dump(proof,stream,indent=2);stream.write('\n')
stage='u04-vm-corrected-red'
with (ref/(stage+'.init.gradle')).open('xb') as stream:stream.write((ref/'w07-moments-green.init.gradle').read_bytes().replace(b'w07-moments-green',stage.encode()))
print('Original prefix restored byte-exact; corrected77-test fixture frozen.')
