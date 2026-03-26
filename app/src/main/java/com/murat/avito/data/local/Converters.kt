package com.murat.avito.data.local

import androidx.room.TypeConverter
import com.murat.avito.domain.MessageRole
import com.murat.avito.domain.MessageStatus

class Converters {

    @TypeConverter
    fun fromRole(value: MessageRole): String = value.name

    @TypeConverter
    fun toRole(value: String): MessageRole = MessageRole.valueOf(value)

    @TypeConverter
    fun fromStatus(value: MessageStatus): String = value.name

    @TypeConverter
    fun toStatus(value: String): MessageStatus = MessageStatus.valueOf(value)
}
