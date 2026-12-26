package com.example.golfpose.swing

import com.example.golfpose.pose.BodyPoint
import com.example.golfpose.pose.PoseFrame
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Compares the app with answers written by hand for real videos. The data stays in the private folder,
 * so this is skipped on other computers. scripts/videos.sh creates the body points. Known misses are
 * allowed, but a new miss or an invented swing fails.
 */
class RealSwingsTest {

    private class Expected(
        val video: String,
        val kind: String,
        val topMs: Long?,
        val impactMs: Long?,
        val isKnownMiss: Boolean,
    ) {
        // Without an address position, impact can only be estimated.
        val maxErrorMs = if (kind == "starts-mid-swing") 100L else 70L
    }

    private val folder = File("../private/swings")

    @Test
    fun matchesTheAnswersWrittenByHand() {
        val problems = readAnswers().flatMap { (video, expected) -> compare(video, expected) }
        assertEquals(problems.joinToString("\n"), 0, problems.size)
    }

    /** Live needs a pause at the ball, so it should find exactly the "normal" swings. */
    @Test
    fun livePracticeMeasuresLikeTheVideoAnalysis() {
        for ((video, expected) in readAnswers()) {
            val frames = readFrames(folder.resolve("$video.points.csv"))
            val normal = expected.filter { it.kind == "normal" }
            val wanted = analyzeRecording(frames).swings
                .filter { swing -> normal.any { swing.times.matches(it) } }
                .map { Triple(it.head, it.times.tempo, it.hips) }
            val detector = AutomaticSwingDetector(leftHanded = false)
            val live = frames.mapNotNull { detector.update(it, mirrored = false) }
                .filter { it.head != null }
                .map { Triple(it.head, it.tempo, it.hips) }
            println("$video live: $live")
            assertEquals(video, normal.size, live.size)
            assertEquals(video, wanted, live)
        }
    }

    /** Only the downswing has answers by hand. Nobody wrote down when the hands left the ball. */
    @Test
    fun timesTheDownswingCloseToTheAnswers() {
        for ((video, expected) in readAnswers()) {
            val swings = analyzeRecording(readFrames(folder.resolve("$video.points.csv"))).swings
            for (times in swings.map { it.times }) {
                val answer = expected.first { it.impactMs != null && times.matches(it) }
                val downswingMs = times.tempo?.downswingMs
                val wantedMs = answer.impactMs!! - answer.topMs!!
                val timing = "downswing $downswingMs ms, by hand $wantedMs ms, tempo ${times.tempo?.ratio}"
                println("$video ${answer.kind}: $timing")
                if (answer.kind == "starts-mid-swing") {
                    assertNull(video, downswingMs)
                } else {
                    assertEquals(video, wantedMs.toFloat(), downswingMs!!.toFloat(), 70f)
                }
            }
        }
    }

    private fun readAnswers(): Map<String, List<Expected>> {
        val answers = folder.resolve("expected.csv")
        assumeTrue("No private videos on this computer", answers.exists())
        return answers.readLines().filterNot { it.startsWith("#") || it.isBlank() }
            .map(::parseExpected)
            .groupBy { it.video }
    }

    private fun compare(video: String, expected: List<Expected>): List<String> {
        val result = analyzeRecording(readFrames(folder.resolve("$video.points.csv")))
        val found = result.swings.map { it.times }
        println("$video ${expected.map { it.kind }.distinct()}")
        result.swings.forEach { println("    $it") }

        val wanted = expected.filter { it.impactMs != null }
        val (seen, unseen) = wanted.partition { want -> found.any { it.matches(want) } }
        seen.filter { it.isKnownMiss }
            .forEach { println("    BETTER: now finds ${it.impactMs} ms, update expected.csv") }
        if (result.problem != null) println("    CHECK: ${result.problem}")
        val missed = unseen.filterNot { it.isKnownMiss }
            .map { "$video: missed the ${it.kind} swing at ${it.impactMs} ms, found $found" }
        val extra = found.filter { times -> wanted.none { times.matches(it) } }
            .map { "$video: no real swing at $it" }
        return missed + extra
    }

    private fun SwingTimes.matches(expected: Expected) =
        abs(impactMs - checkNotNull(expected.impactMs)) <= expected.maxErrorMs

    private fun parseExpected(line: String): Expected {
        val (video, kind, top, impact, app) = line.split(",")
        return Expected(video, kind, top.toLongOrNull(), impact.toLongOrNull(), isKnownMiss = app == "missed")
    }

    private fun readFrames(file: File) = file.readLines().map { line ->
        val values = line.split(",")
        val points = values.drop(3).map { it.toFloat() }.chunked(3) { (x, y, visibility) ->
            BodyPoint(x, y, visibility)
        }
        PoseFrame(points.ifEmpty { null }, values[1].toInt(), values[2].toInt(), values[0].toLong())
    }
}
