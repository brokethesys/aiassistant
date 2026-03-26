package com.murat.avito.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.murat.avito.data.local.MessageEntity
import com.murat.avito.data.repository.ChatRepository
import com.murat.avito.data.repository.GigaChatRepository
import com.murat.avito.data.repository.SettingsRepository
import com.murat.avito.domain.MessageRole
import com.murat.avito.domain.MessageStatus
import com.murat.avito.util.NetworkMonitor
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

data class ChatUiState(
    val chatTitle: String = "Чат",
    val input: String = "",
    val isGenerating: Boolean = false
)

sealed interface ChatEvent {
    data class ShowError(val message: String, val canRetry: Boolean = false) : ChatEvent
}

class ChatViewModel(
    private val chatId: String,
    private val chatRepository: ChatRepository,
    private val gigaChatRepository: GigaChatRepository,
    private val settingsRepository: SettingsRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ChatEvent>()
    val events: SharedFlow<ChatEvent> = _events.asSharedFlow()

    val messages = chatRepository.observeMessages(chatId)

    init {
        viewModelScope.launch {
            chatRepository.ensureChat(chatId)
        }
        viewModelScope.launch {
            chatRepository.observeChat(chatId).collect { chat ->
                _uiState.update {
                    it.copy(chatTitle = chat?.title ?: "Новый чат")
                }
            }
        }
    }

    fun updateInput(value: String) {
        _uiState.update { it.copy(input = value) }
    }

    fun clearInput() {
        _uiState.update { it.copy(input = "") }
    }

    fun sendMessage() {
        val prompt = _uiState.value.input.trim()
        if (prompt.isBlank()) return
        processPrompt(prompt, attachUserMessage = true)
    }

    fun retryAssistant(messageId: String) {
        viewModelScope.launch {
            val message = chatRepository.getMessage(messageId) ?: return@launch
            val payload = message.retryPayload?.trim().orEmpty()
            if (payload.isBlank()) return@launch

            val updated = message.copy(
                text = "Генерирую ответ...",
                status = MessageStatus.PENDING
            )
            chatRepository.updateMessage(updated)
            generateAssistantReply(payload, updated)
        }
    }

    private fun processPrompt(prompt: String, attachUserMessage: Boolean) {
        viewModelScope.launch {
            if (_uiState.value.isGenerating) {
                _events.emit(ChatEvent.ShowError("Дождитесь завершения текущего ответа"))
                return@launch
            }

            if (!networkMonitor.isOnline()) {
                _events.emit(ChatEvent.ShowError("Нет сети. Нажмите Повторить у сообщения", true))
                return@launch
            }

            _uiState.update { it.copy(isGenerating = true) }
            try {
                chatRepository.ensureChat(chatId)
                if (attachUserMessage) {
                    chatRepository.addUserMessage(chatId, prompt)
                    _uiState.update { it.copy(input = "") }
                }
                val pendingAssistant = chatRepository.addAssistantPending(chatId, payloadForRetry = prompt)
                generateAssistantReply(prompt, pendingAssistant)
            } catch (error: Exception) {
                _events.emit(
                    ChatEvent.ShowError(
                        message = error.localizedMessage ?: "Не удалось отправить сообщение",
                        canRetry = true
                    )
                )
            } finally {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    private suspend fun generateAssistantReply(prompt: String, pendingMessage: MessageEntity) {
        try {
            val contextMessages = buildRequestContext(prompt)
            val result = withTimeout(REQUEST_TIMEOUT_MS) {
                gigaChatRepository.generate(contextMessages)
            }

            chatRepository.updateMessage(
                pendingMessage.copy(
                    text = result.text,
                    status = MessageStatus.SENT,
                    retryPayload = prompt
                )
            )
            chatRepository.touchChat(chatId)
            settingsRepository.addConsumedTokens(result.tokens)
        } catch (error: Exception) {
            val message = error.localizedMessage ?: "неизвестная ошибка"
            chatRepository.updateMessage(
                pendingMessage.copy(
                    text = "Ошибка: $message",
                    status = MessageStatus.ERROR,
                    retryPayload = prompt
                )
            )
            _events.emit(ChatEvent.ShowError("Ошибка генерации: $message", true))
        }
    }

    private suspend fun buildRequestContext(prompt: String): List<MessageEntity> {
        val context = chatRepository.sentMessages(chatId).filter { it.text.isNotBlank() }
        if (context.isNotEmpty()) return context

        // Fallback for edge-cases when DB query returns empty context for the very first turn.
        return listOf(
            MessageEntity(
                id = "fallback-${UUID.randomUUID()}",
                chatId = chatId,
                role = MessageRole.USER,
                text = prompt,
                createdAt = System.currentTimeMillis(),
                status = MessageStatus.SENT
            )
        )
    }

    private companion object {
        const val REQUEST_TIMEOUT_MS = 60_000L
    }
}
