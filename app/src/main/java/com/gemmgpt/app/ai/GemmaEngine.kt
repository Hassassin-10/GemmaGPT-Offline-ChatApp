package com.gemmgpt.app.ai

import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * GemmaEngine wraps the LiteRT-LM [Engine] and [Conversation] lifecycle.
 *
 * Targets: google/gemma-3n-E2B-it-litert-lm (.litertlm format)
 * API: com.google.ai.edge.litertlm (successor to MediaPipe tasks-genai)
 *
 * - GPU backend with automatic CPU fallback.
 * - Per-session [Conversation] for multi-turn context.
 * - [generateStream] returns a [Flow<String>] of streaming tokens.
 * - [unload] is called by [GemmaApplication] after 5 min in background.
 */
@Singleton
class GemmaEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var engine: Engine? = null
    private var conversation: com.google.ai.edge.litertlm.Conversation? = null

    private val isStopping = AtomicBoolean(false)

    val isLoaded get() = engine != null

    @Volatile
    var currentModelPath: String = ""
        private set

    sealed class LoadResult {
        object Success : LoadResult()
        data class Error(val message: String) : LoadResult()
    }

    /**
     * Load a .litertlm model. Falls back GPU → CPU on failure.
     * Must be called from a background coroutine (model init blocks).
     */
    fun load(modelPath: String, maxTokens: Int = 1024): LoadResult {
        if (isLoaded && currentModelPath == modelPath) return LoadResult.Success
        unload()
        return try {
            engine = buildEngine(modelPath, maxTokens, Backend.GPU())
            currentModelPath = modelPath
            conversation = engine!!.createConversation()
            Log.i(TAG, "LiteRT-LM engine loaded (GPU): $modelPath")
            LoadResult.Success
        } catch (gpuEx: Exception) {
            Log.w(TAG, "GPU init failed, falling back to CPU: ${gpuEx.message}")
            try {
                engine = buildEngine(modelPath, maxTokens, Backend.CPU())
                currentModelPath = modelPath
                conversation = engine!!.createConversation()
                Log.i(TAG, "LiteRT-LM engine loaded (CPU): $modelPath")
                LoadResult.Success
            } catch (cpuEx: Exception) {
                Log.e(TAG, "CPU init also failed: ${cpuEx.message}")
                LoadResult.Error(cpuEx.message ?: "Unknown error loading model")
            }
        }
    }

    private fun buildEngine(modelPath: String, maxTokens: Int, backend: Backend): Engine {
        val config = EngineConfig(
            modelPath = modelPath,
            backend = backend
        )
        return Engine(config).also { it.initialize() }
    }

    /**
     * Generate a streaming response as a [Flow<String>].
     * Uses the current [Conversation] for multi-turn context preservation.
     * Each emission is a new token chunk. The flow completes when done.
     */
    fun generateStream(prompt: String): Flow<String> = flow {
        val conv = conversation ?: throw IllegalStateException("Model not loaded (path: $currentModelPath)")
        isStopping.set(false)
        conv.sendMessageAsync(prompt).collect { token ->
            if (isStopping.get()) return@collect
            emit(token.toString())
        }
    }

    /**
     * Reset the conversation context (clears multi-turn history).
     * Useful when starting a new chat session.
     */
    fun resetConversation() {
        try {
            conversation?.close()
        } catch (_: Exception) {}
        conversation = engine?.createConversation()
        Log.d(TAG, "Conversation reset")
    }

    /**
     * Signal the engine to stop generating the current response.
     */
    fun stopGeneration() {
        isStopping.set(true)
    }

    /**
     * Release the engine and free GPU/CPU memory.
     * Called by [GemmaApplication] after 5 min in background.
     */
    fun unload() {
        try {
            conversation?.close()
            engine?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing engine: ${e.message}")
        } finally {
            conversation = null
            engine = null
            currentModelPath = ""
            Log.i(TAG, "LiteRT-LM engine unloaded")
        }
    }

    companion object {
        private const val TAG = "GemmaEngine"
    }
}
