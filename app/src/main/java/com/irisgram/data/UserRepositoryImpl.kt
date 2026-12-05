package com.irisgram.data

import com.irisgram.domain.model.UserInfo
import com.irisgram.domain.repository.UserRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap

/** Кэш пользователей (имена и аватарки отправителей в группах). */
class UserRepositoryImpl(
    private val tg: TelegramClient,
    private val files: FileRepositoryImpl,
) : UserRepository {

    private val _users = MutableStateFlow<Map<Long, UserInfo>>(emptyMap())
    override val users: StateFlow<Map<Long, UserInfo>> = _users.asStateFlow()
    private val requested = ConcurrentHashMap.newKeySet<Long>()

    init {
        tg.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            tg.updates.collect { if (it is TdApi.UpdateUser) put(it.user) }
        }
    }

    private fun put(u: TdApi.User) {
        files.track(u.profilePhoto?.small, 6)
        val name = "${u.firstName} ${u.lastName}".trim().ifBlank { "Пользователь" }
        val info = UserInfo(u.id, name, u.profilePhoto?.small?.id)
        _users.update { it + (u.id to info) }
    }

    override fun ensure(userId: Long) {
        if (userId == 0L || _users.value.containsKey(userId) || !requested.add(userId)) return
        tg.scope.launch {
            runCatching { tg.send<TdApi.User>(TdApi.GetUser().apply { this.userId = userId }) }
                .onSuccess { put(it) }
        }
    }
}
