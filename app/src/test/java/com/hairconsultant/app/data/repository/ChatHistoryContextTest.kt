package com.hairconsultant.app.data.repository

import com.hairconsultant.app.data.local.dao.ChatSummaryDao
import com.hairconsultant.app.data.local.entity.ChatSummaryEntity
import com.hairconsultant.app.data.remote.gemini.ExtractedPreferences
import com.hairconsultant.app.data.remote.gemini.GeminiChatRepository
import com.hairconsultant.app.data.remote.gemini.RankedHaircuts
import com.hairconsultant.app.domain.model.ChatMessage
import com.hairconsultant.app.domain.model.ChatSender
import com.hairconsultant.app.domain.model.Haircut
import java.io.IOException
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** How the reply context folds older messages into the summary: in batches, so most replies cost one AI call. */
class ChatHistoryContextTest {

    private val summaries = FakeSummaryDao()
    private val gemini = FakeGemini()
    private val repository = ChatHistoryRepositoryImpl(
        chatMessageDao = unused(),
        chatSummaryDao = summaries,
        haircutDao = unused(),
        remote = unused(),
        geminiChatRepository = gemini
    )

    private fun history(count: Int) = (1..count).map {
        ChatMessage(id = "m$it", sender = if (it % 2 == 1) ChatSender.USER else ChatSender.BOT, text = "message $it")
    }

    private fun ids(messages: List<ChatMessage>) = messages.map { it.id }

    private fun context(count: Int) = runBlocking { repository.conversationContextForReply("u1", history(count)) }

    @Test
    fun `a short conversation is replayed whole with no summary call`() {
        val context = context(20)
        assertNull(context.summary)
        assertEquals(ids(history(20)), ids(context.recentMessages))
        assertEquals(0, gemini.summaryCalls.size)
    }

    @Test
    fun `messages past the window wait for a full batch, replayed verbatim meanwhile`() {
        val context = context(28)
        assertNull(context.summary)
        assertEquals(ids(history(28)), ids(context.recentMessages))
        assertEquals(0, gemini.summaryCalls.size)
    }

    @Test
    fun `a full batch is folded into the summary in one call`() {
        val context = context(30)
        assertEquals(listOf(ids(history(10))), gemini.summaryCalls.map(::ids))
        assertEquals("summary of m1..m10", context.summary)
        assertEquals(ids(history(30).drop(10)), ids(context.recentMessages))
        assertEquals(10, summaries.stored?.summarizedThroughCount)
    }

    @Test
    fun `after a summary the next messages wait for the next batch`() {
        summaries.stored = ChatSummaryEntity("u1", "earlier facts", summarizedThroughCount = 10, updatedAtEpochMillis = 0)
        val waiting = context(36)
        assertEquals("earlier facts", waiting.summary)
        assertEquals(ids(history(36).drop(10)), ids(waiting.recentMessages))
        assertEquals(0, gemini.summaryCalls.size)

        val folded = context(40)
        assertEquals(listOf(ids(history(20).drop(10))), gemini.summaryCalls.map(::ids))
        assertEquals(ids(history(40).drop(20)), ids(folded.recentMessages))
        assertEquals(20, summaries.stored?.summarizedThroughCount)
    }

    @Test
    fun `a failed summary keeps the old one and replays the unfolded messages`() {
        summaries.stored = ChatSummaryEntity("u1", "earlier facts", summarizedThroughCount = 10, updatedAtEpochMillis = 0)
        gemini.failSummaries = true
        val context = context(40)
        assertEquals("earlier facts", context.summary)
        assertEquals(ids(history(40).drop(10)), ids(context.recentMessages))
        assertEquals(10, summaries.stored?.summarizedThroughCount)
    }

    private class FakeSummaryDao : ChatSummaryDao {
        var stored: ChatSummaryEntity? = null
        override suspend fun get(userId: String) = stored
        override suspend fun upsert(summary: ChatSummaryEntity) {
            stored = summary
        }
        override suspend fun clear(userId: String) {
            stored = null
        }
    }

    private class FakeGemini : GeminiChatRepository {
        val summaryCalls = mutableListOf<List<ChatMessage>>()
        var failSummaries = false

        override suspend fun summarizeConversation(previousSummary: String?, newMessages: List<ChatMessage>): Result<String> {
            summaryCalls += newMessages
            return if (failSummaries) {
                Result.failure(IOException("busy"))
            } else {
                Result.success("summary of ${newMessages.first().id}..${newMessages.last().id}")
            }
        }

        override suspend fun reply(
            conversation: List<ChatMessage>,
            userMessage: String,
            context: String,
            conversationSummary: String?
        ): Result<String> = error("not used here")

        override suspend fun extractPreferences(conversation: List<ChatMessage>): Result<ExtractedPreferences> =
            error("not used here")

        override suspend fun rankHaircuts(
            consultation: List<ChatMessage>,
            conversationSummary: String?,
            userProfile: String,
            candidates: List<Haircut>,
            pickCount: Int
        ): Result<RankedHaircuts> = error("not used here")
    }

    private companion object {
        /** A stand-in for a dependency these tests never reach; any call fails the test loudly. */
        inline fun <reified T : Any> unused(): T =
            Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
                error("${T::class.java.simpleName}.${method.name} isn't used here")
            } as T
    }
}
