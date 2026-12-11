package com.dokanerhisab.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Lightweight synchronous preferences backed by SharedPreferences, exposed as StateFlow.
 * Holds the server base URL, the persisted session/csrf cookies, and appearance flags.
 */
class Prefs private constructor(private val sp: SharedPreferences) {

    private val _baseUrl = MutableStateFlow(sp.getString(KEY_BASE, null))
    val baseUrl: StateFlow<String?> = _baseUrl

    private val _session = MutableStateFlow(sp.getString(KEY_SESSION, null))
    val session: StateFlow<String?> = _session

    private val _csrf = MutableStateFlow(sp.getString(KEY_CSRF, null))
    val csrf: StateFlow<String?> = _csrf

    private val _username = MutableStateFlow(sp.getString(KEY_USER, null))
    val username: StateFlow<String?> = _username

    private val _theme = MutableStateFlow(sp.getString(KEY_THEME, "light") ?: "light")
    val theme: StateFlow<String> = _theme

    private val _themeColor = MutableStateFlow(sp.getString(KEY_THEME_COLOR, "emerald") ?: "emerald")
    val themeColor: StateFlow<String> = _themeColor

    private val _bnDigits = MutableStateFlow(sp.getBoolean(KEY_BN, false))
    val bnDigits: StateFlow<Boolean> = _bnDigits

    private val _privacy = MutableStateFlow(sp.getBoolean(KEY_PRIVACY, false))
    val privacy: StateFlow<Boolean> = _privacy

    // Synchronous reads (used by the OkHttp interceptor on a background thread).
    fun baseUrlNow(): String? = sp.getString(KEY_BASE, null)
    fun sessionNow(): String? = sp.getString(KEY_SESSION, null)
    fun csrfNow(): String? = sp.getString(KEY_CSRF, null)

    fun setBaseUrl(v: String?) {
        sp.edit().putString(KEY_BASE, v).apply()
        _baseUrl.value = v
    }

    fun setSession(v: String?) {
        if (v == null) sp.edit().remove(KEY_SESSION).apply() else sp.edit().putString(KEY_SESSION, v).apply()
        _session.value = v
    }

    fun setCsrf(v: String?) {
        if (v == null) sp.edit().remove(KEY_CSRF).apply() else sp.edit().putString(KEY_CSRF, v).apply()
        _csrf.value = v
    }

    fun setUsername(v: String?) {
        if (v == null) sp.edit().remove(KEY_USER).apply() else sp.edit().putString(KEY_USER, v).apply()
        _username.value = v
    }

    fun setTheme(v: String) {
        sp.edit().putString(KEY_THEME, v).apply()
        _theme.value = v
    }

    fun setThemeColor(v: String) {
        sp.edit().putString(KEY_THEME_COLOR, v).apply()
        _themeColor.value = v
    }

    fun setBnDigits(v: Boolean) {
        sp.edit().putBoolean(KEY_BN, v).apply()
        _bnDigits.value = v
    }

    fun setPrivacy(v: Boolean) {
        sp.edit().putBoolean(KEY_PRIVACY, v).apply()
        _privacy.value = v
    }

    fun lastUpdateCheck(): Long = sp.getLong(KEY_UPDATE_CHECK, 0L)

    fun setLastUpdateCheck(v: Long) {
        sp.edit().putLong(KEY_UPDATE_CHECK, v).apply()
    }

    fun clearAuth() {
        setSession(null)
        setCsrf(null)
        setUsername(null)
    }

    companion object {
        private const val FILE = "dh_prefs"
        private const val KEY_BASE = "base_url"
        private const val KEY_SESSION = "dh_session"
        private const val KEY_CSRF = "dh_csrf"
        private const val KEY_USER = "username"
        private const val KEY_THEME = "theme"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_BN = "bn_digits"
        private const val KEY_PRIVACY = "privacy"
        private const val KEY_UPDATE_CHECK = "update_checked_at"

        @Volatile
        private var instance: Prefs? = null

        fun get(context: Context): Prefs =
            instance ?: synchronized(this) {
                instance ?: Prefs(context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE))
                    .also { instance = it }
            }
    }
}