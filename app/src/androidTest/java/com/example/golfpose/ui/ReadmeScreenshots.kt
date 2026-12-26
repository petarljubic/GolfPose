package com.example.golfpose.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.MediaPipeLandmark
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.HeadMark
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.RecordedSwing
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.swing.SwingTimes
import com.example.golfpose.swing.Tempo
import com.example.golfpose.ui.components.PoseOverlay
import com.example.golfpose.ui.history.HistoryScreen
import com.example.golfpose.ui.history.ShownPhoto
import com.example.golfpose.ui.history.SwingDetailsScreen
import com.example.golfpose.ui.practice.PracticeControls
import com.example.golfpose.ui.practice.PracticeState
import com.example.golfpose.ui.start.StartActions
import com.example.golfpose.ui.start.StartScreen
import com.example.golfpose.ui.theme.GolfTheme
import com.example.golfpose.ui.video.Still
import com.example.golfpose.ui.video.VideoActions
import com.example.golfpose.ui.video.VideoScreen
import com.example.golfpose.ui.video.VideoState
import com.example.golfpose.video.GolferDrawing
import org.junit.Rule
import org.junit.Test

/** Draws the screens with sample data. scripts/screens.sh copies the images to docs/screenshots. */
class ReadmeScreenshots {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun start() = capture("start") { StartScreen(PracticeSettings(), StartActions()) }

    @Test
    fun steady() = capture("steady", isCamera = true) {
        Practice(headX = 240f, hands = 240f to 350f, away = 0.02f, last = summary(0.04f, -0.03f))
    }

    @Test
    fun warning() = capture("warning", isCamera = true) {
        Practice(headX = 195f, hands = 165f to 190f, away = 0.13f, last = summary(0.12f, -0.03f))
    }

    @Test
    fun history() = capture("history") {
        val now = System.currentTimeMillis()
        val swings = listOf(0.03f to 0.01f, 0.12f to 0.02f, 0.05f to -0.03f, -0.04f to -0.02f)
            .mapIndexed { i, (away, rise) ->
                SwingRecord(now - i * 70_000, summary(away, rise), Tempo(720L + i * 30, 290))
            }
        HistoryScreen(swings, onBack = {}, onDelete = {})
    }

    @Test
    fun video() = capture("video") {
        val times = SwingTimes(addressMs = 1_200, topMs = 1_980, impactMs = 2_240, Tempo(720, 290))
        val still = Still(
            GolferDrawing.at(times.topMs).asImageBitmap(),
            PoseFrame(golferInDrawing, 360, 640, 1),
        )
        val swings = listOf(
            RecordedSwing(times, summary(0.04f, -0.03f)),
            RecordedSwing(times, summary(0.12f, 0.02f)),
        )
        VideoScreen(VideoState.Review(swings, null, 0, times.topMs, still), VideoActions())
    }

    @Test
    fun details() = capture("details") {
        val times = SwingTimes(addressMs = 1_200, topMs = 1_980, impactMs = 2_240)
        val head = HeadMark(setupX = 222f, setupY = 134f, headX = 180f, headY = 134f, bodyHeight = 440f, tooMuch = true)
        val photos = listOf(
            SwingMoment.ADDRESS to times.addressMs,
            SwingMoment.FURTHEST to times.topMs,
            SwingMoment.IMPACT to times.impactMs,
        ).map { (moment, ms) -> ShownPhoto(moment, GolferDrawing.at(ms).asImageBitmap(), head, golferInDrawing) }
        val swing = SwingRecord(System.currentTimeMillis(), summary(0.12f, 0.02f), Tempo(720, 290))
        SwingDetailsScreen(swing, photos, onBack = {})
    }

    private fun capture(name: String, isCamera: Boolean = false, screen: @Composable () -> Unit) {
        compose.setContent { GolfTheme(isCamera, screen) }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        val folder = InstrumentationRegistry.getInstrumentation().targetContext.filesDir
        folder.resolve("$name.png").outputStream().use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Composable
    private fun Practice(
        headX: Float,
        hands: Pair<Float, Float>,
        away: Float,
        last: HeadSummary,
    ) {
        val isWarning = away > 0.10f
        val sway = SwayState.Tracking(away, -0.01f, false, isWarning, false, 240f, 168f, 350f)
        val frame = PoseFrame(golfer(headX, hands), 480, 640, 1)
        val state = PracticeState(frame, sway, SwingSummary(last, tempo = Tempo(720, 290)))
        val grass = Brush.verticalGradient(listOf(Color(0xFF6F8C86), Color(0xFF35523B)))
        Box(Modifier.fillMaxSize().background(grass)) {
            PoseOverlay({ frame }, Modifier.fillMaxSize(), { sway })
            PracticeControls(state, {}, {}, {}, {})
        }
    }

    /** The points that fit [GolferDrawing] at the top of the swing. */
    private val golferInDrawing
        get() = golfer(240f, 145f to 194f).map { it.copy(x = it.x - 60f, y = it.y * 1.27f - 82f) }

    private fun golfer(headX: Float, hands: Pair<Float, Float>): List<BodyPoint> {
        val (handX, handY) = hands
        val lean = (headX - 240f) / 2
        val body = with(MediaPipeLandmark) {
            mapOf(
                LEFT_EAR to (headX + 10 to 170f),
                RIGHT_EAR to (headX - 10 to 170f),
                LEFT_SHOULDER to (275 + lean to 230f),
                RIGHT_SHOULDER to (205 + lean to 230f),
                LEFT_ELBOW to ((275 + lean + handX) / 2 + 6 to (230 + handY) / 2),
                RIGHT_ELBOW to ((205 + lean + handX) / 2 - 14 to (230 + handY) / 2 + 14),
                LEFT_WRIST to (handX + 3 to handY),
                RIGHT_WRIST to (handX - 3 to handY),
                LEFT_HIP to (262f to 350f),
                RIGHT_HIP to (218f to 350f),
                LEFT_KNEE to (276f to 436f),
                RIGHT_KNEE to (204f to 436f),
                LEFT_ANKLE to (286f to 518f),
                RIGHT_ANKLE to (194f to 518f),
            )
        }
        return List(33) { i -> body[i]?.let { (x, y) -> BodyPoint(x, y, 1f) } ?: BodyPoint(0f, 0f, 0f) }
    }

    private fun summary(away: Float, rise: Float) = HeadSummary(
        HeadPeak(away, SwingPhase.TOP),
        HeadPeak(rise, SwingPhase.DOWNSWING),
        tooMuch = away > 0.10f,
    )
}
