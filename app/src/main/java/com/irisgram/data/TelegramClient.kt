package com.irisgram.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.Client
import org.drinkless.tdlib.TdApi
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class TdException(val code: Int, message: String) : Exception(message)

/**
 * Единственное место, которое знает про Client TDLib.
 * Если у выбранной сборки TDLib другой пакет (org.drinkless.td.libcore.telegram)
 * или Function не generic — правится только этот файл.
 */
class TelegramClient(@Suppress("unused") private val context: Context) {

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _updates = MutableSharedFlow<TdApi.Object>(
        extraBufferCapacity = 4096,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val updates: SharedFlow<TdApi.Object> = _updates.asSharedFlow()

    private var client: Client? = null

    /** Вызывать ПОСЛЕ создания всех репозиториев, чтобы они уже подписались на updates. */
    fun start() {
        if (client != null) return
        Client.execute(TdApi.SetLogVerbosityLevel().apply { newVerbosityLevel = 1 })
        client = Client.create({ obj: TdApi.Object -> _updates.tryEmit(obj) }, null, null)
    }

    suspend fun <T : TdApi.Object> send(query: TdApi.Function<*>): T =
        suspendCancellableCoroutine { cont ->
            val c = client ?: run {
                cont.resumeWithException(IllegalStateException("TDLib not started"))
                return@suspendCancellableCoroutine
            }
            @Suppress("UNCHECKED_CAST")
            c.send(query as TdApi.Function<TdApi.Object>) { r: TdApi.Object ->
                if (r is TdApi.Error) {
                    cont.resumeWithException(TdException(r.code, r.message))
                } else {
                    @Suppress("UNCHECKED_CAST")
                    cont.resume(r as T)
                }
            }
        }

    /** Fire-and-forget (скачивание файлов и т.п.). */
    fun sendAsync(query: TdApi.Function<*>) {
        @Suppress("UNCHECKED_CAST")
        client?.send(query as TdApi.Function<TdApi.Object>) { }
    }
}
