package com.gemmgpt.app.domain.model

data class Chat(
    val id: String,
    val title: String,
    val createdAt: Long,
    val isPinned: Boolean = false,
    val systemPrompt: String = "",
    val lastMessage: String? = null
)

enum class MessageRole(val value: String) {
    USER("user"),
    ASSISTANT("assistant"),
    SYSTEM("system");

    companion object {
        fun from(value: String) = entries.firstOrNull { it.value == value } ?: USER
    }
}

data class Message(
    val id: String,
    val chatId: String,
    val role: MessageRole,
    val content: String,
    val timestamp: Long,
    val imageUri: String? = null,
    val fileRef: String? = null
)

data class KBDocument(
    val id: String,
    val filename: String,
    val mimeType: String,
    val localPath: String,
    val indexedAt: Long,
    val chunkCount: Int = 0
)

data class Embedding(
    val id: String,
    val documentId: String,
    val chunkIndex: Int,
    val chunkText: String,
    val vector: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Embedding
        return id == other.id && vector.contentEquals(other.vector)
    }
    override fun hashCode(): Int = 31 * id.hashCode() + vector.contentHashCode()
}

enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

data class AppSettings(
    val modelPath: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val temperature: Float = 0.8f,
    val topK: Int = 40,
    val maxTokens: Int = 1024,
    val fontSize: Float = 14f,
    val voiceEnabled: Boolean = true,
    val ttsEnabled: Boolean = false
)

object SettingsKeys {
    const val MODEL_PATH = "model_path"
    const val THEME_MODE = "theme_mode"
    const val TEMPERATURE = "temperature"
    const val TOP_K = "top_k"
    const val MAX_TOKENS = "max_tokens"
    const val FONT_SIZE = "font_size"
    const val VOICE_ENABLED = "voice_enabled"
    const val TTS_ENABLED = "tts_enabled"
}
