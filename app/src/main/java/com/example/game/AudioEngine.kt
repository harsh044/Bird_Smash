package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class AudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (value) {
                startMusic()
            } else {
                stopMusic()
            }
        }

    @Volatile
    var hapticsEnabled: Boolean = true

    private val sampleRate = 22050
    private val sfxCache = HashMap<Sfx, ShortArray>()

    enum class Sfx {
        LAUNCH,
        BOOST,
        SPLIT,
        EXPLOSION,
        WOOD_HIT,
        GLASS_BREAK,
        STONE_HIT,
        ENEMY_POP,
        VICTORY,
        GAME_OVER,
        CLICK,
    }

    init {
        scope.launch {
            prewarmCache()
        }
    }

    private fun prewarmCache() {
        sfxCache[Sfx.CLICK] = synthTone(0.06f, 660f, 880f, 0.25f)
        sfxCache[Sfx.LAUNCH] = synthSweep(0.20f, 190f, 560f, 0.36f, noiseMix = 0.22f)
        sfxCache[Sfx.BOOST] = synthSweep(0.26f, 340f, 1280f, 0.42f, noiseMix = 0.14f)
        sfxCache[Sfx.SPLIT] = synthDoublePop()
        sfxCache[Sfx.EXPLOSION] = synthExplosion(0.55f)
        sfxCache[Sfx.WOOD_HIT] = synthImpact(0.11f, 150f, 0.35f, noiseMix = 0.35f)
        sfxCache[Sfx.GLASS_BREAK] = synthGlass(0.22f)
        sfxCache[Sfx.STONE_HIT] = synthImpact(0.15f, 95f, 0.42f, noiseMix = 0.45f)
        sfxCache[Sfx.ENEMY_POP] = synthEnemyPop()
        sfxCache[Sfx.VICTORY] = synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.13f)
        sfxCache[Sfx.GAME_OVER] = synthArpeggio(floatArrayOf(392.0f, 349.23f, 311.13f, 261.63f), 0.18f)
    }

    fun play(sfx: Sfx) {
        if (!soundEnabled) return
        scope.launch {
            val pcm = sfxCache[sfx] ?: return@launch
            playPcm(pcm)
        }
    }

    fun vibrate(durationMs: Long = 28L, amplitude: Int = 90) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Safe fallback if vibration service unavailable
        }
    }

    fun startMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        musicJob = scope.launch {
            try {
                val loopSamples = buildCheerfulLoop()
                val bufBytes = loopSamples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(4096)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(buildAudioFormat(sampleRate))
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                musicTrack = track
                track.play()

                val chunkSize = 2048
                var offset = 0
                while (isActive && musicEnabled) {
                    val count = minOf(chunkSize, loopSamples.size - offset)
                    track.write(loopSamples, offset, count)
                    offset += count
                    if (offset >= loopSamples.size) offset = 0
                }
                track.stop()
                track.release()
                if (musicTrack === track) musicTrack = null
            } catch (_: Exception) {
                // Ignore audio output errors in headless environments
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        try {
            musicTrack?.pause()
            musicTrack?.flush()
            musicTrack?.stop()
            musicTrack?.release()
        } catch (_: Exception) {
        }
        musicTrack = null
    }

    fun pause() {
        stopMusic()
    }

    fun resume() {
        if (musicEnabled) startMusic()
    }

    fun release() {
        stopMusic()
        scope.cancel()
    }

    private fun playPcm(pcm: ShortArray) {
        try {
            val bytes = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(buildAudioFormat(sampleRate))
                .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.setNotificationMarkerPosition(pcm.size)
            track.setPlaybackPositionUpdateListener(
                object : AudioTrack.OnPlaybackPositionUpdateListener {
                    override fun onMarkerReached(t: AudioTrack?) {
                        try {
                            t?.release()
                        } catch (_: Exception) {
                        }
                    }

                    override fun onPeriodicNotification(t: AudioTrack?) = Unit
                },
            )
            track.play()
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun buildAudioFormat(sampleRate: Int): AudioFormat = AudioFormat.Builder()
        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
        .setSampleRate(sampleRate)
        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
        .build()

    private fun synthTone(duration: Float, f0: Float, f1: Float, gain: Float): ShortArray {
        val n = (duration * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = f0 + (f1 - f0) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-4.5 * t).toFloat() * (1f - exp(-45f * t).toFloat())
            out[i] = (sin(phase) * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthSweep(duration: Float, f0: Float, f1: Float, gain: Float, noiseMix: Float): ShortArray {
        val n = (duration * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        val rng = Random(7)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = f0 + (f1 - f0) * (t * t)
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(t * PI).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * noiseMix
            val s = sin(phase).toFloat() * (1f - noiseMix) + noise
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthImpact(duration: Float, baseFreq: Float, gain: Float, noiseMix: Float): ShortArray {
        val n = (duration * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        val rng = Random(19)
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = baseFreq * (1f - 0.55f * t)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-8.0 * t).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * noiseMix
            val s = sin(phase).toFloat() * (1f - noiseMix) + noise
            out[i] = (s * env * gain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthGlass(duration: Float): ShortArray {
        val n = (duration * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(31)
        val freqs = floatArrayOf(1780f, 2410f, 3190f, 4050f)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val nt = i.toFloat() / n
            var s = 0f
            for (k in freqs.indices) {
                s += sin(2.0 * PI * freqs[k] * t).toFloat() * 0.16f * exp(-9.0 * (nt + k * 0.04)).toFloat()
            }
            s += (rng.nextFloat() * 2f - 1f) * 0.14f * exp(-12.0 * nt).toFloat()
            out[i] = (s * 0.65f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthDoublePop(): ShortArray {
        val n = (0.20f * sampleRate).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val p1 = if (t < 0.08f) sin(2.0 * PI * (580f + t * 5000f) * t).toFloat() * exp(-30.0 * t).toFloat() else 0f
            val t2 = (t - 0.055f).coerceAtLeast(0f)
            val p2 = if (t >= 0.055f) sin(2.0 * PI * (760f + t2 * 5600f) * t2).toFloat() * exp(-28.0 * t2).toFloat() else 0f
            val s = (p1 + p2) * 0.36f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthExplosion(duration: Float): ShortArray {
        val n = (duration * sampleRate).toInt()
        val out = ShortArray(n)
        val rng = Random(99)
        var lp = 0f
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = 92f * (1f - 0.7f * t)
            phase += 2.0 * PI * freq / sampleRate
            val raw = rng.nextFloat() * 2f - 1f
            lp += (raw - lp) * (0.28f - 0.2f * t)
            val env = exp(-4.0 * t).toFloat()
            val s = (lp * 0.75f + sin(phase).toFloat() * 0.55f) * env * 0.72f
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthEnemyPop(): ShortArray {
        val n = (0.18f * sampleRate).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val freq = if (t < 0.45f) 420f + 780f * t else 880f - 520f * (t - 0.45f)
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(t * PI).toFloat() * exp(-2.2 * t).toFloat()
            out[i] = (sin(phase) * env * 0.38f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, noteDur: Float): ShortArray {
        val perNote = (noteDur * sampleRate).toInt()
        val out = ShortArray(perNote * notes.size)
        for (idx in notes.indices) {
            val f = notes[idx]
            for (i in 0 until perNote) {
                val t = i.toFloat() / sampleRate
                val nt = i.toFloat() / perNote
                val env = (1f - exp(-30f * nt).toFloat()) * exp(-3.5f * nt).toFloat()
                val s = (sin(2.0 * PI * f * t) * 0.65 + sin(2.0 * PI * f * 2.0 * t) * 0.25).toFloat()
                out[idx * perNote + i] =
                    (s * env * 0.30f * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun buildCheerfulLoop(): ShortArray {
        // Light sunny marimba melody in C major (8 bars)
        val melody = floatArrayOf(
            523.25f, 659.25f, 783.99f, 659.25f, 587.33f, 698.46f, 880.00f, 698.46f,
            523.25f, 659.25f, 783.99f, 1046.5f, 880.00f, 783.99f, 659.25f, 587.33f,
            440.00f, 523.25f, 659.25f, 523.25f, 349.23f, 440.00f, 523.25f, 440.00f,
            392.00f, 493.88f, 587.33f, 659.25f, 587.33f, 493.88f, 523.25f, 0f,
        )
        val bass = floatArrayOf(
            261.63f, 261.63f, 261.63f, 261.63f, 293.66f, 293.66f, 293.66f, 293.66f,
            261.63f, 261.63f, 261.63f, 261.63f, 196.00f, 196.00f, 196.00f, 196.00f,
            220.00f, 220.00f, 220.00f, 220.00f, 174.61f, 174.61f, 174.61f, 174.61f,
            196.00f, 196.00f, 196.00f, 196.00f, 261.63f, 261.63f, 261.63f, 261.63f,
        )
        val beatDur = 0.24f
        val perBeat = (beatDur * sampleRate).toInt()
        val out = ShortArray(melody.size * perBeat)
        for (i in melody.indices) {
            val mf = melody[i]
            val bf = bass[i]
            for (sIdx in 0 until perBeat) {
                val t = sIdx.toFloat() / sampleRate
                val nt = sIdx.toFloat() / perBeat
                val mEnv = (1f - exp(-28f * nt).toFloat()) * exp(-6.2f * nt).toFloat()
                val mVal = if (mf > 0f) {
                    (sin(2.0 * PI * mf * t) * 0.72 + sin(2.0 * PI * mf * 2.0 * t) * 0.14).toFloat() * mEnv
                } else {
                    0f
                }
                val bEnv = if (i % 2 == 0) exp(-5.0f * nt).toFloat() * 0.55f else 0f
                val bVal = sin(2.0 * PI * bf * t).toFloat() * bEnv
                val sample = (mVal * 0.095f + bVal * 0.065f)
                out[i * perBeat + sIdx] = (sample * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }
}
