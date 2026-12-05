package com.irisgram.data

import android.content.Context
import android.os.Build
import com.irisgram.BuildConfig
import com.irisgram.domain.model.AuthState
import com.irisgram.domain.repository.AuthRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.io.File
import java.util.Locale

class AuthRepositoryImpl(
    private val tg: TelegramClient,
    private val context: Context,
) : AuthRepository {

    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    override val state: StateFlow<AuthState> = _state.asStateFlow()

    init {
        tg.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            tg.updates.collect { u ->
                if (u is TdApi.UpdateAuthorizationState) handle(u.authorizationState)
            }
        }
    }

    private fun handle(s: TdApi.AuthorizationState) {
        when (s) {
            is TdApi.AuthorizationStateWaitTdlibParameters -> sendParameters()
            is TdApi.AuthorizationStateWaitPhoneNumber -> _state.value = AuthState.WaitPhone
            is TdApi.AuthorizationStateWaitCode -> _state.value = AuthState.WaitCode
            is TdApi.AuthorizationStateWaitPassword -> _state.value = AuthState.WaitPassword
            is TdApi.AuthorizationStateReady -> _state.value = AuthState.Ready
            is TdApi.AuthorizationStateLoggingOut,
            is TdApi.AuthorizationStateClosing,
            is TdApi.AuthorizationStateClosed -> _state.value = AuthState.Loading
            else -> _state.value = AuthState.Unsupported(s.javaClass.simpleName)
        }
    }

    private fun sendParameters() {
        if (BuildConfig.TG_API_ID == 0 || BuildConfig.TG_API_HASH.isBlank()) {
            _state.value = AuthState.Failure("Не заданы TG_API_ID / TG_API_HASH")
            return
        }
        val p = TdApi.SetTdlibParameters().apply {
            useTestDc = false
            databaseDirectory = File(context.filesDir, "td").absolutePath
            filesDirectory = File(context.filesDir, "td_files").absolutePath
            databaseEncryptionKey = ByteArray(0)
            useFileDatabase = true
            useChatInfoDatabase = true
            useMessageDatabase = true
            useSecretChats = false
            apiId = BuildConfig.TG_API_ID
            apiHash = BuildConfig.TG_API_HASH
            systemLanguageCode = Locale.getDefault().language.ifBlank { "en" }
            deviceModel = Build.MODEL
            systemVersion = Build.VERSION.RELEASE
            applicationVersion = BuildConfig.VERSION_NAME
        }
        tg.scope.launch {
            runCatching { tg.send<TdApi.Ok>(p) }
                .onFailure { _state.value = AuthState.Failure(it.message ?: "SetTdlibParameters failed") }
        }
    }

    override suspend fun submitPhone(phone: String) = runCatching {
        tg.send<TdApi.Ok>(TdApi.SetAuthenticationPhoneNumber(phone.trim(), null))
        Unit
    }

    override suspend fun submitCode(code: String) = runCatching {
        tg.send<TdApi.Ok>(TdApi.CheckAuthenticationCode(code.trim()))
        Unit
    }

    override suspend fun submitPassword(password: String) = runCatching {
        tg.send<TdApi.Ok>(TdApi.CheckAuthenticationPassword(password))
        Unit
    }

    override suspend fun logout() = runCatching {
        tg.send<TdApi.Ok>(TdApi.LogOut())
        Unit
    }
}
