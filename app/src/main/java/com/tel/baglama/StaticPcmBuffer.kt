package com.tel.baglama

/** A MODE_STATIC track is not ready until PCM data has been written to it. */
internal object StaticPcmBuffer {
    fun load(
        samples: ShortArray,
        write: (offset: Int, length: Int) -> Int,
        isReady: () -> Boolean
    ) {
        require(samples.isNotEmpty())
        // Static writes replace the buffer rather than append to it. Require
        // one complete upload; retrying a suffix would overwrite its start.
        val written = write(0, samples.size)
        check(written == samples.size) { "Incomplete PCM buffer write: $written/${samples.size}" }
        // STATE_NO_STATIC_DATA before the first write is normal, not an error.
        check(isReady()) { "PCM buffer did not initialize after loading" }
    }
}
