package com.tel.baglama

import org.junit.Assert.*
import org.junit.Test

class StaticPcmBufferTest {
    @Test fun readinessIsCheckedAfterDataIsWrittenNotBefore() {
        val samples = shortArrayOf(0, 100, -100, 0)
        val events = mutableListOf<String>()
        var ready = false // AudioTrack.STATE_NO_STATIC_DATA is expected initially.
        StaticPcmBuffer.load(
            samples,
            write = { offset, count ->
                events.add("write")
                assertEquals(0, offset)
                assertEquals(samples.size, count)
                assertFalse(ready)
                ready = true
                count
            },
            isReady = {
                events.add("ready")
                ready
            }
        )
        assertEquals(listOf("write", "ready"), events)
    }

    @Test fun aShortStaticWriteIsNotRetriedAsAnAppend() {
        var writes = 0
        var readinessChecks = 0
        assertThrows(IllegalStateException::class.java) {
            StaticPcmBuffer.load(
                ShortArray(5000),
                write = { _, _ -> writes++; 1024 },
                isReady = { readinessChecks++; true }
            )
        }
        assertEquals(1, writes)
        assertEquals(0, readinessChecks)
    }

    @Test fun failedOrStalledWritesFailInsteadOfLoopingForever() {
        for (result in listOf(-1, -2, -3, -6, 0, 11)) {
            assertThrows(IllegalStateException::class.java) {
                StaticPcmBuffer.load(ShortArray(10), write = { _, _ -> result }, isReady = { true })
            }
        }
    }

    @Test fun anUninitializedTrackAfterLoadingStillFails() {
        assertThrows(IllegalStateException::class.java) {
            StaticPcmBuffer.load(ShortArray(10), write = { _, length -> length }, isReady = { false })
        }
    }

    @Test fun emptyAudioIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            StaticPcmBuffer.load(shortArrayOf(), write = { _, length -> length }, isReady = { true })
        }
    }
}
