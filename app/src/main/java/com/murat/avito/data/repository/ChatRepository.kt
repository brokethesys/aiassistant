package com.murat.avito.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.murat.avito.data.local.ChatDao
import com.murat.avito.data.local.ChatEntity
import com.murat.avito.data.local.MessageDao
import com.murat.avito.data.local.MessageEntity
import com.murat.avito.domain.MessageRole
import com.murat.avito.domain.MessageStatus
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ChatRepository(
    private val chatDao: ChatDao,
    private val messageDao: MessageDao
) {

    fun pagedChats(query: String): Flow<PagingData<ChatEntity>> {
        return Pager(
            config = PagingConfig(
                pageSize = PAGE_SIZE,
                prefetchDistance = PREFETCH_DISTANCE,
                initialLoadSize = PAGE_SIZE,
                enablePlaceholders = false
            ),
            pagingSourceFactory = { chatDao.pagingSource(query.trim()) }
        ).flow
    }

    suspend fun createChat(title: String): ChatEntity {
        val now = System.currentTimeMillis()
        val chat = ChatEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            createdAt = now,
            updatedAt = now
        )
        chatDao.upsert(chat)
        return chat
    }

    suspend fun ensureChat(chatId: String, fallbackTitle: String = "Новый чат"): ChatEntity {
        val existing = chatDao.getById(chatId)
        if (existing != null) return existing

        val now = System.currentTimeMillis()
        val created = ChatEntity(
            id = chatId,
            title = fallbackTitle,
            createdAt = now,
            updatedAt = now
        )
        chatDao.upsert(created)
        return created
    }

    fun observeChat(chatId: String): Flow<ChatEntity?> = chatDao.observeById(chatId)

    fun observeMessages(chatId: String): Flow<List<MessageEntity>> = messageDao.observeByChat(chatId)

    suspend fun sentMessages(chatId: String): List<MessageEntity> = messageDao.getSentMessages(chatId)

    suspend fun addUserMessage(chatId: String, text: String): MessageEntity {
        val message = MessageEntity(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            role = MessageRole.USER,
            text = text,
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.SENT
        )
        messageDao.upsert(message)
        touchChat(chatId, text)
        return message
    }

    suspend fun addAssistantPending(chatId: String, payloadForRetry: String): MessageEntity {
        val message = MessageEntity(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            role = MessageRole.ASSISTANT,
            text = "Генерирую ответ...",
            createdAt = System.currentTimeMillis(),
            status = MessageStatus.PENDING,
            retryPayload = payloadForRetry
        )
        messageDao.upsert(message)
        touchChat(chatId)
        return message
    }

    suspend fun updateMessage(message: MessageEntity) {
        messageDao.update(message)
    }

    suspend fun getMessage(messageId: String): MessageEntity? = messageDao.getById(messageId)

    suspend fun touchChat(chatId: String, titleFromMessage: String? = null) {
        val chat = chatDao.getById(chatId) ?: return
        val now = System.currentTimeMillis()
        val nextTitle = if (chat.title == "Новый чат" && !titleFromMessage.isNullOrBlank()) {
            titleFromMessage.trim().take(TITLE_LIMIT)
        } else {
            chat.title
        }
        chatDao.upsert(chat.copy(title = nextTitle, updatedAt = now))
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
        const val TITLE_LIMIT = 48
    }
}
