package com.hairconsultant.app.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether this phone has shown the three-page intro, which comes once, after the first sign-in. */
class IntroPreference(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _seen = MutableStateFlow(prefs.getBoolean(KEY_SEEN, false))
    val seen: StateFlow<Boolean> = _seen.asStateFlow()

    fun markSeen() {
        prefs.edit().putBoolean(KEY_SEEN, true).apply()
        _seen.value = true
    }

    private companion object {
        const val PREFS_NAME = "intro"
        const val KEY_SEEN = "seen"
    }
}
