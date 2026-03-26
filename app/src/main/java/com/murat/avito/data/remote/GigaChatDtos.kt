package com.murat.avito.data.remote

import com.google.gson.annotations.SerializedName

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("expires_at") val expiresAt: Long?
)

data class ChatCompletionRequest(
    val model: String = "GigaChat",
    val messages: List<ChatMessageDto>,
    val stream: Boolean = false,
    val temperature: Double = 0.8
)

data class ChatMessageDto(
    val role: String,
    val content: String
)

data class ChatCompletionResponse(
    val choices: List<ChoiceDto> = emptyList(),
    val usage: UsageDto? = null
)

data class ChoiceDto(
    val message: ChatMessageDto
)

data class UsageDto(
    @SerializedName("total_tokens") val totalTokens: Int? = null
)

data class GigaChatResult(
    val text: String,
    val tokens: Int
)
