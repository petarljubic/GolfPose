package com.example.golfpose.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Loads single pictures from a video. */
class VideoStills(private val context: Context, private val video: Uri) : AutoCloseable {

    private val oneAtATime = Dispatchers.IO.limitedParallelism(1)
    private var retriever: MediaMetadataRetriever? = null

    suspend fun at(timeMs: Long, width: Int, height: Int): Bitmap? = withContext(oneAtATime) {
        val source = retriever ?: MediaMetadataRetriever().also {
            retriever = it
            it.setDataSource(context, video)
        }
        source.getScaledFrameAtTime(timeMs * 1_000, MediaMetadataRetriever.OPTION_CLOSEST, width, height)
    }

    override fun close() {
        CoroutineScope(oneAtATime).launch { retriever?.release() }
    }
}
