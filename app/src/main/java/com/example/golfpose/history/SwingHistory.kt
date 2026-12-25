package com.example.golfpose.history

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class SwingHistory(
    private val file: File,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()
    private var isLoaded = false
    private val saved = MutableStateFlow<List<SwingRecord>>(emptyList())

    val swings: StateFlow<List<SwingRecord>> = saved.asStateFlow()

    suspend fun load() = locked { }

    suspend fun add(swing: SwingRecord) = locked {
        appendOnNewLine(json.encodeToString(swing))
        saved.value += swing
    }

    suspend fun remove(swing: SwingRecord) = locked {
        val remaining = saved.value - swing
        replaceFileSafely(remaining.joinToString("") { "\n" + json.encodeToString(it) })
        saved.value = remaining
    }

    private suspend fun locked(action: () -> Unit) = withContext(dispatcher) {
        lock.withLock {
            if (!isLoaded) {
                saved.value = read()
                isLoaded = true
            }
            action()
        }
    }

    private fun appendOnNewLine(line: String) = file.appendText("\n" + line)

    private fun replaceFileSafely(text: String) {
        val copy = File(file.path + ".tmp")
        copy.writeText(text)
        Files.move(copy.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private fun read(): List<SwingRecord> =
        if (file.exists()) file.readLines().mapNotNull(::parse) else emptyList()

    private fun parse(line: String): SwingRecord? = try {
        if (line.isBlank()) null else json.decodeFromString<SwingRecord>(line)
    } catch (_: SerializationException) {
        null
    }
}
