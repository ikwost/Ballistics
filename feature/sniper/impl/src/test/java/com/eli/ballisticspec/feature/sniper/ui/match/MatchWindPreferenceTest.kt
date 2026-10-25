package com.eli.ballisticspec.feature.sniper.ui.match
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.repository.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
@OptIn(ExperimentalCoroutinesApi::class)
class MatchWindPreferenceTest {
 @Test fun reactiveWindPreferenceIndependentOfDistanceDoesNotTouchSectorRepository() = runTest {
  val dispatcher = StandardTestDispatcher(testScheduler); Dispatchers.setMain(dispatcher)
  try {
   val sectors = mockk<SectorRepository>(relaxed = true)
   every { sectors.getSectorsWithStages() } returns flowOf(emptyList())
   val settings = MutableStateFlow(UserSettings())
   val repo = mockk<UserSettingsRepository>(); every { repo.userSettings } returns settings
   val vm = MatchManagementViewModel(sectors, repo, dispatcher); advanceUntilIdle()
   clearMocks(sectors, answers = false)
   for (metric in listOf(false, true)) for (unit in WindSpeedUnit.entries) {
    settings.value = settings.value.copy(distanceUnit = if (metric) DistanceUnit.METERS else DistanceUnit.YARDS, windSpeedUnit = unit)
    advanceUntilIdle()
    assertEquals(unit, vm.uiState.value.windSpeedUnit); assertEquals(metric, vm.uiState.value.isMetric)
   }
   verify { sectors wasNot Called }
  } finally { Dispatchers.resetMain() }
 }
 @Test fun canonicalDraftConfirmationToActualViewModelPreservesRepositoryPayload() = runTest {
  val dispatcher=StandardTestDispatcher(testScheduler);Dispatchers.setMain(dispatcher)
  try {
   val sectors=mockk<SectorRepository>(relaxed=true)
   every {sectors.getSectorsWithStages()} returns flowOf(emptyList())
   val saved=mutableListOf<TargetEntry>();coEvery {sectors.saveTargetEntry(capture(saved))} just Runs
   val settings=MutableStateFlow(UserSettings());val user=mockk<UserSettingsRepository>()
   every {user.userSettings} returns settings
   val vm=MatchManagementViewModel(sectors,user,dispatcher);advanceUntilIdle()
   for(metric in listOf(false,true)) for(unit in WindSpeedUnit.entries) {
    settings.value=settings.value.copy(distanceUnit=if(metric) DistanceUnit.METERS else DistanceUnit.YARDS,windSpeedUnit=unit);advanceUntilIdle()
    val draft=MatchWindDraft(vm.uiState.value.windSpeedUnit);draft.edit("10",draft.token())
    val canonical=draft.snapshot.canonicalMps
    for(selected in WindSpeedUnit.entries) draft.represent(selected)
    assertTrue(draft.confirm(draft.token()) {wind -> vm.onAction(MatchManagementUiAction.CreateTargetEntry("card","Label",450.25f,12.5f,45.75f,wind,3f))})
    advanceUntilIdle()
    val entry=saved.last();assertEquals(canonical,entry.windSpeedMps)
    assertEquals("card",entry.cardId);assertEquals("Label",entry.label)
    assertEquals(450.25f,entry.distanceMeters);assertEquals(12.5f,entry.inclinationDegrees)
    assertEquals(45.75f,entry.azimuthDegrees);assertEquals(3f,entry.windDirectionClock)
    assertEquals(0,entry.sortOrder);assertEquals(30f,entry.targetWidthCm);assertEquals(30f,entry.targetHeightCm)
    assertEquals("CIRCLE",entry.targetShape)
   }
   assertEquals(8,saved.size)
  } finally {Dispatchers.resetMain()}
 }

}
