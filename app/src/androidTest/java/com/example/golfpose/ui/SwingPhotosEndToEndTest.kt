package com.example.golfpose.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.history.SwingHistory
import com.example.golfpose.history.SwingPhotos
import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.RecentImages
import com.example.golfpose.pose.poseOptions
import com.example.golfpose.pose.toPoseFrame
import com.example.golfpose.swing.AutomaticSwingDetector
import com.example.golfpose.swing.Club
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.ui.practice.SwingSaver
import com.example.golfpose.video.GolferDrawing
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** From drawn camera images, through the pose model and the live detector, to saved photos. */
class SwingPhotosEndToEndTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val folder = context.cacheDir.resolve("photos-test")
    private val photos = SwingPhotos(folder.resolve("photos"))
    private val images = RecentImages()
    private val found = mutableMapOf<Long, List<BodyPoint>>()

    @After
    fun cleanUp() {
        folder.deleteRecursively()
    }

    @Test
    fun savesTheMomentsOfALiveSwing() = runBlocking {
        images.isOn = true
        val swing = swingInDrawing()
        SwingSaver(SwingHistory(folder.apply { mkdirs() }.resolve("swings.jsonl")), photos, images).save(
            swing,
            7,
            Club.OTHER,
        )

        val saved = photos.load(7)
        assertEquals(listOf(SwingMoment.ADDRESS, SwingMoment.TOP, SwingMoment.IMPACT), saved.map { it.moment })
        saved.zip(swing.moments).forEach { (photo, moment) ->
            assertTrue("${photo.moment} has a head mark", photo.head != null)
            val image = BitmapFactory.decodeByteArray(photo.jpeg, 0, photo.jpeg.size)
            val difference = { ms: Long -> difference(image, GolferDrawing.at(ms)) }
            val isRightImage = difference(moment.timeMs) < difference(moment.timeMs + 300)
            assertTrue("${photo.moment} is the right image", isRightImage)
            val expected = found.minBy { (ms, _) -> abs(ms - moment.timeMs) }.value
            assertEquals("${photo.moment} has the points of its own image", expected, photo.body)
        }
    }

    @Test
    fun keepsNothingWhenTurnedOff() = runBlocking {
        val bitmap = GolferDrawing.at(0)
        images.add(bitmap, 1)
        assertEquals(null, images.at(1))
        images.isOn = true
        images.add(bitmap, 2)
        images.isOn = false
        assertEquals(null, images.at(2))
    }

    private fun swingInDrawing(): SwingSummary {
        val detector = AutomaticSwingDetector(leftHanded = false)
        PoseLandmarker.createFromOptions(context, poseOptions(RunningMode.VIDEO).build()).use { model ->
            return (0L..GolferDrawing.LENGTH_MS step FRAME_MS).firstNotNullOf { ms ->
                val image = GolferDrawing.at(ms)
                // A slow phone skips the pose model for some images.
                images.add(image, ms - SKIPPED_MS)
                images.add(image, ms)
                val result = model.detectForVideo(BitmapImageBuilder(image).build(), ms)
                val frame = result.toPoseFrame(image.width, image.height)
                images.addBody(frame)
                detector.update(frame, mirrored = false).also { if (frame.points != null) found[ms] = frame.points }
            }
        }
    }

    private fun difference(a: Bitmap, b: Bitmap): Long {
        var sum = 0L
        for (x in 0 until a.width step 6) {
            for (y in 0 until a.height step 6) {
                sum += difference(a.getPixel(x, y), b.getPixel(x, y))
            }
        }
        return sum
    }

    private fun difference(a: Int, b: Int) =
        listOf(0, 8, 16).sumOf { shift -> abs((a shr shift and 0xFF) - (b shr shift and 0xFF)) }

    private companion object {
        const val FRAME_MS = 33L
        const val SKIPPED_MS = 10L
    }
}
