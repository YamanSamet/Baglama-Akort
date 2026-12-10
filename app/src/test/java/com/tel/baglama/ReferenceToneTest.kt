package com.tel.baglama

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.log2
import kotlin.math.roundToInt

class ReferenceToneTest {
    @Test fun everyReferenceNoteUsesTheStandardFourthOctave() {
        for (note in 0..11) {
            val midi = ReferenceTone.midi(note)
            assertEquals(note, midi % 12)
            assertEquals(4, Notes.octave(midi))
        }
        assertEquals(60, ReferenceTone.midi(0))
        assertEquals(71, ReferenceTone.midi(11))
        assertEquals(440.0, Notes.frequency(ReferenceTone.midi(9)), 0.0001)
        assertEquals(261.625565, Notes.frequency(ReferenceTone.midi(0)), 0.0001)
    }

    @Test fun generatedNotesMatchTheirReferencePitch() {
        val detector = PitchDetector()
        for (midi in 60..71) {
            val pcm = ReferenceTone.loop(midi).samples
            val start = ReferenceTone.SAMPLE_RATE / 5
            val frame = FloatArray(4096) { i ->
                (pcm[start + i * 2].toFloat() + pcm[start + i * 2 + 1]) / 65536f
            }
            val detected = detector.detect(frame)
            assertNotNull("Missing generated note $midi", detected)
            assertEquals(midi, Notes.closestMidi(detected!!.frequency))
            assertEquals(0.0, Notes.cents(detected.frequency, midi), 2.0)
        }
    }

    @Test fun sustainHasSafeAmplitudeAndOnlyOneInitialFade() {
        for (midi in 60..71) {
            val loop = ReferenceTone.loop(midi)
            val pcm = loop.samples
            assertTrue(loop.startFrame > 0)
            assertEquals(pcm.size, loop.endFrame)
            assertEquals(0, pcm.first().toInt())
            assertEquals(0, pcm[loop.startFrame].toInt())
            assertTrue(pcm.maxOf { abs(it.toInt()) } <= 9000)
            assertTrue(pcm.maxOf { abs(it.toInt()) } > 6000)
            assertTrue(pcm.take(100).maxOf { abs(it.toInt()) } < 1000)
            // Unlike the previous timed sound, the sustain never fades out.
            assertTrue(pcm.takeLast(1000).maxOf { abs(it.toInt()) } > 6000)
        }
    }

    @Test fun everyLoopBoundaryIsAContinuousWaveform() {
        for (midi in 60..71) {
            val loop = ReferenceTone.loop(midi)
            val pcm = loop.samples
            val incomingSlope = pcm[loop.startFrame] - pcm[loop.endFrame - 1]
            val outgoingSlope = pcm[loop.startFrame + 1] - pcm[loop.startFrame]
            assertTrue("Discontinuity at MIDI $midi", abs(incomingSlope - outgoingSlope) <= 1)
            val beforeLoop = pcm[loop.startFrame] - pcm[loop.startFrame - 1]
            assertTrue("Attack boundary at MIDI $midi", abs(beforeLoop - outgoingSlope) <= 2)
        }
    }

    @Test fun pitchRemainsCorrectAcrossRepeatedLoopBoundaries() {
        val detector = PitchDetector()
        for (midi in 60..71) {
            val loop = ReferenceTone.loop(midi)
            val length = loop.endFrame - loop.startFrame
            // Start before the wrap so the YIN analysis window spans the seam.
            val start = loop.endFrame - 2048
            val frame = FloatArray(4096) { index ->
                fun sample(offset: Int): Float {
                    val position = loop.startFrame + Math.floorMod(offset - loop.startFrame, length)
                    return loop.samples[position].toFloat()
                }
                (sample(start + index * 2) + sample(start + index * 2 + 1)) / 65536f
            }
            val pitch = detector.detect(frame)
            assertNotNull("Missing looped pitch $midi", pitch)
            assertEquals(midi, Notes.closestMidi(pitch!!.frequency))
            assertEquals(0.0, Notes.cents(pitch.frequency, midi), 2.0)
        }
    }

    @Test fun seamlessPeriodRoundingDoesNotAudiblyDetuneAnyNote() {
        for (midi in 60..71) {
            val loop = ReferenceTone.loop(midi)
            val target = Notes.frequency(midi)
            val frames = loop.endFrame - loop.startFrame
            val actual = target.roundToInt().toDouble() * ReferenceTone.SAMPLE_RATE / frames
            assertTrue("Detuned loop $midi", abs(1200 * log2(actual / target)) < 0.03)
        }
    }

    @Test fun invalidSelectionsAreRejected() {
        for (note in listOf(-1, 12)) {
            assertThrows(IllegalArgumentException::class.java) { ReferenceTone.midi(note) }
        }
        assertThrows(IllegalArgumentException::class.java) { ReferenceTone.loop(59) }
        assertThrows(IllegalArgumentException::class.java) { ReferenceTone.loop(72) }
    }
}
