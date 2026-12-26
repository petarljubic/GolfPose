package com.example.golfpose.video

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.example.golfpose.pose.PoseFrame
import com.example.golfpose.swing.LivePractice
import com.example.golfpose.swing.LiveUpdate
import com.example.golfpose.swing.analyzeRecording
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.runBlocking

/** A real video of a right-handed golfer, measured by the app. */
class PracticeVideo private constructor(private val file: File) {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val frames = runBlocking { VideoPoseReader(context).read(Uri.fromFile(file)) {} }

    val recorded by lazy { analyzeRecording(frames).swings }

    /** What the camera screen would have shown for each frame, with the back camera. */
    val live: List<Pair<PoseFrame, LiveUpdate>> by lazy {
        val practice = LivePractice(leftHanded = false)
        frames.map { it to practice.update(it, mirrored = false) }
    }

    fun frameAt(timeMs: Long) = frames.minBy { abs(it.timeMs - timeMs) }

    fun pictureOf(frame: PoseFrame): Bitmap = VideoStills(context, Uri.fromFile(file)).use { stills ->
        runBlocking { checkNotNull(stills.at(frame.timeMs, frame.imageWidth, frame.imageHeight)) }
    }

    companion object {
        /** scripts/screens.sh copies the videos from private/readme. Null on other computers. */
        fun find(name: String): PracticeVideo? =
            InstrumentationRegistry.getInstrumentation().targetContext.filesDir.resolve("readme/$name.mp4")
                .takeIf { it.exists() }
                ?.let(::PracticeVideo)
    }
}
