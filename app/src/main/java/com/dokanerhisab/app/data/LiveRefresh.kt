package com.dokanerhisab.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Incremented when the app returns to the foreground. Screens observe this tick and
 * refetch, so data changed on the server while the app was in the background shows up
 * without needing a manual refresh.
 */
object LiveRefresh {
    private val _tick = MutableStateFlow(0)
    val tick: StateFlow<Int> = _tick.asStateFlow()

    fun bump() {
        _tick.value++
    }
}
