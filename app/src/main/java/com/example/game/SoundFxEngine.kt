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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundFxEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050
    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playShot(category: WeaponCategory) {
        vibrate(
            when (category) {
                WeaponCategory.SNIPER, WeaponCategory.SHOTGUN -> 48L
                WeaponCategory.LMG, WeaponCategory.ASSAULT -> 24L
                else -> 16L
            }
        )
        if (!soundEnabled) return
        scope.launch {
            val pcm = when (category) {
                WeaponCategory.PLASMA -> synthPlasma()
                WeaponCategory.SNIPER -> synthBoom(durationMs = 240, startFreq = 320.0, decay = 8.0, noiseMix = 0.7f)
                WeaponCategory.SHOTGUN -> synthBoom(durationMs = 210, startFreq = 190.0, decay = 10.0, noiseMix = 0.85f)
                WeaponCategory.SMG -> synthBoom(durationMs = 85, startFreq = 520.0, decay = 22.0, noiseMix = 0.55f)
                WeaponCategory.PISTOL -> synthBoom(durationMs = 110, startFreq = 440.0, decay = 18.0, noiseMix = 0.65f)
                WeaponCategory.LMG -> synthBoom(durationMs = 115, startFreq = 260.0, decay = 16.0, noiseMix = 0.72f)
                WeaponCategory.ASSAULT -> synthBoom(durationMs = 105, startFreq = 360.0, decay = 18.0, noiseMix = 0.68f)
            }
            playPcm(pcm)
        }
    }

    fun playHitMarker(isHeadshot: Boolean) {
        if (hapticsEnabled) vibrate(if (isHeadshot) 30L else 14L)
        if (!soundEnabled) return
        scope.launch {
            val freq = if (isHeadshot) 1680.0 else 1180.0
            val pcm = synthTone(freq, durationMs = 65, decay = 24.0)
            playPcm(pcm)
        }
    }

    fun playDroneExplode() {
        if (hapticsEnabled) vibrate(70L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthBoom(durationMs = 300, startFreq = 140.0, decay = 7.0, noiseMix = 0.9f))
        }
    }

    fun playReload() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthTone(620.0, durationMs = 55, decay = 28.0))
        }
    }

    fun playHealStart() {
        if (hapticsEnabled) vibrate(35L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthChime(listOf(523.25, 659.25, 783.99)))
        }
    }

    fun playHealComplete() {
        if (hapticsEnabled) vibrate(45L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthChime(listOf(659.25, 880.0, 1046.5)))
        }
    }

    fun playDamageTaken() {
        if (hapticsEnabled) vibrate(85L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthBoom(durationMs = 140, startFreq = 120.0, decay = 14.0, noiseMix = 0.45f))
        }
    }

    fun playHeadshotKill() {
        if (hapticsEnabled) vibrate(55L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthChime(listOf(987.77, 1318.51, 1975.53)))
        }
    }

    fun playFlashbang() {
        if (hapticsEnabled) vibrate(110L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthTone(2150.0, durationMs = 280, decay = 4.5))
        }
    }

    fun playShieldActivate() {
        if (hapticsEnabled) vibrate(36L)
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthChime(listOf(392.0, 587.33, 783.99)))
        }
    }

    fun playEmotePing() {
        if (!soundEnabled) return
        scope.launch {
            playPcm(synthTone(880.0, durationMs = 80, decay = 20.0))
        }
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            val v = vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Exception) {
            // Safe no-op on devices without vibrator
        }
    }

    private fun synthBoom(durationMs: Int, startFreq: Double, decay: Double, noiseMix: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t)
            val freq = startFreq * (0.4 + 0.6 * exp(-18.0 * t))
            val tone = sin(2.0 * PI * freq * t)
            val noise = Random.nextDouble(-1.0, 1.0)
            val sample = (tone * (1.0 - noiseMix) + noise * noiseMix) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * 28000).toInt().toShort()
        }
        return out
    }

    private fun synthPlasma(): ShortArray {
        val count = (sampleRate * 150) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-14.0 * t)
            val sweep = 1400.0 * exp(-12.0 * t) + 180.0
            val sample = (sin(2.0 * PI * sweep * t) * 0.78 + sin(2.0 * PI * sweep * 2.0 * t) * 0.22) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * 25000).toInt().toShort()
        }
        return out
    }

    private fun synthTone(freq: Double, durationMs: Int, decay: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-decay * t)
            val sample = sin(2.0 * PI * freq * t) * env
            out[i] = (sample.coerceIn(-1.0, 1.0) * 22000).toInt().toShort()
        }
        return out
    }

    private fun synthChime(notes: List<Double>): ShortArray {
        val noteLen = (sampleRate * 75) / 1000
        val out = ShortArray(noteLen * notes.size)
        notes.forEachIndexed { idx, freq ->
            val offset = idx * noteLen
            for (i in 0 until noteLen) {
                val t = i.toDouble() / sampleRate
                val env = exp(-10.0 * t)
                val sample = sin(2.0 * PI * freq * t) * env
                out[offset + i] = (sample.coerceIn(-1.0, 1.0) * 18000).toInt().toShort()
            }
        }
        return out
    }

    private fun playPcm(pcm: ShortArray) {
        try {
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(byteSize.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(((pcm.size * 1000L) / sampleRate) + 40L)
            track.release()
        } catch (_: Exception) {
            // Audio device unavailable in headless emulator
        }
    }
}
