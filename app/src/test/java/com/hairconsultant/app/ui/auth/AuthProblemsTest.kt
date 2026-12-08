package com.hairconsultant.app.ui.auth

import com.hairconsultant.app.data.remote.firebase.AuthException
import com.hairconsultant.app.data.remote.firebase.AuthFailure
import com.hairconsultant.app.domain.model.Gender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AuthProblemsTest {

    private val goodPassword = "Haircut#24"

    @Test
    fun `a blank email is named before the password`() {
        assertEquals(AuthField.EMAIL, loginFieldProblem("  ", "")?.field)
    }

    @Test
    fun `a mistyped email is caught before asking Firebase`() {
        assertEquals(AuthField.EMAIL, loginFieldProblem("ana.gmail.com", "x")?.field)
    }

    @Test
    fun `an empty password is named under the password`() {
        assertEquals(AuthField.PASSWORD, loginFieldProblem("ana@gmail.com", "")?.field)
    }

    @Test
    fun `filled-in login fields pass`() {
        assertNull(loginFieldProblem(" ana@gmail.com ", "anything"))
    }

    @Test
    fun `wrong credentials offer a reset and an account`() {
        val problem = loginProblem(AuthException(AuthFailure.WRONG_CREDENTIALS, "Wrong email or password."))
        assertEquals(AuthField.PASSWORD, problem.field)
        assertEquals("Wrong email or password.", problem.message)
        assertEquals(listOf(AuthFix.RESET_PASSWORD, AuthFix.CREATE_ACCOUNT), problem.fixes)
    }

    @Test
    fun `a network failure belongs to no field and has no fix`() {
        val problem = loginProblem(AuthException(AuthFailure.NETWORK, "No connection."))
        assertNull(problem.field)
        assertEquals(emptyList<AuthFix>(), problem.fixes)
    }

    @Test
    fun `an unknown error still has a message`() {
        assertEquals("Couldn't log in. Try again.", loginProblem(RuntimeException()).message)
    }

    @Test
    fun `an email already in use offers logging in instead`() {
        val problem = registerProblem(AuthException(AuthFailure.EMAIL_IN_USE, "An account already uses this email."))
        assertEquals(AuthField.EMAIL, problem.field)
        assertEquals(listOf(AuthFix.LOG_IN), problem.fixes)
    }

    @Test
    fun `a password Firebase finds weak goes under the password`() {
        assertEquals(AuthField.PASSWORD, registerProblem(AuthException(AuthFailure.WEAK_PASSWORD, "Too weak.")).field)
    }

    @Test
    fun `step 1 names the first unmet password rule`() {
        val problem = accountStepProblem("ana@gmail.com", "short", "short")
        assertEquals(AuthField.PASSWORD, problem?.field)
        assertEquals(passwordRules("short").first { !it.met }.error, problem?.message)
    }

    @Test
    fun `step 1 catches a confirmation that doesn't match`() {
        assertEquals(AuthField.CONFIRM_PASSWORD, accountStepProblem("ana@gmail.com", goodPassword, "Haircut#25")?.field)
    }

    @Test
    fun `step 1 passes with good details`() {
        assertNull(accountStepProblem("ana@gmail.com", goodPassword, goodPassword))
    }

    @Test
    fun `step 2 needs a birthday, not in the future, and a gender`() {
        val today = LocalDate.of(2026, 12, 8)
        assertEquals(AuthField.BIRTHDAY, aboutStepProblem(null, Gender.entries.first(), today)?.field)
        assertEquals(AuthField.BIRTHDAY, aboutStepProblem(today.plusDays(1).toEpochDay(), Gender.entries.first(), today)?.field)
        assertEquals(AuthField.GENDER, aboutStepProblem(today.minusYears(20).toEpochDay(), null, today)?.field)
        assertNull(aboutStepProblem(today.toEpochDay(), Gender.entries.first(), today))
    }

    @Test
    fun `strength is empty, then weak until every rule is met`() {
        assertNull(passwordStrength(""))
        assertEquals(PasswordStrength.WEAK, passwordStrength("abc"))
        assertEquals(PasswordStrength.WEAK, passwordStrength("averylongpasswordwithoutrules"))
    }

    @Test
    fun `a usable password is good, and strong from 12 characters`() {
        assertEquals(PasswordStrength.GOOD, passwordStrength(goodPassword))
        assertEquals(PasswordStrength.STRONG, passwordStrength("Haircut#2024!"))
    }
}
