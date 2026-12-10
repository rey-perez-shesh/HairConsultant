package com.hairconsultant.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hairconsultant.app.data.local.EmailMemory
import com.hairconsultant.app.data.remote.firebase.AuthRepository
import com.hairconsultant.app.data.repository.UserRepository
import com.hairconsultant.app.domain.model.Gender
import com.hairconsultant.app.domain.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Sign-up is two short steps instead of one long form. */
enum class RegisterStep { ACCOUNT, ABOUT }

data class RegisterUiState(
    val step: RegisterStep = RegisterStep.ACCOUNT,
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val birthdayEpochDay: Long? = null,
    val gender: Gender? = null,
    val isLoading: Boolean = false,
    /** What stops the next step: shown under the field it's about, with its fixes. */
    val problem: AuthProblem? = null,
    val isRegistered: Boolean = false,
    /**
     * Set when the account was created but its profile couldn't be saved to Firestore; shown
     * before leaving the screen. The profile is kept on this device and uploaded at next login.
     */
    val profileSyncWarning: String? = null
)

class RegisterViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val emailMemory: EmailMemory,
    /** The email typed on the login page, so it needn't be typed twice. */
    initialEmail: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState(email = initialEmail?.trim().orEmpty()))
    val uiState: StateFlow<RegisterUiState> = _uiState

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, problem = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, problem = null) }
    fun onConfirmPasswordChange(value: String) = _uiState.update { it.copy(confirmPassword = value, problem = null) }
    fun onBirthdaySelected(epochDay: Long) = _uiState.update { it.copy(birthdayEpochDay = epochDay, problem = null) }
    fun onGenderSelected(gender: Gender) = _uiState.update { it.copy(gender = gender, problem = null) }

    /** From the sign-in details to "About you", once they're all right. */
    fun next() {
        val state = _uiState.value
        val problem = accountStepProblem(state.email, state.password, state.confirmPassword)
        _uiState.update { if (problem != null) it.copy(problem = problem) else it.copy(step = RegisterStep.ABOUT, problem = null) }
    }

    /** Back from "About you" to the sign-in details; false on the first step, where Back leaves. */
    fun back(): Boolean {
        if (_uiState.value.step == RegisterStep.ACCOUNT || _uiState.value.isLoading) return false
        _uiState.update { it.copy(step = RegisterStep.ACCOUNT, problem = null) }
        return true
    }

    fun register() {
        val state = _uiState.value
        if (state.isLoading) return
        accountStepProblem(state.email, state.password, state.confirmPassword)?.let { problem ->
            _uiState.update { it.copy(step = RegisterStep.ACCOUNT, problem = problem) }
            return
        }
        aboutStepProblem(state.birthdayEpochDay, state.gender)?.let { problem ->
            _uiState.update { it.copy(problem = problem) }
            return
        }
        val email = state.email.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, problem = null) }
            val result = authRepository.register(email, state.password)
            var profileSyncWarning: String? = null
            result.onSuccess { authUser ->
                emailMemory.remember(email)
                userRepository.save(
                    User(
                        id = authUser.uid,
                        email = authUser.email,
                        username = authUser.email.substringBefore("@"),
                        birthdayEpochDay = state.birthdayEpochDay ?: 0L,
                        gender = state.gender ?: Gender.PREFER_NOT_TO_SAY,
                        createdAtEpochMillis = System.currentTimeMillis()
                    )
                ).onFailure { error ->
                    android.util.Log.w("Register", "Profile save to the cloud failed", error)
                    profileSyncWarning = "Your account was created, but your profile couldn't be saved to the " +
                        "cloud just now. It's kept on this phone and will be uploaded automatically " +
                        "the next time you log in here."
                }
                // Firebase signs the new user in automatically; sign back out so registration
                // lands on the login page instead of skipping straight into the app.
                authRepository.logout()
            }
            val problem = result.exceptionOrNull()?.let(::registerProblem)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRegistered = result.isSuccess,
                    profileSyncWarning = profileSyncWarning,
                    problem = problem,
                    // A problem with the email or password is shown on the step that has those fields.
                    step = if (problem?.field in ACCOUNT_FIELDS) RegisterStep.ACCOUNT else it.step
                )
            }
        }
    }

    private companion object {
        val ACCOUNT_FIELDS = setOf(AuthField.EMAIL, AuthField.PASSWORD, AuthField.CONFIRM_PASSWORD)
    }
}

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Something@domain.tld, ignoring surrounding spaces: the check Register and the password reset share. */
fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

/** One password requirement: [label] for the live checklist, [error] for the message on submit. */
data class PasswordRule(val label: String, val error: String, val met: Boolean)

/** The requirements in the order they're reported, so the checklist and the submit check can't disagree. */
fun passwordRules(password: String): List<PasswordRule> = listOf(
    PasswordRule("8+ characters", "Password must be at least 8 characters.", password.length >= 8),
    PasswordRule("Uppercase", "Password must contain at least one uppercase letter.", password.any { it.isUpperCase() }),
    PasswordRule("Lowercase", "Password must contain at least one lowercase letter.", password.any { it.isLowerCase() }),
    PasswordRule("Number", "Password must contain at least one number.", password.any { it.isDigit() }),
    PasswordRule("Symbol", "Password must contain at least one special character.", password.any { !it.isLetterOrDigit() })
)
