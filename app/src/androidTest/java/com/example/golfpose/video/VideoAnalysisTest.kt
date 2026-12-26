package com.example.golfpose.video

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Log
import androidx.core.graphics.get
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.swing.analyzeRecording
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class VideoAnalysisTest {

    @Test
    fun framesAreUprightAndInOrder() {
        val times = mutableListOf<Long>()
        val frames = mutableListOf<Bitmap>()
        VideoDecoder(context, video).use { decoder ->
            do {
                val hasMore = decoder.step { image, timeUs ->
                    times += timeUs / 1_000
                    if (times.size == 1) frames += image.toSmallUprightBitmap(decoder.rotationDegrees)
                }
            } while (hasMore)
        }
        assertEquals((0L until GolferDrawing.LENGTH_MS step 33).toList(), times)
        assertLooksLikeTheDrawing(frames.single(), 0)
    }

    @Test
    fun stillShowsTheRequestedMoment() = runBlocking {
        VideoStills(context, video).use { stills ->
            for (time in listOf(990L, 1_914L)) {
                val still = stills.at(time, GolferDrawing.WIDTH, GolferDrawing.HEIGHT)
                assertNotNull(still)
                assertLooksLikeTheDrawing(still!!, time)
            }
        }
    }

    @Test
    fun findsTheSwingInAVideoFile() = runBlocking {
        val progress = mutableListOf<Float>()
        val start = System.nanoTime()
        val frames = VideoPoseReader(context).read(video) { progress += it }
        val ms = (System.nanoTime() - start) / 1_000_000
        val analysis = analyzeRecording(frames)
        val withBody = frames.count { it.points != null }
        Log.i("VideoAnalysisTest", "${frames.size} frames in $ms ms, $withBody with body, $analysis")

        assertTrue(progress.last() > 0.95f)
        val impact = analysis.swings.single().times.impactMs
        assertEquals(GolferDrawing.IMPACT_MS.toFloat(), impact.toFloat(), 70f)
    }

    @Test
    fun aFileWithoutVideoGivesAnError() {
        val text = File(context.cacheDir, "text.mp4").apply { writeText("not a video") }
        assertThrows(IOException::class.java) { VideoDecoder(context, Uri.fromFile(text)) }
        text.delete()
    }

    private fun assertLooksLikeTheDrawing(actual: Bitmap, timeMs: Long) {
        val expected = GolferDrawing.at(timeMs)
        assertEquals(expected.width to expected.height, actual.width to actual.height)
        val differences = (5 until expected.height step 10).flatMap { y ->
            (5 until expected.width step 10).map { x -> difference(expected[x, y], actual[x, y]) }
        }
        assertTrue("Average difference ${differences.average()}", differences.average() < 12)
    }

    private fun difference(a: Int, b: Int) = maxOf(
        abs(Color.red(a) - Color.red(b)),
        abs(Color.green(a) - Color.green(b)),
        abs(Color.blue(a) - Color.blue(b)),
    )

    companion object {
        private val context = InstrumentationRegistry.getInstrumentation().targetContext
        private val file = File(context.cacheDir, "golfer.mp4")
        private val video = Uri.fromFile(file)

        @BeforeClass
        @JvmStatic
        fun writeVideo() = writeGolferVideo(file)

        @AfterClass
        @JvmStatic
        fun deleteVideo() {
            file.delete()
        }
    }
}
