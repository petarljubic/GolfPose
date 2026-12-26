package com.example.golfpose.sway

internal class SetupCapture(private val captureMs: Long) {

    private val samples = ArrayDeque<BodyPosition>()

    fun reset() = samples.clear()

    fun add(now: BodyPosition): BodyPosition? {
        samples.addLast(now)
        if (hasMoved(now.height)) {
            samples.clear()
            samples.addLast(now)
        }
        val isDone = now.time - samples.first().time >= captureMs && samples.size >= MIN_FRAMES
        return if (isDone) typicalPosition(now.time) else null
    }

    private fun hasMoved(bodyHeight: Float): Boolean {
        val limit = MAX_MOVEMENT * bodyHeight
        return spread { it.headOffsetX } > limit || spread { it.height } > limit
    }

    private fun typicalPosition(time: Long) = BodyPosition(
        time,
        headOffsetX = median { it.headOffsetX },
        height = median { it.height },
        ankleX = median { it.ankleX },
        ankleY = median { it.ankleY },
        hipOffsetX = samples.mapNotNull { it.hipOffsetX }.sorted().let { it.getOrNull(it.size / 2) },
    )

    private fun spread(value: (BodyPosition) -> Float) = samples.maxOf(value) - samples.minOf(value)

    private fun median(value: (BodyPosition) -> Float) = samples.map(value).sorted()[samples.size / 2]

    private companion object {
        const val MAX_MOVEMENT = 0.03f
        const val MIN_FRAMES = 5
    }
}
