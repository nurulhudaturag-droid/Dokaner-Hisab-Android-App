package com.dokanerhisab.app.data

import com.dokanerhisab.app.data.db.CacheDao
import com.dokanerhisab.app.data.db.CacheEntity

/** Stores whole API-response datasets as JSON keyed by a string, for instant offline read. */
class CacheRepo(private val dao: CacheDao) {
    suspend fun put(key: String, json: String) {
        dao.upsert(CacheEntity(key, json, System.currentTimeMillis()))
    }

    suspend fun get(key: String): String? = dao.get(key)
}