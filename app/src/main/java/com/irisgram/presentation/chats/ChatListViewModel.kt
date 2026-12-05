package com.irisgram.presentation.chats

import androidx.lifecycle.ViewModel
import com.irisgram.domain.model.ChatItem
import com.irisgram.domain.repository.ChatRepository
import kotlinx.coroutines.flow.StateFlow

class ChatListViewModel(repo: ChatRepository) : ViewModel() {
    val chats: StateFlow<List<ChatItem>> = repo.chats
}
