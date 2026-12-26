package com.example.golfpose.pose

import android.content.Context
import androidx.annotation.MainThread
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors

@MainThread
class PoseCamera(
    private val context: Context,
    private val images: RecentImages,
    private val onFrame: (PoseFrame) -> Unit,
    private val onError: (Exception) -> Unit,
) : AutoCloseable {

    private val executor = Executors.newSingleThreadExecutor()
    private var analyzer: PoseAnalyzer? = null
    private var provider: ProcessCameraProvider? = null

    suspend fun start(
        owner: LifecycleOwner,
        surface: Preview.SurfaceProvider,
        preferFront: Boolean,
    ): Boolean {
        val cameras = ProcessCameraProvider.awaitInstance(context).also { provider = it }
        val useFront = cameras.hasCamera(selector(preferFront)) == preferFront
        val poseAnalyzer = analyzer
            ?: PoseAnalyzer(context, images, onFrame, onError).also { analyzer = it }

        cameras.unbindAll()
        poseAnalyzer.mirrored = useFront
        cameras.bindToLifecycle(
            owner,
            selector(useFront),
            previewUseCase(surface),
            analysisUseCase(poseAnalyzer),
        )
        return useFront
    }

    fun stop() {
        provider?.unbindAll()
        images.clear()
    }

    override fun close() {
        stop()
        executor.shutdown()
        analyzer?.close()
    }

    private fun selector(front: Boolean) =
        if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

    private fun previewUseCase(surface: Preview.SurfaceProvider) = Preview.Builder()
        .setResolutionSelector(SHARED_ASPECT_RATIO)
        .build()
        .apply { surfaceProvider = surface }

    private fun analysisUseCase(analyzer: PoseAnalyzer) = ImageAnalysis.Builder()
        .setResolutionSelector(SHARED_ASPECT_RATIO)
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
        .build()
        .apply { setAnalyzer(executor, analyzer) }

    private companion object {
        val SHARED_ASPECT_RATIO: ResolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
    }
}
