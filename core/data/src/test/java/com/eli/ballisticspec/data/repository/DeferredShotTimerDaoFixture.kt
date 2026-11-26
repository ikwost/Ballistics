package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.entity.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlin.coroutines.CoroutineContext

/** Storage boundaries only: no ownership epoch, ID rewriting, or proposed repair. */
internal class DeferredShotTimerDaoFixture : ShotTimerDao {
    val rows = linkedMapOf<String, ShotTimerSessionWithShots>()
    val trace = mutableListOf<String>()
    private val revision = MutableStateFlow(0)
    var beforeUpsert: suspend (ShotTimerSessionEntity) -> Unit = {}
    var beforeClear: suspend () -> Unit = {}
    var failUpsert = false
    var reverseRelation = false
    private fun changed() { revision.value++ }
    override fun getSessionsStream() = revision.map { rows.values.filter { !it.session.isDraft } }
    override fun getSessionByIdStream(id: String) = revision.map { rows[id] }
    override fun getLatestDraftStream() = revision.map { rows.values.filter { it.session.isDraft }.maxByOrNull { it.session.timestampEpochMillis } }
    override suspend fun clearDraftSessions() {
        trace += "clear-enter"; beforeClear(); rows.entries.removeAll { it.value.session.isDraft }; changed(); trace += "clear-complete"
    }
    override suspend fun upsertSessionWithShots(session: ShotTimerSessionEntity, shots: List<ShotRecordEntity>) {
        trace += "upsert-enter:${session.id}"; beforeUpsert(session)
        if (failUpsert) throw IllegalStateException("fixture write failure after clear")
        rows[session.id] = ShotTimerSessionWithShots(session, if (reverseRelation) shots.reversed() else shots.toList())
        changed(); trace += "upsert-complete:${session.id}"
    }
    override suspend fun upsertSession(session: ShotTimerSessionEntity) { rows[session.id] = ShotTimerSessionWithShots(session, rows[session.id]?.shots.orEmpty()); changed() }
    override suspend fun upsertShots(shots: List<ShotRecordEntity>) { for ((id, row) in rows.toMap()) rows[id] = row.copy(shots = row.shots + shots.filter { it.sessionId == id }); changed() }
    override suspend fun deleteShotsBySessionId(sessionId: String) { rows[sessionId]?.let { rows[sessionId] = it.copy(shots = emptyList()) }; changed() }
    override suspend fun deleteSessionById(id: String) { rows.remove(id); changed() }
}

@OptIn(ExperimentalCoroutinesApi::class)
internal class OneHeldIoDispatch(scheduler: TestCoroutineScheduler) : CoroutineDispatcher() {
    private val delegate = StandardTestDispatcher(scheduler)
    var holdNext = false
    private var held: Pair<CoroutineContext, Runnable>? = null
    val entered get() = held != null
    override fun dispatch(context: CoroutineContext, block: Runnable) {
        if (holdNext) { holdNext = false; check(held == null); held = context to block }
        else delegate.dispatch(context, block)
    }
    fun release() { val (context, block) = checkNotNull(held); held = null; delegate.dispatch(context, block) }
}

internal fun draftInput(id: String, timestamp: Long = 1000L): ShotTimerSession = ShotTimerSession(
    id = id, title = "draft-$id", timestampEpochMillis = timestamp, totalTimeMillis = 902,
    shotCount = 2, firstShotMillis = 602, averageSplitMillis = 300, bestSplitMillis = 300,
    worstSplitMillis = 300, parTimeMillis = 800, sensitivityThreshold = .8f, echoLockoutMs = 100,
    rangeEnvironment = RangeEnvironment.OUTDOOR_FAST, operatingMode = TimerOperatingMode.LIVE_FIRE,
    drillPreset = DrillPreset.FREE_PRACTICE, notes = "raw-$id", profileName = "profile label",
    shots = listOf(ShotRecord("$id-1", id, 1, 602, 602, .99f, false, -198),
        ShotRecord("$id-2", id, 2, 300, 902, .98f, true, 102)),
    stageTimeLimitMillis = 30_000L
)
