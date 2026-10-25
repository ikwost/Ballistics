@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")
package com.eli.ballisticspec.feature.sniper.ui.match
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import org.junit.*
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Config
import java.util.Locale
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import androidx.compose.animation.core.snap
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.AnnotatedString
import com.eli.ballisticspec.domain.repository.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.Assert.*
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w500dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@OptIn(ExperimentalCoroutinesApi::class)
class MatchWindPresentationTest {
 @get:Rule val rule = createComposeRule()
 @Test fun savedRowUsesIndependentUnitsInMeters() = row(true)
 @Test fun savedRowUsesIndependentUnitsInYards() = row(false)
 private fun row(metric: Boolean) {
  val unit = mutableStateOf(WindSpeedUnit.MILES_PER_HOUR)
  val prior = Locale.getDefault(); Locale.setDefault(Locale.GERMANY)
  try {
   rule.setContent { MaterialTheme { TargetEntryRow(TargetEntry("e", "c", "A", 500f, windSpeedMps = 4.5f, sortOrder = 0), metric, unit.value, {}) } }
   for ((selected, value) in listOf(WindSpeedUnit.MILES_PER_HOUR to "10.1", WindSpeedUnit.KNOTS to "8.7", WindSpeedUnit.KILOMETERS_PER_HOUR to "16.2", WindSpeedUnit.METERS_PER_SECOND to "4.5")) {
    rule.runOnIdle { unit.value = selected }
    rule.onNodeWithText("$value ${selected.symbol}", substring = true).assertExists()
   }
  } finally { Locale.setDefault(prior) }
 }
 @Test fun savedNullOmitsWindAndZeroRemainsVisible() {
  val wind=mutableStateOf<Float?>(null)
  rule.setContent { MaterialTheme { TargetEntryRow(TargetEntry("e","c","A",500f,windSpeedMps=wind.value,sortOrder=0),true,WindSpeedUnit.KNOTS,{}) } }
  rule.onNodeWithText("Wind Speed",substring=true).assertDoesNotExist()
  rule.runOnIdle {wind.value=0f};rule.onNodeWithText("0.0 kn",substring=true).assertExists()
 }

 @Test fun actualScreenForwardsWindPreferenceThroughStageAndRowInMeters()=screen(true)
 @Test fun actualScreenForwardsWindPreferenceThroughStageAndRowInYards()=screen(false)
 private fun screen(metric:Boolean) {
  val scheduler=TestCoroutineScheduler();val dispatcher=StandardTestDispatcher(scheduler)
  val repository=mockk<SectorRepository>(relaxed=true)
  val entry=TargetEntry("e","c","A",500f,windSpeedMps=4.5f,sortOrder=0)
  val hierarchy=listOf(SectorWithStages(Sector("s","Match",0), listOf(StageWithCards(Stage("stage","s","Stage",90,"",0), listOf(TargetCardWithEntries(TargetCard("c","stage","Card"),listOf(entry)))))))
  every {repository.getSectorsWithStages()} returns kotlinx.coroutines.flow.flowOf(hierarchy)
  val settings=MutableStateFlow(UserSettings(distanceUnit=if(metric) DistanceUnit.METERS else DistanceUnit.YARDS))
  val user=mockk<UserSettingsRepository>();every {user.userSettings} returns settings
  Dispatchers.setMain(dispatcher)
  val vm=try {MatchManagementViewModel(repository,user,dispatcher).also {scheduler.runCurrent()}} finally {Dispatchers.resetMain()}
  vm.onAction(MatchManagementUiAction.ToggleStageExpanded("stage"))
  rule.setContent {MaterialTheme {MatchManagementScreen({}, {}, viewModel=vm)}}
  for((selected,value) in listOf(WindSpeedUnit.MILES_PER_HOUR to "10.1",WindSpeedUnit.KNOTS to "8.7",WindSpeedUnit.KILOMETERS_PER_HOUR to "16.2",WindSpeedUnit.METERS_PER_SECOND to "4.5")) {
   rule.runOnIdle {settings.value=settings.value.copy(windSpeedUnit=selected);scheduler.runCurrent()}
   rule.onNodeWithText("$value ${selected.symbol}",substring=true).assertExists()
  }
  coVerify(exactly=0) {repository.saveTargetEntry(any())}
 }

}
