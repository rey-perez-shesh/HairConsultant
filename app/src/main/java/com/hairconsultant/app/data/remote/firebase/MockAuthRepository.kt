package com.hairconsultant.app.data.remote.firebase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

/** In-memory stand-in for [FirebaseAuthRepository], used until a Firebase project is attached. */
class MockAuthRepository : AuthRepository {

    private val registeredUsers = mutableMapOf<String, String>() // email -> password
    private val _currentUser = MutableStateFlow<AuthUser?>(null)
    override val currentUser: StateFlow<AuthUser?> = _currentUser

    override suspend fun login(email: String, password: String): Result<AuthUser> {
        delay(400) // simulate network round trip
        val storedPassword = registeredUsers[email]
        return if (storedPassword != null && storedPassword == password) {
            val user = AuthUser(uid = email, email = email)
            _currentUser.value = user
            Result.success(user)
        } else {
            Result.failure(AuthException(AuthFailure.WRONG_CREDENTIALS, "Wrong email or password."))
        }
    }

    override suspend fun register(email: String, password: String): Result<AuthUser> {
        delay(400)
        if (registeredUsers.containsKey(email)) {
            return Result.failure(AuthException(AuthFailure.EMAIL_IN_USE, "An account already uses this email."))
        }
        registeredUsers[email] = password
        val user = AuthUser(uid = UUID.randomUUID().toString(), email = email)
        _currentUser.value = user
        return Result.success(user)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        delay(400)
        return Result.success(Unit)
    }

    override fun logout() {
        _currentUser.value = null
    }
}
