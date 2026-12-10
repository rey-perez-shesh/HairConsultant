package com.hairconsultant.app.data.remote.gemini

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyLanguageTest {

    @Test
    fun `English questions get English replies`() {
        listOf(
            "what hairstyle is good for me",
            "what are the hairstyle is good for me?",
            "What is a low fade?",
            "How often should I trim it?",
            "May I see a fade with a #2 on the sides?",
            "Thanks!",
            "",
        ).forEach { assertEquals(it, ReplyLanguage.ENGLISH, ReplyLanguage.of(it)) }
    }

    @Test
    fun `Tagalog and Taglish questions get Tagalog or Taglish replies`() {
        listOf(
            "ano ang low fade?",
            "Ano ang low fade?",
            "Pwede ba yung low fade sa round face ko?",
            "Bagay ba sa akin ang buzz cut?",
            "salamat po",
            "Is the low fade bagay sa akin?",
            "Gusto ko ng short hair",
        ).forEach { assertEquals(it, ReplyLanguage.TAGALOG, ReplyLanguage.of(it)) }
    }

    @Test
    fun `one Tagalog word in a long English sentence stays English`() {
        assertEquals(ReplyLanguage.ENGLISH, ReplyLanguage.of("I want a cut that is easy to style every morning, para quick"))
    }
}
