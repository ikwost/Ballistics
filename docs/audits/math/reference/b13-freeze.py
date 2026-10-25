from pathlib import Path
import hashlib, json, subprocess

root = Path.cwd()
ref = root / 'docs/audits/math/reference'
production = [
 'core/domain/src/main/java/com/eli/ballisticspec/domain/util/MvTempInterpolator.kt',
 'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCase.kt',
 'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCase.kt',
 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt']
docs = ['docs/audits/math/report.md','docs/audits/math/inventory.md','docs/audits/math/evidence.md','docs/audit-remediation.md','docs/architecture/implementation-status.md','docs/features/sniper-mode.md']
tests = ['core/domain/src/test/java/com/eli/ballisticspec/domain/util/MvTempInterpolatorTest.kt','core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/validation/ValidateProfileInputUseCaseTest.kt','core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCaseTest.kt','feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt']
owned = production + docs + tests
paths = subprocess.check_output(['git','ls-files','-co','--exclude-standard','-z']).decode().split('\0')
hashes = {p:hashlib.sha256(Path(p).read_bytes()).hexdigest() for p in paths if p and Path(p).is_file()}
(ref/'b13-baseline-hashes.json').write_text(json.dumps(hashes, indent=2)+'\n',encoding='utf-8')
(ref/'b13-baseline-status.txt').write_bytes(subprocess.check_output(['git','status','--short']))
(ref/'b13-baseline-rawdiff.diff').write_bytes(subprocess.check_output(['git','diff','--binary']))
for i,p in enumerate(owned):
 (ref/f'b13-before-{i:02d}.snapshot').write_bytes(Path(p).read_bytes())
(ref/'b13-baseline-paths.json').write_text(json.dumps(owned,indent=2)+'\n',encoding='utf-8')

def append_class(p, s):
 text = Path(p).read_text(encoding='utf-8'); pos = text.rfind('}')
 Path(p).write_text(text[:pos] + s + '\n' + text[pos:],encoding='utf-8')

p=tests[0]
t=Path(p).read_text(encoding='utf-8').replace('assertEquals(2827f, velocity, 0.5f)','assertEquals(2827f, velocity, 0.01f)')
Path(p).write_text(t,encoding='utf-8')
append_class(p, '''
    private fun exact(expected: Float, table: List<MvTempNode>, query: Float, sensitivity: Float = 0f) {
        assertEquals(expected.toBits(), MvTempInterpolator.interpolateVelocity(table, query, 2800f, sensitivity).toBits())
    }
    private fun rejects(table: List<MvTempNode> = emptyList(), query: Float = 15f,
                        fallback: Float = 2800f, sensitivity: Float = 0f) {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            MvTempInterpolator.interpolateVelocity(table, query, fallback, sensitivity)
        }
    }
    @Test fun representedTemperaturesHaveNoSnapBand() {
        exact(2775f, listOf(MvTempNode(0f,2750f), MvTempNode(.0005f,2800f)), .00025f)
    }
    @Test fun subnormalTemperatureIntervalsRemainDistinct() {
        exact(2850f, listOf(MvTempNode(0f,2750f), MvTempNode(Float.MIN_VALUE,2800f)), 2f*Float.MIN_VALUE)
    }
    @Test fun doubleDifferencesAvoidFiniteEndpointOverflow() {
        exact(2000f, listOf(MvTempNode(-Float.MAX_VALUE,1000f), MvTempNode(Float.MAX_VALUE,3000f)), 0f)
        exact(2800f, listOf(MvTempNode(Float.MAX_VALUE,2800f)), Float.MAX_VALUE, Float.MAX_VALUE)
    }
    @Test fun singletonAndSignedSensitivityKeepFahrenheitDelta() {
        for(table in listOf(emptyList(),listOf(MvTempNode(15f,2800f)))) {
            assertEquals(2827f, MvTempInterpolator.interpolateVelocity(table,25f,2800f,1.5f),.01f)
            assertEquals(2773f, MvTempInterpolator.interpolateVelocity(table,25f,2800f,-1.5f),.01f)
            exact(2800f,table,15f,0f)
        }
    }
    @Test fun exactNodeAndUnsortedCallerListArePreserved() {
        val table = mutableListOf(MvTempNode(35f,2850f),MvTempNode(0f,2750f),MvTempNode(15f,2800f))
        val before = table.toList()
        exact(2800f,table,15f)
        assertEquals(2775f,MvTempInterpolator.interpolateVelocity(table,7.5f,2800f),.01f)
        assertEquals(before,table)
        exact(Float.MIN_VALUE,listOf(MvTempNode(0f,Float.MIN_VALUE)),0f)
    }
    @Test fun allInvalidScalarsRejectEvenWhenUnused() {
        for(v in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY)) {
            rejects(query=v); rejects(sensitivity=v); rejects(fallback=v)
            rejects(listOf(MvTempNode(v,2800f)))
            rejects(listOf(MvTempNode(0f,2800f),MvTempNode(10f,v)),query=0f)
        }
        for(v in listOf(0f,-1f)) {
            rejects(fallback=v); rejects(listOf(MvTempNode(0f,v)))
        }
    }
    @Test fun duplicateTemperaturesRejectEqualUnequalAndSignedZero() {
        for(table in listOf(listOf(MvTempNode(1f,100f),MvTempNode(1f,100f)),
            listOf(MvTempNode(1f,100f),MvTempNode(1f,200f)),
            listOf(MvTempNode(-0f,100f),MvTempNode(0f,200f)))) rejects(table,query=1f)
    }
    @Test fun finalFloatMustRemainFiniteAndPositive() {
        val table = listOf(MvTempNode(0f,1f),MvTempNode(1f,2f))
        rejects(table,query=-1f); rejects(table,query=-2f)
        rejects(listOf(MvTempNode(0f,Float.MAX_VALUE/2f),MvTempNode(1f,Float.MAX_VALUE)),query=2f)
        rejects(listOf(MvTempNode(0f,Float.MIN_VALUE),MvTempNode(1f,2f*Float.MIN_VALUE)),query=-.5f)
    }
''')
append_class(tests[2], '''
    @Test fun b13InvalidNodesRejectBothFlagsBeforeWritesAndRecover() = runTest {
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val invalid = listOf(listOf(n,n),listOf(n,n.copy(velocityFps=2900f)),
            listOf(n.copy(temperatureCelsius=-0f),n.copy(temperatureCelsius=0f))) +
            listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY).flatMap { v ->
                listOf(listOf(n.copy(temperatureCelsius=v)),listOf(n.copy(velocityFps=v)))
            } + listOf(listOf(n.copy(velocityFps=0f)),listOf(n.copy(velocityFps=-1f)))
        assertTrue(useCase(validBoundaryInput()) is Result.Success)
        val original = repository.items.single()
        for(enabled in listOf(false,true)) for(table in invalid) {
            assertRejectedWithoutWrites(validBoundaryInput().copy(id=original.id,mvTempTable=table,isMvTempTableEnabled=enabled))
            assertEquals(original,repository.items.single())
        }
        val raw = listOf(n.copy(temperatureCelsius=35f),n.copy(temperatureCelsius=-10f))
        assertTrue(useCase(validBoundaryInput().copy(id=original.id,mvTempTable=raw,isMvTempTableEnabled=false)) is Result.Success)
        assertEquals(raw,repository.items.single().mvTempTable)
        org.junit.Assert.assertFalse(repository.items.single().isMvTempTableEnabled)
    }
''')
append_class(tests[3], '''
    @Test fun b13InvalidAddPreservesListModificationAndSerializedDraftThenRecovers() {
        initComplex()
        val before = viewModel.uiState.value
        val priorDraft = savedHandle.get<String>("profile_form_draft")
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val invalid = listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY).flatMap { v ->
            listOf(n.copy(temperatureCelsius=v),n.copy(velocityFps=v))
        } + listOf(n.copy(velocityFps=0f),n.copy(velocityFps=-1f))
        for(node in invalid) {
            viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(node))
            assertEquals(before.mvTempTable,viewModel.uiState.value.mvTempTable)
            assertEquals(before.isModified,viewModel.uiState.value.isModified)
            assertEquals(priorDraft,savedHandle.get<String>("profile_form_draft"))
        }
        viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(n))
        val validDraft = savedHandle.get<String>("profile_form_draft")
        viewModel.onAction(AddEditProfileUiAction.AddMvTempNode(n.copy(velocityFps=2900f)))
        assertEquals(listOf(n),viewModel.uiState.value.mvTempTable)
        assertEquals(validDraft,savedHandle.get<String>("profile_form_draft"))
    }
    @Test fun b13InvalidLegacyTableStaysVisiblePreservesDraftBlocksSaveAndRemovalRecovers() = runTest {
        val n = com.eli.ballisticspec.core.model.MvTempNode(15f,2800f)
        val stored = initComplex(complexZeroProfile().copy(mvTempTable=listOf(n,n),isMvTempTableEnabled=false))
        val priorDraft = savedHandle.get<String>("profile_form_draft")
        viewModel.onTitleChanged("Temperature corrected")
        assertEquals(stored.mvTempTable,viewModel.uiState.value.mvTempTable)
        assertEquals(priorDraft,savedHandle.get<String>("profile_form_draft"))
        viewModel.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSaving)
        assertFalse(viewModel.uiState.value.saveSuccess)
        assertEquals(0,repository.saveWrites); assertEquals(0,repository.activationWrites)
        viewModel.onAction(AddEditProfileUiAction.RemoveMvTempNode(1))
        assertTrue(savedHandle.get<String>("profile_form_draft") != null)
        viewModel.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1,repository.saveWrites)
        assertEquals(listOf(n),repository.items.single().mvTempTable)
    }
    @Test fun b13InactiveUnsortedRawNodesRoundTripThroughDraftAndSave() = runTest {
        val raw = listOf(com.eli.ballisticspec.core.model.MvTempNode(35f,2800.125f),
            com.eli.ballisticspec.core.model.MvTempNode(-10f,2700.25f))
        val stored = initComplex(complexZeroProfile().copy(mvTempTable=raw,isMvTempTableEnabled=false))
        viewModel.onTitleChanged("Raw node draft")
        val recreated = AddEditProfileViewModel(profileUseCases,savedHandle)
        recreated.initWithProfile(stored.id); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(raw,recreated.uiState.value.mvTempTable)
        assertFalse(recreated.uiState.value.isMvTempTableEnabled)
        recreated.saveProfile(); testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(raw,repository.items.single().mvTempTable)
        assertFalse(repository.items.single().isMvTempTableEnabled)
    }
''')
(ref/'b13-frozen-test-hashes.json').write_text(json.dumps({p:hashlib.sha256(Path(p).read_bytes()).hexdigest() for p in [tests[0],tests[2],tests[3]]},indent=2)+'\n',encoding='utf-8')
