package com.irisgram.domain.model

sealed interface AuthState {
    data object Loading : AuthState
    data object WaitPhone : AuthState
    data object WaitCode : AuthState
    data object WaitPassword : AuthState
    data object Ready : AuthState
    data class Unsupported(val step: String) : AuthState
    data class Failure(val message: String) : AuthState
}

data class ChatItem(
    val id: Long,
    val title: String,
    val lastMessage: String,
    val lastMessageDate: Int,      // unix seconds
    val unreadCount: Int,
    val avatarPath: String?,       // локальный файл или null
    val isPinned: Boolean,
    val isLastOutgoing: Boolean,
    val kind: ChatKind = ChatKind.Private,
    val userId: Long = 0,           // для личных чатов — id собеседника
)

enum class ChatKind { Private, Group, Channel }

enum class MessageStatus { Sending, Sent, Read, Failed }
enum class StickerKind { Webp, Tgs, Webm }

/** Что внутри сообщения. Файлы описываются id; путь на диске берётся из FileRepository.paths. */
sealed interface MessageContent {
    data class Text(val text: String) : MessageContent
    data class Sticker(
        val fileId: Int, val thumbFileId: Int?, val width: Int, val height: Int,
        val emoji: String, val kind: StickerKind,
    ) : MessageContent
    data class Photo(
        val fileId: Int, val width: Int, val height: Int, val caption: String, val mini: ByteArray?,
    ) : MessageContent
    data class Video(
        val thumbFileId: Int?, val width: Int, val height: Int, val duration: Int,
        val caption: String, val mini: ByteArray?, val isGif: Boolean,
    ) : MessageContent
    data class VideoNote(val thumbFileId: Int?, val duration: Int) : MessageContent
    data class Voice(val duration: Int) : MessageContent
    data class Document(val name: String, val size: Long, val caption: String) : MessageContent
    data class Audio(val title: String, val duration: Int, val caption: String) : MessageContent
    data class Service(val text: String) : MessageContent
    data class Other(val label: String, val caption: String) : MessageContent
}

data class MessageItem(
    val id: Long,
    val chatId: Long,
    val content: MessageContent,
    val date: Int,                 // unix seconds
    val isOutgoing: Boolean,
    val status: MessageStatus,
    val key: Long = id,            // стабильный ключ списка (не меняется, когда временный id становится настоящим)
    val senderUserId: Long = 0,    // 0 — отправитель не пользователь (канал и т.п.)
)

data class UserInfo(val id: Long, val name: String, val avatarFileId: Int?)

data class Profile(
    val id: Long,
    val title: String,
    val subtitle: String,
    val avatarFileId: Int?,
    val username: String?,
    val phone: String?,
    val about: String?,
    val isUser: Boolean,
)
