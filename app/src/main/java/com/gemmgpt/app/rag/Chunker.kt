package com.gemmgpt.app.rag

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sliding window text chunker for RAG indexing.
 *
 * Splits documents into overlapping chunks:
 * - chunk size: ~512 words (tokens approximated by whitespace split)
 * - overlap:    64 words
 */
@Singleton
class Chunker @Inject constructor() {

    companion object {
        private const val CHUNK_SIZE = 512
        private const val OVERLAP = 64
    }

    /**
     * Split [text] into overlapping chunks.
     * @return List of chunk strings
     */
    fun chunk(text: String): List<String> {
        if (text.isBlank()) return emptyList()

        val words = text.trim().split(Regex("\\s+"))
        if (words.size <= CHUNK_SIZE) return listOf(text.trim())

        val chunks = mutableListOf<String>()
        var start = 0

        while (start < words.size) {
            val end = minOf(start + CHUNK_SIZE, words.size)
            chunks.add(words.subList(start, end).joinToString(" "))
            if (end == words.size) break
            start += CHUNK_SIZE - OVERLAP
        }

        return chunks
    }
}
