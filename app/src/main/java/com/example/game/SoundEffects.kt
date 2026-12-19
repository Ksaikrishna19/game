package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural arcade sound engine built on AudioTrack.
 * Generates punchy PCM buffers once in the background so effects play with low latency
 * and zero external media files.
 */
class SoundEffects {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isMuted: Boolean = false

    private var blasterClip: ShortArray? = null
    private var spreadClip: ShortArray? = null
    private var laserClip: ShortArray? = null
    private var switchClip: ShortArray? = null
    private var bullseyeClip: ShortArray? = null
    private var hitClip: ShortArray? = null
    private var explodeClip: ShortArray? = null
    private var playerHitClip: ShortArray? = null
    private var powerUpClip: ShortArray? = null
    private var levelUpClip: ShortArray? = null
    private var startClip: ShortArray? = null
    private var gameOverClip: ShortArray? = null

    init {
        scope.launch {
            blasterClip = synthLaser(startHz = 980.0, endHz = 220.0, durationSec = 0.09, noiseMix = 0.20, volume = 0.44)
            spreadClip = synthLaser(startHz = 460.0, endHz = 95.0, durationSec = 0.13, noiseMix = 0.56, volume = 0.54)
            laserClip = synthLaser(startHz = 1650.0, endHz = 480.0, durationSec = 0.145, noiseMix = 0.12, volume = 0.40)
            switchClip = synthTone(startHz = 520.0, endHz = 880.0, durationSec = 0.055, volume = 0.34)
            bullseyeClip = synthArpeggio(listOf(880.0, 1174.66), noteSec = 0.055)
            hitClip = synthTone(startHz = 540.0, endHz = 780.0, durationSec = 0.055, volume = 0.35)
            explodeClip = synthExplosion(durationSec = 0.22)
            playerHitClip = synthLaser(startHz = 220.0, endHz = 75.0, durationSec = 0.20, noiseMix = 0.38, volume = 0.65)
            powerUpClip = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50), noteSec = 0.065)
            levelUpClip = synthArpeggio(listOf(523.25, 659.25, 783.99, 1046.50, 1318.51), noteSec = 0.075)
            startClip = synthArpeggio(listOf(392.00, 523.25, 659.25), noteSec = 0.075)
            gameOverClip = synthArpeggio(listOf(440.0, 392.0, 329.63, 246.94), noteSec = 0.13)
        }
    }

    fun playShoot(weapon: WeaponType = WeaponType.BLASTER) {
        val clip = when (weapon) {
            WeaponType.BLASTER -> blasterClip
            WeaponType.SPREAD -> spreadClip
            WeaponType.LASER -> laserClip
        }
        playAsync(clip, pitchFactor = 0.94f + Random.nextFloat() * 0.12f)
    }

    fun playWeaponSwitch() = playAsync(switchClip, pitchFactor = 1f)
    fun playBullseye() = playAsync(bullseyeClip, pitchFactor = 1f)
    fun playHit() = playAsync(hitClip, pitchFactor = 0.95f + Random.nextFloat() * 0.15f)

    fun playExplosion(combo: Int) {
        val boost = 1f + ((combo - 1).coerceIn(0, 4) * 0.07f)
        playAsync(explodeClip, pitchFactor = boost)
    }

    fun playPlayerHit() = playAsync(playerHitClip, pitchFactor = 1f)
    fun playPowerUp() = playAsync(powerUpClip, pitchFactor = 1f)
    fun playLevelUp() = playAsync(levelUpClip, pitchFactor = 1f)
    fun playStart() = playAsync(startClip, pitchFactor = 1f)
    fun playGameOver() = playAsync(gameOverClip, pitchFactor = 1f)

    fun release() {
        scope.cancel()
    }

    private fun playAsync(buffer: ShortArray?, pitchFactor: Float) {
        if (isMuted || buffer == null || buffer.isEmpty()) return
        scope.launch {
            runCatching {
                val playRate = (sampleRate * pitchFactor).toInt().coerceIn(8000, 48000)
                val byteCount = buffer.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(playRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.setNotificationMarkerPosition(buffer.size)
                track.setPlaybackPositionUpdateListener(
                    object : AudioTrack.OnPlaybackPositionUpdateListener {
                        override fun onMarkerReached(t: AudioTrack?) {
                            runCatching { t?.release() }
                        }

                        override fun onPeriodicNotification(t: AudioTrack?) = Unit
                    },
                )
                track.play()
            }
        }
    }

    private fun synthLaser(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        noiseMix: Double,
        volume: Double = 0.45,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 4.2) * (1.0 - t * 0.15)
            val tone = sin(phase)
            val noise = Random.nextDouble(-1.0, 1.0)
            val sample = (tone * (1.0 - noiseMix) + noise * noiseMix) * env * volume
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTone(
        startHz: Double,
        endHz: Double,
        durationSec: Double,
        volume: Double = 0.4,
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * t)
            val sample = sin(phase) * env * volume
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthExplosion(durationSec: Double): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var lowPhase = 0.0
        var lastNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val env = exp(-t * 5.0)
            val raw = Random.nextDouble(-1.0, 1.0)
            lastNoise = lastNoise * 0.72 + raw * 0.28
            lowPhase += 2.0 * PI * (150.0 - 95.0 * t) / sampleRate
            val pop = sin(lowPhase) * 0.45
            val sample = (lastNoise * 0.75 + pop) * env * 0.62
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(freqs: List<Double>, noteSec: Double): ShortArray {
        val perNote = (sampleRate * noteSec).toInt()
        val out = ShortArray(perNote * freqs.size)
        var phase = 0.0
        freqs.forEachIndexed { idx, freq ->
            val offset = idx * perNote
            for (i in 0 until perNote) {
                val t = i.toDouble() / perNote
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - t * 0.35) * (if (i < 120) i / 120.0 else 1.0)
                val sample = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25) * env * 0.36
                out[offset + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }
}
