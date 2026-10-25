package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileBulletWeightEditorTest {
    private class Fixture(scope: TestScope) {
        val source = MutableStateFlow(AddEditProfileUiState(bulletGrain = "62"))
        val settings = MutableStateFlow(UserSettings(bulletWeightUnit = BulletWeightUnit.GRAMS))
        val commits = mutableListOf<String>()
        var reentrant: (() -> Unit)? = null
        val editor = ProfileBulletWeightEditor(source, settings, scope.backgroundScope) {
            commits += it; source.value = source.value.copy(bulletGrain = it); reentrant?.invoke()
        }
        fun edit(raw: String) = editor.state.value.let { editor.edit(raw, it.unit, it.generation) }
    }
    @Test fun unitOnlyChangeNeverCommitsMass() = runTest {
        val f = Fixture(this); runCurrent()
        assertEquals("4.01753242", f.editor.state.value.text)
        f.settings.value = f.settings.value.copy(bulletWeightUnit = BulletWeightUnit.GRAINS); runCurrent()
        assertEquals("62", f.editor.state.value.text); assertTrue(f.commits.isEmpty())
    }
    @Test fun staleGramsCallbackCannotBecomeGrains() = runTest {
        val f = Fixture(this); runCurrent(); val old = f.editor.state.value
        f.settings.value = f.settings.value.copy(bulletWeightUnit = BulletWeightUnit.GRAINS); runCurrent()
        f.editor.edit("10", old.unit, old.generation)
        assertTrue(f.commits.isEmpty()); assertEquals("62", f.source.value.bulletGrain)
    }
    @Test fun rapidEditsAndEchoKeepLatestPair() = runTest {
        val f = Fixture(this); runCurrent()
        f.edit("1"); f.edit("10."); f.edit("11.0"); runCurrent()
        assertEquals("11.0", f.editor.state.value.text)
        assertEquals(169.7559418823, f.source.value.bulletGrain.toDouble(), .000001)
        val count = f.commits.size; f.edit("11.0"); assertEquals(count, f.commits.size)
    }
    @Test fun sameCanonicalResetReplacesRawAndRejectsOldGeneration() = runTest {
        val f = Fixture(this); runCurrent(); f.edit("4.017532420"); runCurrent()
        assertEquals("62", f.source.value.bulletGrain)
        val old = f.editor.state.value; assertEquals("4.017532420", old.text)
        f.editor.reset(); runCurrent()
        assertEquals("4.01753242", f.editor.state.value.text)
        val count = f.commits.size
        f.editor.edit("10", old.unit, old.generation); assertEquals(count, f.commits.size)
    }
    @Test fun externalPresetReplacesDisplayWithoutAnEditCallback() = runTest {
        val f = Fixture(this); runCurrent(); f.edit("10."); runCurrent()
        f.source.value = f.source.value.copy(bulletGrain = "175"); runCurrent()
        assertEquals("11.33980925", f.editor.state.value.text)
        assertEquals(1, f.commits.size)
    }
    @Test fun invalidInputNeverKeepsOldValidCanonicalValue() = runTest {
        val f = Fixture(this); runCurrent()
        for (raw in listOf(".", "NaN", "Infinity", "1e9999")) {
            f.edit(raw)
            assertNotEquals("62", f.source.value.bulletGrain)
            assertEquals(raw, f.editor.state.value.text)
        }
    }
    @Test fun invalidRawPublicationAlreadyHasInvalidCanonicalValue() = runTest {
        val f = Fixture(this); runCurrent()
        var observedCanonical: String? = null
        val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            f.editor.state.collect { if (it.text == ".") observedCanonical = f.source.value.bulletGrain }
        }
        f.edit(".")
        assertEquals(".", observedCanonical)
        observer.cancel()
    }
    @Test fun reentrantResetCannotBeOverwrittenByPendingRawEdit() = runTest {
        val f = Fixture(this); runCurrent(); val old = f.editor.state.value
        f.reentrant = { f.editor.reset() }
        f.edit("10."); runCurrent()
        assertEquals("10", f.editor.state.value.text)
        assertNotEquals(old.generation, f.editor.state.value.generation)
    }

}
