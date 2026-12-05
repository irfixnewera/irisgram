package com.irisgram.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.irisgram.domain.model.MessageItem
import com.irisgram.domain.model.UserInfo
import com.irisgram.domain.repository.FileRepository
import com.irisgram.domain.repository.UserRepository
import com.irisgram.domain.repository.MessageRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    val chatId: Long,
    private val repo: MessageRepository,
    files: FileRepository,
    userRepo: UserRepository,
) : ViewModel() {

    /** fileId -> путь (фото, стикеры, аватарки) и кэш пользователей. */
    val paths: StateFlow<Map<Int, String>> = files.paths
    val users: StateFlow<Map<Long, UserInfo>> = userRepo.users


    /** Новые сообщения первыми — для LazyColumn(reverseLayout = true). */
    val messages: StateFlow<List<MessageItem>> =
        repo.observe(chatId).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private var loadingOlder = false

    fun open() { viewModelScope.launch { repo.open(chatId) } }
    fun close() { viewModelScope.launch { repo.close(chatId) } }

    fun loadOlder() {
        if (loadingOlder) return
        loadingOlder = true
        viewModelScope.launch {
            try { repo.loadOlder(chatId) } finally { loadingOlder = false }
        }
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        viewModelScope.launch { repo.send(chatId, t) }
    }

    fun markRead(ids: List<Long>) { viewModelScope.launch { repo.markRead(chatId, ids) } }
}
