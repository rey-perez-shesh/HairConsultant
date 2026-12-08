package com.hairconsultant.app.ui.auth

import com.hairconsultant.app.data.remote.firebase.AuthException
import com.hairconsultant.app.data.remote.firebase.AuthFailure
import com.hairconsultant.app.domain.model.Gender
import java.time.LocalDate

/** The field a problem is about, so the message shows under that field. */
enum class AuthField { EMAIL, PASSWORD, CONFIRM_PASSWORD, BIRTHDAY, GENDER }

/** A one-tap way out of a problem, shown as a link under its message. */
enum class AuthFix(val label: String) {
    RESET_PASSWORD("Reset password"),
    CREATE_ACCOUNT("Create an account"),
    LOG_IN("Log in instead")
}

/** What to tell the user: under [field] (or above the button when null), in plain words, with [fixes]. */
data class AuthProblem(val field: AuthField?, val message: String, val fixes: List<AuthFix> = emptyList())

/** Checked before asking Firebase, so a blank or mistyped field is named right away. */
fun loginFieldProblem(email: String, password: String): AuthProblem? = when {
    email.isBlank() -> AuthProblem(AuthField.EMAIL, "Enter your email.")
    !isValidEmail(email) -> AuthProblem(AuthField.EMAIL, "That email address isn't valid.")
    password.isEmpty() -> AuthProblem(AuthField.PASSWORD, "Enter your password.")
    else -> null
}

/**
 * A failed login. A wrong email and a wrong password look the same from Firebase (so it never
 * reveals who has an account), so both fixes are offered: reset the password, or sign up.
 */
fun loginProblem(error: Throwable): AuthProblem {
    val message = error.message ?: "Couldn't log in. Try again."
    return when ((error as? AuthException)?.failure) {
        AuthFailure.WRONG_CREDENTIALS -> AuthProblem(AuthField.PASSWORD, message, listOf(AuthFix.RESET_PASSWORD, AuthFix.CREATE_ACCOUNT))
        AuthFailure.INVALID_EMAIL -> AuthProblem(AuthField.EMAIL, message)
        AuthFailure.TOO_MANY_TRIES -> AuthProblem(null, message, listOf(AuthFix.RESET_PASSWORD))
        else -> AuthProblem(null, message)
    }
}

/** Sign-up step 1, the sign-in details: what stops it going on to step 2, if anything. */
fun accountStepProblem(email: String, password: String, confirmPassword: String): AuthProblem? {
    val unmetRule = passwordRules(password).firstOrNull { !it.met }
    return when {
        email.isBlank() -> AuthProblem(AuthField.EMAIL, "Enter your email.")
        !isValidEmail(email) -> AuthProblem(AuthField.EMAIL, "That email address isn't valid. It looks like name@gmail.com.")
        unmetRule != null -> AuthProblem(AuthField.PASSWORD, unmetRule.error)
        password != confirmPassword -> AuthProblem(AuthField.CONFIRM_PASSWORD, "Doesn't match the password above.")
        else -> null
    }
}

/** Sign-up step 2, about the user: what stops the account being created, if anything. */
fun aboutStepProblem(birthdayEpochDay: Long?, gender: Gender?, today: LocalDate = LocalDate.now()): AuthProblem? = when {
    birthdayEpochDay == null -> AuthProblem(AuthField.BIRTHDAY, "Pick your birthday.")
    birthdayEpochDay > today.toEpochDay() -> AuthProblem(AuthField.BIRTHDAY, "Your birthday can't be in the future.")
    gender == null -> AuthProblem(AuthField.GENDER, "Pick one, so Home opens on the styles for it.")
    else -> null
}

/** A failed sign-up. An email already in use gets "Log in instead". */
fun registerProblem(error: Throwable): AuthProblem {
    val message = error.message ?: "Couldn't create the account. Try again."
    return when ((error as? AuthException)?.failure) {
        AuthFailure.EMAIL_IN_USE -> AuthProblem(AuthField.EMAIL, message, listOf(AuthFix.LOG_IN))
        AuthFailure.INVALID_EMAIL -> AuthProblem(AuthField.EMAIL, message)
        AuthFailure.WEAK_PASSWORD -> AuthProblem(AuthField.PASSWORD, message)
        else -> AuthProblem(null, message)
    }
}

/** How strong a new password is, for the bar above the rules; [filled] of its 3 segments. */
enum class PasswordStrength(val label: String, val filled: Int) {
    WEAK("Weak", 1),
    GOOD("Good", 2),
    STRONG("Strong", 3)
}

/**
 * Null while empty. Weak until every rule is met (it can't be used yet), then Good, and Strong from
 * [STRONG_PASSWORD_LENGTH] characters, since length does the most against guessing.
 */
fun passwordStrength(password: String): PasswordStrength? = when {
    password.isEmpty() -> null
    passwordRules(password).any { !it.met } -> PasswordStrength.WEAK
    password.length >= STRONG_PASSWORD_LENGTH -> PasswordStrength.STRONG
    else -> PasswordStrength.GOOD
}

const val STRONG_PASSWORD_LENGTH = 12
