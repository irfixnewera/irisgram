package com.irisgram.domain.repository

import com.irisgram.domain.model.AuthState
import com.irisgram.domain.model.ChatItem
import com.irisgram.domain.model.MessageItem
import com.irisgram.domain.model.Profile
import com.irisgram.domain.model.UserInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val state: StateFlow<AuthState>
    suspend fun submitPhone(phone: String): Result<Unit>
    suspend fun submitCode(code: String): Result<Unit>
    suspend fun submitPassword(password: String): Result<Unit>
    suspend fun logout(): Result<Unit>
}

interface ChatRepository {
    /** Основной список чатов, уже отсортированный (закреплённые и свежие сверху). */
    val chats: StateFlow<List<ChatItem>>
}

interface MessageRepository {
    /** Сообщения чата, новые первыми (для LazyColumn с reverseLayout). */
    fun observe(chatId: Long): Flow<List<MessageItem>>
    suspend fun open(chatId: Long)
    suspend fun close(chatId: Long)
    suspend fun loadOlder(chatId: Long)
    suspend fun send(chatId: Long, text: String): Result<Unit>
    suspend fun markRead(chatId: Long, messageIds: List<Long>)
}

interface FileRepository {
    /** fileId -> путь к скачанному файлу. */
    val paths: StateFlow<Map<Int, String>>
}

interface UserRepository {
    val users: StateFlow<Map<Long, UserInfo>>
    fun ensure(userId: Long)
}

interface ProfileRepository {
    suspend fun userProfile(userId: Long): Result<Profile>
    suspend fun chatProfile(chatId: Long): Result<Profile>
}
