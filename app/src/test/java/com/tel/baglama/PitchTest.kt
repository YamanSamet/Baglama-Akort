package com.tel.baglama

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*
import java.util.Random

class PitchTest {
    private fun signal(frequency: Double, harmonic: Boolean = false): FloatArray =
        FloatArray(4096) { i ->
            val phase = 2 * PI * frequency * i / 22050
            (0.3 * sin(phase) + if (harmonic) 0.4 * sin(2 * phase) + 0.15 * sin(3 * phase) else 0.0).toFloat()
        }

    @Test fun detectsBaglamaNotesAndOctaves() {
        val detector = PitchDetector()
        for (frequency in listOf(73.416, 82.407, 110.0, 146.832, 164.814, 196.0, 220.0, 293.665, 329.628, 440.0, 659.255, 880.0)) {
            val result = detector.detect(signal(frequency))
            assertNotNull("No pitch for $frequency", result)
            assertEquals("Wrong pitch for $frequency", frequency, result!!.frequency, frequency * 0.0015)
        }
    }

    @Test fun detectsFundamentalWithStrongHarmonics() {
        for (frequency in listOf(110.0, 146.832, 164.814, 196.0, 220.0, 440.0)) {
            val result = PitchDetector().detect(signal(frequency, true))
            assertNotNull(result)
            assertEquals(frequency, result!!.frequency, frequency * 0.002)
        }
    }

    @Test fun rejectsSilenceAndUnpitchedNoise() {
        val detector = PitchDetector()
        assertNull(detector.detect(FloatArray(4096)))
        assertNull(detector.detect(FloatArray(4096) { 0.2f }))
        val random = Random(42)
        assertNull(detector.detect(FloatArray(4096) { (random.nextGaussian() * 0.1).toFloat() }))
    }

    @Test fun remainsAccurateForDetunedAndNoisyStrings() {
        val random = Random(17)
        val detector = PitchDetector()
        for (midi in listOf(45, 50, 52, 55, 57, 69)) {
            for (offset in listOf(-45.0, -10.0, 0.0, 12.0, 45.0)) {
                val frequency = Notes.frequency(midi) * 2.0.pow(offset / 1200)
                val frame = signal(frequency, true)
                for (i in frame.indices) frame[i] += 0.12f + (random.nextGaussian() * 0.008).toFloat()
                val detected = detector.detect(frame)
                assertNotNull(detected)
                assertEquals(offset, Notes.cents(detected!!.frequency, midi), 2.0)
            }
        }
    }

    @Test fun centsAndTurkishNamesAreCorrect() {
        assertEquals("La", Notes.name(57))
        assertEquals("Re", Notes.name(50))
        assertEquals("Mi", Notes.name(52))
        assertEquals("Sol", Notes.name(55))
        assertEquals("Fa♯", Notes.name(54))
        assertEquals(220.0, Notes.frequency(57), 0.0001)
        assertEquals(0.0, Notes.cents(220.0, 57), 0.0001)
        assertEquals(10.0, Notes.cents(220 * 2.0.pow(10.0 / 1200), 57), 0.0001)
        assertEquals(216.0, Notes.frequency(57, 432), 0.0001)
        assertEquals(3, Notes.octave(57))
    }

    @Test fun octaveStringsResolveToSameNote() {
        assertEquals(45, Notes.nearestOctave(57, 110.0))
        assertEquals(57, Notes.nearestOctave(57, 220.0))
        assertEquals(69, Notes.nearestOctave(57, 440.0))
        assertEquals(81, Notes.nearestOctave(57, 880.0))
    }

    @Test fun freeTuningDetectsEveryChromaticNote() {
        val detector = PitchDetector()
        for (midi in 40..84) {
            val result = detector.detect(signal(Notes.frequency(midi)))
            assertNotNull("Missing chromatic note $midi", result)
            assertEquals(midi, Notes.closestMidi(result!!.frequency))
            assertEquals(0.0, Notes.cents(result.frequency, midi), 2.0)
        }
    }

    @Test fun freeTuningKeepsTheActualOctave() {
        for (midi in listOf(45, 57, 69, 81)) {
            assertEquals(midi, Notes.closestMidi(Notes.frequency(midi)))
        }
    }

    @Test fun freeTuningReportsBothSharpAndFlatDeviation() {
        for (midi in 45..80) {
            for (deviation in listOf(-48.0, -12.0, 0.0, 19.0, 48.0)) {
                val frequency = Notes.frequency(midi) * 2.0.pow(deviation / 1200)
                val closest = Notes.closestMidi(frequency)
                assertEquals(midi, closest)
                assertEquals(deviation, Notes.cents(frequency, closest), 0.0001)
            }
        }
    }

    @Test fun smoothingClearsOldReadingAfterSilence() {
        val smoother = PitchSmoother()
        assertNull(smoother.update(null, 0))
        assertEquals(220.0, smoother.update(Pitch(220.0, 0.99, 0.2), 100)!!.frequency, 0.001)
        assertNotNull(smoother.update(null, 700))
        assertNull(smoother.update(null, 751))
        assertEquals(330.0, smoother.update(Pitch(330.0, 0.99, 0.2), 800)!!.frequency, 0.001)
    }

    @Test fun smoothingFollowsANewStringImmediately() {
        val smoother = PitchSmoother()
        for (time in 0..4) smoother.update(Pitch(220.0, 0.99, 0.2), time * 50L)
        assertEquals(293.665, smoother.update(Pitch(293.665, 0.99, 0.2), 300)!!.frequency, 0.001)
    }
}
