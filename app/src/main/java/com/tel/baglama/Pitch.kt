package com.tel.baglama

import kotlin.math.*

data class Pitch(val frequency: Double, val clarity: Double, val rms: Double)

/** YIN, using a fixed-size analysis window and a cumulative normalized difference. */
class PitchDetector(private val sampleRate: Int = 22050, private val frameSize: Int = 4096) {
    private val maxTau = min(sampleRate / 45, frameSize / 2 - 1)
    private val difference = DoubleArray(maxTau + 1)

    fun detect(samples: FloatArray): Pitch? {
        require(samples.size == frameSize)
        val mean = samples.average()
        var energy = 0.0
        for (sample in samples) energy += (sample - mean).pow(2)
        val rms = sqrt(energy / samples.size)
        if (rms < 0.004) return null
        difference[0] = 1.0
        var cumulative = 0.0
        val window = frameSize / 2
        for (tau in 1..maxTau) {
            var sum = 0.0
            for (i in 0 until window) {
                val delta = (samples[i] - samples[i + tau]).toDouble()
                sum += delta * delta
            }
            cumulative += sum
            difference[tau] = if (cumulative > 0) sum * tau / cumulative else 1.0
        }
        var tau = sampleRate / 1200
        while (tau < maxTau - 1) {
            if (difference[tau] < 0.14) {
                while (tau + 1 < maxTau && difference[tau + 1] < difference[tau]) tau++
                val left = difference[tau - 1]
                val center = difference[tau]
                val right = difference[tau + 1]
                val denominator = 2.0 * (2.0 * center - right - left)
                val shift = if (abs(denominator) > 1e-12) (right - left) / denominator else 0.0
                val frequency = sampleRate / (tau + shift.coerceIn(-1.0, 1.0))
                return if (frequency in 45.0..1200.0) Pitch(frequency, 1 - center, rms) else null
            }
            tau++
        }
        return null
    }
}

object Notes {
    private val names = arrayOf("Do", "Do♯", "Re", "Re♯", "Mi", "Fa", "Fa♯", "Sol", "Sol♯", "La", "La♯", "Si")
    fun name(midi: Int): String = names[Math.floorMod(midi, 12)]
    fun octave(midi: Int): Int = Math.floorDiv(midi, 12) - 1
    fun frequency(midi: Int, reference: Int = 440): Double = reference * 2.0.pow((midi - 69) / 12.0)
    fun midi(frequency: Double, reference: Int = 440): Double = 69 + 12 * log2(frequency / reference)
    fun closestMidi(frequency: Double, reference: Int = 440): Int = midi(frequency, reference).roundToInt()
    fun cents(frequency: Double, midi: Int, reference: Int = 440): Double =
        1200 * log2(frequency / Notes.frequency(midi, reference))
    fun nearestOctave(midi: Int, frequency: Double, reference: Int = 440): Int =
        midi + (12 * ((Notes.midi(frequency, reference) - midi) / 12).roundToInt())
}

/** Stabilizes frequency without holding onto an old note after a new string is played. */
class PitchSmoother {
    private val history = mutableListOf<Double>()
    private var lastSignal = Long.MIN_VALUE
    private var current: Pitch? = null

    fun update(detected: Pitch?, now: Long): Pitch? {
        if (detected != null) {
            if (history.isNotEmpty() && abs(12 * log2(detected.frequency / history.last())) > 0.6) history.clear()
            history.add(detected.frequency)
            if (history.size > 5) history.removeAt(0)
            current = detected.copy(frequency = history.sorted()[history.size / 2])
            lastSignal = now
        } else if (lastSignal == Long.MIN_VALUE || now - lastSignal > 650) {
            current = null
            history.clear()
        }
        return current
    }
}
