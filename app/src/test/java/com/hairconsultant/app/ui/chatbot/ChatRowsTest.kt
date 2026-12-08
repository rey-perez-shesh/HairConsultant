package com.hairconsultant.app.ui.chatbot

import com.hairconsultant.app.domain.model.ChatMessage
import com.hairconsultant.app.domain.model.ChatSender
import com.hairconsultant.app.domain.model.HairLength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class ChatRowsTest {

    private val zone: ZoneId = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 9)

    @Test
    fun aDayHeadingGoesBeforeTheFirstMessageOfEachDay() {
        val rows = chatRows(
            listOf(
                message("a", LocalDate.of(2026, 12, 7)),
                message("b", LocalDate.of(2026, 12, 8)),
                message("c", LocalDate.of(2026, 12, 8)),
                message("d", today)
            ),
            today,
            zone
        )
        assertEquals(
            listOf("day-a", "a", "day-b", "b", "c", "day-d", "d"),
            rows.map { it.key }
        )
        assertEquals("Yesterday", (rows[2] as ChatRow.Day).label)
        assertEquals("Today", (rows[5] as ChatRow.Day).label)
    }

    @Test
    fun aMessageWithoutATimeGetsNoHeading() {
        val rows = chatRows(listOf(message("a", null)), today, zone)
        assertEquals(listOf("a"), rows.map { it.key })
    }

    @Test
    fun olderDaysShowTheirDate() {
        assertEquals("Mon, Dec 7", dayLabel(LocalDate.of(2026, 12, 7), today, Locale.US))
        assertEquals("Dec 7, 2025", dayLabel(LocalDate.of(2025, 12, 7), today, Locale.US))
    }

    @Test
    fun upkeepFollowsTheCutsLength() {
        assertEquals("Trim every 4–6 weeks · little daily styling", upkeepFor(HairLength.SHORT))
        assertEquals(upkeepFor(HairLength.MEDIUM), upkeepFor(HairLength.LONG))
        assertNull(upkeepFor(HairLength.BALD))
    }

    private fun message(id: String, day: LocalDate?) = ChatMessage(
        id = id,
        sender = ChatSender.BOT,
        text = id,
        timestampEpochMillis = day?.atTime(10, 0)?.atZone(zone)?.toInstant()?.toEpochMilli() ?: 0L
    )
}
