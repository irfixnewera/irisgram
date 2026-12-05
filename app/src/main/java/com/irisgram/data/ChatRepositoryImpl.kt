package com.irisgram.data

import com.irisgram.domain.model.AuthState
import com.irisgram.domain.model.ChatItem
import com.irisgram.domain.repository.AuthRepository
import com.irisgram.domain.repository.ChatRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi

class ChatRepositoryImpl(
    private val tg: TelegramClient,
    auth: AuthRepository,
) : ChatRepository {

    private val lock = Any()
    private val chatMap = HashMap<Long, TdApi.Chat>()
    private val filePaths = HashMap<Int, String>()      // fileId -> локальный путь
    private val dirty = Channel<Unit>(Channel.CONFLATED) // схлопывает шквал апдейтов

    private val _chats = MutableStateFlow<List<ChatItem>>(emptyList())
    override val chats: StateFlow<List<ChatItem>> = _chats.asStateFlow()

    init {
        tg.scope.launch(start = CoroutineStart.UNDISPATCHED) { tg.updates.collect(::onUpdate) }
        tg.scope.launch { for (u in dirty) { publish(); delay(60) } }
        tg.scope.launch {
            auth.state.collect { s ->
                when (s) {
                    is AuthState.Ready -> loadAll()
                    is AuthState.WaitPhone -> synchronized(lock) { chatMap.clear() }.also { dirty.trySend(Unit) }
                    else -> Unit
                }
            }
        }
    }

    private suspend fun loadAll() {
        repeat(20) {
            val ok = runCatching {
                tg.send<TdApi.Ok>(TdApi.LoadChats().apply {
                    chatList = TdApi.ChatListMain()
                    limit = 100
                })
            }
            if (ok.isFailure) return // 404 = всё загружено
        }
    }

    private fun onUpdate(u: TdApi.Object) {
        when (u) {
            is TdApi.UpdateNewChat -> {
                synchronized(lock) { chatMap[u.chat.id] = u.chat }
                requestAvatar(u.chat.photo?.small)
                dirty.trySend(Unit)
            }
            is TdApi.UpdateChatTitle -> change(u.chatId) { it.title = u.title }
            is TdApi.UpdateChatPhoto -> {
                change(u.chatId) { it.photo = u.photo }
                requestAvatar(u.photo?.small)
            }
            is TdApi.UpdateChatLastMessage -> change(u.chatId) {
                it.lastMessage = u.lastMessage
                it.positions = u.positions
            }
            is TdApi.UpdateChatPosition -> change(u.chatId) { chat ->
                chat.positions = (chat.positions.filter { it.list::class != u.position.list::class } + u.position)
                    .filter { it.order != 0L }
                    .toTypedArray()
            }
            is TdApi.UpdateChatReadInbox -> change(u.chatId) { it.unreadCount = u.unreadCount }
            is TdApi.UpdateFile -> {
                if (u.file.local.isDownloadingCompleted) {
                    synchronized(lock) { filePaths[u.file.id] = u.file.local.path }
                    dirty.trySend(Unit)
                }
            }
            else -> Unit
        }
    }

    private fun change(chatId: Long, block: (TdApi.Chat) -> Unit) {
        synchronized(lock) { chatMap[chatId]?.let(block) }
        dirty.trySend(Unit)
    }

    private fun requestAvatar(file: TdApi.File?) {
        file ?: return
        if (file.local.isDownloadingCompleted) {
            synchronized(lock) { filePaths[file.id] = file.local.path }
        } else {
            tg.sendAsync(TdApi.DownloadFile().apply {
                fileId = file.id
                priority = 1
                synchronous = false
            })
        }
    }

    private fun publish() {
        val items = synchronized(lock) {
            chatMap.values.mapNotNull { c ->
                val pos = c.positions.firstOrNull { it.list is TdApi.ChatListMain && it.order != 0L }
                    ?: return@mapNotNull null
                pos.order to c.toDomain(pos.isPinned, filePaths)
            }
        }
        _chats.value = items.sortedByDescending { it.first }.map { it.second }
    }
}
