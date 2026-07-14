package com.gemmgpt.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmgpt.app.domain.model.Chat
import com.gemmgpt.app.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val chats: List<Chat> = emptyList(),
    val searchQuery: String = "",
    val isSearching: Boolean = false
) {
    val pinnedChats get() = chats.filter { it.isPinned }
    val recentChats get() = chats.filter { !it.isPinned }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) chatRepository.getAllChats()
            else chatRepository.searchChats(query)
        }
        .map { chats -> HomeUiState(chats = chats, searchQuery = searchQuery.value) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun createNewChat(): kotlinx.coroutines.Deferred<String> =
        viewModelScope.async { chatRepository.createChat("New Chat").id }

    fun deleteChat(id: String) {
        viewModelScope.launch { chatRepository.deleteChat(id) }
    }

    fun pinChat(id: String, pinned: Boolean) {
        viewModelScope.launch { chatRepository.pinChat(id, pinned) }
    }

    fun renameChat(id: String, title: String) {
        viewModelScope.launch { chatRepository.renameChat(id, title) }
    }
}
