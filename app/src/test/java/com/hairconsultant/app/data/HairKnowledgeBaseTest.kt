package com.hairconsultant.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The chatbot's knowledge: every passage findable, and small enough for one embedding request. */
class HairKnowledgeBaseTest {

    private val chunks = HairKnowledgeBase.chunks

    @Test
    fun everyPassageHasItsOwnTitleAndText() {
        assertEquals(chunks.size, chunks.map { it.title }.toSet().size)
        assertTrue(chunks.all { it.title.isNotBlank() && it.text.isNotBlank() })
    }

    @Test
    fun coversTheNewTopics() {
        val titles = chunks.joinToString(" ") { it.title }
        listOf("clipper guard", "fades and tapers", "Beard styles", "Beard care", "Hair products", "Scalp care", "Thinning hair", "Trim schedule")
            .forEach { topic -> assertTrue("missing: $topic", titles.contains(topic, ignoreCase = true)) }
    }

    @Test
    fun fitsInOneBatchEmbeddingRequest() {
        // Gemini embeds up to 100 texts per batch call, each up to 2,048 tokens (about 4 characters a token).
        assertTrue(chunks.size <= 100)
        assertTrue(chunks.all { it.text.length < 2_048 * 4 })
    }

    @Test
    fun healthPassagesPointToADermatologist() {
        chunks.filter { it.title.startsWith("Scalp care") || it.title.startsWith("Thinning hair") }
            .also { assertEquals(2, it.size) }
            .forEach { assertTrue(it.title, it.text.contains("dermatologist")) }
    }
}
