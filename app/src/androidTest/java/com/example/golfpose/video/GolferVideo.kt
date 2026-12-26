package com.example.golfpose.video

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo.CodecCapabilities
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File

/** Saves [GolferDrawing] the way a phone does: stored sideways, with a note to rotate it by 90 degrees. */
internal fun writeGolferVideo(file: File, frameMs: Long = 33) {
    val width = GolferDrawing.HEIGHT
    val height = GolferDrawing.WIDTH
    val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
        setInteger(MediaFormat.KEY_COLOR_FORMAT, CodecCapabilities.COLOR_FormatYUV420Flexible)
        setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
        setInteger(MediaFormat.KEY_FRAME_RATE, (1_000 / frameMs).toInt())
        setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
    }
    val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
    encoder.start()
    val muxer = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    muxer.setOrientationHint(90)

    val times = (0L until GolferDrawing.LENGTH_MS step frameMs).iterator()
    val info = MediaCodec.BufferInfo()
    var track = -1
    var inputDone = false
    while (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) {
        val input = if (inputDone) -1 else encoder.dequeueInputBuffer(1_000)
        if (input >= 0) {
            if (times.hasNext()) {
                val time = times.next()
                val size = encoder.getInputBuffer(input)!!.capacity()
                encoder.getInputImage(input)!!.fill(sideways(GolferDrawing.at(time)))
                encoder.queueInputBuffer(input, 0, size, time * 1_000, 0)
            } else {
                inputDone = true
                encoder.queueInputBuffer(input, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
        }
        val output = encoder.dequeueOutputBuffer(info, 1_000)
        if (output == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            track = muxer.addTrack(encoder.outputFormat)
            muxer.start()
        } else if (output >= 0) {
            val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
            if (info.size > 0 && !isConfig) muxer.writeSampleData(track, encoder.getOutputBuffer(output)!!, info)
            encoder.releaseOutputBuffer(output, false)
        }
    }
    encoder.release()
    muxer.stop()
    muxer.release()
}

private fun sideways(upright: Bitmap) = Bitmap.createBitmap(
    upright,
    0,
    0,
    upright.width,
    upright.height,
    Matrix().apply { postRotate(-90f) },
    false,
)

private fun Image.fill(bitmap: Bitmap) {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    val weights = listOf(
        floatArrayOf(16f, 0.257f, 0.504f, 0.098f),
        floatArrayOf(128f, -0.148f, -0.291f, 0.439f),
        floatArrayOf(128f, 0.439f, -0.368f, -0.071f),
    )
    planes.forEachIndexed { index, plane ->
        val step = if (index == 0) 1 else 2
        val (base, red, green, blue) = weights[index]
        for (y in 0 until height step step) {
            for (x in 0 until width step step) {
                val p = pixels[y * width + x]
                val value = base + red * (p shr 16 and 255) + green * (p shr 8 and 255) + blue * (p and 255)
                plane.buffer.put(y / step * plane.rowStride + x / step * plane.pixelStride, value.toInt().toByte())
            }
        }
    }
}
