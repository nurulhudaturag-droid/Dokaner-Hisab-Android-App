package com.dokanerhisab.app.data.sync

import com.dokanerhisab.app.data.api.ApiException
import com.dokanerhisab.app.data.api.DokanerApi
import com.dokanerhisab.app.data.db.PendingDao
import com.dokanerhisab.app.data.db.PendingMutationEntity
import kotlinx.coroutines.flow.Flow

/** Queue of offline entry mutations awaiting sync. */
class MutationQueue(private val dao: PendingDao) {
    suspend fun enqueue(kind: String, entryId: Long?, payloadJson: String): Long =
        dao.insert(PendingMutationEntity(kind = kind, entryId = entryId, payloadJson = payloadJson))

    fun observeAll(): Flow<List<PendingMutationEntity>> = dao.observeAll()
    fun observeCount(): Flow<Int> = dao.observeCount()
    suspend fun pending(): List<PendingMutationEntity> = dao.all()
    suspend fun markFailed(id: Long, error: String) = dao.markFailed(id, "failed", error)
    suspend fun remove(id: Long) = dao.remove(id)
    suspend fun clear() = dao.clear()
}

class SyncManager(private val api: DokanerApi, private val queue: MutationQueue) {

    data class Outcome(val synced: Int, val failed: Int, val stoppedReason: String?)

    /** Sends every queued mutation. Client-side (4xx validation) errors are marked failed for the
     *  user to fix; network/auth/429 errors stop the run and stay queued for a later retry. */
    suspend fun syncAll(): Outcome {
        val items = queue.pending()
        var synced = 0
        var failed = 0
        var stopped: String? = null
        for (item in items) {
            try {
                api.saveEntry(item.payloadJson, item.entryId.takeIf { item.kind == "update" })
                queue.remove(item.id)
                synced++
            } catch (e: ApiException) {
                failed++
                val clientError = e.status in 400..499 && e.status != 401 && e.status != 429
                if (clientError) {
                    queue.markFailed(item.id, e.message ?: "সিঙ্ক ব্যর্থ")
                } else {
                    stopped = e.message
                    break
                }
            }
        }
        return Outcome(synced, failed, stopped)
    }
}