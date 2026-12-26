package com.example.golfpose.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.RecordedSwing
import com.example.golfpose.swing.RecordingProblem
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.swing.SwingTimes
import com.example.golfpose.ui.history.HistoryScreen
import com.example.golfpose.ui.practice.PracticeControls
import com.example.golfpose.ui.practice.PracticeState
import com.example.golfpose.ui.start.StartActions
import com.example.golfpose.ui.start.StartScreen
import com.example.golfpose.ui.theme.GolfTheme
import com.example.golfpose.ui.video.VideoActions
import com.example.golfpose.ui.video.VideoScreen
import com.example.golfpose.ui.video.VideoState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ScreensTest {

    @get:Rule
    val compose = createComposeRule()

    private val moved = HeadSummary(
        HeadPeak(0.12f, SwingPhase.TOP),
        HeadPeak(-0.04f, SwingPhase.DOWNSWING),
        tooMuch = true,
    )

    @Test
    fun startChangesOneSettingAtATime() {
        var settings by mutableStateOf(PracticeSettings())
        val actions = StartActions(onChange = { settings = it })
        compose.setContent { GolfTheme { StartScreen(settings, actions) } }

        compose.onNodeWithText("Right-handed").assertIsSelected()
        compose.onNodeWithText("Left-handed").performClick().assertIsSelected()
        compose.onNodeWithText("Beep during the swing").performClick()
        compose.onNodeWithText("Sound alerts").performClick()
        compose.onNodeWithText("Beep during the swing").assertDoesNotExist()
        compose.onNodeWithText("Results only show on screen.").assertIsDisplayed()
        assertEquals(PracticeSettings(leftHanded = true, soundOn = false, beepDuringSwing = true), settings)
    }

    @Test
    fun appOpensOnStartAndComesBackToIt() {
        compose.setContent { GolfPoseApp() }
        for (screen in listOf("Swing history", "Analyze a video")) {
            compose.onNodeWithContentDescription(screen).performClick()
            compose.onNodeWithText("Start practice").assertDoesNotExist()
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Start practice").assertIsDisplayed()
        }
    }

    @Test
    fun practiceShowsLiveMovementAndLastSwing() {
        val sway = SwayState.Tracking(0.13f, 0.02f, false, true, false, 0f, 0f, 1f)
        compose.setContent {
            GolfTheme(isCamera = true) { PracticeControls(PracticeState(null, sway, SwingSummary(moved)), {}, {}, {}, {}) }
        }
        compose.onNodeWithText("13%").assertIsDisplayed()
        compose.onNodeWithText("12%").assertIsDisplayed()
        compose.onNodeWithText("Head sway").assertIsDisplayed()
        compose.onNodeWithText("Away from target 12%, Down 4%").assertIsDisplayed()
    }

    @Test
    fun savedSetupCanBeClearedAgain() {
        var state by mutableStateOf(PracticeState(sway = SwayState.Ready))
        compose.setContent {
            GolfTheme(isCamera = true) {
                PracticeControls(
                    state,
                    onSaveSetup = { state = state.copy(usesSavedSetup = true) },
                    onClearSetup = { state = state.copy(usesSavedSetup = false) },
                    onSwitchCamera = {},
                    onBack = {},
                )
            }
        }
        compose.onNodeWithText("Ready").assertIsDisplayed()
        compose.onNodeWithText("Save setup").performClick()
        compose.onNodeWithText("Clear saved setup").performClick()
        compose.onNodeWithText("Save setup").assertIsDisplayed()
    }

    @Test
    fun practiceSaysWhenASwingWasNotMeasured() {
        val state = PracticeState(lastSwing = SwingSummary(null))
        compose.setContent { GolfTheme(isCamera = true) { PracticeControls(state, {}, {}, {}, {}) } }
        compose.onNodeWithText("Not measured").assertIsDisplayed()
    }

    @Test
    fun historyAcceptsSwingsWithTheSameTime() {
        val swing = SwingRecord(1, moved)
        compose.setContent { GolfTheme { HistoryScreen(listOf(swing, swing), {}, {}) } }
        compose.onAllNodesWithContentDescription("Delete swing").assertCountEquals(2)
        compose.onAllNodesWithText("Head sway 12%").assertCountEquals(2)
    }

    @Test
    fun deletingAsksFirst() {
        val swings = listOf(SwingRecord(System.currentTimeMillis(), moved))
        val deleted = mutableListOf<SwingRecord>()
        compose.setContent { GolfTheme { HistoryScreen(swings, {}, { deleted += it }) } }

        compose.onAllNodesWithContentDescription("Delete swing").onFirst().performClick()
        assertEquals(emptyList<SwingRecord>(), deleted)
        compose.onNodeWithText("Delete").performClick()
        assertEquals(swings, deleted)
    }

    @Test
    fun videoReviewSwitchesSwingAndMoment() {
        val swings = listOf(
            RecordedSwing(SwingTimes(1_000, 1_800, 2_000), moved),
            RecordedSwing(SwingTimes(9_000, 9_800, 10_000), null),
        )
        var selected = -1
        var moment = -1L
        val actions = VideoActions(onSelectSwing = { selected = it }, onShowMoment = { moment = it })
        compose.setContent { GolfTheme { VideoScreen(VideoState.Review(swings, null), actions) } }

        compose.onNodeWithText("12%, at the top").assertIsDisplayed()
        compose.onNodeWithText("Top").performClick()
        assertEquals(1_800L, moment)
        compose.onNodeWithText("Swing 2").performClick()
        assertEquals(1, selected)
    }

    @Test
    fun sideViewIsExplainedWhenNoSwingIsFound() {
        val state = VideoState.NoSwings(RecordingProblem.FILMED_FROM_THE_SIDE)
        compose.setContent { GolfTheme { VideoScreen(state, VideoActions()) } }
        compose.onNodeWithText("filmed from the side", substring = true).assertIsDisplayed()
        compose.onNodeWithText("No swing found", substring = true).assertIsDisplayed()
    }
}
