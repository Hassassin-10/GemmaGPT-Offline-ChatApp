package com.gemmgpt.app.rag

import com.gemmgpt.app.ai.EmbeddingEngine
import com.gemmgpt.app.domain.repository.KBRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Retriever embeds a user query, searches the vector store, and builds
 * a context string to inject into the LLM prompt.
 */
@Singleton
class Retriever @Inject constructor(
    private val embeddingEngine: EmbeddingEngine,
    private val vectorStore: VectorStore,
    private val kbRepository: KBRepository
) {
    companion object {
        private const val TOP_K = 5
        private const val MIN_SCORE = 0.3f // Minimum similarity threshold
        private const val MAX_CONTEXT_CHARS = 2000
    }

    /**
     * Retrieve relevant context for [query] from the knowledge base.
     * Returns an empty string if RAG is unavailable or no relevant chunks found.
     */
    suspend fun retrieveContext(query: String): String {
        if (!embeddingEngine.isModelAvailable()) return ""

        val queryVec = embeddingEngine.embed(query)
        val allEmbeddings = kbRepository.getAllEmbeddings()
        if (allEmbeddings.isEmpty()) return ""

        val results = vectorStore.search(queryVec, allEmbeddings, TOP_K)
            .filter { it.score >= MIN_SCORE }

        if (results.isEmpty()) return ""

        return buildString {
            append("## Relevant Knowledge Base Context\n\n")
            results.forEachIndexed { i, result ->
                append("**[${i + 1}]** ${result.embedding.chunkText}\n\n")
                if (length > MAX_CONTEXT_CHARS) {
                    append("...\n\n")
                    return@buildString
                }
            }
        }.trim()
    }
}
