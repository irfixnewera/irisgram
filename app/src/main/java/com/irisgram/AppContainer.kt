package com.irisgram

import android.app.Application
import android.content.Context
import com.irisgram.data.AuthRepositoryImpl
import com.irisgram.data.ChatRepositoryImpl
import com.irisgram.data.MessageRepositoryImpl
import com.irisgram.data.TelegramClient
import com.irisgram.domain.repository.AuthRepository
import com.irisgram.data.FileRepositoryImpl
import com.irisgram.data.ProfileRepositoryImpl
import com.irisgram.data.UserRepositoryImpl
import com.irisgram.domain.repository.ChatRepository
import com.irisgram.domain.repository.FileRepository
import com.irisgram.domain.repository.ProfileRepository
import com.irisgram.domain.repository.UserRepository
import com.irisgram.domain.repository.MessageRepository

/** Ручной DI: без Hilt/Koin, чтобы не тяжелить приложение. */
class AppContainer(context: Context) {
    private val client = TelegramClient(context)
    val auth: AuthRepository = AuthRepositoryImpl(client, context)
    val chats: ChatRepository = ChatRepositoryImpl(client, auth)
    private val fileRepo = FileRepositoryImpl(client)
    private val userRepo = UserRepositoryImpl(client, fileRepo)
    val messages: MessageRepository = MessageRepositoryImpl(client, fileRepo, userRepo)
    val files: FileRepository = fileRepo
    val users: UserRepository = userRepo
    val profiles: ProfileRepository = ProfileRepositoryImpl(client, fileRepo)

    fun start() = client.start()
}

class IrisApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this).also { it.start() }
    }
}
