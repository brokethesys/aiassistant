package com.murat.avito.data.repository

import android.util.Base64
import com.murat.avito.BuildConfig
import com.murat.avito.data.local.MessageEntity
import com.murat.avito.data.remote.ChatCompletionRequest
import com.murat.avito.data.remote.ChatMessageDto
import com.murat.avito.data.remote.GigaChatApi
import com.murat.avito.data.remote.GigaChatResult
import com.murat.avito.domain.MessageRole
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException

class GigaChatRepository(
    private val api: GigaChatApi
) {
    private val tokenMutex = Mutex()
    private var cachedToken: String? = null
    private var tokenExpirationMs: Long = 0L

    suspend fun generate(messages: List<MessageEntity>): GigaChatResult {
        val filtered = messages.filter { it.text.isNotBlank() }
        require(filtered.isNotEmpty()) { "История сообщений пуста" }

        val token = getAccessToken()
        val request = ChatCompletionRequest(
            messages = filtered.map {
                ChatMessageDto(
                    role = if (it.role == MessageRole.USER) "user" else "assistant",
                    content = it.text
                )
            }
        )

        val response = try {
            api.chatCompletion(
                url = normalizeChatUrl(BuildConfig.GIGACHAT_API_URL),
                authorization = "Bearer $token",
                body = request
            )
        } catch (error: Exception) {
            throw wrapApiError("Ошибка запроса к GigaChat", error)
        }

        val text = response.choices.firstOrNull()?.message?.content?.trim().orEmpty()
        if (text.isBlank()) {
            error("GigaChat вернул пустой ответ")
        }

        return GigaChatResult(
            text = text,
            tokens = response.usage?.totalTokens ?: 0
        )
    }

    private suspend fun getAccessToken(): String {
        tokenMutex.withLock {
            val now = System.currentTimeMillis()
            val current = cachedToken
            if (!current.isNullOrBlank() && now < tokenExpirationMs - TOKEN_SAFE_WINDOW_MS) {
                return current
            }

            val authorization = buildBasicAuthorizationHeader()

            val tokenResponse = try {
                api.fetchToken(
                    url = normalizeAuthUrl(BuildConfig.GIGACHAT_AUTH_URL),
                    authorization = authorization,
                    requestUid = UUID.randomUUID().toString(),
                    scope = BuildConfig.GIGACHAT_SCOPE
                )
            } catch (error: Exception) {
                throw wrapApiError("Ошибка получения токена GigaChat", error)
            }

            cachedToken = tokenResponse.accessToken
            tokenExpirationMs = tokenResponse.expiresAt?.let { expiresAtSec ->
                if (expiresAtSec > 10_000_000_000L) expiresAtSec else expiresAtSec * 1000
            } ?: (now + DEFAULT_TOKEN_TTL_MS)

            return tokenResponse.accessToken
        }
    }

    private fun buildBasicAuthorizationHeader(): String {
        val authKey = BuildConfig.GIGACHAT_AUTH_KEY.trim()
        if (authKey.isNotBlank()) {
            return if (authKey.startsWith("Basic ", ignoreCase = true)) {
                authKey
            } else if (authKey.contains(":")) {
                val encoded = Base64.encodeToString(authKey.toByteArray(), Base64.NO_WRAP)
                "Basic $encoded"
            } else {
                "Basic $authKey"
            }
        }

        val clientId = BuildConfig.GIGACHAT_CLIENT_ID.trim()
        val secret = BuildConfig.GIGACHAT_CLIENT_SECRET.trim()
        if (clientId.isBlank() || secret.isBlank()) {
            error(
                "Не заданы GIGACHAT_AUTH_KEY или пара " +
                    "GIGACHAT_CLIENT_ID/GIGACHAT_CLIENT_SECRET в local.properties"
            )
        }

        val raw = "$clientId:$secret"
        val encoded = Base64.encodeToString(raw.toByteArray(), Base64.NO_WRAP)
        return "Basic $encoded"
    }

    private fun normalizeAuthUrl(raw: String): String {
        return if (raw.contains("/api/")) raw else raw.trimEnd('/') + "/api/v2/oauth"
    }

    private fun normalizeChatUrl(raw: String): String {
        val trimmed = raw.trimEnd('/')
        return if (trimmed.endsWith("/chat/completions")) {
            trimmed
        } else if (trimmed.contains("/api/v1")) {
            "$trimmed/chat/completions"
        } else {
            "$trimmed/api/v1/chat/completions"
        }
    }

    private fun wrapApiError(prefix: String, error: Exception): Exception {
        return when (error) {
            is HttpException -> {
                val body = error.response()?.errorBody()?.string().orEmpty().trim()
                val details = if (body.isBlank()) {
                    "HTTP ${error.code()}"
                } else {
                    "HTTP ${error.code()}: $body"
                }
                IllegalStateException("$prefix. $details", error)
            }

            is IOException -> {
                IllegalStateException(
                    "$prefix. Ошибка сети или TLS: ${error.localizedMessage ?: "нет деталей"}",
                    error
                )
            }

            else -> IllegalStateException(
                "$prefix. ${error.localizedMessage ?: "неизвестная ошибка"}",
                error
            )
        }
    }

    private companion object {
        const val TOKEN_SAFE_WINDOW_MS = 60_000L
        const val DEFAULT_TOKEN_TTL_MS = 30 * 60 * 1000L
    }
}
