package com.example.golfpose.video

import android.content.Context
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo.CodecCapabilities
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.io.IOException

/** Reads the frames of a video in order. Android's decoder gives frames as stored, before rotation. */
internal class VideoDecoder(context: Context, video: Uri) : AutoCloseable {

    private val extractor = MediaExtractor()
    private val codec: MediaCodec
    private val output = MediaCodec.BufferInfo()
    private var allSamplesSent = false

    val rotationDegrees: Int
    val durationUs: Long

    init {
        try {
            extractor.setDataSource(context, video, null)
            val format = selectVideoTrack()
            rotationDegrees = format.numberOrZero(MediaFormat.KEY_ROTATION) { getInteger(it) }.toInt()
            durationUs = format.numberOrZero(MediaFormat.KEY_DURATION) { getLong(it) }.toLong()
            codec = startCodec(format)
        } catch (e: Exception) {
            extractor.release()
            throw e
        }
    }

    /** Calls [onFrame] with the next frame, if one is ready. Returns false after the last frame. */
    fun step(onFrame: (Image, timeUs: Long) -> Unit): Boolean {
        if (!allSamplesSent) sendSample()
        val index = codec.dequeueOutputBuffer(output, WAIT_US)
        if (index < 0) return true
        try {
            if (output.size > 0) {
                val image = codec.getOutputImage(index) ?: throw IOException("Unsupported video format")
                image.use { onFrame(it, output.presentationTimeUs) }
            }
        } finally {
            codec.releaseOutputBuffer(index, false)
        }
        return output.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0
    }

    private fun sendSample() {
        val index = codec.dequeueInputBuffer(WAIT_US)
        if (index < 0) return
        val size = extractor.readSampleData(checkNotNull(codec.getInputBuffer(index)), 0)
        if (size < 0) {
            allSamplesSent = true
            codec.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        } else {
            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun selectVideoTrack(): MediaFormat {
        val track = (0 until extractor.trackCount).firstOrNull { extractor.getTrackFormat(it).isVideo() }
            ?: throw IOException("No video in this file")
        extractor.selectTrack(track)
        return extractor.getTrackFormat(track)
    }

    private fun startCodec(format: MediaFormat): MediaCodec {
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, CodecCapabilities.COLOR_FormatYUV420Flexible)
        val decoder = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            decoder.configure(format, null, null, 0)
            decoder.start()
        } catch (e: Exception) {
            decoder.release()
            throw e
        }
        return decoder
    }

    override fun close() {
        codec.release()
        extractor.release()
    }

    private fun MediaFormat.numberOrZero(key: String, read: MediaFormat.(String) -> Number): Number =
        if (containsKey(key)) read(key) else 0

    private fun MediaFormat.isVideo() = getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")

    private companion object {
        const val WAIT_US = 5_000L
    }
}
