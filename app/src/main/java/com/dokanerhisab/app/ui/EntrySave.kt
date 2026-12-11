package com.dokanerhisab.app.ui

import com.dokanerhisab.app.data.DataCache
import com.dokanerhisab.app.data.api.ApiClient
import com.dokanerhisab.app.data.api.ApiException
import com.dokanerhisab.app.data.api.DokanerApi
import com.dokanerhisab.app.data.api.EntryDto
import com.dokanerhisab.app.data.sync.MutationQueue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Saves an entry online; on a network/auth failure queues it for offline sync instead.
 * Server validation errors (4xx) are returned so the caller can show them (e.g. force dialog).
 */
object EntrySave {

    sealed class Result {
        data class Ok(val entry: EntryDto) : Result()
        data object Queued : Result()
        data class Fail(val message: String, val code: String, val status: Int) : Result()
    }

    fun withForce(api: ApiClient, payload: String): String {
        val obj = runCatching { api.json.parseToJsonElement(payload) as JsonObject }.getOrNull() ?: return payload
        val map = obj.toMutableMap()
        map["force"] = JsonPrimitive(true)
        return JsonObject(map).toString()
    }

    suspend fun save(
        api: ApiClient,
        queue: MutationQueue,
        payload: String,
        entryId: Long? = null,
        force: Boolean = false
    ): Result {
        val body = if (force) withForce(api, payload) else payload
        return try {
            val entry = DokanerApi(api).saveEntry(body, entryId)
            DataCache.clear()
            Result.Ok(entry)
        } catch (e: ApiException) {
            val clientError = e.status in 400..499 && e.status != 401 && e.status != 429
            if (clientError) Result.Fail(e.message ?: "সংরক্ষণ ব্যর্থ", e.code, e.status)
            else {
                queue.enqueue(if (entryId == null) "create" else "update", entryId, body)
                Result.Queued
            }
        } catch (e: Exception) {
            queue.enqueue(if (entryId == null) "create" else "update", entryId, body)
            Result.Queued
        }
    }
}