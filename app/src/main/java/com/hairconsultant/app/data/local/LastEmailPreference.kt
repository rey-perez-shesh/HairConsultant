package com.hairconsultant.app.data.local

import android.content.Context

/** The email last used to sign in, so the login page can fill it in. */
interface EmailMemory {
    val email: String?
    fun remember(email: String)
}

/**
 * The email last used to log in or sign up on this phone, so the login page can fill it in. Only
 * the address, never the password; kept after logging out, since that's when it's needed.
 */
class LastEmailPreference(context: Context) : EmailMemory {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override val email: String? get() = prefs.getString(KEY_EMAIL, null)

    override fun remember(email: String) {
        prefs.edit().putString(KEY_EMAIL, email.trim()).apply()
    }

    private companion object {
        const val PREFS_NAME = "sign_in"
        const val KEY_EMAIL = "last_email"
    }
}
