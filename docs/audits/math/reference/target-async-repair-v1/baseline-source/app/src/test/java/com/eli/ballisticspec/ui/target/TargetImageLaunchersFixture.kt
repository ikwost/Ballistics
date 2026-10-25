package com.eli.ballisticspec.ui.target

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.core.app.ActivityOptionsCompat
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.UiSnackbar
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.ui.target.util.TargetImageLaunchersHolder
import com.eli.ballisticspec.ui.target.util.rememberTargetImageLaunchers
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.mlkit.vision.documentscanner.*
import io.mockk.*
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import org.robolectric.Shadows.shadowOf
import android.os.Looper

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelProvider
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.savedStateJson
import com.eli.ballisticspec.data.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.*
import com.eli.ballisticspec.domain.scanner.*
import com.eli.ballisticspec.domain.usecase.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import kotlinx.serialization.decodeFromString
import org.junit.Assert.*

/** Interface gates retain the actual VM, state holders, manager and domain use cases. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TargetCallerVmFixture(val scheduler: TestCoroutineScheduler) {
    val dispatcher = StandardTestDispatcher(scheduler)
    val saved = SavedStateHandle()
    val active = DefaultActiveSessionRepository()
    val scanner = TargetScannerManager()
    val settings = object : UserSettingsRepository {
        override val userSettings = MutableStateFlow(UserSettings())
        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) { userSettings.value = transform(userSettings.value) }
        override suspend fun resetToDefaults() { userSettings.value = UserSettings() }
    }
    data class CropCall(val source: String, val quad: PerspectiveQuad, val width: Float, val height: Float,
        val rotation: Float, val magic: Boolean, val answer: CompletableDeferred<String> = CompletableDeferred(),
        var completed: Boolean = false, var cancelled: Boolean = false)
    data class ImportCall(val source: String, val prefix: String,
        val answer: CompletableDeferred<Result<String, DataError.LocalDatabase>> = CompletableDeferred(),
        var completed: Boolean = false, var cancelled: Boolean = false)
    data class SaveCall(val calibration: TargetCalibration, val result: ShotGroupResult?, val groups: List<ShotGroup>,
        val answer: CompletableDeferred<Result<Unit, DataError.LocalDatabase>> = CompletableDeferred(), var completed: Boolean = false)
    val crops = mutableListOf<CropCall>()
    val imports = mutableListOf<ImportCall>()
    val saves = mutableListOf<SaveCall>()
    var nonCooperativeCrop = false
    val engine = object : DocumentScannerEngine {
        override suspend fun applyDocumentScan(sourceImageUri: String, quad: PerspectiveQuad, canvasWidth: Float,
            canvasHeight: Float, imageRotationDegrees: Float, applyMagicColor: Boolean): String {
            val call = CropCall(sourceImageUri, quad, canvasWidth, canvasHeight, imageRotationDegrees, applyMagicColor)
            crops += call
            try {
                val result = if (nonCooperativeCrop) withContext(NonCancellable) { call.answer.await() } else call.answer.await()
                call.completed = true; return result
            } catch (e: CancellationException) { call.cancelled = true; throw e }
        }
    }
    val images = object : ImageFileRepository {
        override suspend fun deleteTempImage(uriString: String?) { error("REG does not authorize cleanup") }
        override suspend fun copyUriToCache(sourceUriString: String, prefix: String): Result<String, DataError.LocalDatabase> {
            val call = ImportCall(sourceUriString, prefix); imports += call
            try { return call.answer.await().also { call.completed = true } }
            catch (e: CancellationException) { call.cancelled = true; throw e }
        }
    }
    val repo = object : TargetRepository {
        override val activeProfile = MutableStateFlow<ShootingProfile?>(null)
        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) { activeProfile.value = profile }
        override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flowOf(emptyList())
        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> {
            val call = SaveCall(calibration, activeResult, groups.toList()); saves += call
            return call.answer.await().also { call.completed = true }
        }
    }
    private val unitUpdates = UpdateUnitPreferencesUseCase(settings, active, repo)
    val vm = TargetAnalysisViewModel(TargetUseCases(
        calculateShotGroup = CalculateShotGroupUseCase(dispatcher), rotateTargetImage = RotateTargetImageUseCase(),
        observeActiveProfile = ObserveActiveProfileUseCase(repo), getShootingProfiles = GetShootingProfilesUseCase(repo),
        selectActiveProfile = SelectActiveProfileUseCase(repo, settings, active), saveTargetSession = SaveTargetSessionUseCase(repo),
        observeUserSettings = ObserveUserSettingsUseCase(settings), updateUserSettings = UpdateUserSettingsUseCase(settings),
        observeActiveCalibration = ObserveActiveCalibrationUseCase(active), updateActiveCalibration = UpdateActiveCalibrationUseCase(active),
        resetActiveCalibration = ResetActiveCalibrationUseCase(active), changeTargetMeasurementUnit = ChangeTargetMeasurementUnitUseCase(unitUpdates),
        changeTargetDistanceUnit = ChangeTargetDistanceUnitUseCase(unitUpdates), validateAnalysisModeTransition = ValidateAnalysisModeTransitionUseCase(),
        changeTargetTurretIncrement = ChangeTargetTurretIncrementUseCase(unitUpdates), cropTargetDocument = CropTargetDocumentUseCase(engine, dispatcher),
        calculateRiserSightHeight = CalculateRiserSightHeightUseCase(), changeTargetGunType = ChangeTargetGunTypeUseCase(),
        addTargetImpact = AddTargetImpactUseCase(), updateTargetImpact = UpdateTargetImpactUseCase(), undoTargetImpact = UndoTargetImpactUseCase(),
        clearTargetImpacts = ClearTargetImpactsUseCase(), setTargetAimPoint = SetTargetAimPointUseCase(), addTargetGroup = AddTargetGroupUseCase(),
        importTargetImage = ImportTargetImageUseCase(images, dispatcher)), scanner, saved, dispatcher)
    private val store = ViewModelStore().also { it.put("target", vm) }
    private val collectorScope = CoroutineScope(SupervisorJob() + dispatcher)
    init { collectorScope.launch { vm.uiState.collect() }; drain() }
    fun drain() { scheduler.runCurrent() }
    fun state(): TargetAnalysisUiState.Success { drain(); return vm.uiState.value as TargetAnalysisUiState.Success }
    fun action(action: TargetAnalysisUiAction) { vm.onAction(action); drain() }
    fun source(uri: String) = action(TargetAnalysisUiAction.SetTargetImageUri(uri))
    fun crop(uri: String = A): CropCall {
        source(uri)
        action(TargetAnalysisUiAction.StartScannerEdit(100f, 100f, 100, 100))
        action(TargetAnalysisUiAction.ApproveScanner(100f, 100f))
        return crops.last().also { assertEquals(uri, it.source); assertEquals(100f, it.width, 0f); assertFalse(it.completed) }
    }
    fun import(uri: String = A): ImportCall {
        action(TargetAnalysisUiAction.ImportImage(uri))
        return imports.last().also { assertEquals(uri, it.source); assertEquals("target_photo_", it.prefix); assertFalse(it.completed) }
    }
    fun edited(uri: String = B, establishSource: Boolean = true) {
        if (establishSource) source(uri)
        action(TargetAnalysisUiAction.SetImageAspectRatio(2f))
        action(TargetAnalysisUiAction.SetReferenceP1(PointF(.1f, .2f)))
        action(TargetAnalysisUiAction.SetReferenceP2(PointF(.7f, .2f)))
        action(TargetAnalysisUiAction.SetAimPoint(PointF(.4f, .4f)))
        action(TargetAnalysisUiAction.AddImpact(PointF(.45f, .43f)))
        action(TargetAnalysisUiAction.AddGroup)
        action(TargetAnalysisUiAction.SelectGroup(1))
        action(TargetAnalysisUiAction.SetAimPoint(PointF(.6f, .6f)))
        action(TargetAnalysisUiAction.AddImpact(PointF(.65f, .62f)))
        action(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
        action(TargetAnalysisUiAction.RotateTargetImage(100f, 100f))
        val s = state()
        assertEquals(uri, s.targetImageUri); assertEquals(2, s.groups.size); assertEquals(1, s.activeGroupIndex)
        assertEquals(90f, s.imageRotationDegrees, 0f); assertEquals(AnalysisMode.MARK_IMPACTS, s.mode)
        assertEquals(1, s.impacts.size); assertNotNull(s.calibration.referenceP1); assertNotNull(s.calibration.referenceP2)
    }
    data class Snapshot(val ui: TargetAnalysisUiState.Success, val transient: String?, val active: TargetCalibration)
    fun snapshot() = Snapshot(state(), saved.get<String>("transient_state"), active.activeCalibration.value)
    fun assertPreserved(expected: Snapshot) { assertEquals("full UI state including messages and processing", expected.ui, state()); assertEquals(expected.transient, saved.get<String>("transient_state")); assertEquals(expected.active, active.activeCalibration.value) }
    fun transientUri(): String? = saved.get<String>("transient_state")?.let { savedStateJson.decodeFromString<TargetTransientState>(it).targetImageUri }
    fun consumeMessages() { state().userMessages.forEach { action(TargetAnalysisUiAction.MessageConsumed(it.id)) } }
    fun close() {
        crops.forEach { it.answer.cancel() }; imports.forEach { it.answer.cancel() }; saves.forEach { it.answer.cancel() }
        store.clear(); collectorScope.cancel(); drain()
    }
    companion object {
        const val A = "content://reg/source-A"
        const val B = "content://reg/source-B"
        const val CROP_A = "file:///reg/crop-A.jpg"
        const val CROP_B = "file:///reg/crop-B.jpg"
        const val CACHE_A = "file:///reg/cache-A.jpg"
        const val CACHE_B = "file:///reg/cache-B.jpg"
    }
}

/** Real contracts and dispatchResult; no copied production activity-result callback. */
internal class TargetControlledRegistry : ActivityResultRegistry(), ActivityResultRegistryOwner {
    data class Launch(val code:Int,val contract:ActivityResultContract<*,*>,val input:Any?)
    val launches=CopyOnWriteArrayList<Launch>()
    var failPhotoPicker=false
    override val activityResultRegistry:ActivityResultRegistry get()=this
    override fun <I,O> onLaunch(requestCode:Int,contract:ActivityResultContract<I,O>,input:I,options:ActivityOptionsCompat?) {
        launches += Launch(requestCode,contract,input)
        if(failPhotoPicker && contract is ActivityResultContracts.PickVisualMedia) throw IllegalStateException("controlled PhotoPicker unavailable")
    }
    inline fun <reified C:ActivityResultContract<*,*>> latest()=launches.last { it.contract is C }
    fun result(launch:Launch,resultCode:Int=Activity.RESULT_OK,data:Intent?=null) { check(dispatchResult(launch.code,resultCode,data)) }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class TargetLauncherHarness(val rule:ComposeContentTestRule,val f:TargetCallerVmFixture) {
    data class Copy(val source:Uri,val prefix:String,val answer:CompletableDeferred<Uri> = CompletableDeferred(), @Volatile var completed:Boolean=false, val outerCompleted:CompletableDeferred<Unit> = CompletableDeferred())
    val copies=CopyOnWriteArrayList<Copy>()
    val appRegistry=TargetControlledRegistry()
    val screenRegistry=TargetControlledRegistry()
    val app=spyk(AppSnackbarManager())
    val attempted=CopyOnWriteArrayList<UiSnackbar>()
    val scannerTasks=CopyOnWriteArrayList<TaskCompletionSource<IntentSender>>()
    val screenHost=SnackbarHostState()
    var appVisible by mutableStateOf(true)
    var screenVisible by mutableStateOf(true)
    lateinit var appHolder:TargetImageLaunchersHolder
    lateinit var screenHolder:TargetImageLaunchersHolder
    val cameraFile=File(System.getProperty("java.io.tmpdir"),"target-reg-camera.jpg")
    val cameraUri=Uri.parse("content://reg/camera")
    init {
        mockkConstructor(TargetImageFileHelper::class)
        coEvery { anyConstructed<TargetImageFileHelper>().copyUriToCacheFile(any(),any()) } coAnswers {
            val call=Copy(firstArg(),secondArg()); copies += call
            checkNotNull(currentCoroutineContext()[Job]).invokeOnCompletion { call.outerCompleted.complete(Unit) }
            call.answer.await().also { call.completed=true }
        }
        every { anyConstructed<TargetImageFileHelper>().createCameraTempUri() } returns (cameraFile to cameraUri)
        every { app.showMessage(any<UiSnackbar>()) } answers { attempted += firstArg<UiSnackbar>(); callOriginal() }
        mockkStatic(GmsDocumentScanning::class)
        every { GmsDocumentScanning.getClient(any()) } answers {
            val scanner=mockk<GmsDocumentScanner>()
            every { scanner.getStartScanIntent(any()) } answers {
                TaskCompletionSource<IntentSender>().also { scannerTasks += it }.task
            }; scanner
        }
        // Result parser is a labelled stub. URI data/clip fallback executes production branches.
        mockkStatic(GmsDocumentScanningResult::class)
        every { GmsDocumentScanningResult.fromActivityResultIntent(any()) } returns null
    }
    @Composable fun Arms() {
        if(appVisible) CompositionLocalProvider(LocalActivityResultRegistryOwner provides appRegistry) {
            val holder=rememberTargetImageLaunchers(f.vm::onAction,appSnackbarManager=app)
            SideEffect { appHolder=holder }
        }
        if(screenVisible) CompositionLocalProvider(LocalActivityResultRegistryOwner provides screenRegistry) {
            val holder=rememberTargetImageLaunchers(f.vm::onAction,snackbarHostState=screenHost)
            SideEffect { screenHolder=holder }
        }
    }
    fun mount() { rule.setContent { MaterialTheme { Arms() } }; settle() }
    fun settle() { shadowOf(Looper.getMainLooper()).idle(); rule.runOnIdle { f.drain() }; rule.waitForIdle(); f.drain() }
    fun gallery(appArm:Boolean,uri:String):Copy {
        val reg=if(appArm)appRegistry else screenRegistry
        rule.runOnIdle { (if(appArm) appHolder else screenHolder).onPickGalleryPhoto() }
        val launch=if(reg.failPhotoPicker)reg.latest<ActivityResultContracts.GetContent>() else reg.latest<ActivityResultContracts.PickVisualMedia>()
        val count=copies.size
        rule.runOnIdle { reg.result(launch,data=Intent().setData(Uri.parse(uri))) }
        rule.waitUntil(5000) { copies.size>count }; settle()
        return copies.last().also { assertEquals(uri,it.source.toString()); assertEquals("target_photo_",it.prefix); assertEquals(uri,f.state().targetImageUri) }
    }
    fun release(copy:Copy,uri:String) { copy.answer.complete(Uri.parse(uri)); rule.waitUntil(5000) { f.scheduler.runCurrent(); copy.outerCompleted.isCompleted }; assertTrue(copy.completed); settle() }
    fun task(appArm:Boolean=true):TaskCompletionSource<IntentSender> {
        val count=scannerTasks.size
        rule.runOnIdle { (if(appArm)appHolder else screenHolder).onLaunchMlKitScanner() }
        assertEquals(count+1,scannerTasks.size);return scannerTasks.last()
    }
    fun intentSender(activity:Activity):IntentSender = PendingIntent.getActivity(activity,123,Intent("reg.intent"),PendingIntent.FLAG_IMMUTABLE).intentSender
    fun disposeScreen() { rule.runOnIdle { screenVisible=false }; settle() }
    fun close() { copies.forEach { it.answer.cancel() }; unmockkConstructor(TargetImageFileHelper::class);unmockkStatic(GmsDocumentScanning::class);unmockkStatic(GmsDocumentScanningResult::class);f.close() }
}
