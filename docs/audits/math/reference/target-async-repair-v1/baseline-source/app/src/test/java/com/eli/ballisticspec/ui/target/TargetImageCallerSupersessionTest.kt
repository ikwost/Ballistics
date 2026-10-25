package com.eli.ballisticspec.ui.target

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.ui.navigation.*
import com.eli.ballisticspec.ui.ballistics.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Actual root assembly, explicit retained target VM and inert ballistic VM; no Koin creation bypass. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w600dp-h1000dp-xhdpi")
@OptIn(ExperimentalCoroutinesApi::class)
class TargetImageCallerSupersessionTest {
    @get:Rule val rule=createComposeRule()
    private lateinit var f:TargetCallerVmFixture
    private lateinit var h:TargetLauncherHarness
    private lateinit var activity:ComponentActivity
    private lateinit var oldLocale:Locale
    private val destinations=MutableSharedFlow<androidx.navigation3.runtime.NavKey>(extraBufferCapacity=1)
    @Before fun setup() {
        oldLocale=Locale.getDefault();Locale.setDefault(Locale.US)
        val scheduler=TestCoroutineScheduler();Dispatchers.setMain(StandardTestDispatcher(scheduler))
        f=TargetCallerVmFixture(scheduler);h=TargetLauncherHarness(rule,f)
        val table=mockk<BallisticTableViewModel>(relaxed=true)
        every { table.uiState } returns MutableStateFlow(BallisticTableUiState.Loading)
        rule.setContent { val ctx=LocalContext.current;SideEffect { activity=ctx as ComponentActivity }
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides h.appRegistry) { MaterialTheme {
                AppScreenNavigation(targetViewModel=f.vm,tableViewModel=table,appSnackbarManager=h.app,deepLinkEvents=destinations)
            } }
        };h.settle();rule.onNodeWithContentDescription("Target photo options").assertExists()
    }
    @After fun teardown() { h.close();Dispatchers.resetMain();Locale.setDefault(oldLocale) }
    private fun photo(drawer:Boolean,choice:String) {
        if(drawer) { rule.onNodeWithContentDescription("Open side menu").performClick();h.settle();val item=hasText(choice) and SemanticsMatcher.expectValue(SemanticsProperties.Role,Role.Tab);if(rule.onAllNodes(item).fetchSemanticsNodes().isEmpty()) { rule.onNodeWithText("Add target picture").performScrollTo().performClick();h.settle() };rule.onNode(item).performScrollTo().performClick() }
        else { rule.onNodeWithContentDescription("Target photo options").performClick();rule.onNode(hasText(choice) and hasAnyAncestor(isPopup())).performClick() }
        h.settle()
    }
    private fun gallery(drawer:Boolean,uri:String):TargetLauncherHarness.Copy {
        photo(drawer,"Gallery");val launch=h.appRegistry.latest<ActivityResultContracts.PickVisualMedia>();val count=h.copies.size
        rule.runOnIdle { h.appRegistry.result(launch,data=Intent().setData(Uri.parse(uri))) }
        rule.waitUntil(5000) { h.copies.size>count };h.settle()
        return h.copies.last().also { assertEquals(uri,it.source.toString());assertEquals("target_photo_",it.prefix);assertEquals(uri,f.state().targetImageUri) }
    }
    @Test fun actualDrawerAThenScreenBReverseCopyKeepsB() = reverse(true,false)
    @Test fun actualScreenAThenDrawerBReverseCopyKeepsB() = reverse(false,true)
    private fun reverse(first:Boolean,second:Boolean) { val a=gallery(first,A);val b=gallery(second,B);h.release(b,CACHE_B);h.release(a,CACHE_A);assertEquals("latest acquisition from actual other caller",CACHE_B,f.state().targetImageUri) }
    @Test fun actualScreenPhotoClearSupersedesHeldCopy() { val a=gallery(false,A);photo(false,"Remove Photo");assertNull(f.state().targetImageUri);h.release(a,CACHE_A);assertNull("actual clear must remain authoritative",f.state().targetImageUri) }
    @Test fun actualDrawerPhotoClearSupersedesHeldCopy() { val a=gallery(true,A);photo(true,"Remove Photo");assertNull(f.state().targetImageUri);h.release(a,CACHE_A);assertNull(f.state().targetImageUri) }
    @Test fun actualScannerBackDiscardSupersedesHeldCropSuccess() { val a=f.crop(A);h.settle();assertTrue(f.state().isScannerMode);rule.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() };h.settle();assertFalse("actual scanner Back handler discarded",f.state().isScannerMode);a.answer.complete("file:///reg/crop-A.jpg");h.settle();assertEquals(A,f.state().targetImageUri) }
    @Test fun actualScannerBackDiscardSuppressesHeldCropErrorNotification() { val a=f.crop(A);h.settle();rule.runOnIdle { activity.onBackPressedDispatcher.onBackPressed() };h.settle();assertFalse(f.state().isScannerMode);f.consumeMessages();a.answer.completeExceptionally(IllegalArgumentException("old crop"));h.settle();assertTrue("obsolete crop error after real Back",f.state().userMessages.isEmpty()) }
    @Test fun actualRootDrawerScannerTaskAfterClearCannotLaunch() { photo(true,"Scan Target (Google ML Kit)");assertEquals(1,h.scannerTasks.size);val task=h.scannerTasks.single();f.source(A);h.settle();photo(false,"Remove Photo");task.setResult(h.intentSender(activity));h.settle();assertTrue(h.appRegistry.launches.none { it.contract is ActivityResultContracts.StartIntentSenderForResult }) }
    @Test fun actualScreenScannerTaskRouteExitReentryCannotLaunch() { photo(false,"Scan Target (Google ML Kit)");val task=h.scannerTasks.single();rule.runOnIdle { assertTrue(destinations.tryEmit(AppDestinations.BallisticTable)) };h.settle();rule.onNodeWithContentDescription("Target photo options").assertDoesNotExist();rule.runOnIdle { assertTrue(destinations.tryEmit(AppDestinations.TargetAnalysis)) };h.settle();rule.onNodeWithContentDescription("Target photo options").assertExists();task.setResult(h.intentSender(activity));h.settle();assertTrue(h.appRegistry.launches.none { it.contract is ActivityResultContracts.StartIntentSenderForResult }) }
    @Test fun actualScreenGalleryCopyRouteExitReentryKeepsB() { val a=gallery(false,A);routeAwayAndBack();val b=gallery(false,B);h.release(b,CACHE_B);a.answer.complete(Uri.parse(CACHE_A));rule.waitUntil(5000) { a.outerCompleted.isCompleted };h.settle();assertFalse("screen composition IO cancelled on exit",a.completed);assertEquals(CACHE_B,f.state().targetImageUri) }
    @Test fun actualDrawerGalleryCopyRouteExitReentryCannotOverwriteB() { val a=gallery(true,A);routeAwayAndBack();val b=gallery(false,B);h.release(b,CACHE_B);h.release(a,CACHE_A);assertEquals("app drawer composition remains; latest acquisition still wins",CACHE_B,f.state().targetImageUri) }
    private fun routeAwayAndBack() { rule.runOnIdle { assertTrue(destinations.tryEmit(AppDestinations.BallisticTable)) };h.settle();rule.onNodeWithContentDescription("Target photo options").assertDoesNotExist();rule.runOnIdle { assertTrue(destinations.tryEmit(AppDestinations.TargetAnalysis)) };h.settle();rule.onNodeWithContentDescription("Target photo options").assertExists() }
    companion object { const val A="content://reg/source-A";const val B="content://reg/source-B";const val CACHE_A="file:///reg/cache-A.jpg";const val CACHE_B="file:///reg/cache-B.jpg" }
}
