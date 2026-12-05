package com.irisgram.data

import com.irisgram.domain.model.Profile
import com.irisgram.domain.repository.ProfileRepository
import org.drinkless.tdlib.TdApi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ProfileRepositoryImpl(
    private val tg: TelegramClient,
    private val files: FileRepositoryImpl,
) : ProfileRepository {

    override suspend fun userProfile(userId: Long): Result<Profile> = runCatching { loadUser(userId) }

    override suspend fun chatProfile(chatId: Long): Result<Profile> = runCatching {
        val chat = tg.send<TdApi.Chat>(TdApi.GetChat().apply { this.chatId = chatId })
        when (val t = chat.type) {
            is TdApi.ChatTypePrivate -> loadUser(t.userId)
            is TdApi.ChatTypeSecret -> loadUser(t.userId)
            is TdApi.ChatTypeSupergroup -> {
                val sg = tg.send<TdApi.Supergroup>(TdApi.GetSupergroup().apply { supergroupId = t.supergroupId })
                val full = runCatching {
                    tg.send<TdApi.SupergroupFullInfo>(TdApi.GetSupergroupFullInfo().apply { supergroupId = t.supergroupId })
                }.getOrNull()
                val big = chat.photo?.big
                files.track(big, 16)
                files.track(chat.photo?.small, 16)
                Profile(
                    id = chatId,
                    title = chat.title,
                    subtitle = (if (sg.isChannel) "Подписчиков: " else "Участников: ") + sg.memberCount,
                    avatarFileId = big?.id ?: chat.photo?.small?.id,
                    username = sg.usernames?.activeUsernames?.firstOrNull(),
                    phone = null,
                    about = full?.description?.takeIf { it.isNotBlank() },
                    isUser = false,
                )
            }
            is TdApi.ChatTypeBasicGroup -> {
                val g = tg.send<TdApi.BasicGroup>(TdApi.GetBasicGroup().apply { basicGroupId = t.basicGroupId })
                val full = runCatching {
                    tg.send<TdApi.BasicGroupFullInfo>(TdApi.GetBasicGroupFullInfo().apply { basicGroupId = t.basicGroupId })
                }.getOrNull()
                val big = chat.photo?.big
                files.track(big, 16)
                files.track(chat.photo?.small, 16)
                Profile(
                    id = chatId,
                    title = chat.title,
                    subtitle = "Участников: ${g.memberCount}",
                    avatarFileId = big?.id ?: chat.photo?.small?.id,
                    username = null,
                    phone = null,
                    about = full?.description?.takeIf { it.isNotBlank() },
                    isUser = false,
                )
            }
            else -> Profile(chatId, chat.title, "", chat.photo?.small?.id, null, null, null, false)
        }
    }

    private suspend fun loadUser(userId: Long): Profile {
        val u = tg.send<TdApi.User>(TdApi.GetUser().apply { this.userId = userId })
        val full = runCatching {
            tg.send<TdApi.UserFullInfo>(TdApi.GetUserFullInfo().apply { this.userId = userId })
        }.getOrNull()
        val big = u.profilePhoto?.big
        files.track(big, 16)
        files.track(u.profilePhoto?.small, 16)
        return Profile(
            id = userId,
            title = "${u.firstName} ${u.lastName}".trim().ifBlank { "Пользователь" },
            subtitle = if (u.type is TdApi.UserTypeBot) "бот" else statusText(u.status),
            avatarFileId = big?.id ?: u.profilePhoto?.small?.id,
            username = u.usernames?.activeUsernames?.firstOrNull(),
            phone = u.phoneNumber?.takeIf { it.isNotBlank() }?.let { "+$it" },
            about = full?.let { anyText(it.bio) }?.takeIf { it.isNotBlank() },
            isUser = true,
        )
    }

    private fun statusText(s: TdApi.UserStatus?): String = when (s) {
        is TdApi.UserStatusOnline -> "в сети"
        is TdApi.UserStatusOffline -> {
            val dt = Instant.ofEpochSecond(s.wasOnline.toLong()).atZone(ZoneId.systemDefault())
            val day = when (dt.toLocalDate()) {
                LocalDate.now() -> "сегодня"
                LocalDate.now().minusDays(1) -> "вчера"
                else -> dt.format(DateTimeFormatter.ofPattern("dd.MM.yy"))
            }
            "был(а) $day в ${dt.format(DateTimeFormatter.ofPattern("HH:mm"))}"
        }
        is TdApi.UserStatusRecently -> "был(а) недавно"
        is TdApi.UserStatusLastWeek -> "был(а) на этой неделе"
        is TdApi.UserStatusLastMonth -> "был(а) в этом месяце"
        else -> "был(а) давно"
    }
}
