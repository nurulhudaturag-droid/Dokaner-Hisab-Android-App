package com.dokanerhisab.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/** One cached dataset per key (the serialized JSON of an API response). */
@Entity(tableName = "cache")
data class CacheEntity(
    @PrimaryKey val key: String,
    val json: String,
    val updated_at: Long
)

/** A queued offline entry mutation awaiting sync to the server. */
@Entity(tableName = "pending_mutations")
data class PendingMutationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "create" or "update" */
    val kind: String,
    /** server entry id for updates; null for creates */
    val entryId: Long? = null,
    val payloadJson: String,
    /** "queued" | "failed" */
    val status: String = "queued",
    val created_at: Long = System.currentTimeMillis(),
    val retries: Int = 0,
    val last_error: String? = null
)