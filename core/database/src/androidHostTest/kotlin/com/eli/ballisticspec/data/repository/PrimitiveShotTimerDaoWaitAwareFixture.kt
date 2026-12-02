package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.entity.*
import kotlinx.coroutines.flow.*

/** Primitive boundaries only. The production DAO compound default runs unchanged.
 * No fake mutex, epoch, ownership filter, transaction or rollback is supplied.
 * Real Room controls must establish SQL atomicity separately.
 */
internal class PrimitiveShotTimerDaoWaitAwareFixture : ShotTimerDao {
    val rows = linkedMapOf<String, ShotTimerSessionWithShots>()
    val trace = mutableListOf<String>()
    private val revision = MutableStateFlow(0)
    var beforeUpsert: suspend (ShotTimerSessionEntity) -> Unit = {}
    var beforeClear: suspend () -> Unit = {}
    private fun changed() { revision.value++ }
    override fun getSessionsStream() = revision.map { rows.values.filter { !it.session.isDraft } }
    override fun getSessionByIdStream(id: String) = revision.map { rows[id] }
    override fun getLatestDraftStream() = revision.map { rows.values.filter { it.session.isDraft }.maxByOrNull { it.session.timestampEpochMillis } }
    override suspend fun clearDraftSessions() {
        trace += "clear-enter"; beforeClear(); rows.entries.removeAll { it.value.session.isDraft }; changed(); trace += "clear-complete"
    }
    override suspend fun upsertSession(session: ShotTimerSessionEntity) {
        trace += "upsert-enter:${session.id}"; beforeUpsert(session)
        rows[session.id] = ShotTimerSessionWithShots(session, rows[session.id]?.shots.orEmpty())
        changed(); trace += "upsert-complete:${session.id}"
    }
    override suspend fun upsertShots(shots: List<ShotRecordEntity>) {
        trace += "shots-upsert:${shots.map { it.id }}"
        val replacedIds = shots.map { it.id }.toSet()
        for ((id, row) in rows.toMap()) rows[id] = row.copy(shots = row.shots.filter { it.id !in replacedIds } + shots.filter { it.sessionId == id })
        changed()
    }
    override suspend fun deleteShotsBySessionId(sessionId: String) {
        trace += "shots-delete:$sessionId"; rows[sessionId]?.let { rows[sessionId] = it.copy(shots = emptyList()) }; changed()
    }
    override suspend fun deleteSessionById(id: String) { rows.remove(id); changed() }
}
