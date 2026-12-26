package com.example.golfpose.history

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.swing.HeadMark
import com.example.golfpose.swing.SwingMoment
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** [body] is null for photos from older versions, and when no body was found. */
class SwingPhoto(
    val moment: SwingMoment,
    val head: HeadMark?,
    val jpeg: ByteArray,
    val body: List<BodyPoint>? = null,
)

/** One folder of photos per swing, named after [SwingRecord.timeMs]. Only the latest swings keep theirs. */
class SwingPhotos(
    private val folder: File,
    private val keptSwings: Int = KEPT_SWINGS,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    @Serializable
    private class Entry(
        @SerialName("moment") val moment: SwingMoment,
        @SerialName("head") val head: HeadMark? = null,
        @SerialName("body") val body: List<BodyPoint>? = null,
    ) {
        val fileName get() = "${moment.name.lowercase()}.jpg"
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Mutex()

    suspend fun save(swingMs: Long, photos: List<SwingPhoto>) = locked {
        deleteUnfinished()
        val unfinished = folder.resolve("$swingMs$UNFINISHED")
        if (!unfinished.mkdirs()) throw IOException("Couldn't create a folder for the photos")
        val entries = photos.map { photo ->
            Entry(photo.moment, photo.head, photo.body).also { unfinished.resolve(it.fileName).writeBytes(photo.jpeg) }
        }
        unfinished.resolve(INDEX).writeText(json.encodeToString(entries))
        if (!unfinished.renameTo(swingFolder(swingMs))) throw IOException("Couldn't save the photos")
        savedSwings().sortedDescending().drop(keptSwings).forEach(::deleteSwing)
    }

    suspend fun load(swingMs: Long): List<SwingPhoto> = locked {
        val saved = swingFolder(swingMs)
        val index = saved.resolve(INDEX)
        if (!index.exists()) return@locked emptyList()
        try {
            json.decodeFromString<List<Entry>>(index.readText())
                .map { SwingPhoto(it.moment, it.head, saved.resolve(it.fileName).readBytes(), it.body) }
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    suspend fun delete(swingMs: Long) = locked { deleteSwing(swingMs) }

    suspend fun deleteAll() = locked { deleteFully(folder) }

    suspend fun isEmpty() = locked { savedSwings().isEmpty() }

    private suspend fun <T> locked(action: () -> T): T =
        withContext(dispatcher) { lock.withLock { action() } }

    private fun savedSwings() = folder.list().orEmpty().mapNotNull { it.toLongOrNull() }

    private fun swingFolder(swingMs: Long) = folder.resolve(swingMs.toString())

    private fun deleteSwing(swingMs: Long) = deleteFully(swingFolder(swingMs))

    private fun deleteUnfinished() =
        folder.listFiles().orEmpty().filter { it.name.endsWith(UNFINISHED) }.forEach(::deleteFully)

    private fun deleteFully(file: File) {
        if (!file.deleteRecursively()) throw IOException("Couldn't delete all photos")
    }

    companion object {
        const val KEPT_SWINGS = 50
        private const val INDEX = "photos.json"
        private const val UNFINISHED = ".unfinished"
    }
}
