package com.dokanerhisab.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Cache-first loader: fresh memory value -> network -> memory/disk fallback.
 * JSON encoding/decoding runs on Dispatchers.Default so large responses never
 * block the UI thread.
 */
object CacheIO {

    sealed class LoadResult<out T> {
        data class Value<T>(val data: T, val fromCache: Boolean = false) : LoadResult<T>()
        data class Error<T>(val message: String) : LoadResult<T>()
    }

    suspend inline fun <reified T> load(
        cache: CacheRepo,
        json: Json,
        key: String,
        force: Boolean = false,
        ttlMs: Long = 30_000L,
        crossinline fetch: suspend () -> T
    ): LoadResult<T> {
        val serializer = kotlinx.serialization.serializer<T>()

        val memory = DataCache.get<T>(key)
        if (!force && memory != null && DataCache.ageMs(key) <= ttlMs) {
            return LoadResult.Value(memory, fromCache = true)
        }

        return try {
            val value = withContext(Dispatchers.Default) { fetch() }
            DataCache.put(key, value)
            runCatching {
                withContext(Dispatchers.Default) {
                    cache.put(key, json.encodeToString(serializer, value))
                }
            }
            LoadResult.Value(value)
        } catch (e: Exception) {
            if (memory != null) {
                LoadResult.Value(memory, fromCache = true)
            } else {
                val stored = runCatching { cache.get(key) }.getOrNull()
                val decoded = stored?.let {
                    withContext(Dispatchers.Default) {
                        runCatching { json.decodeFromString(serializer, it) }.getOrNull()
                    }
                }
                if (decoded != null) {
                    DataCache.put(key, decoded)
                    LoadResult.Value(decoded, fromCache = true)
                } else {
                    LoadResult.Error(e.message ?: "লোড ব্যর্থ")
                }
            }
        }
    }
}
