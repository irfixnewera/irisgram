package com.irisgram.data

import com.irisgram.domain.model.ChatItem
import com.irisgram.domain.model.ChatKind
import com.irisgram.domain.model.MessageContent
import com.irisgram.domain.model.MessageItem
import com.irisgram.domain.model.MessageStatus
import com.irisgram.domain.model.StickerKind
import org.drinkless.tdlib.TdApi

/** Текст из поля, которое в разных версиях TDLib бывает String или FormattedText. */
internal fun anyText(v: Any?): String = when (v) {
    is String -> v
    is TdApi.FormattedText -> v.text
    else -> ""
}

private fun TdApi.MessageContent.serviceText(): String? = when (this) {
    is TdApi.MessagePinMessage -> "Сообщение закреплено"
    is TdApi.MessageChatAddMembers -> "Добавлены участники"
    is TdApi.MessageChatJoinByLink -> "Присоединился по ссылке"
    is TdApi.MessageChatDeleteMember -> "Участник покинул чат"
    is TdApi.MessageChatChangeTitle -> "Название изменено: $title"
    is TdApi.MessageChatChangePhoto -> "Обновлено фото чата"
    is TdApi.MessageChatDeletePhoto -> "Фото чата удалено"
    is TdApi.MessageBasicGroupChatCreate -> "Группа создана"
    is TdApi.MessageSupergroupChatCreate -> "Чат создан"
    is TdApi.MessageContactRegistered -> "Присоединился к Telegram"
    is TdApi.MessageScreenshotTaken -> "Сделан скриншот"
    is TdApi.MessageCustomServiceAction -> "Служебное сообщение"
    else -> null
}

/** Короткий текст для списка чатов. */
internal fun TdApi.MessageContent.toPreview(): String = serviceText() ?: when (this) {
    is TdApi.MessageText -> text.text
    is TdApi.MessagePhoto -> caption.text.ifBlank { "Фото" }
    is TdApi.MessageVideo -> caption.text.ifBlank { "Видео" }
    is TdApi.MessageAnimation -> "GIF"
    is TdApi.MessageDocument -> caption.text.ifBlank { "Файл: ${document.fileName}" }
    is TdApi.MessageAudio -> "Аудио: " + (audio.title.ifBlank { audio.fileName })
    is TdApi.MessageVoiceNote -> "Голосовое сообщение"
    is TdApi.MessageVideoNote -> "Видеосообщение"
    is TdApi.MessageSticker -> "Стикер ${sticker.emoji}".trim()
    is TdApi.MessageLocation -> "Геопозиция"
    is TdApi.MessageVenue -> "Место"
    is TdApi.MessageContact -> "Контакт"
    is TdApi.MessagePoll -> "Опрос: " + anyText(poll.question)
    is TdApi.MessageCall -> "Звонок"
    else -> "Сообщение"
}

private fun bestPhotoSize(p: TdApi.Photo): TdApi.PhotoSize? =
    p.sizes.filter { maxOf(it.width, it.height) <= 1280 }.maxByOrNull { it.width * it.height }
        ?: p.sizes.minByOrNull { it.width * it.height }

/** Содержимое для экрана переписки; заодно ставит нужные файлы на скачивание. */
internal fun TdApi.MessageContent.toContent(files: FileRepositoryImpl): MessageContent {
    serviceText()?.let { return MessageContent.Service(it) }
    return when (this) {
        is TdApi.MessageText -> MessageContent.Text(text.text)

        is TdApi.MessagePhoto -> {
            val s = bestPhotoSize(photo)
            if (s == null) MessageContent.Other("Фото", caption.text) else {
                files.track(s.photo, 12)
                MessageContent.Photo(s.photo.id, s.width, s.height, caption.text, photo.minithumbnail?.data)
            }
        }

        is TdApi.MessageSticker -> {
            val st = sticker
            val kind = when (st.format) {
                is TdApi.StickerFormatTgs -> StickerKind.Tgs
                is TdApi.StickerFormatWebm -> StickerKind.Webm
                else -> StickerKind.Webp
            }
            // у видео-стикеров показываем превью, у остальных сам файл
            files.track(if (kind == StickerKind.Webm) st.thumbnail?.file else st.sticker, 14)
            MessageContent.Sticker(st.sticker.id, st.thumbnail?.file?.id, st.width, st.height, st.emoji, kind)
        }

        is TdApi.MessageVideo -> {
            files.track(video.thumbnail?.file, 10)
            MessageContent.Video(
                video.thumbnail?.file?.id, video.width, video.height, video.duration,
                caption.text, video.minithumbnail?.data, isGif = false,
            )
        }

        is TdApi.MessageAnimation -> {
            files.track(animation.thumbnail?.file, 10)
            MessageContent.Video(
                animation.thumbnail?.file?.id, animation.width, animation.height, animation.duration,
                caption.text, animation.minithumbnail?.data, isGif = true,
            )
        }

        is TdApi.MessageVideoNote -> {
            files.track(videoNote.thumbnail?.file, 10)
            MessageContent.VideoNote(videoNote.thumbnail?.file?.id, videoNote.duration)
        }

        is TdApi.MessageVoiceNote -> MessageContent.Voice(voiceNote.duration)

        is TdApi.MessageDocument -> {
            val f = document.document
            MessageContent.Document(document.fileName, f.size.takeIf { it > 0 } ?: f.expectedSize, caption.text)
        }

        is TdApi.MessageAudio ->
            MessageContent.Audio(audio.title.ifBlank { audio.fileName }, audio.duration, caption.text)

        is TdApi.MessageLocation -> MessageContent.Other("Геопозиция", "")
        is TdApi.MessageVenue -> MessageContent.Other("Место", "")
        is TdApi.MessageContact -> MessageContent.Other("Контакт: ${contact.firstName} ${contact.lastName}".trim(), "")
        is TdApi.MessagePoll -> MessageContent.Other("Опрос: " + anyText(poll.question), "")
        is TdApi.MessageCall -> MessageContent.Other("Звонок", "")
        else -> MessageContent.Other("Это сообщение не поддерживается", "")
    }
}

internal fun TdApi.Message.toDomain(files: FileRepositoryImpl): MessageItem = MessageItem(
    id = id,
    chatId = chatId,
    content = content.toContent(files),
    date = date,
    isOutgoing = isOutgoing,
    status = when (sendingState) {
        is TdApi.MessageSendingStatePending -> MessageStatus.Sending
        is TdApi.MessageSendingStateFailed -> MessageStatus.Failed
        else -> MessageStatus.Sent
    },
    senderUserId = (senderId as? TdApi.MessageSenderUser)?.userId ?: 0L,
)

internal fun TdApi.Chat.toDomain(isPinned: Boolean, filePaths: Map<Int, String>): ChatItem {
    val last = lastMessage
    val (kind, uid) = when (val t = type) {
        is TdApi.ChatTypePrivate -> ChatKind.Private to t.userId
        is TdApi.ChatTypeSecret -> ChatKind.Private to t.userId
        is TdApi.ChatTypeSupergroup -> (if (t.isChannel) ChatKind.Channel else ChatKind.Group) to 0L
        else -> ChatKind.Group to 0L
    }
    return ChatItem(
        id = id,
        title = title,
        lastMessage = last?.content?.toPreview().orEmpty(),
        lastMessageDate = last?.date ?: 0,
        unreadCount = unreadCount,
        avatarPath = photo?.small?.id?.let { filePaths[it] },
        isPinned = isPinned,
        isLastOutgoing = last?.isOutgoing == true,
        kind = kind,
        userId = uid,
    )
}
