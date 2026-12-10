package com.hairconsultant.app.data.remote.gemini

import org.junit.Assert.assertEquals
import org.junit.Test

class PlainReplyTest {

    @Test
    fun `bold style names lose their asterisks`() {
        assertEquals(
            "the best choices are the Long Shag or Long Curtain Bangs because they add height.",
            "the best choices are the **Long Shag** or **Long Curtain Bangs** because they add height.".withoutMarkdown()
        )
    }

    @Test
    fun `italics, underscores and headings are cleaned too`() {
        assertEquals("a really sharp line", "a *really* sharp line".withoutMarkdown())
        assertEquals("ask for a Mid Fade", "ask for a __Mid Fade__".withoutMarkdown())
        assertEquals("Trim schedule\nEvery 3 weeks.", "## Trim schedule\nEvery 3 weeks.".withoutMarkdown())
    }

    @Test
    fun `plain text and barber terms stay as they are`() {
        listOf(
            "Ask for a #2 on the sides and a low fade.",
            "#2 guard is 6 mm.",
            "Use 2-3 drops; 5 * 2 = 10.",
            "A low fade suits a round face.",
            "",
        ).forEach { assertEquals(it, it.withoutMarkdown()) }
    }

    @Test
    fun `a stray pair of asterisks is dropped`() {
        assertEquals("Long Shag is great", "**Long Shag is great".withoutMarkdown())
    }
}
