package com.hairconsultant.app.data.remote

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** When the offline bar shows: only after the connection has been gone a while, and gone again at once when it's back. */
class OfflineAfterTest {

    @Test
    fun onlineNeverShowsTheBar() = runBlocking {
        assertEquals(listOf(false), flowOf(true).offlineAfter(10.milliseconds).toList())
    }

    @Test
    fun startingOfflineShowsTheBarAfterTheGrace() = runBlocking {
        assertEquals(listOf(true), flowOf(false).offlineAfter(10.milliseconds).toList())
    }

    @Test
    fun goingOfflineShowsTheBar() = runBlocking {
        assertEquals(listOf(false, true), flowOf(true, false).offlineAfter(10.milliseconds).toList())
    }

    @Test
    fun aShortDropDoesNotFlashTheBar() = runBlocking {
        val handOver = flow {
            emit(true)
            emit(false)
            delay(20.milliseconds)
            emit(true)
        }
        assertEquals(listOf(false), handOver.offlineAfter(2.seconds).toList())
    }

    @Test
    fun comingBackOnlineHidesTheBarAtOnce() = runBlocking {
        val reconnect = flow {
            emit(false)
            delay(300.milliseconds)
            emit(true)
        }
        assertEquals(listOf(true, false), reconnect.offlineAfter(10.milliseconds).toList())
    }
}
