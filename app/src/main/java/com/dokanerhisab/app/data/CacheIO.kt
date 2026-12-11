package com.dokanerhisab.app.data

import kotlinx.serialization.json.Json

/** Cache-first loader: try network, fall back to the Room JSON cache on failure. */
object CacheIO {

    sealed class LoadResult<out T> {
        data class Value<T>(val data: T) : LoadResult<T>()
        data class FromCache<T>(val data: T) : LoadResult<T>()
        data class Error<T>(val message: String) : LoadResult<T>()
    }

    suspend inline fun <reified T> load(
        cache: CacheRepo,
        json: Json,
        key: String,
        fetch: suspend () -> T
    ): LoadResult<T> {
        val serializer = kotlinx.serialization.serializer<T>()
        return try {
            val v = fetch()
            runCatching { cache.put(key, json.encodeToString(serializer, v)) }
            LoadResult.Value(v)
        } catch (e: Exception) {
            val cached = runCatching { cache.get(key) }.getOrNull()
            if (cached != null) {
                val decoded = runCatching { json.decodeFromString(serializer, cached) }.getOrNull()
                if (decoded != null) LoadResult.FromCache(decoded) else LoadResult.Error(e.message ?: "লোড ব্যর্থ")
            } else {
                LoadResult.Error(e.message ?: "লোড ব্যর্থ")
            }
        }
    }
}