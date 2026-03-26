package com.murat.avito.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface ChatDao {

    @Query(
        """
        SELECT * FROM chats
        WHERE (:query = '' OR title LIKE '%' || :query || '%')
        ORDER BY updatedAt DESC
        """
    )
    fun pagingSource(query: String): PagingSource<Int, ChatEntity>

    @Upsert
    suspend fun upsert(chat: ChatEntity)

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getById(chatId: String): ChatEntity?

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    fun observeById(chatId: String): kotlinx.coroutines.flow.Flow<ChatEntity?>

    @Query("DELETE FROM chats")
    suspend fun clearAll()
}
