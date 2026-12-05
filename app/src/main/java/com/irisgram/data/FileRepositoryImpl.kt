package com.irisgram.data

import com.irisgram.domain.repository.FileRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.drinkless.tdlib.TdApi
import java.util.concurrent.ConcurrentHashMap

/** Скачивает файлы TDLib по требованию и хранит пути готовых файлов. */
class FileRepositoryImpl(private val tg: TelegramClient) : FileRepository {

    private val _paths = MutableStateFlow<Map<Int, String>>(emptyMap())
    override val paths: StateFlow<Map<Int, String>> = _paths.asStateFlow()
    private val requested = ConcurrentHashMap.newKeySet<Int>()

    init {
        tg.scope.launch(start = CoroutineStart.UNDISPATCHED) {
            tg.updates.collect { if (it is TdApi.UpdateFile) onFile(it.file) }
        }
    }

    private fun onFile(f: TdApi.File) {
        if (f.local.isDownloadingCompleted && f.local.path.isNotEmpty()) {
            val path = f.local.path
            _paths.update { if (it[f.id] == path) it else it + (f.id to path) }
        }
    }

    /** Запомнить путь, если файл уже есть, иначе поставить на скачивание. */
    fun track(file: TdApi.File?, priority: Int = 8) {
        file ?: return
        if (file.local.isDownloadingCompleted && file.local.path.isNotEmpty()) {
            onFile(file)
            return
        }
        if (requested.add(file.id)) {
            tg.sendAsync(TdApi.DownloadFile().apply {
                fileId = file.id
                this.priority = priority
                synchronous = false
            })
        }
    }
}
