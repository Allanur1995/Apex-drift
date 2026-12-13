package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.SynthTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Real-time procedural race audio mixer using AudioTrack (zero external audio asset files).
 * Mixes three live layers in parallel:
 * 1. Speed- and gear-reactive multi-harmonic V8/hypercar engine roar + turbo whine.
 * 2. Tilt/drift-reactive tire screeching + asphalt hiss.
 * 3. Sample-accurate 16th-note Outrun synthwave BGM (3 selectable tracks).
 */
class RaceAudioSynth {

    @Volatile
    private var isPlaying = false

    @Volatile
    private var isReleased = false

    @Volatile
    private var soundEnabled = true

    @Volatile
    private var musicEnabled = true

    @Volatile
    private var targetSpeedKmh = 140f

    @Volatile
    private var targetDriftIntensity = 0f

    @Volatile
    private var targetNitroActive = false

    @Volatile
    private var currentTrack = SynthTrack.NEON_HORIZON

    private var workerThread: Thread? = null

    fun configure(
        sound: Boolean,
        music: Boolean,
        track: SynthTrack
    ) {
        soundEnabled = sound
        musicEnabled = music
        currentTrack = track
    }

    fun updateTelemetry(
        speedKmh: Float,
        driftIntensity: Float,
        nitroActive: Boolean
    ) {
        targetSpeedKmh = speedKmh.coerceIn(80f, 420f)
        targetDriftIntensity = driftIntensity.coerceIn(0f, 1f)
        targetNitroActive = nitroActive
    }

    @Synchronized
    fun start() {
        if (isReleased || isPlaying) return
        isPlaying = true
        val thread = Thread({ runAudioLoop() }, "ApexDriftAudioSynth")
        workerThread = thread
        thread.start()
    }

    @Synchronized
    fun stop() {
        isPlaying = false
        workerThread?.interrupt()
        workerThread = null
    }

    @Synchronized
    fun release() {
        isReleased = true
        stop()
    }

