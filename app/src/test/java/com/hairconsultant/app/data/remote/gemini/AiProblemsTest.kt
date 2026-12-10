package com.hairconsultant.app.data.remote.gemini

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What people see when an AI request fails: a plain sentence, never the service's raw reply. */
class AiProblemsTest {

    private val creditsGone = GeminiHttpException(
        402,
        """{"error":{"code":402,"message":"Your prepayment credits are depleted.","status":"RESOURCE_EXHAUSTED"}}"""
    )

    @Test
    fun aBillingOrServerFailureSaysTheServiceIsUnavailable() {
        val message = friendlyAiProblem(creditsGone)
        assertEquals("The AI service isn't available right now. Please try again a little later.", message)
        assertEquals(message, friendlyAiProblem(GeminiHttpException(500, "boom")))
        assertEquals(message, friendlyAiProblem(IllegalStateException("not configured")))
    }

    @Test
    fun neverShowsCodesOrTheRawReply() {
        listOf(creditsGone, GeminiHttpException(429, "{}"), GeminiHttpException(401, "{}"), UnknownHostException("x"))
            .map(::friendlyAiProblem)
            .forEach { message ->
                assertFalse(message, Regex("""\d{3}|\{|error|RESOURCE""", RegexOption.IGNORE_CASE).containsMatchIn(message))
            }
    }

    @Test
    fun saysWhatToDoForEachKindOfFailure() {
        assertTrue(friendlyAiProblem(GeminiHttpException(429, "{}")).contains("give it a minute"))
        assertTrue(friendlyAiProblem(GeminiHttpException(401, "{}")).contains("Log out and back in"))
        assertTrue(friendlyAiProblem(UnknownHostException("generativelanguage.googleapis.com")).contains("internet"))
        assertTrue(friendlyAiProblem(SocketTimeoutException()).contains("too slow"))
    }

    @Test
    fun tellsConnectionProblemsApartFromPhotoProblems() {
        assertTrue(isConnectionOrServiceProblem(creditsGone))
        assertTrue(isConnectionOrServiceProblem(IOException("reset")))
        assertFalse(isConnectionOrServiceProblem(IllegalArgumentException("no face")))
    }
}
