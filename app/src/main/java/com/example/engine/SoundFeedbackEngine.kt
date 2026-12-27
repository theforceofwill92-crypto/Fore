package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-dependency PCM audio synthesizer (via Android AudioTrack) and tactile haptic feedback engine.
 * Synthesizes crisp tour acoustics without external audio files:
 *  - Golf putt & cup clink
 *  - Tennis ball pop
 *  - Gavel & crisis alert chime
 *  - Orchestral Major / Grand Slam victory chord
 */
class SoundFeedbackEngine(context: Context) {

  private val appContext = context.applicationContext
  private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val audioExecutor = Executors.newSingleThreadExecutor()

  @Volatile
  var isMuted: Boolean = prefs.getBoolean(KEY_MUTED, false)
    private set

  fun toggleMute(): Boolean {
    isMuted = !isMuted
    prefs.edit().putBoolean(KEY_MUTED, isMuted).apply()
    return isMuted
  }

  fun playGolfPuttClink() {
    vibrate(longArrayOf(0, 18, 55, 12), intArrayOf(0, 90, 0, 70))
    if (isMuted) return
    playPcmAsync { synthesizeGolfPuttClink() }
  }

  fun playTennisPop() {
    vibrate(longArrayOf(0, 22), intArrayOf(0, 120))
    if (isMuted) return
    playPcmAsync { synthesizeTennisPop() }
  }

  fun playCrisisChime() {
    // Urgent double-pulse alert vibration
    vibrate(longArrayOf(0, 75, 65, 110), intArrayOf(0, 210, 0, 240))
    if (isMuted) return
    playPcmAsync { synthesizeCrisisChime() }
  }

  fun playChampionChord() {
    // Celebratory championship fanfare pulse
    vibrate(longArrayOf(0, 45, 45, 45, 55, 140), intArrayOf(0, 150, 0, 180, 0, 230))
    if (isMuted) return
    playPcmAsync { synthesizeChampionChord() }
  }

  fun playPointTick() {
    vibrate(longArrayOf(0, 16), intArrayOf(0, 80))
    if (isMuted) return
    playPcmAsync { synthesizePointTick() }
  }

