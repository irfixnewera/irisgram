package com.irisgram.data

import com.irisgram.domain.model.MessageItem
import com.irisgram.domain.model.MessageStatus
import com.irisgram.domain.repository.MessageRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap

class MessageRepositoryImpl(
    private val tg: TelegramClient,
    private val files: FileRepositoryImpl,
    private val users: UserRepositoryImpl,
) : MessageRepository {

    private class ChatState {
        val messages = MutableStateFlow<List<MessageItem>>(emptyList())
        val readOutbox = MutableStateFlow(0L)
        @Volatile var endReached = false
    }

    private val states = ConcurrentHashMap<Long, ChatState>()
    private val order = compareByDescending<MessageItem> { it.date }.thenByDescending { it.id }

    init {
        tg.scope.launch(start = CoroutineStart.UNDISPATCHED) { tg.updates.collect(::onUpdate) }
    }

    /** Сообщение -> модель; заодно подгружаем отправителя (для групп). */
    private fun map(m: TdApi.Message): MessageItem =
        m.toDomain(files).also { users.ensure(it.senderUserId) }

    private fun state(chatId: Long) = states.getOrPut(chatId) { ChatState() }

    private fun upsert(cur: List<MessageItem>, item: MessageItem) =
        (listOf(item) + cur).distinctBy { it.id }.sortedWith(order)

    private fun onUpdate(u: TdApi.Object) {
        when (u) {
            is TdApi.UpdateNewMessage -> states[u.message.chatId]?.messages
                ?.update { upsert(it, map(u.message)) }

            is TdApi.UpdateMessageSendSucceeded -> states[u.message.chatId]?.messages
                ?.update { cur ->
                    val key = cur.firstOrNull { it.id == u.oldMessageId }?.key ?: u.oldMessageId
                    upsert(cur.filterNot { it.id == u.oldMessageId }, map(u.message).copy(key = key))
                }

            is TdApi.UpdateMessageSendFailed -> states[u.message.chatId]?.messages
                ?.update { cur ->
                    val key = cur.firstOrNull { it.id == u.oldMessageId }?.key ?: u.oldMessageId
                    upsert(
                        cur.filterNot { it.id == u.oldMessageId },
                        map(u.message).copy(status = MessageStatus.Failed, key = key),
                    )
                }

            is TdApi.UpdateMessageContent -> states[u.chatId]?.messages?.update { cur ->
                cur.map { if (it.id == u.messageId) it.copy(content = u.newContent.toContent(files)) else it }
            }

            is TdApi.UpdateDeleteMessages -> if (u.isPermanent) states[u.chatId]?.messages?.update { cur ->
                val gone = u.messageIds.toSet()
                cur.filterNot { it.id in gone }
            }

            is TdApi.UpdateChatReadOutbox -> states[u.chatId]?.readOutbox?.value = u.lastReadOutboxMessageId
            else -> Unit
        }
    }

    override fun observe(chatId: Long): Flow<List<MessageItem>> {
        val st = state(chatId)
        return combine(st.messages, st.readOutbox) { msgs, readId ->
            msgs.map {
                if (it.isOutgoing && it.status == MessageStatus.Sent && it.id <= readId)
                    it.copy(status = MessageStatus.Read) else it
            }
        }
    }

    override suspend fun open(chatId: Long) {
        val st = state(chatId)
        runCatching { tg.send<TdApi.Ok>(TdApi.OpenChat().apply { this.chatId = chatId }) }
        runCatching {
            val chat = tg.send<TdApi.Chat>(TdApi.GetChat().apply { this.chatId = chatId })
            st.readOutbox.value = chat.lastReadOutboxMessageId
        }
        loadPage(chatId, 0L)
    }

    override suspend fun close(chatId: Long) {
        runCatching { tg.send<TdApi.Ok>(TdApi.CloseChat().apply { this.chatId = chatId }) }
    }

    override suspend fun loadOlder(chatId: Long) {
        val oldest = states[chatId]?.messages?.value?.lastOrNull()?.id ?: return
        loadPage(chatId, oldest)
    }

    private suspend fun loadPage(chatId: Long, fromId: Long) {
        val st = states[chatId] ?: return
        if (st.endReached) return
        var attempts = 0
        while (attempts < 3) {
            attempts++
            val res = runCatching {
                tg.send<TdApi.Messages>(TdApi.GetChatHistory().apply {
                    this.chatId = chatId
                    fromMessageId = fromId
                    offset = 0
                    limit = 40
                    onlyLocal = false
                })
            }.getOrNull() ?: return
            if (res.messages.isNotEmpty()) {
                val page = res.messages.map { map(it) }
                st.messages.update { cur -> (cur + page).distinctBy { it.id }.sortedWith(order) }
                return
            }
            if (fromId != 0L) { st.endReached = true; return }
            delay(300) // первый запрос истории может вернуться пустым, пока TDLib подгружает
        }
    }

    override suspend fun send(chatId: Long, text: String): Result<Unit> = runCatching {
        val content = TdApi.InputMessageText().apply {
            this.text = TdApi.FormattedText(text, emptyArray<TdApi.TextEntity>())
            clearDraft = true
        }
        tg.send<TdApi.Message>(TdApi.SendMessage().apply {
            this.chatId = chatId
            inputMessageContent = content
        })
        Unit
    }

    override suspend fun markRead(chatId: Long, messageIds: List<Long>) {
        if (messageIds.isEmpty()) return
        runCatching {
            tg.send<TdApi.Ok>(TdApi.ViewMessages().apply {
                this.chatId = chatId
                this.messageIds = messageIds.toLongArray()
                forceRead = true
            })
        }
    }
}
