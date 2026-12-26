package com.example.golfpose.history

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.swing.HeadMark
import com.example.golfpose.swing.SwingMoment
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SwingPhotosTest {

    @get:Rule
    val temporary = TemporaryFolder()
    private val folder by lazy { File(temporary.root, "photos") }
    private val mark = HeadMark(1f, 2f, 3f, 4f, 5f, tooMuch = true)
    private val body = listOf(BodyPoint(10f, 20f, 0.9f), BodyPoint(30f, 40f, 0.1f))
    private val taken = listOf(
        SwingPhoto(SwingMoment.ADDRESS, null, byteArrayOf(1)),
        SwingPhoto(SwingMoment.FURTHEST, mark, byteArrayOf(2, 3), body),
    )

    private fun SwingPhotos.has(swingMs: Long) = runBlocking { load(swingMs).isNotEmpty() }

    @Test
    fun keepsPhotosAfterRestart() = runBlocking {
        SwingPhotos(folder).save(7, taken)
        val loaded = SwingPhotos(folder).load(7)
        assertEquals(listOf(SwingMoment.ADDRESS, SwingMoment.FURTHEST), loaded.map { it.moment })
        assertEquals(listOf(null, mark), loaded.map { it.head })
        assertEquals(listOf(null, body), loaded.map { it.body })
        assertArrayEquals(byteArrayOf(2, 3), loaded[1].jpeg)
    }

    @Test
    fun readsPhotosSavedByEarlierVersions() = runBlocking {
        val saved = folder.resolve("7").apply { mkdirs() }
        saved.resolve("photos.json").writeText("""[{"moment":"TOP"}]""")
        saved.resolve("top.jpg").writeBytes(byteArrayOf(4))
        val photo = SwingPhotos(folder).load(7).single()
        assertEquals(null, photo.body)
        assertArrayEquals(byteArrayOf(4), photo.jpeg)
    }

    @Test
    fun onlyTheLatestSwingsKeepTheirPhotos() = runBlocking {
        val photos = SwingPhotos(folder, keptSwings = 2)
        for (swing in listOf(9L, 10L, 11L)) photos.save(swing, taken)
        assertEquals(listOf(false, true, true), listOf(9L, 10L, 11L).map { photos.has(it) })
    }

    @Test
    fun deletesOneSwingOrEverything() = runBlocking {
        val photos = SwingPhotos(folder)
        assertTrue(photos.isEmpty())
        for (swing in 1L..3L) photos.save(swing, taken)
        photos.delete(2)
        assertEquals(listOf(true, false, true), (1L..3L).map { photos.has(it) })
        photos.deleteAll()
        assertTrue(photos.isEmpty())
        assertFalse(folder.exists())
    }

    @Test
    fun cleansUpAfterAnInterruptedSave() = runBlocking {
        val leftover = folder.resolve("5.unfinished").apply { mkdirs() }
        leftover.resolve("address.jpg").writeBytes(byteArrayOf(1))
        val photos = SwingPhotos(folder)
        assertTrue(photos.isEmpty())
        photos.save(6, taken)
        assertFalse(leftover.exists())
        assertTrue(photos.has(6))
    }
}
