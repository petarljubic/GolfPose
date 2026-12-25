package com.example.golfpose.video

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/** The loudest value in each millisecond, by time. Hitting a ball makes a short, clear peak. */
internal fun soundLevels(video: File): Map<Long, Int> {
    val extractor = MediaExtractor().apply { setDataSource(video.path) }
    val track = (0 until extractor.trackCount).firstOrNull {
        extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
    } ?: return emptyMap<Long, Int>().also { extractor.release() }
    extractor.selectTrack(track)
    val format = extractor.getTrackFormat(track)
    val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
    decoder.configure(format, null, null, 0)
    decoder.start()

    val levels = sortedMapOf<Long, Int>()
    val info = MediaCodec.BufferInfo()
    while (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM == 0) {
        val input = decoder.dequeueInputBuffer(0)
        if (input >= 0) {
            val size = extractor.readSampleData(decoder.getInputBuffer(input)!!, 0)
            val flags = if (size < 0) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
            decoder.queueInputBuffer(input, 0, maxOf(size, 0), maxOf(extractor.sampleTime, 0), flags)
            extractor.advance()
        }
        val output = decoder.dequeueOutputBuffer(info, 1_000)
        if (output < 0) continue
        levels.addLoudest(decoder.getOutputBuffer(output)!!, info, decoder.outputFormat)
        decoder.releaseOutputBuffer(output, false)
    }
    decoder.release()
    extractor.release()
    return levels
}

private fun MutableMap<Long, Int>.addLoudest(sound: ByteBuffer, info: MediaCodec.BufferInfo, format: MediaFormat) {
    val valuesPerSecond =
        format.getInteger(MediaFormat.KEY_SAMPLE_RATE) * format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
    val values = sound.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    for (i in 0 until info.size / 2) {
        val ms = info.presentationTimeUs / 1_000 + i * 1_000L / valuesPerSecond
        merge(ms, abs(values[i].toInt()), ::maxOf)
    }
}
