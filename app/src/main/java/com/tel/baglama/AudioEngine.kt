package com.tel.baglama

import android.annotation.SuppressLint
import android.media.*
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

class MicrophoneTuner {
    private class Session {
        val active = AtomicBoolean(true)
        @Volatile var recorder: AudioRecord? = null
    }
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var session: Session? = null

    @Synchronized
    @SuppressLint("MissingPermission")
    fun start(onPitch: (Pitch?) -> Unit, onError: (String) -> Unit) {
        if (session != null) return
        val job = Session()
        session = job
        worker.execute {
            var recorder: AudioRecord? = null
            try {
                val minimum = AudioRecord.getMinBufferSize(44100, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                check(minimum > 0)
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION, 44100,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    max(minimum, 16384)
                )
                check(recorder.state == AudioRecord.STATE_INITIALIZED)
                job.recorder = recorder
                if (!job.active.get()) return@execute
                recorder.startRecording()
                check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                val input = ShortArray(2048)
                val frame = FloatArray(4096)
                val detector = PitchDetector()
                var filled = 0
                var pending: Short? = null
                while (job.active.get()) {
                    val count = recorder.read(input, 0, input.size)
                    if (count < 0) {
                        if (job.active.get()) error("Ses girişi kesildi.")
                        break
                    }
                    var i = 0
                    // Pairwise downsampling, preserving odd samples across reads.
                    while (i < count) {
                        val previous = pending
                        if (previous == null) {
                            pending = input[i++]
                        } else {
                            val value = (previous.toFloat() + input[i++]) / 65536f
                            pending = null
                            frame[filled++] = value
                            if (filled == frame.size) {
                                val pitch = detector.detect(frame)
                                main.post { if (job.active.get()) onPitch(pitch) }
                                frame.copyInto(frame, 0, 1024, frame.size)
                                filled = frame.size - 1024
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                main.post {
                    if (job.active.get()) {
                        onError("Mikrofona erişilemiyor. Başka bir ses uygulamasını kapatıp yeniden dene.")
                    }
                }
            } finally {
                runCatching { recorder?.stop() }
                recorder?.release()
                job.recorder = null
            }
        }
    }

    @Synchronized
    fun stop() {
        session?.let {
            it.active.set(false)
            runCatching { it.recorder?.stop() }
        }
        session = null
    }

    fun close() {
        stop()
        worker.shutdown()
    }
}
