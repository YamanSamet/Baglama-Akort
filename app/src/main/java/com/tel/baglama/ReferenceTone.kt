package com.tel.baglama

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Locally synthesized, fixed-pitch reference audio. No recordings or network. */
object ReferenceTone {
    const val SAMPLE_RATE = 44100
    const val STANDARD_OCTAVE = 4
    private const val ATTACK_MS = 25

    data class Loop(val samples: ShortArray, val startFrame: Int, val endFrame: Int)

    fun midi(note: Int): Int {
        require(note in 0..11)
        return (STANDARD_OCTAVE + 1) * 12 + note
    }

    fun loop(midi: Int): Loop {
        require(midi in 60..71)
        val frequency = Notes.frequency(midi)
        // An integer number of cycles in an integer number of frames makes
        // the sustain seamless. Rounding changes pitch by less than 0.03 cent.
        val cycles = frequency.roundToInt()
        val sustainFrames = (cycles * SAMPLE_RATE / frequency).roundToInt()
        val attackFrames = SAMPLE_RATE * ATTACK_MS / 1000
        val length = attackFrames + sustainFrames
        val samples = ShortArray(length) { index ->
            val envelope = if (index < attackFrames) index.toDouble() / attackFrames else 1.0
            val phase = 2 * PI * cycles * (index - attackFrames) / sustainFrames
            val wave = (sin(phase) + 0.12 * sin(phase * 2)) / 1.12
            (wave * envelope * 9000).toInt().toShort()
        }
        // Play the attack once, then repeat only the full-amplitude sustain.
        return Loop(samples, attackFrames, length)
    }
}
