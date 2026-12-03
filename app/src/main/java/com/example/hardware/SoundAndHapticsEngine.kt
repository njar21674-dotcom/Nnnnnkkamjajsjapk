package com.example.hardware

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

enum class SoundEffectType(val label: String) {
    SOFT_CLICK("Soft Click"),
    MECHANICAL_CLICK("Mechanical Remote Button"),
    POWER("Power Button"),
    NAV_CLICK("Navigation Click"),
    CONFIRM("Confirmation"),
    CONNECT("Connection Established"),
    DISCONNECT("Disconnection"),
    ERROR("Error Alert")
}

class SoundAndHapticsEngine(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun playEffect(
        type: SoundEffectType,
        soundEnabled: Boolean,
        volume: Float,
        vibrationEnabled: Boolean
    ) {
        if (vibrationEnabled) {
            triggerHaptic(type)
        }
        if (soundEnabled && volume > 0.01f) {
            scope.launch {
                playSynthesizedPcm(type, volume.coerceIn(0f, 1f))
            }
        }
    }

    private fun triggerHaptic(type: SoundEffectType) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val durationMs = when (type) {
            SoundEffectType.POWER, SoundEffectType.CONFIRM, SoundEffectType.CONNECT -> 28L
            SoundEffectType.ERROR -> 45L
            else -> 16L
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = when (type) {
                    SoundEffectType.POWER -> 180
                    SoundEffectType.ERROR -> 220
                    else -> 110
                }
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun playSynthesizedPcm(type: SoundEffectType, volume: Float) {
        val sampleRate = 22050
        val samples: ShortArray = when (type) {
            SoundEffectType.SOFT_CLICK -> synthTone(sampleRate, freq1 = 950.0, freq2 = 520.0, ms = 22, decay = 95.0, volume)
            SoundEffectType.MECHANICAL_CLICK -> synthTone(sampleRate, freq1 = 1650.0, freq2 = 340.0, ms = 28, decay = 110.0, volume)
            SoundEffectType.NAV_CLICK -> synthTone(sampleRate, freq1 = 1180.0, freq2 = 880.0, ms = 24, decay = 85.0, volume)
            SoundEffectType.POWER -> synthDualSweep(sampleRate, 440.0, 880.0, 95, volume)
            SoundEffectType.CONFIRM -> synthChord(sampleRate, listOf(660.0, 990.0), 110, volume)
            SoundEffectType.CONNECT -> synthChord(sampleRate, listOf(523.25, 659.25, 783.99), 150, volume)
            SoundEffectType.DISCONNECT -> synthDualSweep(sampleRate, 620.0, 310.0, 130, volume)
            SoundEffectType.ERROR -> synthChord(sampleRate, listOf(220.0, 195.0), 140, volume)
        }

        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuf, samples.size * 2)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / sampleRate) + 30L)
            track.stop()
            track.release()
        }
    }

    private fun synthTone(sr: Int, freq1: Double, freq2: Double, ms: Int, decay: Double, vol: Float): ShortArray {
        val count = (sr * ms) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sr
            val env = exp(-t * decay)
            val s = 0.6 * sin(2.0 * PI * freq1 * t) + 0.4 * sin(2.0 * PI * freq2 * t)
            (s * env * vol * Short.MAX_VALUE * 0.45).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthDualSweep(sr: Int, startHz: Double, endHz: Double, ms: Int, vol: Float): ShortArray {
        val count = (sr * ms) / 1000
        return ShortArray(count) { i ->
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p
            val env = exp(-p * 3.5)
            val s = sin(2.0 * PI * freq * (i.toDouble() / sr))
            (s * env * vol * Short.MAX_VALUE * 0.4).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthChord(sr: Int, freqs: List<Double>, ms: Int, vol: Float): ShortArray {
        val count = (sr * ms) / 1000
        val step = count / freqs.size.coerceAtLeast(1)
        return ShortArray(count) { i ->
            val idx = (i / step).coerceAtMost(freqs.lastIndex)
            val localP = (i % step).toDouble() / step.coerceAtLeast(1)
            val env = exp(-localP * 4.0)
            val s = sin(2.0 * PI * freqs[idx] * (i.toDouble() / sr))
            (s * env * vol * Short.MAX_VALUE * 0.4).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
