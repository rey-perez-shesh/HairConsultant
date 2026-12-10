package com.hairconsultant.app.data.remote.gemini

import com.google.firebase.FirebaseNetworkException
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Why an AI request failed, in one short sentence for the people using the app, ending in what to
 * do. Never a status code or the service's raw reply: those belong in the log, not the chat.
 */
fun friendlyAiProblem(error: Throwable): String = when {
    error is GeminiHttpException && error.code == 429 ->
        "Lots of questions are coming in right now, so give it a minute and try again."
    error is GeminiHttpException && error.code == 401 ->
        "Your sign-in has expired. Log out and back in, then try again."
    error is GeminiHttpException ->
        "The AI service isn't available right now. Please try again a little later."
    error is SocketTimeoutException ->
        "The connection is too slow right now. Check your internet and try again."
    error is IOException || error is FirebaseNetworkException ->
        "I can't reach the internet right now. Check your connection and try again."
    else ->
        "The AI service isn't available right now. Please try again a little later."
}

/** True when [error] is the connection or the AI service failing, rather than something about the photo itself. */
fun isConnectionOrServiceProblem(error: Throwable): Boolean =
    error is IOException || error is FirebaseNetworkException
