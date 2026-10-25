package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor.Field.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileBulletDimensionEditorTest {
    private class Fixture(scope: TestScope) {
        val source=MutableStateFlow(AddEditProfileUiState(barrelTwistInches="10.0",bulletLengthInches="1.2"))
        val settings=MutableStateFlow(UserSettings(bulletDimensionUnit=BulletDimensionUnit.MILLIMETERS))
        val commits=mutableListOf<Pair<ProfileBulletDimensionEditor.Field,String>>()
        var reentrant:(()->Unit)?=null
        val editor=ProfileBulletDimensionEditor(source,settings,scope.backgroundScope) { field,text ->
            commits+=field to text
            source.value=when(field) { TWIST->source.value.copy(barrelTwistInches=text); LENGTH->source.value.copy(bulletLengthInches=text) }
            reentrant?.invoke()
        }
        fun value(field:ProfileBulletDimensionEditor.Field)=editor.state.value.getValue(field)
        fun edit(field:ProfileBulletDimensionEditor.Field,raw:String)=value(field).let {editor.edit(field,raw,it.unit,it.generation)}
    }
    @Test fun livePreferenceFormattingAndEchoNeverCommitCanonical()=runTest {
        val f=Fixture(this); runCurrent()
        assertEquals("254",f.value(TWIST).text); assertEquals("30.48",f.value(LENGTH).text)
        f.edit(TWIST,"254"); f.edit(LENGTH,"30.48"); assertTrue(f.commits.isEmpty())
        f.settings.value=f.settings.value.copy(bulletDimensionUnit=BulletDimensionUnit.INCHES); runCurrent()
        assertEquals("10.0",f.value(TWIST).text); assertEquals("1.2",f.value(LENGTH).text); assertTrue(f.commits.isEmpty())
    }
    @Test fun undrainedRapidEditsRetainLastCanonicalAndTrailingDecimal()=runTest {
        val f=Fixture(this); runCurrent()
        f.edit(TWIST,"500"); f.edit(TWIST,"508."); f.edit(LENGTH,"38.1."); f.edit(LENGTH,"38.1"); runCurrent()
        assertEquals("508.",f.value(TWIST).text); assertEquals("20",f.source.value.barrelTwistInches)
        assertEquals("38.1",f.value(LENGTH).text); assertEquals("1.5",f.source.value.bulletLengthInches)
    }
    @Test fun oldUnitAndSameValueResetCallbacksCannotWrite()=runTest {
        val f=Fixture(this); runCurrent(); val old=f.value(TWIST)
        f.settings.value=f.settings.value.copy(bulletDimensionUnit=BulletDimensionUnit.INCHES); runCurrent()
        f.editor.edit(TWIST,"508",old.unit,old.generation); assertTrue(f.commits.isEmpty())
        val current=f.value(TWIST); f.editor.reset()
        f.editor.edit(TWIST,"20",current.unit,current.generation); assertTrue(f.commits.isEmpty())
    }
    @Test fun externalCanonicalUpdatesReplaceRawAndRejectQueuedOldCallbacks()=runTest {
        val f=Fixture(this); runCurrent(); f.edit(TWIST,"508."); val old=f.value(TWIST)
        f.source.value=f.source.value.copy(barrelTwistInches="15.0"); runCurrent()
        assertEquals("381",f.value(TWIST).text)
        f.editor.edit(TWIST,"635",old.unit,old.generation); assertEquals("15.0",f.source.value.barrelTwistInches)
    }
    @Test fun exactDecimalEndpointsAreAcceptedButSubFloatOutsideIsInvalid()=runTest {
        val f=Fixture(this); runCurrent()
        for((field,raw,expected) in listOf(Triple(TWIST,"127","5"),Triple(TWIST,"889","35"),
            Triple(LENGTH,"5.08","0.2"),Triple(LENGTH,"76.2","3"))) {
            f.edit(field,raw); assertEquals(expected,ProfileBulletDimensionEditor.canonical(f.source.value,field))
        }
        for((field,raw) in listOf(TWIST to "889.000000000000000001",LENGTH to "76.200000000000000001")) {
            f.edit(field,raw); assertEquals("",ProfileBulletDimensionEditor.canonical(f.source.value,field))
        }
    }
    @Test fun invalidCanonicalIsCommittedBeforeRawPublication()=runTest {
        val f=Fixture(this); runCurrent(); var observed:String?=null
        val observer=backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            f.editor.state.collect {if(it.getValue(LENGTH).text==".") observed=f.source.value.bulletLengthInches}
        }
        f.edit(LENGTH,"."); assertEquals(".",observed); observer.cancel()
    }
    @Test fun reentrantResetOwnsNewGenerationAndFormattedDisplay()=runTest {
        val f=Fixture(this); runCurrent(); val before=f.value(TWIST)
        f.reentrant={f.editor.reset()}; f.edit(TWIST,"508."); runCurrent()
        assertEquals("508",f.value(TWIST).text); assertNotEquals(before.generation,f.value(TWIST).generation)
    }
    @Test fun malformedOrNonfiniteLegacyAndNewTextNeverBecomeValidCanonical()=runTest {
        val f=Fixture(this); runCurrent()
        for(raw in listOf("", "0", "-1", ".", "-", "NaN", "Infinity", "1e9999", "10f", " 10")) {
            f.edit(TWIST,raw)
            val canonical=f.source.value.barrelTwistInches.toDoubleOrNull()
            assertTrue(raw,canonical==null||!canonical.isFinite()||canonical !in 5.0..35.0)
            assertEquals(raw,f.value(TWIST).text)
        }
        f.source.value=f.source.value.copy(barrelTwistInches="NaN"); runCurrent()
        assertEquals("NaN",f.value(TWIST).text)
    }
    @Test fun externalUpdateBeforeCollectorCannotBeOverwrittenByOldRepresentedCallback()=runTest {
        val f=Fixture(this); runCurrent(); val old=f.value(TWIST)
        f.source.value=f.source.value.copy(barrelTwistInches="15.0")
        f.editor.edit(TWIST,"508",old.unit,old.generation)
        assertTrue(f.commits.isEmpty()); runCurrent(); assertEquals("381",f.value(TWIST).text)
    }}