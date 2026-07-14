package com.gemmgpt.app.rag

import com.gemmgpt.app.domain.model.Embedding
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

data class EmbeddingResult(
    val embedding: Embedding,
    val score: Float
)

/**
 * VectorStore performs cosine similarity search over all stored embeddings.
 *
 * Operates entirely in-memory on the retrieved embedding set.
 * For large corpora (>100k chunks), consider an HNSW or annoy index.
 */
@Singleton
class VectorStore @Inject constructor() {

    /**
     * Search for the top-K most similar embeddings to [queryVector].
     *
     * @param queryVector  L2-normalized query embedding (384-dim from MiniLM)
     * @param embeddings   All stored embeddings from Room
     * @param topK         Number of results to return
     * @return             Ranked list of [EmbeddingResult] by descending cosine score
     */
    fun search(
        queryVector: FloatArray,
        embeddings: List<Embedding>,
        topK: Int = 5
    ): List<EmbeddingResult> {
        if (embeddings.isEmpty()) return emptyList()

        val qNorm = l2Norm(queryVector)
        if (qNorm == 0f) return emptyList()

        return embeddings
            .map { emb ->
                val score = cosineSimilarity(queryVector, emb.vector, qNorm)
                EmbeddingResult(emb, score)
            }
            .sortedByDescending { it.score }
            .take(topK)
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray, aNorm: Float): Float {
        if (a.size != b.size) return 0f
        val dot = a.indices.sumOf { (a[it] * b[it]).toDouble() }.toFloat()
        val bNorm = l2Norm(b)
        return if (bNorm == 0f) 0f else dot / (aNorm * bNorm)
    }

    private fun l2Norm(v: FloatArray): Float =
        sqrt(v.sumOf { it.toDouble() * it }.toFloat())
}
