package com.example.golfpose.video

import android.graphics.Bitmap
import android.net.Uri
import androidx.core.graphics.scale
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Turns real videos into test material. Run by scripts/videos.sh, and skipped when there are no videos. */
class VideoExport {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = context.filesDir.resolve("videos")
    private val videos = folder.listFiles { file -> file.extension == "mp4" }.orEmpty().sorted()

    @Before
    fun needsVideos() = assumeTrue(videos.isNotEmpty())

    @Test
    fun pictures() = videos.parallelStream().forEach { video ->
        val pictures = folder.resolve("${video.nameWithoutExtension}-pictures").apply { mkdirs() }
        VideoDecoder(context, Uri.fromFile(video)).use { decoder ->
            do {
                val hasMore = decoder.step { image, timeUs ->
                    val upright = image.toSmallUprightBitmap(decoder.rotationDegrees)
                    val name = (timeUs / 1_000).toString().padStart(5, '0')
                    pictures.resolve("$name.jpg").outputStream().use {
                        upright.scale(upright.width / 2, upright.height / 2)
                            .compress(Bitmap.CompressFormat.JPEG, 85, it)
                    }
                }
            } while (hasMore)
        }
    }

    @Test
    fun sound() = videos.parallelStream().forEach { video ->
        folder.resolve("${video.nameWithoutExtension}.sound.csv")
            .writeText(soundLevels(video).entries.joinToString("\n") { "${it.key},${it.value}" })
    }

    @Test
    fun bodyPoints() = videos.parallelStream().forEach { video ->
        val frames = runBlocking { VideoPoseReader(context).read(Uri.fromFile(video)) {} }
        val lines = frames.map { frame ->
            val points = frame.points.orEmpty().flatMap { listOf(it.x, it.y, it.visibility) }
            (listOf(frame.timeMs, frame.imageWidth, frame.imageHeight) + points).joinToString(",")
        }
        folder.resolve("${video.nameWithoutExtension}.points.csv").writeText(lines.joinToString("\n"))
    }
}
