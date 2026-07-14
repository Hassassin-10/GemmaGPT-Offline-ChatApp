package com.gemmgpt.app.data.repository

import com.gemmgpt.app.data.local.dao.ChatDao
import com.gemmgpt.app.data.local.dao.MessageDao
import com.gemmgpt.app.data.local.entity.ChatEntity
import com.gemmgpt.app.data.local.entity.MessageEntity
import com.gemmgpt.app.domain.model.Chat
import com.gemmgpt.app.domain.model.Message
import com.gemmgpt.app.domain.model.MessageRole
import com.gemmgpt.app.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatDao: ChatDao,
    private val messageDao: MessageDao
) : ChatRepository {

    override fun getAllChats(): Flow<List<Chat>> =
        chatDao.getAllChats().map { it.map(ChatEntity::toDomain) }

    override fun searchChats(query: String): Flow<List<Chat>> =
        chatDao.searchChats(query).map { it.map(ChatEntity::toDomain) }

    override suspend fun getChatById(id: String): Chat? =
        chatDao.getChatById(id)?.toDomain()

    override suspend fun createChat(title: String, systemPrompt: String): Chat {
        val chat = Chat(
            id = UUID.randomUUID().toString(),
            title = title,
            createdAt = System.currentTimeMillis(),
            systemPrompt = systemPrompt
        )
        chatDao.insertChat(chat.toEntity())
        return chat
    }

    override suspend fun updateChat(chat: Chat) = chatDao.updateChat(chat.toEntity())

    override suspend fun deleteChat(id: String) = chatDao.deleteChatById(id)

    override suspend fun pinChat(id: String, pinned: Boolean) = chatDao.setPinned(id, pinned)

    override suspend fun renameChat(id: String, title: String) = chatDao.renameChat(id, title)

    override fun getMessagesForChat(chatId: String): Flow<List<Message>> =
        messageDao.getMessagesForChat(chatId).map { it.map(MessageEntity::toDomain) }

    override suspend fun insertMessage(message: Message) =
        messageDao.insertMessage(message.toEntity())

    override suspend fun updateMessage(message: Message) =
        messageDao.updateMessage(message.toEntity())

    override suspend fun deleteMessage(id: String) = messageDao.deleteMessageById(id)

    override suspend fun getMessagesForExport(chatId: String): List<Message> =
        messageDao.getMessagesForChatSync(chatId).map(MessageEntity::toDomain)
}

// Extension mapping functions
fun ChatEntity.toDomain() = Chat(id, title, createdAt, isPinned, systemPrompt)
fun Chat.toEntity() = ChatEntity(id, title, createdAt, isPinned, systemPrompt)

fun MessageEntity.toDomain() = Message(
    id, chatId, MessageRole.from(role), content, timestamp, imageUri, fileRef
)
fun Message.toEntity() = MessageEntity(
    id, chatId, role.value, content, timestamp, imageUri, fileRef
)
