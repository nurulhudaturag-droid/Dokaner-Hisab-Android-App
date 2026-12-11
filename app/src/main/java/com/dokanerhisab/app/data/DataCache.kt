package com.dokanerhisab.app.data

import java.util.concurrent.ConcurrentHashMap

/**
 * Process-wide decoded-response cache. Screens read the last value synchronously on
 * composition so a bottom-nav tab renders instantly instead of showing a spinner.
 * Cleared after mutations so the next visit reflects fresh server state.
 */
object DataCache {

    private class Slot {
        @Volatile var value: Any? = null
        @Volatile var updatedAt: Long = 0L
    }

    private val slots = ConcurrentHashMap<String, Slot>()

    private const val MAX_ENTRIES = 200

    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: String): T? = slots[key]?.value as? T

    fun ageMs(key: String): Long {
        val at = slots[key]?.updatedAt ?: 0L
        return if (at == 0L) Long.MAX_VALUE else (System.currentTimeMillis() - at).coerceAtLeast(0L)
    }

    fun <T> put(key: String, value: T) {
        if (slots.size >= MAX_ENTRIES && !slots.containsKey(key)) {
            slots.entries.sortedBy { it.value.updatedAt }
                .take(MAX_ENTRIES / 2)
                .forEach { slots.remove(it.key) }
        }
        val slot = slots.getOrPut(key) { Slot() }
        slot.value = value
        slot.updatedAt = System.currentTimeMillis()
    }

    fun invalidate(vararg prefixes: String) {
        if (prefixes.isEmpty()) return
        slots.keys.filter { key -> prefixes.any { key.startsWith(it) } }
            .forEach { slots.remove(it) }
    }

    fun clear() = slots.clear()
}