    private fun runAudioLoop() {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }

        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val chunkSamples = 512
        val bufferBytes = maxOf(minBuf, chunkSamples * 4)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { audioTrack.release() }
            return
        }

        runCatching { audioTrack.play() }

        val pcm = ShortArray(chunkSamples)
        val rng = Random(2026)

        // Engine state
        var enginePhase = 0.0
        var turboPhase = 0.0
        var smoothSpeed = 140.0
        var smoothNitro = 0.0

        // Tire screech state
        var screechPhaseA = 0.0
        var screechPhaseB = 0.0
        var screechLfoPhase = 0.0
        var smoothDrift = 0.0
        var prevNoise = 0.0

        // Synthwave sequencer state
        var stepTimerSec = 0.0
        var stepIndex = 0
        var kickTime = 1.0
        var snareTime = 1.0
        var hatTime = 1.0
        var noteTime = 0.0
        var bassPhase = 0.0
        var leadPhase = 0.0
        var padPhaseA = 0.0
        var padPhaseB = 0.0
        var bassFilterState = 0.0

        val dt = 1.0 / SAMPLE_RATE

        try {
            while (isPlaying && !isReleased && !Thread.currentThread().isInterrupted) {
                val track = currentTrack
                val sfxOn = soundEnabled
                val bgmOn = musicEnabled
                val stepDurSec = 60.0 / track.bpm / 4.0 // 16th note

                val tSpeed = targetSpeedKmh.toDouble()
                val tDrift = targetDriftIntensity.toDouble()
                val tNitro = if (targetNitroActive) 1.0 else 0.0

                for (i in 0 until chunkSamples) {
                    smoothSpeed += (tSpeed - smoothSpeed) * 0.0025
                    smoothDrift += (tDrift - smoothDrift) * 0.0045
                    smoothNitro += (tNitro - smoothNitro) * 0.003

                    var mix = 0.0

                    // 1. Procedural Engine Roar + Gear Shifts + Turbo
                    if (sfxOn) {
                        val normSpeed = ((smoothSpeed - 120.0) / 275.0).coerceIn(0.0, 1.0)
                        // Simulate 5-speed automatic transmission sawtooth RPM curve
                        val gearPos = normSpeed * 4.2
                        val gearFrac = gearPos - gearPos.toInt()
                        val rpmNorm = (0.32 + 0.50 * gearFrac + 0.24 * normSpeed + 0.22 * smoothNitro).coerceIn(0.25, 1.18)
                        val firingHz = 44.0 + rpmNorm * 108.0

                        enginePhase += firingHz * dt
                        if (enginePhase >= 1.0) enginePhase -= 1.0

                        val twoPiP = TWO_PI * enginePhase
                        val fundamental = sin(twoPiP)
                        val harmonic2 = sin(twoPiP * 2.0) * 0.55
                        val harmonic3 = sin(twoPiP * 3.0) * 0.30
                        val subGrowl = sin(twoPiP * 0.5) * 0.42
                        val rawEngine = fundamental + harmonic2 + harmonic3 + subGrowl
                        // Soft saturation for aggressive exhaust rasp
                        val saturated = rawEngine / (1.0 + kotlin.math.abs(rawEngine) * 0.55)

                        var turboWhine = 0.0
                        if (smoothNitro > 0.02) {
                            val turboHz = 540.0 + normSpeed * 460.0 + smoothNitro * 240.0
                            turboPhase += turboHz * dt
                            if (turboPhase >= 1.0) turboPhase -= 1.0
                            turboWhine = sin(TWO_PI * turboPhase) * 0.14 * smoothNitro
                        }

                        mix += (saturated * (0.14 + 0.06 * rpmNorm) + turboWhine)
                    }

                    // 2. Procedural Tire Screech (dual FM squeal + band-limited skid noise)
                    if (sfxOn && smoothDrift > 0.04) {
                        screechLfoPhase += 19.0 * dt
                        if (screechLfoPhase >= 1.0) screechLfoPhase -= 1.0
                        val vibrato = sin(TWO_PI * screechLfoPhase) * 42.0

                        val hzA = 1160.0 + smoothDrift * 210.0 + vibrato
                        val hzB = 1690.0 + smoothDrift * 290.0 - vibrato * 0.7
                        screechPhaseA += hzA * dt
                        screechPhaseB += hzB * dt
                        if (screechPhaseA >= 1.0) screechPhaseA -= 1.0
                        if (screechPhaseB >= 1.0) screechPhaseB -= 1.0

                        val white = rng.nextDouble() * 2.0 - 1.0
                        val highPassedNoise = white - prevNoise * 0.65
                        prevNoise = white

                        val squeal = (sin(TWO_PI * screechPhaseA) * 0.52 +
                            sin(TWO_PI * screechPhaseB) * 0.36 +
                            highPassedNoise * 0.28)
                        val env = ((smoothDrift - 0.04) / 0.96).coerceIn(0.0, 1.0)
                        mix += squeal * env * env * 0.22
                    }

                    // 3. Procedural Synthwave Background Music (3 distinct 16-step Outrun patterns)
                    if (bgmOn) {
                        stepTimerSec += dt
                        if (stepTimerSec >= stepDurSec) {
                            stepTimerSec -= stepDurSec
                            stepIndex = (stepIndex + 1) % 64
                            val stepInBar = stepIndex % 16
                            noteTime = 0.0
                            if (stepInBar % 4 == 0) kickTime = 0.0
                            if (stepInBar == 4 || stepInBar == 12) snareTime = 0.0
                            if (stepInBar % 2 == 1 || (track == SynthTrack.MIDNIGHT_TURBO && stepInBar % 4 == 2)) {
                                hatTime = 0.0
                            }
                        }

                        val bar = stepIndex / 16
                        val stepInBar = stepIndex % 16

                        // Four-on-the-floor punchy Outrun kick
                        var drumMix = 0.0
                        if (kickTime < 0.22) {
                            val kEnv = exp(-kickTime * 19.0)
                            val kHz = 48.0 + 115.0 * exp(-kickTime * 36.0)
                            drumMix += sin(TWO_PI * kHz * kickTime) * kEnv * 0.36
                        }
                        // Gated 80s snare
                        if (snareTime < 0.19) {
                            val sEnv = exp(-snareTime * 18.0)
                            val sTone = sin(TWO_PI * 195.0 * snareTime) * 0.35
                            val sNoise = (rng.nextDouble() * 2.0 - 1.0) * 0.65
                            drumMix += (sTone + sNoise) * sEnv * 0.25
                        }
                        // Crisp hi-hat
                        if (hatTime < 0.055) {
                            val hEnv = exp(-hatTime * 75.0)
                            val hNoise = (rng.nextDouble() * 2.0 - 1.0)
                            drumMix += hNoise * hEnv * 0.11
                        }

                        // Harmonic progression per track
                        val rootHz = trackRootHz(track, bar)
                        val bassOctave = if (stepInBar % 2 == 1) 2.0 else 1.0
                        val bassHz = rootHz * bassOctave
                        bassPhase += bassHz * dt
                        if (bassPhase >= 1.0) bassPhase -= 1.0
                        // Low-pass filtered driving analog sawtooth bass
                        val rawSaw = (bassPhase * 2.0 - 1.0)
                        val cutoff = 0.18 + 0.22 * exp(-noteTime * 14.0)
                        bassFilterState += (rawSaw - bassFilterState) * cutoff
                        val bassEnv = exp(-noteTime * 7.5)
                        val bassMix = bassFilterState * bassEnv * 0.25

                        // Arpeggio / lead synth
                        val arpRatio = trackArpRatio(track, stepInBar)
                        val leadHz = rootHz * 4.0 * arpRatio
                        leadPhase += leadHz * dt
                        if (leadPhase >= 1.0) leadPhase -= 1.0
                        val leadWave = sin(TWO_PI * leadPhase) * 0.65 + (if (leadPhase < 0.5) 0.25 else -0.25)
                        val leadEnv = exp(-noteTime * 9.0)
                        val leadGate = if (stepInBar % 2 == 0 || track != SynthTrack.RAINY_CYBERWAY) 1.0 else 0.55
                        val leadMix = leadWave * leadEnv * leadGate * 0.14

                        // Warm detuned pad chord
                        padPhaseA += (rootHz * 2.0) * dt
                        padPhaseB += (rootHz * 2.0 * 1.498) * dt // fifth
                        if (padPhaseA >= 1.0) padPhaseA -= 1.0
                        if (padPhaseB >= 1.0) padPhaseB -= 1.0
                        val padMix = (sin(TWO_PI * padPhaseA) + sin(TWO_PI * padPhaseB) * 0.7) * 0.06

                        mix += (drumMix + bassMix + leadMix + padMix) * 0.72

                        kickTime += dt
                        snareTime += dt
                        hatTime += dt
                        noteTime += dt
                    }

                    // Master soft limiter
                    val clamped = (mix * 0.92).coerceIn(-0.98, 0.98)
                    pcm[i] = (clamped * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                }

                val written = audioTrack.write(pcm, 0, chunkSamples)
                if (written < 0) break
            }
        } catch (_: InterruptedException) {
            // Expected on stop()
        } finally {
            runCatching {
                audioTrack.pause()
                audioTrack.flush()
                audioTrack.release()
            }
        }
    }

    private fun trackRootHz(track: SynthTrack, bar: Int): Double {
        return when (track) {
            SynthTrack.NEON_HORIZON -> when (bar % 4) {
                0 -> 55.00 // A1
                1 -> 43.65 // F1
                2 -> 65.41 // C2
                else -> 49.00 // G1
            }
            SynthTrack.MIDNIGHT_TURBO -> when (bar % 4) {
                0 -> 46.25 // F#1
                1 -> 73.42 // D2
                2 -> 55.00 // A1
                else -> 61.74 // B1
            }
            SynthTrack.RAINY_CYBERWAY -> when (bar % 4) {
                0 -> 65.41 // C2
                1 -> 51.91 // Ab1
                2 -> 77.78 // Eb2
                else -> 58.27 // Bb1
            }
        }
    }

    private fun trackArpRatio(track: SynthTrack, stepInBar: Int): Double {
        return when (track) {
            SynthTrack.NEON_HORIZON -> when (stepInBar % 8) {
                0 -> 1.0
                1 -> 1.189 // minor 3rd
                2 -> 1.498 // 5th
                3 -> 2.0
                4 -> 1.498
                5 -> 1.189
                6 -> 1.782 // minor 7th
                else -> 1.498
            }
            SynthTrack.MIDNIGHT_TURBO -> when (stepInBar % 8) {
                0 -> 1.0
                1 -> 1.498
                2 -> 2.0
                3 -> 1.189
                4 -> 1.498
                5 -> 2.378 // minor 10th
                6 -> 2.0
                else -> 1.498
            }
            SynthTrack.RAINY_CYBERWAY -> when (stepInBar % 8) {
                0 -> 1.0
                1 -> 1.498
                2 -> 1.189
                3 -> 1.782
                4 -> 2.0
                5 -> 1.782
                6 -> 1.498
                else -> 1.189
            }
        }
    }

    private companion object {
        const val SAMPLE_RATE = 22050
        const val TWO_PI = 2.0 * PI
    }
}
