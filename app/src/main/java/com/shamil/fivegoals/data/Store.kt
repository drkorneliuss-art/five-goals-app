package com.shamil.fivegoals.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executors

/** Все данные приложения «5 целей» в одном JSON-файле во внутренней памяти. Без сети и регистрации. */
class Store(private val file: File) {
    private val io = Executors.newSingleThreadExecutor()
    private val state = MutableStateFlow(load())
    val data: StateFlow<AppData> = state.asStateFlow()

    private fun load(): AppData = runCatching { if (file.isFile) AppJson.decode(file.readText()) else AppData() }
        .recoverCatching { val bak = File(file.path + ".bak"); if (bak.isFile) AppJson.decode(bak.readText()) else AppData() }
        .getOrDefault(AppData())

    @Synchronized
    fun update(f: (AppData) -> AppData) {
        val next = f(state.value)
        if (next == state.value) return
        state.value = next
        val json = AppJson.encode(next)
        io.execute { write(json) }
    }

    @Synchronized
    fun replace(d: AppData) = update { d }

    private fun write(json: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json)
        if (file.isFile) file.copyTo(File(file.path + ".bak"), overwrite = true)
        if (!tmp.renameTo(file)) { file.writeText(json); tmp.delete() }
    }

    companion object {
        @Volatile private var instance: Store? = null
        fun get(context: Context): Store = instance ?: synchronized(this) {
            instance ?: Store(File(context.applicationContext.filesDir, "fivegoals.json")).also { instance = it }
        }
    }
}
