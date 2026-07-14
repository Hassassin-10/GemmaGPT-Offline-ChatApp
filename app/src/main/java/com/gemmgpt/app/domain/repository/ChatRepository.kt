package com.gemmgpt.app.domain.repository

import com.gemmgpt.app.domain.model.Chat
import com.gemmgpt.app.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun getAllChats(): Flow<List<Chat>>
    fun searchChats(query: String): Flow<List<Chat>>
    suspend fun getChatById(id: String): Chat?
    suspend fun createChat(title: String, systemPrompt: String = ""): Chat
    suspend fun updateChat(chat: Chat)
    suspend fun deleteChat(id: String)
    suspend fun pinChat(id: String, pinned: Boolean)
    suspend fun renameChat(id: String, title: String)
    fun getMessagesForChat(chatId: String): Flow<List<Message>>
    suspend fun insertMessage(message: Message)
    suspend fun updateMessage(message: Message)
    suspend fun deleteMessage(id: String)
    suspend fun getMessagesForExport(chatId: String): List<Message>
}
