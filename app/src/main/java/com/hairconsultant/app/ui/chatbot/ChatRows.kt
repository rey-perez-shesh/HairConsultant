package com.hairconsultant.app.ui.chatbot

import com.hairconsultant.app.domain.model.ChatMessage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One row of the chat list: a day heading ("Today") or a message. */
internal sealed interface ChatRow {
    val key: String

    data class Day(val label: String, override val key: String) : ChatRow

    data class Message(val message: ChatMessage) : ChatRow {
        override val key: String get() = message.id
    }
}

/**
 * The conversation as list rows, with a day heading before the first message of each day, since
 * the chat is kept between visits. A message without a time (0) gets no heading of its own.
 */
internal fun chatRows(messages: List<ChatMessage>, today: LocalDate, zone: ZoneId): List<ChatRow> {
    val rows = ArrayList<ChatRow>(messages.size + 4)
    var lastDay: LocalDate? = null
    for (message in messages) {
        val day = message.timestampEpochMillis.takeIf { it > 0L }
            ?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
        if (day != null && day != lastDay) {
            // Keyed by the message it heads, so it stays unique even if two runs share a day.
            rows += ChatRow.Day(dayLabel(day, today), key = "day-${message.id}")
            lastDay = day
        }
        rows += ChatRow.Message(message)
    }
    return rows
}

/** "Today", "Yesterday", else the date: "Mon, Dec 7" this year, "Dec 7, 2025" before it. */
internal fun dayLabel(day: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String = when (day) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> day.format(DateTimeFormatter.ofPattern(if (day.year == today.year) "EEE, MMM d" else "MMM d, yyyy", locale))
}
