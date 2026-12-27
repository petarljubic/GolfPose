package com.example.golfpose.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.Club
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.swing.Tempo
import com.example.golfpose.ui.components.PoseOverlay
import com.example.golfpose.ui.history.HistoryScreen
import com.example.golfpose.ui.history.ShownPhoto
import com.example.golfpose.ui.history.SwingDetailsScreen
import com.example.golfpose.ui.practice.PracticeActions
import com.example.golfpose.ui.practice.PracticeControls
import com.example.golfpose.ui.practice.PracticeState
import com.example.golfpose.ui.start.StartActions
import com.example.golfpose.ui.start.StartScreen
import com.example.golfpose.ui.theme.GolfTheme
import com.example.golfpose.ui.video.Still
import com.example.golfpose.ui.video.VideoActions
import com.example.golfpose.ui.video.VideoScreen
import com.example.golfpose.ui.video.VideoState
import com.example.golfpose.video.PracticeVideo
import kotlin.math.abs
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/**
 * Draws the screens for the README. scripts/screens.sh copies the images to docs/screenshots. Screens with a
 * golfer use real videos from the private folder, and are skipped without them. The history is sample data.
 */
class ReadmeScreenshots {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun start() = capture("start") { StartScreen(PracticeSettings(), StartActions()) }

    @Test
    fun steady() {
        val takeaway = swing().live.first { (_, update) -> update.sway is SwayState.Tracking }.first.timeMs
        val last = steadySwing().recorded.first { it.head?.tooMuch == false }
        capturePractice("steady", takeaway + 200, SwingSummary(last.head, tempo = last.times.tempo, hips = last.hips))
    }

    @Test
    fun warning() = capturePractice("warning", measuredSwing().momentMs(SwingMoment.FURTHEST), measuredSwing())

    @Test
    fun history() = capture("history") {
        val now = System.currentTimeMillis()
        val swings = listOf(0.03f to 0.01f, 0.12f to 0.02f, 0.05f to -0.03f, -0.04f to -0.02f)
            .mapIndexed { i, (away, rise) ->
                val club = if (i < 2) Club.DRIVER else Club.OTHER
                SwingRecord(now - i * 70_000, summary(away, rise), Tempo(720L + i * 30, 290), club = club)
            }
        HistoryScreen(swings, onBack = {}, onDelete = {})
    }

    @Test
    fun video() {
        val swings = swing().recorded
        val topMs = swings.first().times.topMs
        val frame = swing().frameAt(topMs)
        val still = Still(swing().pictureOf(frame).asImageBitmap(), frame)
        capture("video") { VideoScreen(VideoState.Review(swings, null, 0, topMs, still), VideoActions()) }
    }

    @Test
    fun details() {
        val summary = measuredSwing()
        val photos = summary.moments.map {
            val frame = swing().frameAt(it.timeMs)
            ShownPhoto(it.moment, swing().pictureOf(frame).asImageBitmap(), it.head, frame.points)
        }
        val record = SwingRecord(System.currentTimeMillis(), summary.head, summary.tempo, summary.hips, Club.OTHER)
        capture("details") { SwingDetailsScreen(record, photos, onBack = {}) }
    }

    private fun measuredSwing() = swing().live.firstNotNullOf { (_, update) -> update.swing }

    private fun SwingSummary.momentMs(moment: SwingMoment) = moments.first { it.moment == moment }.timeMs

    private fun capturePractice(name: String, timeMs: Long, last: SwingSummary) {
        val (frame, update) = swing().live.minBy { (frame, _) -> abs(frame.timeMs - timeMs) }
        val picture = swing().pictureOf(frame).asImageBitmap()
        capture(name, isCamera = true) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                PoseOverlay({ frame }, Modifier.fillMaxSize(), { update.sway })
                PracticeControls(PracticeState(frame, update.sway, last), PracticeActions())
            }
        }
    }

    private fun capture(name: String, isCamera: Boolean = false, screen: @Composable () -> Unit) {
        compose.setContent { GolfTheme(isCamera, screen) }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = InstrumentationRegistry.getInstrumentation().targetContext.filesDir
        folder.resolve("$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun summary(away: Float, rise: Float) = HeadSummary(
        HeadPeak(away, SwingPhase.TOP),
        HeadPeak(rise, SwingPhase.DOWNSWING),
        tooMuch = away > 0.10f,
    )

    /** Finding the body takes a while, so each video is read once for all tests. */
    private companion object {
        val swingVideo by lazy { PracticeVideo.find("swing") }
        val steadyVideo by lazy { PracticeVideo.find("steady") }

        fun swing() = needed(swingVideo)
        fun steadySwing() = needed(steadyVideo)

        fun needed(video: PracticeVideo?): PracticeVideo {
            assumeTrue("No private videos on this computer", video != null)
            return video!!
        }
    }
}
