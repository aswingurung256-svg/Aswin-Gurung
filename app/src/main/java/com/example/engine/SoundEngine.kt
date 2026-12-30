package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural engine, turbo whistle, tire slip, and dual-tone Nepali pressure horn synthesizer.
 */
class SoundEngine {
    private val sampleRate = 22050
    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    @Volatile private var targetRpm = 900f
    @Volatile private var maxRpm = 4600f
    @Volatile private var throttle = 0f
    @Volatile private var slip = 0f
    @Volatile private var hornActive = false
    @Volatile private var hasTurbo = false
    @Volatile private var muted = false

    fun updateState(
        rpm: Float,
        maxRpm: Float,
        throttle: Float,
        slip: Float,
        hornActive: Boolean,
        hasTurbo: Boolean
    ) {
        this.targetRpm = rpm
        this.maxRpm = maxRpm.coerceAtLeast(3000f)
        this.throttle = throttle.coerceIn(0f, 1f)
        this.slip = slip.coerceIn(0f, 1f)
        this.hornActive = hornActive
        this.hasTurbo = hasTurbo
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
    }

    fun start() {
        if (running.getAndSet(true)) return
        thread = Thread({
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@Thread

            val buffer = ShortArray(512)
            var phase = 0.0
            var phase2 = 0.0
            var hornPhase1 = 0.0
            var hornPhase2 = 0.0
            var turboPhase = 0.0

            runCatching { track.play() }
            while (running.get()) {
                if (muted) {
                    buffer.fill(0)
                    runCatching { track.write(buffer, 0, buffer.size) }
                    continue
                }

                val rpmNorm = (targetRpm / maxRpm).coerceIn(0.15f, 1.0f)
                val baseFreq = 36.0 + rpmNorm * 118.0
                val engineGain = 0.08 + throttle * 0.14 + rpmNorm * 0.05

                for (i in buffer.indices) {
                    phase += (2.0 * PI * baseFreq) / sampleRate
                    phase2 += (2.0 * PI * baseFreq * 1.98) / sampleRate
                    if (phase > 2.0 * PI) phase -= 2.0 * PI
                    if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                    // Deep 4-cylinder diesel-like harmonic rumble
                    var sample = (sin(phase) * 0.65 + sin(phase2) * 0.35 + sin(phase * 0.5) * 0.25) * engineGain

                    // Turbo spool whine on Stage 2
                    if (hasTurbo && rpmNorm > 0.5f && throttle > 0.2f) {
                        turboPhase += (2.0 * PI * (900.0 + rpmNorm * 1800.0)) / sampleRate
                        if (turboPhase > 2.0 * PI) turboPhase -= 2.0 * PI
                        sample += sin(turboPhase) * 0.028 * throttle
                    }

                    // Tire slip / gravel hiss
                    if (slip > 0.1f) {
                        val noise = (Random.nextFloat() * 2f - 1f)
                        sample += noise * 0.06 * slip
                    }

                    // Dual-tone Nepali/Indian pressure horn (F#4 + A#4 energetic chord)
                    if (hornActive) {
                        hornPhase1 += (2.0 * PI * 370.0) / sampleRate
                        hornPhase2 += (2.0 * PI * 466.0) / sampleRate
                        if (hornPhase1 > 2.0 * PI) hornPhase1 -= 2.0 * PI
                        if (hornPhase2 > 2.0 * PI) hornPhase2 -= 2.0 * PI
                        val h1 = sin(hornPhase1)
                        val h2 = sin(hornPhase2)
                        sample += ((h1 + h2) * 0.5 + (if (h1 > 0) 0.1 else -0.1)) * 0.26
                    }

                    buffer[i] = (sample.coerceIn(-0.92, 0.92) * Short.MAX_VALUE).toInt().toShort()
                }
                runCatching { track.write(buffer, 0, buffer.size) }
            }

            runCatching {
                track.stop()
                track.release()
            }
        }, "HimalDriveAudio").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        thread?.interrupt()
        thread = null
    }
}
