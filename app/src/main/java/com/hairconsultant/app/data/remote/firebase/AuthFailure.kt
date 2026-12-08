package com.hairconsultant.app.data.remote.firebase

/** What went wrong with a login or sign-up, so the screen can point at the right field and offer the right fix. */
enum class AuthFailure {
    /** Wrong email or password. Firebase doesn't say which, so it never reveals who has an account. */
    WRONG_CREDENTIALS,
    EMAIL_IN_USE,
    WEAK_PASSWORD,
    INVALID_EMAIL,
    NETWORK,
    TOO_MANY_TRIES,
    OTHER
}

/** A failed [AuthRepository.login] or [AuthRepository.register]; [message] is already fit to show. */
class AuthException(val failure: AuthFailure, message: String, cause: Throwable? = null) : Exception(message, cause)
