package com.murat.avito.ui.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.murat.avito.data.local.ChatEntity
import com.murat.avito.data.repository.ChatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatsUiState(
    val queryDraft: String = "",
    val appliedQuery: String = ""
)

class ChatsViewModel(
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatsUiState())
    val uiState: StateFlow<ChatsUiState> = _uiState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val chats: Flow<PagingData<ChatEntity>> = _uiState
        .flatMapLatest { state ->
            chatRepository.pagedChats(state.appliedQuery)
        }
        .cachedIn(viewModelScope)

    fun updateQueryDraft(value: String) {
        _uiState.update { it.copy(queryDraft = value) }
    }

    fun submitSearch() {
        val query = _uiState.value.queryDraft.trim()
        if (query.isBlank()) return
        _uiState.update { it.copy(appliedQuery = query) }
    }

    fun clearSearch() {
        _uiState.update { it.copy(queryDraft = "", appliedQuery = "") }
    }

    fun createChat(onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val chat = chatRepository.createChat("Новый чат")
            onCreated(chat.id)
        }
    }
}
