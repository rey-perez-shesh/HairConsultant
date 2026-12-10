package com.hairconsultant.app.data.remote.gemini

import android.util.Log
import com.hairconsultant.app.data.HairKnowledgeBase
import com.hairconsultant.app.data.HairKnowledgeBase.KnowledgeChunk
import kotlin.math.sqrt
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * The retrieval half of the AI consultant's retrieval-augmented generation: rather than handing
 * [com.hairconsultant.app.data.HairKnowledgeBase]'s whole reference text to Gemini on every turn,
 * this embeds each [HairKnowledgeBase.chunks] entry once, embeds the user's question, and returns
 * only the chunks whose meaning is closest to it — so [GeminiChatRepository] grounds its answer on
 * the few passages that are actually relevant.
 */
interface HairKnowledgeRetriever {
    suspend fun retrieve(query: String, topK: Int = DEFAULT_TOP_K): Result<List<String>>

    companion object {
        const val DEFAULT_TOP_K = 5
    }
}

/**
 * Produces embedding vectors. Swappable so retrieval logic is testable without a network call.
 * [embed] is for a question; [embedAll] for the knowledge passages, which a real model can do in
 * one request (and tune for being searched) instead of one request per passage.
 */
fun interface TextEmbedder {
    suspend fun embed(text: String): FloatArray

    suspend fun embedAll(texts: List<String>): List<FloatArray> = texts.map { embed(it) }
}

class GeminiHairKnowledgeRetriever(
    private val embedder: TextEmbedder = HttpGeminiTextEmbedder(),
    private val chunks: List<KnowledgeChunk> = HairKnowledgeBase.chunks
) : HairKnowledgeRetriever {

    private val mutex = Mutex()
    private var chunkEmbeddings: List<FloatArray>? = null

    override suspend fun retrieve(query: String, topK: Int): Result<List<String>> = runCatching {
        val embeddings = chunkEmbeddings ?: mutex.withLock {
            chunkEmbeddings ?: embedder.embedAll(chunks.map { it.text }).also { vectors ->
                check(vectors.size == chunks.size) { "Got ${vectors.size} embeddings for ${chunks.size} passages" }
                chunkEmbeddings = vectors
                Log.i(TAG, "Indexed ${chunks.size} knowledge passages")
            }
        }
        val queryEmbedding = embedder.embed(query)
        chunks.indices
            .sortedByDescending { cosineSimilarity(queryEmbedding, embeddings[it]) }
            .take(topK)
            .map { chunks[it].text }
    }

    internal companion object {
        const val TAG = "HairKnowledge"

        fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
            var dot = 0f
            var normA = 0f
            var normB = 0f
            for (i in a.indices) {
                dot += a[i] * b[i]
                normA += a[i] * a[i]
                normB += b[i] * b[i]
            }
            return if (normA == 0f || normB == 0f) 0f else dot / (sqrt(normA) * sqrt(normB))
        }
    }
}

/**
 * Turns text into vectors with Gemini's gemini-embedding-001 (text-embedding-004, used before, was
 * shut down by Google in January 2026). Passages are embedded in one batchEmbedContents request,
 * tuned as documents to be searched; a question is embedded on its own, tuned as a search query.
 * Both ask for 768 numbers, one of the sizes Google recommends, which keeps the reply small.
 */
class HttpGeminiTextEmbedder(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
) : TextEmbedder {

    override suspend fun embed(text: String): FloatArray {
        val body = embedRequest(text, QUERY_TASK).toString()
        val response = post("$MODEL:embedContent", body)
        val values = Json.parseToJsonElement(response).jsonObject["embedding"]
            ?.jsonObject?.get("values")?.jsonArray
            ?: error("Gemini embedding response had no values: $response")
        return values.toFloatArray()
    }

    override suspend fun embedAll(texts: List<String>): List<FloatArray> {
        if (texts.isEmpty()) return emptyList()
        val body = buildJsonObject {
            putJsonArray("requests") { texts.forEach { add(embedRequest(it, DOCUMENT_TASK)) } }
        }.toString()
        val response = post("$MODEL:batchEmbedContents", body)
        val embeddings = Json.parseToJsonElement(response).jsonObject["embeddings"]?.jsonArray
            ?: error("Gemini batch embedding response had no embeddings: $response")
        return embeddings.map { embedding ->
            embedding.jsonObject["values"]?.jsonArray?.toFloatArray()
                ?: error("Gemini batch embedding had an entry without values")
        }
    }

    private suspend fun post(modelAndMethod: String, body: String): String {
        check(GeminiEndpoint.isConfigured) { GeminiEndpoint.NOT_CONFIGURED_MESSAGE }
        return httpClient.awaitBody(GeminiEndpoint.post(modelAndMethod, body))
    }

    private fun embedRequest(text: String, taskType: String): JsonObject = buildJsonObject {
        put("model", "models/$MODEL")
        put("content", buildJsonObject { putJsonArray("parts") { add(buildJsonObject { put("text", text) }) } })
        put("taskType", taskType)
        put("outputDimensionality", DIMENSIONS)
    }

    private fun JsonArray.toFloatArray(): FloatArray = FloatArray(size) { this[it].jsonPrimitive.float }

    private companion object {
        const val MODEL = "gemini-embedding-001"
        const val DOCUMENT_TASK = "RETRIEVAL_DOCUMENT"
        const val QUERY_TASK = "RETRIEVAL_QUERY"
        const val DIMENSIONS = 768
    }
}
