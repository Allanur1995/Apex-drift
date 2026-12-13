package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.SynthTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEffectsEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val raceAudioSynth = RaceAudioSynth()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile
    private var soundEnabled = true

    @Volatile
    private var hapticsEnabled = true

    private var coinSoundId = 0
    private var nearMissSoundId = 0
    private var nitroSoundId = 0
    private var powerupSoundId = 0
    private var crashSoundId = 0
    private var shieldBreakSoundId = 0
    private var clickSoundId = 0

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        scope.launch {
            runCatching {
                coinSoundId = loadSynthWav("sfx_coin.wav", generateCoinSamples())
                nearMissSoundId = loadSynthWav("sfx_nearmiss.wav", generateNearMissSamples())
                nitroSoundId = loadSynthWav("sfx_nitro.wav", generateNitroSamples())
                powerupSoundId = loadSynthWav("sfx_powerup.wav", generatePowerupSamples())
                crashSoundId = loadSynthWav("sfx_crash.wav", generateCrashSamples())
                shieldBreakSoundId = loadSynthWav("sfx_shield_break.wav", generateShieldBreakSamples())
                clickSoundId = loadSynthWav("sfx_click.wav", generateClickSamples())
            }
        }
    }

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var synthTrack = SynthTrack.NEON_HORIZON

    fun updateSettings(
        sound: Boolean,
        haptics: Boolean,
        music: Boolean = musicEnabled,
        track: SynthTrack = synthTrack
    ) {
        soundEnabled = sound
        hapticsEnabled = haptics
        musicEnabled = music
        synthTrack = track
        raceAudioSynth.configure(sound = sound, music = music, track = track)
    }

    fun startRaceAudio() {
        raceAudioSynth.configure(sound = soundEnabled, music = musicEnabled, track = synthTrack)
        raceAudioSynth.start()
    }

    fun stopRaceAudio() {
        raceAudioSynth.stop()
    }

    fun updateRaceTelemetry(speedKmh: Float, driftIntensity: Float, nitroActive: Boolean) {
        raceAudioSynth.updateTelemetry(
            speedKmh = speedKmh,
            driftIntensity = driftIntensity,
            nitroActive = nitroActive
        )
    }

    fun playCoin() {
        play(coinSoundId, 0.72f)
        vibrate(14L, 65)
    }

    fun playNearMiss() {
        play(nearMissSoundId, 0.85f)
        vibrate(24L, 110)
    }

    fun playNitro() {
        play(nitroSoundId, 0.90f)
        vibrate(45L, 170)
    }

    fun playPowerup() {
        play(powerupSoundId, 0.80f)
        vibrate(28L, 120)
    }

    fun playShieldBreak() {
        play(shieldBreakSoundId, 0.90f)
        vibrate(70L, 200)
    }

    fun playCrash() {
        play(crashSoundId, 1.0f)
        vibrate(140L, 255)
    }

    fun playClick() {
        play(clickSoundId, 0.55f)
        vibrate(10L, 45)
    }

    private fun play(soundId: Int, volume: Float) {
        if (!soundEnabled || soundId == 0) return
        soundPool.play(soundId, volume, volume, 1, 0, 1.0f)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    fun release() {
        runCatching { raceAudioSynth.release() }
        runCatching { soundPool.release() }
    }

    private fun loadSynthWav(fileName: String, samples: ShortArray): Int {
        val file = File(appContext.cacheDir, fileName)
        writeWavFile(file, samples, SAMPLE_RATE)
        return soundPool.load(file.absolutePath, 1)
    }

    private fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
        }
        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) pcm.putShort(s)
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcm.array())
        }
    }

    private fun generateCoinSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.16).toInt()
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val freq = if (t < 0.065) 1174.66 else 1567.98
            val env = exp(-t * 18.0)
            val wave = sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 2.0 * t) * 0.25
            (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generateNearMissSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.22).toInt()
        val rng = Random(42)
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val env = sin(PI * (i.toDouble() / len))
            val sweep = sin(2.0 * PI * (320.0 + 900.0 * (1.0 - t / 0.22)) * t)
            val air = (rng.nextDouble() * 2.0 - 1.0) * 0.35
            ((sweep * 0.65 + air) * env * 21000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generateNitroSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.48).toInt()
        val rng = Random(7)
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val env = (1.0 - exp(-t * 25.0)) * exp(-t * 3.8)
            val turbine = sin(2.0 * PI * (140.0 + t * 880.0) * t)
            val sub = sin(2.0 * PI * (75.0 + t * 180.0) * t)
            val jetNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.45
            ((turbine * 0.45 + sub * 0.4 + jetNoise) * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generatePowerupSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.28).toInt()
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val note = when {
                t < 0.08 -> 523.25
                t < 0.16 -> 659.25
                else -> 1046.50
            }
            val env = exp(-t * 9.0)
            val wave = sin(2.0 * PI * note * t)
            (wave * env * 22000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generateShieldBreakSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.30).toInt()
        val rng = Random(99)
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val env = exp(-t * 10.0)
            val drop = sin(2.0 * PI * (720.0 * exp(-t * 5.0)) * t)
            val crackle = (rng.nextDouble() * 2.0 - 1.0) * 0.4
            ((drop * 0.7 + crackle) * env * 24000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generateCrashSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.45).toInt()
        val rng = Random(1337)
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val env = exp(-t * 7.5)
            val thud = sin(2.0 * PI * (110.0 * exp(-t * 6.0)) * t)
            val crunch = (rng.nextDouble() * 2.0 - 1.0) * 0.75
            ((thud * 0.55 + crunch) * env * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun generateClickSamples(): ShortArray {
        val len = (SAMPLE_RATE * 0.045).toInt()
        return ShortArray(len) { i ->
            val t = i / SAMPLE_RATE.toDouble()
            val env = exp(-t * 70.0)
            val wave = sin(2.0 * PI * 920.0 * t)
            (wave * env * 18000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050
    }
}
