package com.gemmgpt.app.presentation.chat

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmgpt.app.ai.GemmaEngine
import com.gemmgpt.app.ai.VisionPipeline
import com.gemmgpt.app.domain.model.Message
import com.gemmgpt.app.domain.model.MessageRole
import com.gemmgpt.app.domain.repository.ChatRepository
import com.gemmgpt.app.domain.repository.SettingsRepository
import com.gemmgpt.app.rag.Retriever
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.UUID
import javax.inject.Inject

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val streamingText: String = "",
    val isGenerating: Boolean = false,
    val inputText: String = "",
    val attachedImageUri: Uri? = null,
    val attachedFileName: String? = null,
    val error: String? = null,
    val chatTitle: String = "New Chat"
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chatRepository: ChatRepository,
    private val settingsRepository: SettingsRepository,
    private val gemmaEngine: GemmaEngine,
    private val visionPipeline: VisionPipeline,
    private val retriever: Retriever
) : ViewModel() {

    private val chatId: String = checkNotNull(savedStateHandle["chatId"])

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null

    init {
        loadMessages()
        loadChatTitle()
        // LiteRT-LM: reset conversation so each chat session has fresh context
        gemmaEngine.resetConversation()

        // Ensure model is loaded (e.g. if we navigated here directly)
        ensureModelLoaded()
    }

    private fun ensureModelLoaded() {
        if (gemmaEngine.isLoaded) return
        viewModelScope.launch {
            val path = settingsRepository.getModelPath()
            if (path.isNotBlank()) {
                val settings = settingsRepository.getSettings()
                gemmaEngine.load(path, settings.maxTokens)
            }
        }
    }

    private fun loadMessages() {
        viewModelScope.launch {
            chatRepository.getMessagesForChat(chatId).collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }
    }

    private fun loadChatTitle() {
        viewModelScope.launch {
            val chat = chatRepository.getChatById(chatId)
            _uiState.update { it.copy(chatTitle = chat?.title ?: "Chat") }
        }
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onImageAttached(uri: Uri) {
        _uiState.update { it.copy(attachedImageUri = uri, attachedFileName = null) }
    }

    fun onFileAttached(uri: Uri, filename: String) {
        _uiState.update { it.copy(attachedFileName = filename, attachedImageUri = null) }
    }

    fun clearAttachment() {
        _uiState.update { it.copy(attachedImageUri = null, attachedFileName = null) }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        val imageUri = _uiState.value.attachedImageUri
        if (text.isBlank() && imageUri == null) return

        val userMessage = Message(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            role = MessageRole.USER,
            content = text,
            timestamp = System.currentTimeMillis(),
            imageUri = imageUri?.toString()
        )

        viewModelScope.launch {
            // Save user message
            chatRepository.insertMessage(userMessage)
            // Auto-rename chat from first message
            if (_uiState.value.messages.size <= 1) {
                val title = text.take(40).ifBlank { "Image Chat" }
                chatRepository.renameChat(chatId, title)
                _uiState.update { it.copy(chatTitle = title) }
            }
            _uiState.update { it.copy(inputText = "", attachedImageUri = null, attachedFileName = null) }

            generateResponse(userMessage, imageUri)
        }
    }

    private fun generateResponse(userMessage: Message, imageUri: Uri?) {
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, streamingText = "", error = null) }

            val settings = settingsRepository.getSettings()

            // Build prompt
            val prompt = when {
                imageUri != null -> visionPipeline.buildMultimodalPrompt(imageUri, userMessage.content)
                else -> {
                    val ragContext = retriever.retrieveContext(userMessage.content)
                    visionPipeline.buildTextPrompt(userMessage.content, ragContext)
                }
            }

            var fullResponse = ""
            try {
                gemmaEngine.generateStream(prompt)
                    .collect { token ->
                        fullResponse += token
                        _uiState.update { it.copy(streamingText = fullResponse) }
                    }
            } catch (e: CancellationException) {
                // User stopped generation — save what we have
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = "Generation failed: ${e.message}", isGenerating = false, streamingText = "")
                }
                return@launch
            }

            // Save the completed assistant message
            if (fullResponse.isNotBlank()) {
                val assistantMessage = Message(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    role = MessageRole.ASSISTANT,
                    content = fullResponse,
                    timestamp = System.currentTimeMillis()
                )
                chatRepository.insertMessage(assistantMessage)
            }

            _uiState.update { it.copy(isGenerating = false, streamingText = "") }
        }
    }

    fun stopGeneration() {
        gemmaEngine.stopGeneration()
        generationJob?.cancel()
        viewModelScope.launch {
            // Save whatever was streamed so far
            val partial = _uiState.value.streamingText
            if (partial.isNotBlank()) {
                chatRepository.insertMessage(
                    Message(
                        id = UUID.randomUUID().toString(),
                        chatId = chatId,
                        role = MessageRole.ASSISTANT,
                        content = partial + " _(stopped)_",
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            _uiState.update { it.copy(isGenerating = false, streamingText = "") }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch { chatRepository.deleteMessage(messageId) }
    }

    fun updateMessage(messageId: String, newContent: String) {
        viewModelScope.launch {
            val msg = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return@launch
            chatRepository.updateMessage(msg.copy(content = newContent))
        }
    }

    fun regenerateLastResponse() {
        val messages = _uiState.value.messages
        val lastAssistant = messages.lastOrNull { it.role == MessageRole.ASSISTANT } ?: return
        val lastUser = messages.lastOrNull { it.role == MessageRole.USER } ?: return

        viewModelScope.launch {
            chatRepository.deleteMessage(lastAssistant.id)
            // Reset conversation so regeneration doesn't include the old assistant turn
            gemmaEngine.resetConversation()
            generateResponse(lastUser, lastUser.imageUri?.let { Uri.parse(it) })
        }
    }

    fun exportChat(): String {
        return buildString {
            appendLine("# ${_uiState.value.chatTitle}")
            appendLine()
            _uiState.value.messages.forEach { msg ->
                appendLine("**${msg.role.name}** (${msg.timestamp}):")
                appendLine(msg.content)
                appendLine()
            }
        }
    }
}