  private fun playPcmAsync(generator: () -> ShortArray) {
    audioExecutor.execute {
      runCatching {
        val samples = generator()
        if (samples.isEmpty()) return@execute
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
              .setSampleRate(SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build()
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
        track.write(samples, 0, samples.size)
        track.play()
        val durationMs = (samples.size * 1000L) / SAMPLE_RATE
        Thread.sleep(durationMs + 40L)
        track.stop()
        track.release()
      }
    }
  }

  private fun vibrate(timings: LongArray, amplitudes: IntArray) {
    runCatching {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = appContext.getSystemService(VibratorManager::class.java)
        vm?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      } ?: return
      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val effect = if (vibrator.hasAmplitudeControl()) {
          VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
          VibrationEffect.createWaveform(timings, -1)
        }
        vibrator.vibrate(effect)
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(timings, -1)
      }
    }
  }

  companion object {
    const val SAMPLE_RATE = 44_100
    private const val PREFS_NAME = "gilded_tour_audio"
    private const val KEY_MUTED = "sound_muted"

    internal fun synthesizeGolfPuttClink(sampleRate: Int = SAMPLE_RATE): ShortArray {
      val total = (sampleRate * 0.42).toInt()
      val out = ShortArray(total)
      val rng = Random(7)
      for (i in 0 until total) {
        val t = i.toDouble() / sampleRate
        var v = 0.0
        // Soft wooden putter tap at t = 0
        if (t < 0.06) {
          val env = exp(-t * 95.0)
          v += sin(2.0 * PI * 210.0 * t) * env * 0.42
          v += (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 160.0) * 0.08
        }
        // Hollow cup rattle / clink starting at t = 0.14s
        if (t >= 0.14) {
          val dt = t - 0.14
          val env1 = exp(-dt * 28.0)
          val env2 = if (dt >= 0.045) exp(-(dt - 0.045) * 34.0) else 0.0
          v += (sin(2.0 * PI * 1840.0 * dt) * 0.25 + sin(2.0 * PI * 2690.0 * dt) * 0.16) * env1
          v += sin(2.0 * PI * 2240.0 * (dt - 0.045)) * 0.18 * env2
        }
        out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
      }
      return out
    }

    internal fun synthesizeTennisPop(sampleRate: Int = SAMPLE_RATE): ShortArray {
      val total = (sampleRate * 0.22).toInt()
      val out = ShortArray(total)
      val rng = Random(19)
      for (i in 0 until total) {
        val t = i.toDouble() / sampleRate
        val env = exp(-t * 36.0)
        // Falling pitch string thump + crisp air snap
        val freq = 145.0 + 340.0 * exp(-t * 58.0)
        var v = sin(2.0 * PI * freq * t) * env * 0.55
        v += sin(2.0 * PI * 890.0 * t) * exp(-t * 70.0) * 0.22
        v += (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 120.0) * 0.20
        out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
      }
      return out
    }

    internal fun synthesizeCrisisChime(sampleRate: Int = SAMPLE_RATE): ShortArray {
      val total = (sampleRate * 0.72).toInt()
      val out = ShortArray(total)
      for (i in 0 until total) {
        val t = i.toDouble() / sampleRate
        var v = 0.0
        // Double gavel tap
        for (tap in doubleArrayOf(0.0, 0.13)) {
          val dt = t - tap
          if (dt in 0.0..0.09) {
            val env = exp(-dt * 55.0)
            v += (sin(2.0 * PI * 140.0 * dt) * 0.45 + sin(2.0 * PI * 310.0 * dt) * 0.22) * env
          }
        }
        // Alert brassy bell interval (A4 + F5 minor sixth tension)
        if (t >= 0.22) {
          val dt = t - 0.22
          val attack = (dt / 0.015).coerceAtMost(1.0)
          val env = attack * exp(-dt * 4.8)
          v += (sin(2.0 * PI * 440.0 * dt) * 0.30 + sin(2.0 * PI * 698.46 * dt) * 0.24 + sin(2.0 * PI * 880.0 * dt) * 0.10) * env
        }
        out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
      }
      return out
    }

    internal fun synthesizeChampionChord(sampleRate: Int = SAMPLE_RATE): ShortArray {
      val total = (sampleRate * 1.45).toInt()
      val out = ShortArray(total)
      // Lush orchestral major-ninth fanfare (C4, E4, G4, B4, D5)
      val freqs = doubleArrayOf(261.63, 329.63, 392.00, 493.88, 587.33)
      val starts = doubleArrayOf(0.0, 0.04, 0.08, 0.12, 0.16)
      val amps = doubleArrayOf(0.24, 0.20, 0.20, 0.16, 0.14)
      for (i in 0 until total) {
        val t = i.toDouble() / sampleRate
        var v = 0.0
        for (n in freqs.indices) {
          val dt = t - starts[n]
          if (dt >= 0.0) {
            val attack = (dt / 0.09).coerceAtMost(1.0)
            val decay = exp(-dt * 1.85)
            val env = attack * decay
            // Fundamental + soft warm 2nd harmonic
            val f = freqs[n]
            v += (sin(2.0 * PI * f * dt) * 0.80 + sin(2.0 * PI * f * 2.0 * dt) * 0.20) * env * amps[n]
          }
        }
        out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
      }
      return out
    }

    internal fun synthesizePointTick(sampleRate: Int = SAMPLE_RATE): ShortArray {
      val total = (sampleRate * 0.16).toInt()
      val out = ShortArray(total)
      for (i in 0 until total) {
        val t = i.toDouble() / sampleRate
        val env = exp(-t * 28.0)
        val v = (sin(2.0 * PI * 659.25 * t) * 0.30 + sin(2.0 * PI * 987.77 * t) * 0.18) * env
        out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
      }
      return out
    }
  }
}
