package com.tel.baglama

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicBoolean

class ReferencePlayer(context: Context) {
    private class Session(val onFinished: (String?) -> Unit) {
        val active = AtomicBoolean(true)
        val stopped = CountDownLatch(1)
        @Volatile var track: AudioTrack? = null
        var focus: AudioFocusRequest? = null
    }

    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private var session: Session? = null
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    /** Called on the UI thread; a new note replaces the previous one. */
    fun play(midi: Int, onFinished: (String?) -> Unit) {
        stop()
        val job = Session(onFinished)
        session = job
        job.focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setOnAudioFocusChangeListener({ change ->
                if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                    complete(job, null)
                }
            }, main)
            .build()
        if (audioManager.requestAudioFocus(job.focus!!) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            Log.w("ReferencePlayer", "Audio focus was not granted")
            complete(job, "Ses çalınamadı")
            return
        }
        worker.execute {
            var track: AudioTrack? = null
            var error: String? = null
            try {
                val loop = ReferenceTone.loop(midi)
                val samples = loop.samples
                if (!job.active.get()) return@execute
                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(
                        AudioFormat.Builder().setSampleRate(ReferenceTone.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()
                val output = track
                StaticPcmBuffer.load(
                    samples,
                    write = { offset, length -> output.write(samples, offset, length) },
                    isReady = { output.state == AudioTrack.STATE_INITIALIZED }
                )
                check(output.setLoopPoints(loop.startFrame, loop.endFrame, -1) == AudioTrack.SUCCESS)
                synchronized(job) {
                    job.track = track
                    if (job.active.get()) track.play()
                }
                // AudioTrack loops natively until stopped; there is no duration
                // limit, repeated fade, timer, or busy playback-position polling.
                job.stopped.await()
            } catch (exception: Exception) {
                Log.w("ReferencePlayer", "Reference playback failed for MIDI $midi", exception)
                error = "Ses çalınamadı"
            } finally {
                synchronized(job) {
                    runCatching { track?.stop() }
                    track?.release()
                    job.track = null
                }
                main.post { complete(job, error) }
            }
        }
    }

    private fun complete(job: Session, error: String?) {
        if (!job.active.getAndSet(false)) return
        job.stopped.countDown()
        if (session === job) session = null
        synchronized(job) { runCatching { job.track?.pause() } }
        job.focus?.let { audioManager.abandonAudioFocusRequest(it) }
        job.onFinished(error)
    }

    /** Stop immediately without invoking an obsolete note's completion callback. */
    fun stop() {
        val job = session ?: return
        session = null
        job.active.set(false)
        job.stopped.countDown()
        synchronized(job) { runCatching { job.track?.pause() } }
        job.focus?.let { audioManager.abandonAudioFocusRequest(it) }
    }

    fun close() {
        stop()
        worker.shutdown()
    }
}
