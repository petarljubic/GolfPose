package com.example.golfpose

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private lateinit var preview: PreviewView
    private lateinit var poseOverlay: OverlayView
    private lateinit var status: TextView
    private lateinit var swingResult: TextView
    private lateinit var cameraExecutor: ExecutorService

    // Set leftHanded = true if you play left-handed.
    private val tracker = SwayTracker(leftHanded = false)
    private val swingDetector = SwingDetector()
    private var swingCount = 0
    private var analyzer: PoseAnalyzer? = null
    private var tone: ToneGenerator? = null
    private var wasWarning = false
    private var wasHolding = false

    @Volatile
    private var frontCamera = false

    private val askCamera =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else status.setText(R.string.golf_need_camera)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        cameraExecutor = Executors.newSingleThreadExecutor()
        // Some devices fail to create a ToneGenerator. The app still works without sound.
        tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
        buildLayout()

        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startCamera() else askCamera.launch(Manifest.permission.CAMERA)
    }

    private fun buildLayout() {
        preview = PreviewView(this).apply { scaleType = PreviewView.ScaleType.FIT_CENTER }
        poseOverlay = OverlayView(this)
        status = TextView(this).apply {
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.argb(150, 0, 0, 0))
            setText(R.string.golf_idle)
        }
        swingResult = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            visibility = View.GONE
        }
        val setButton = Button(this).apply {
            setText(R.string.golf_set)
            setOnClickListener {
                tracker.startSetup(SystemClock.uptimeMillis())
                clearSwing()
            }
        }
        val switchButton = Button(this).apply {
            setText(R.string.golf_switch)
            setOnClickListener {
                frontCamera = !frontCamera
                tracker.reset()
                clearSwing()
                startCamera()
            }
        }
        val buttons = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            addView(setButton)
            addView(switchButton)
        }
        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(swingResult, MATCH_PARENT, WRAP_CONTENT)
            addView(buttons, MATCH_PARENT, WRAP_CONTENT)
        }
        val controls = FrameLayout(this).apply {
            addView(status, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.TOP))
            addView(bottom, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
        }
        ViewCompat.setOnApplyWindowInsetsListener(controls) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(preview, MATCH_PARENT, MATCH_PARENT)
                addView(poseOverlay, MATCH_PARENT, MATCH_PARENT)
                addView(controls, MATCH_PARENT, MATCH_PARENT)
            },
        )
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (isDestroyed) return@addListener
            try {
                bindCamera(future.get())
            } catch (e: Exception) {
                showError(e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera(provider: ProcessCameraProvider) {
        val poseAnalyzer = analyzer ?: PoseAnalyzer(
            context = applicationContext,
            mirrored = { frontCamera },
            onFrame = { frame -> runOnUiThread { showFrame(frame) } },
            onError = { e -> runOnUiThread { showError(e) } },
        ).also { analyzer = it }

        // Same shape for both, so the dots line up with the preview.
        val shape = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        val previewUseCase = Preview.Builder().setResolutionSelector(shape).build()
        previewUseCase.setSurfaceProvider(preview.surfaceProvider)
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(shape)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
        analysis.setAnalyzer(cameraExecutor, poseAnalyzer)

        val selector = if (frontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        provider.unbindAll()
        provider.bindToLifecycle(this, selector, previewUseCase, analysis)
    }

    private fun showFrame(frame: PoseFrame) {
        if (isDestroyed) return
        val state = tracker.update(frame.points, frame.timeMs, frontCamera)
        poseOverlay.show(frame, state)
        status.text = describe(state)
        swingDetector.update(frame.points, frame.timeMs, tracker.targetSign(frontCamera), state)
            ?.let { showSwing(it) }

        val warning = state is SwayState.Tracking && (state.warnSway || state.warnRise)
        if (warning && !wasWarning) tone?.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 200)
        // A short beep tells you that the setup is saved and you can swing.
        if (wasHolding && state is SwayState.Tracking) {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
        }
        wasWarning = warning
        wasHolding = state is SwayState.HoldStill
        status.setBackgroundColor(if (warning) Color.argb(220, 190, 0, 0) else Color.argb(150, 0, 0, 0))
    }

    private fun clearSwing() {
        swingDetector.reset()
        swingResult.visibility = View.GONE
    }

    private fun showSwing(swing: SwingSummary) {
        swingCount++
        val back = swing.back
        val rise = swing.rise
        val lines = mutableListOf(getString(R.string.golf_swing, swingCount))
        if (back == null || rise == null) {
            lines += getString(R.string.golf_swing_no_head)
        } else {
            lines += getString(
                if (swing.tooMuch) R.string.golf_swing_moved else R.string.golf_swing_steady,
            )
            lines += describeSide(back.value) + ", " + describePhase(back.phase)
            lines += describeHeight(rise.value) + ", " + describePhase(rise.phase)
        }
        swingResult.text = lines.joinToString("\n")
        swingResult.setBackgroundColor(
            if (swing.tooMuch) Color.argb(220, 190, 0, 0) else Color.argb(150, 0, 0, 0),
        )
        swingResult.visibility = View.VISIBLE
    }

    private fun describePhase(phase: SwingPhase) = getString(
        when (phase) {
            SwingPhase.BACKSWING -> R.string.golf_phase_backswing
            SwingPhase.TOP -> R.string.golf_phase_top
            SwingPhase.DOWNSWING -> R.string.golf_phase_downswing
            SwingPhase.IMPACT -> R.string.golf_phase_impact
        },
    )

    private fun describeSide(back: Float) =
        getString(if (back >= 0) R.string.golf_back else R.string.golf_forward, percent(back))

    private fun describeHeight(rise: Float) =
        getString(if (rise >= 0) R.string.golf_up else R.string.golf_down, percent(rise))

    private fun describe(state: SwayState): String = when (state) {
        SwayState.Idle -> getString(R.string.golf_idle)
        SwayState.NoBody -> getString(R.string.golf_no_body)
        SwayState.HoldStill -> getString(R.string.golf_hold)
        is SwayState.Countdown -> getString(R.string.golf_countdown, state.seconds)
        is SwayState.Tracking -> if (state.feetMoved) {
            getString(R.string.golf_feet_moved)
        } else {
            describeSide(state.back) + "\n" + describeHeight(state.rise)
        }
    }

    private fun percent(value: Float) = (abs(value) * 100).roundToInt()

    private fun showError(e: Exception) {
        Log.e("GolfPose", "Camera or pose error", e)
        status.text = getString(R.string.golf_error, e.message ?: e.javaClass.simpleName)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        analyzer?.close()
        tone?.release()
    }
}
