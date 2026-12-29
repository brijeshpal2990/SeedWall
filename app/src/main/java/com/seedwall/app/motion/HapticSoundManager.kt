package com.seedwall.app.motion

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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class TactileEvent {
    CONFIRM_TICK,
    SLIDER_DETENT,
    LOCK_LATCH,
    SETTLED_PULSE,
    WARNING_BUZZ
}

/**
 * Provides distinct matte haptic patterns & optional low-volume synthesized click sounds
 * with independent Settings toggles (sounds OFF by default).
 */
class HapticSoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.Default)

    var hapticsEnabled: Boolean = true
    var soundsEnabled: Boolean = false

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }.getOrNull()

    fun trigger(event: TactileEvent) {
        if (hapticsEnabled) playHaptic(event)
        if (soundsEnabled) playSubtleSound(event)
    }

    private fun playHaptic(event: TactileEvent) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            val effect = when (event) {
                TactileEvent.CONFIRM_TICK -> VibrationEffect.createOneShot(12, 95)
                TactileEvent.SLIDER_DETENT -> VibrationEffect.createOneShot(6, 55)
                TactileEvent.LOCK_LATCH -> VibrationEffect.createWaveform(longArrayOf(0, 10, 45, 14), intArrayOf(0, 110, 0, 130), -1)
                TactileEvent.SETTLED_PULSE -> VibrationEffect.createWaveform(longArrayOf(0, 18, 55, 28), intArrayOf(0, 90, 0, 145), -1)
                TactileEvent.WARNING_BUZZ -> VibrationEffect.createWaveform(longArrayOf(0, 32, 40, 26), intArrayOf(0, 160, 0, 120), -1)
            }
            vib.vibrate(effect)
        }
    }

    private fun playSubtleSound(event: TactileEvent) {
        scope.launch {
            runCatching {
                val sampleRate = 22050
                val (freq, ms, vol) = when (event) {
                    TactileEvent.CONFIRM_TICK -> Triple(520.0, 28, 0.14)
                    TactileEvent.SLIDER_DETENT -> Triple(740.0, 14, 0.08)
                    TactileEvent.LOCK_LATCH -> Triple(420.0, 44, 0.13)
                    TactileEvent.SETTLED_PULSE -> Triple(620.0, 75, 0.16)
                    TactileEvent.WARNING_BUZZ -> Triple(190.0, 85, 0.16)
                }
                val numSamples = (sampleRate * ms / 1000.0).toInt().coerceAtLeast(100)
                val samples = ShortArray(numSamples)
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-i.toDouble() / (numSamples * 0.28))
                    val wave = sin(2.0 * PI * freq * t) * env * vol
                    samples[i] = (wave * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((ms + 40).toLong())
                track.release()
            }
        }
    }
}
