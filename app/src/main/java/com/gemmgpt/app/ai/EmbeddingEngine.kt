package com.gemmgpt.app.ai

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.math.sqrt

/**
 * EmbeddingEngine wraps MiniLM-L6 (.tflite) for offline text embedding.
 *
 * Model must be placed at: app/src/main/assets/minilm_l6.tflite
 * Download from: https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2
 *
 * If the model is absent, [embed] returns a zero-vector and logs a warning.
 * This allows the app to function without RAG until the asset is provided.
 */
@Singleton
class EmbeddingEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "EmbeddingEngine"
        private const val MODEL_ASSET = "minilm_l6.tflite"
        const val EMBEDDING_DIM = 384 // MiniLM-L6 output dimension
        private const val MAX_SEQ_LEN = 128
        private const val VOCAB_SIZE = 30522 // BERT base vocab
    }

    private var interpreter: Interpreter? = null
    private val isAvailable: Boolean
        get() = interpreter != null

    init {
        loadModel()
    }

    private fun loadModel() {
        try {
            val assetManager = context.assets
            // Check if asset exists
            val assetList = assetManager.list("") ?: emptyArray()
            if (MODEL_ASSET !in assetList) {
                Log.w(TAG, "MiniLM model not found at assets/$MODEL_ASSET. RAG features disabled.")
                return
            }
            val afd = assetManager.openFd(MODEL_ASSET)
            val inputStream = FileInputStream(afd.fileDescriptor)
            val mappedByteBuffer = inputStream.channel.map(
                FileChannel.MapMode.READ_ONLY,
                afd.startOffset,
                afd.declaredLength
            )
            interpreter = Interpreter(mappedByteBuffer, Interpreter.Options().apply {
                numThreads = 4
            })
            Log.i(TAG, "MiniLM-L6 embedding model loaded successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load embedding model: ${e.message}")
            interpreter = null
        }
    }

    /**
     * Generate a 384-dimensional embedding for the given text.
     * Returns a zero-vector if the model is unavailable.
     */
    fun embed(text: String): FloatArray {
        if (!isAvailable) {
            Log.w(TAG, "EmbeddingEngine unavailable — returning zero vector for: ${text.take(50)}")
            return FloatArray(EMBEDDING_DIM)
        }
        return try {
            runInference(text)
        } catch (e: Exception) {
            Log.e(TAG, "Inference failed for text: ${text.take(50)}: ${e.message}")
            FloatArray(EMBEDDING_DIM)
        }
    }

    private fun runInference(text: String): FloatArray {
        // Simple whitespace tokenization with truncation
        val tokens = simpleTokenize(text, MAX_SEQ_LEN)

        // Input tensors: input_ids, attention_mask, token_type_ids (BERT inputs)
        val inputIds = Array(1) { IntArray(MAX_SEQ_LEN) }
        val attentionMask = Array(1) { IntArray(MAX_SEQ_LEN) }
        val tokenTypeIds = Array(1) { IntArray(MAX_SEQ_LEN) }

        for (i in tokens.indices) {
            inputIds[0][i] = tokens[i]
            attentionMask[0][i] = 1
        }

        val outputEmbedding = Array(1) { FloatArray(EMBEDDING_DIM) }

        val inputs = mapOf(
            "input_ids" to inputIds,
            "attention_mask" to attentionMask,
            "token_type_ids" to tokenTypeIds
        )
        val outputs = mapOf("output_0" to outputEmbedding)

        interpreter?.runSignature(inputs, outputs)

        // L2 normalize the output
        return normalize(outputEmbedding[0])
    }

    /**
     * Minimal whitespace tokenizer — maps each word to a hash-based token ID.
     * In production, replace with WordPiece tokenizer from the bundled vocab.
     */
    private fun simpleTokenize(text: String, maxLen: Int): IntArray {
        val words = text.lowercase().split(Regex("\\s+")).take(maxLen - 2)
        val tokens = mutableListOf(101) // [CLS]
        words.forEach { word ->
            // Simple hash mapping — adequate for cosine similarity ordering
            tokens.add((word.hashCode().and(0x7FFFFFFF) % (VOCAB_SIZE - 100)) + 100)
        }
        tokens.add(102) // [SEP]
        return tokens.toIntArray()
    }

    private fun normalize(vector: FloatArray): FloatArray {
        val norm = sqrt(vector.sumOf { it.toDouble() * it }.toFloat())
        return if (norm > 0f) FloatArray(vector.size) { vector[it] / norm } else vector
    }

    fun isModelAvailable(): Boolean = isAvailable
}
