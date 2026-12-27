package com.example.golfpose.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.golfpose.history.SwingRecord
import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.settings.PracticeSettings
import com.example.golfpose.sway.SwayState
import com.example.golfpose.swing.Club
import com.example.golfpose.swing.HeadPeak
import com.example.golfpose.swing.HeadSummary
import com.example.golfpose.swing.HipSlide
import com.example.golfpose.swing.RecordedSwing
import com.example.golfpose.swing.RecordingProblem
import com.example.golfpose.swing.SwingMoment
import com.example.golfpose.swing.SwingPhase
import com.example.golfpose.swing.SwingSummary
import com.example.golfpose.swing.SwingTimes
import com.example.golfpose.swing.Tempo
import com.example.golfpose.swing.TowardTarget
import com.example.golfpose.ui.history.HistoryScreen
import com.example.golfpose.ui.history.ShownPhoto
import com.example.golfpose.ui.history.SwingDetailsScreen
import com.example.golfpose.ui.practice.PracticeActions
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
        compose.onNodeWithText("Driver").performClick().assertIsSelected()
        compose.onNodeWithText("Beep during the swing").performScrollTo().performClick()
        compose.onNodeWithText("Sound alerts").performScrollTo().performClick()
        compose.onNodeWithText("Beep during the swing").assertDoesNotExist()
        compose.onNodeWithText("Results only show on screen.").assertIsDisplayed()
        val wanted =
            PracticeSettings(leftHanded = true, soundOn = false, beepDuringSwing = true, club = Club.DRIVER)
        assertEquals(wanted, settings)
    }

    @Test
    fun photosAreSavedOnlyAfterTheExplanation() {
        var settings by mutableStateOf(PracticeSettings())
        compose.setContent { GolfTheme { StartScreen(settings, StartActions(onChange = { settings = it })) } }

        compose.onNodeWithText("Swing photos").performScrollTo().performClick()
        compose.onNodeWithText("The photos stay on this phone.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(false, settings.swingPhotos)

        compose.onNodeWithText("Swing photos").performClick()
        compose.onNodeWithText("Turn on").performClick()
        assertEquals(true, settings.swingPhotos)
    }

    @Test
    fun turningPhotosOffOffersToDeleteThem() {
        var settings by mutableStateOf(PracticeSettings(swingPhotos = true))
        var deleted = 0
        val actions = StartActions(onChange = { settings = it }, onDeletePhotos = { deleted++ })
        compose.setContent { GolfTheme { StartScreen(settings, actions, hasPhotos = true) } }

        compose.onNodeWithText("Swing photos").performScrollTo().performClick()
        assertEquals(false, settings.swingPhotos)
        assertEquals(0, deleted)
        compose.onNodeWithText("Delete photos").performClick()
        assertEquals(1, deleted)
        compose.onNodeWithText("Delete photos").assertDoesNotExist()
    }

    @Test
    fun detailsShowPhotosAndLimits() {
        val photos = listOf(SwingMoment.ADDRESS, SwingMoment.FURTHEST, SwingMoment.IMPACT)
            .map { ShownPhoto(it, ImageBitmap(48, 64), null) }
        compose.setContent { GolfTheme { SwingDetailsScreen(SwingRecord(1, moved), photos, {}) } }

        compose.onNodeWithContentDescription("Photo of your swing: Furthest").assertIsDisplayed()
        compose.onNodeWithText("Impact").performClick()
        compose.onNodeWithContentDescription("Photo of your swing: Impact").assertIsDisplayed()
        compose.onNodeWithText("Limit 10%").assertIsDisplayed()
        compose.onNodeWithText("No limit in this direction").assertIsDisplayed()
    }

    @Test
    fun bodyPointsCanBeHidden() {
        val body = List(33) { BodyPoint(24f, 32f, 1f) }
        val photos = listOf(
            ShownPhoto(SwingMoment.TOP, ImageBitmap(48, 64), null, body),
            ShownPhoto(SwingMoment.IMPACT, ImageBitmap(48, 64), null),
        )
        compose.setContent { GolfTheme { SwingDetailsScreen(SwingRecord(1, moved), photos, {}) } }

        compose.onNodeWithContentDescription("Show body points").assertIsOn().performClick().assertIsOff()
        compose.onNodeWithText("Impact").performClick()
        compose.onNodeWithContentDescription("Show body points").assertDoesNotExist()
        compose.onNodeWithText("Top").performClick()
        compose.onNodeWithContentDescription("Show body points").assertIsOff()
    }

    @Test
    fun tappingASwingOpensIt() {
        val swing = SwingRecord(1, moved)
        var opened: SwingRecord? = null
        compose.setContent { GolfTheme { HistoryScreen(listOf(swing), {}, {}, onOpen = { opened = it }) } }
        compose.onNodeWithText("Head sway 12%").performClick()
        assertEquals(swing, opened)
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
        val state = PracticeState(null, sway, SwingSummary(moved))
        compose.setContent { GolfTheme(isCamera = true) { PracticeControls(state, PracticeActions()) } }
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
                    PracticeActions(
                        onSaveSetup = { state = state.copy(usesSavedSetup = true) },
                        onClearSetup = { state = state.copy(usesSavedSetup = false) },
                    ),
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
        compose.setContent { GolfTheme(isCamera = true) { PracticeControls(state, PracticeActions()) } }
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
    fun tempoIsShownForEverySwingThatHasOne() {
        val timed = SwingRecord(1, moved, Tempo(750, 300))
        val practice = PracticeState(lastSwing = SwingSummary(null, tempo = timed.tempo))
        var screen by mutableStateOf("history")
        compose.setContent {
            GolfTheme {
                when (screen) {
                    "history" -> HistoryScreen(listOf(timed, SwingRecord(2, moved)), {}, {})
                    "details" -> SwingDetailsScreen(timed, emptyList(), {})
                    "practice" -> PracticeControls(practice, PracticeActions())
                    else -> VideoScreen(
                        VideoState.Review(listOf(RecordedSwing(SwingTimes(0, 1, 2, timed.tempo), moved)), null),
                        VideoActions(),
                    )
                }
            }
        }
        compose.onNodeWithText("Tempo, last 1").assertIsDisplayed()
        compose.onAllNodesWithText("2.5:1").assertCountEquals(2)
        for (next in listOf("details", "practice", "video")) {
            screen = next
            compose.onNodeWithText("2.5:1").assertIsDisplayed()
        }
    }

    @Test
    fun hipSlideIsShownForEverySwingThatHasOne() {
        val hips = HipSlide(0.05f, -0.07f)
        var screen by mutableStateOf("details")
        compose.setContent {
            GolfTheme {
                when (screen) {
                    "details" -> SwingDetailsScreen(SwingRecord(1, moved, hips = hips), emptyList(), {})
                    "practice" ->
                        PracticeControls(PracticeState(lastSwing = SwingSummary(moved, hips = hips)), PracticeActions())
                    else -> VideoScreen(
                        VideoState.Review(listOf(RecordedSwing(SwingTimes(0, 1, 2), moved, hips)), null),
                        VideoActions(),
                    )
                }
            }
        }
        for (next in listOf("details", "practice", "video")) {
            screen = next
            compose.onNodeWithText("5% away, 7% toward at impact").assertIsDisplayed()
        }
    }

    @Test
    fun movementTowardTheTargetIsShownForEveryMeasuredSwing() {
        val head = moved.copy(towardTarget = TowardTarget(-0.06f, -0.04f))
        var screen by mutableStateOf("details")
        compose.setContent {
            GolfTheme {
                when (screen) {
                    "details" -> SwingDetailsScreen(SwingRecord(1, head), emptyList(), {})
                    "practice" -> PracticeControls(PracticeState(lastSwing = SwingSummary(head)), PracticeActions())
                    else -> VideoScreen(
                        VideoState.Review(listOf(RecordedSwing(SwingTimes(0, 1, 2), head)), null),
                        VideoActions(),
                    )
                }
            }
        }
        for (next in listOf("details", "practice", "video")) {
            screen = next
            compose.onNodeWithText("At most 6%, 4% at impact").assertIsDisplayed()
        }
    }

    @Test
    fun aHeadThatStayedBehindTheBallMovedNoneTowardTheTarget() {
        val swing = SwingSummary(moved.copy(towardTarget = TowardTarget(0f, 0.09f)))
        compose.setContent {
            GolfTheme(isCamera = true) { PracticeControls(PracticeState(lastSwing = swing), PracticeActions()) }
        }
        compose.onNodeWithText("None, 9% away at impact").assertIsDisplayed()
    }

    @Test
    fun clubCanBeChangedOnTheCameraScreen() {
        var state by mutableStateOf(PracticeState())
        val actions = PracticeActions(onChangeClub = { state = state.copy(club = it) })
        compose.setContent { GolfTheme(isCamera = true) { PracticeControls(state, actions) } }
        compose.onNodeWithText("Other clubs").assertIsSelected()
        compose.onNodeWithText("Driver").performClick().assertIsSelected()
        assertEquals(Club.DRIVER, state.club)
    }

    @Test
    fun historyKeepsClubsApart() {
        val swings = listOf(SwingRecord(1, moved, club = Club.DRIVER), SwingRecord(2, moved))
        compose.setContent { GolfTheme { HistoryScreen(swings, {}, {}) } }
        compose.onNodeWithText("Driver").assertIsDisplayed()
        compose.onNodeWithText("Club not recorded").assertIsDisplayed()
        compose.onAllNodesWithText("Steady, last 1").assertCountEquals(2)
        compose.onNodeWithText("Driver, ", substring = true).assertIsDisplayed()
    }

    @Test
    fun sideViewIsExplainedWhenNoSwingIsFound() {
        val state = VideoState.NoSwings(RecordingProblem.FILMED_FROM_THE_SIDE)
        compose.setContent { GolfTheme { VideoScreen(state, VideoActions()) } }
        compose.onNodeWithText("filmed from the side", substring = true).assertIsDisplayed()
        compose.onNodeWithText("No swing found", substring = true).assertIsDisplayed()
    }
}
