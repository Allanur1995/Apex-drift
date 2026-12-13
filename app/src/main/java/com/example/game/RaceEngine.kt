package com.example.game

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.GhostRunData
import com.example.data.GhostSample
import com.example.model.CarSpec
import com.example.model.WeatherMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class TrafficKind(val widthFactor: Float, val heightFactor: Float, val speedFactor: Float) {
    SEDAN(0.62f, 1.15f, 0.42f),
    SPORT(0.64f, 1.12f, 0.56f),
    SUV(0.68f, 1.24f, 0.38f),
    TRUCK(0.74f, 1.72f, 0.28f)
}

enum class PickupKind {
    COIN,
    NITRO,
    SHIELD,
    MAGNET
}

data class TrafficEntity(
    val id: Long,
    val lane: Int,
    var xNorm: Float,
    var yNorm: Float,
    val kind: TrafficKind,
    val color: Color,
    var nearMissed: Boolean = false
)

data class PickupEntity(
    val id: Long,
    var xNorm: Float,
    var yNorm: Float,
    val kind: PickupKind
)

enum class ParticleKind {
    TIRE_SMOKE,
    WATER_SPRAY,
    NITRO_FLAME,
    NITRO_EMBER,
    BURST
}

data class ParticleEntity(
    var xNorm: Float,
    var yNorm: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val radius: Float,
    val color: Color,
    val kind: ParticleKind = ParticleKind.BURST,
    val growthRate: Float = 0f,
    val drag: Float = 0f,
    val secondaryColor: Color = color
)

data class SkidMarkSegment(
    val x1Norm: Float,
    var y1Norm: Float,
    val x2Norm: Float,
    var y2Norm: Float,
    var life: Float,
    val maxLife: Float,
    val intensity: Float,
    val isWet: Boolean
)

data class FloatingBanner(
    val id: Long,
    val text: String,
    val xNorm: Float,
    var yNorm: Float,
    var life: Float,
    val color: Color
)

data class RainStreak(
    var xNorm: Float,
    var yNorm: Float,
    val lengthFactor: Float,
    val speedFactor: Float
)

data class PuddleRipple(
    val xNorm: Float,
    var yNorm: Float,
    var age: Float,
    val maxAge: Float
)

data class AtmosphereState(
    val activeMode: WeatherMode,
    val shoulderColor: Color,
    val asphaltEdgeColor: Color,
    val asphaltCenterColor: Color,
    val horizonGlowColor: Color,
    val lampPrimaryColor: Color,
    val lampSecondaryColor: Color,
    val sunGlintAlpha: Float,
    val headlightIntensity: Float,
    val wetReflectionIntensity: Float,
    val rainIntensity: Float,
    val streetLampAlpha: Float
)

enum class RacePhase {
    RUNNING,
    PAUSED,
    CRASH_OFFER,
    FINISHED
}

class RaceSimulation(
    val carSpec: CarSpec,
    engineLevel: Long,
    nitroLevel: Long,
    handlingLevel: Long,
    magnetLevel: Long,
    val weatherMode: WeatherMode = WeatherMode.DYNAMIC
) {
    private var nextEntityId = 1L
    private val rng = Random(System.currentTimeMillis())

    var phase: RacePhase = RacePhase.RUNNING
    var animTimeSec: Float = 0f
    var roadScrollNorm: Float = 0f

    var playerXNorm: Float = 0.375f
    var targetPlayerXNorm: Float = 0.375f
    val playerYNorm: Float = 0.78f
    var playerTiltDeg: Float = 0f

    var score: Long = 0L
    var scoreRemainder: Float = 0f
    var coinsCollected: Long = 0L
    var nearMisses: Long = 0L
    var comboMultiplier: Int = 1
    var maxCombo: Int = 1
    var comboTimerSec: Float = 0f
    var distanceKm: Double = 0.0
    var speedKmh: Float = 135f

    var nitroCharge: Float = 0.65f
    var nitroRemainingSec: Float = 0f
    var shieldRemainingSec: Float = 0f
    var magnetRemainingSec: Float = 0f
    var invulnerableSec: Float = 0f
    var screenShake: Float = 0f
    var usedRevive: Boolean = false

    // High-speed camera dynamics & motion blur
    var cameraTiltDeg: Float = 0f
    var cameraZoom: Float = 1.0f
    var cameraPanXNorm: Float = 0f
    var motionBlurIntensity: Float = 0f

    private val recordedGhostSamples = mutableListOf<GhostSample>()
    private var nextGhostSampleTimeSec = 0f
    private var prevRearLeftX: Float = 0.375f - 0.044f
    private var prevRearLeftY: Float = 0.78f + 0.052f
    private var prevRearRightX: Float = 0.375f + 0.044f
    private var prevRearRightY: Float = 0.78f + 0.052f
    private var hasPrevRearWheels: Boolean = false

    val traffic = mutableListOf<TrafficEntity>()
    val pickups = mutableListOf<PickupEntity>()
    val particles = mutableListOf<ParticleEntity>()
    val skidMarks = mutableListOf<SkidMarkSegment>()
    val floatingBanners = mutableListOf<FloatingBanner>()
    val rainStreaks = List(55) {
        RainStreak(
            xNorm = rng.nextFloat(),
            yNorm = rng.nextFloat(),
            lengthFactor = 0.7f + rng.nextFloat() * 0.8f,
            speedFactor = 0.85f + rng.nextFloat() * 0.55f
        )
    }
    val puddleRipples = mutableListOf<PuddleRipple>()

    private var trafficSpawnTimer = 0.4f
    private var pickupSpawnTimer = 0.6f
    private var puddleSpawnTimer = 0.15f

    private val baseSpeedFactor = carSpec.speedMultiplier * (1f + (engineLevel - 1) * 0.06f)
    private val steerResponsiveness = 11.2f * carSpec.steerSpeedMultiplier * (1f + (handlingLevel - 1) * 0.10f)
    private val nearMissGrace = 0.095f + (handlingLevel - 1) * 0.008f
    private val nitroDurationSec = 4.2f * carSpec.nitroDurationMultiplier * (1f + (nitroLevel - 1) * 0.12f)
    private val baseMagnetRadius = 0.085f + (magnetLevel - 1) * 0.025f

    private val trafficPalette = listOf(
        Color(0xFF4B6584),
        Color(0xFFA5B1C2),
        Color(0xFF3867D6),
        Color(0xFFEB3B5A),
        Color(0xFFFA8231),
        Color(0xFF20BF6B),
        Color(0xFF778CA3)
    )

    data class FrameEvents(
        val coinPicked: Boolean = false,
        val nearMissTriggered: Boolean = false,
        val powerupPicked: Boolean = false,
        val shieldBroken: Boolean = false,
        val crashed: Boolean = false
    )

    fun currentAtmosphere(): AtmosphereState {
        return when (weatherMode) {
            WeatherMode.SUNSET -> sunsetAtmo
            WeatherMode.NIGHT -> nightAtmo
            WeatherMode.RAIN -> rainAtmo
            WeatherMode.DYNAMIC -> {
                // Smooth 3-stage cycle every 4.5 km: Sunset (0..1.5) -> Night (1.5..3.0) -> Rain (3.0..4.5)
                val cyclePos = (distanceKm % 4.5).toFloat() / 1.5f // 0..3
                when {
                    cyclePos < 1f -> {
                        val t = ((cyclePos - 0.7f) / 0.3f).coerceIn(0f, 1f)
                        lerpAtmosphere(sunsetAtmo, nightAtmo, t, if (t > 0.5f) WeatherMode.NIGHT else WeatherMode.SUNSET)
                    }
                    cyclePos < 2f -> {
                        val t = ((cyclePos - 1.7f) / 0.3f).coerceIn(0f, 1f)
                        lerpAtmosphere(nightAtmo, rainAtmo, t, if (t > 0.5f) WeatherMode.RAIN else WeatherMode.NIGHT)
                    }
                    else -> {
                        val t = ((cyclePos - 2.7f) / 0.3f).coerceIn(0f, 1f)
                        lerpAtmosphere(rainAtmo, sunsetAtmo, t, if (t > 0.5f) WeatherMode.SUNSET else WeatherMode.RAIN)
                    }
                }
            }
        }
    }

    fun dragByNormalizedDelta(deltaRoadNorm: Float) {
        if (phase != RacePhase.RUNNING) return
        targetPlayerXNorm = (targetPlayerXNorm + deltaRoadNorm).coerceIn(0.11f, 0.89f)
    }

    fun nudgeLane(direction: Int) {
        if (phase != RacePhase.RUNNING) return
        targetPlayerXNorm = (targetPlayerXNorm + direction * 0.22f).coerceIn(0.11f, 0.89f)
    }

    fun tryActivateNitro(): Boolean {
        if (phase != RacePhase.RUNNING || nitroRemainingSec > 0f) return false
        if (nitroCharge < 0.35f) return false
        nitroRemainingSec = nitroDurationSec * nitroCharge.coerceIn(0.4f, 1.0f)
        nitroCharge = 0f
        screenShake = 0.38f
        spawnNitroIgnitionBurst()
        return true
    }

    fun buildGhostRunData(neonColorId: String): GhostRunData {
        return GhostRunData(
            score = score,
            carId = carSpec.id,
            neonColorId = neonColorId,
            distanceKm = distanceKm,
            samples = recordedGhostSamples.toList()
        )
    }

    fun triggerFloatingBanner(text: String, xNorm: Float, yNorm: Float, color: Color) {
        floatingBanners.add(
            FloatingBanner(
                id = nextEntityId++,
                text = text,
                xNorm = xNorm,
                yNorm = yNorm,
                life = 0.95f,
                color = color
            )
        )
    }

    fun applyRevive() {
        usedRevive = true
        phase = RacePhase.RUNNING
        invulnerableSec = 2.8f
        shieldRemainingSec = 4.0f
        screenShake = 0.25f
        traffic.removeAll { abs(it.yNorm - playerYNorm) < 0.36f }
        spawnBurst(playerXNorm, playerYNorm, Color(0xFF00E676), 22)
    }

    fun step(dtRaw: Float): FrameEvents {
        if (phase != RacePhase.RUNNING) return FrameEvents()
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        animTimeSec += dt

        val events = StepAccumulator()

        val difficultyScale = (1f + (score / 18000f)).coerceAtMost(1.85f)
        val nitroBoostMult = if (nitroRemainingSec > 0f) 1.58f else 1.0f
        val worldSpeed = 0.56f * baseSpeedFactor * difficultyScale * nitroBoostMult

        speedKmh = (138f * baseSpeedFactor * difficultyScale * nitroBoostMult).coerceAtMost(395f)
        roadScrollNorm = (roadScrollNorm + worldSpeed * dt * 2.15f) % 1f
        distanceKm += (speedKmh * dt / 3600.0) * 3.5

        val atmo = currentAtmosphere()
        if (atmo.rainIntensity > 0.05f) {
            for (r in rainStreaks) {
                r.yNorm += dt * (1.85f + worldSpeed * 0.85f) * r.speedFactor
                r.xNorm -= dt * 0.22f * r.speedFactor
                if (r.yNorm > 1.05f) {
                    r.yNorm = -0.05f
                    r.xNorm = rng.nextFloat()
                }
                if (r.xNorm < -0.05f) r.xNorm += 1.1f
            }
            puddleSpawnTimer -= dt
            if (puddleSpawnTimer <= 0f && puddleRipples.size < 14) {
                puddleRipples.add(
                    PuddleRipple(
                        xNorm = 0.08f + rng.nextFloat() * 0.84f,
                        yNorm = 0.1f + rng.nextFloat() * 0.78f,
                        age = 0f,
                        maxAge = 0.55f
                    )
                )
                puddleSpawnTimer = 0.09f
            }
        }
        val ripIter = puddleRipples.iterator()
        while (ripIter.hasNext()) {
            val rp = ripIter.next()
            rp.age += dt
            rp.yNorm += worldSpeed * dt * 0.85f
            if (rp.age >= rp.maxAge || rp.yNorm > 1.08f) ripIter.remove()
        }

        if (nitroRemainingSec > 0f) {
            nitroRemainingSec = (nitroRemainingSec - dt).coerceAtLeast(0f)
        } else {
            nitroCharge = (nitroCharge + dt * 0.045f).coerceAtMost(1f)
        }

        if (shieldRemainingSec > 0f) shieldRemainingSec = (shieldRemainingSec - dt).coerceAtLeast(0f)
        if (magnetRemainingSec > 0f) magnetRemainingSec = (magnetRemainingSec - dt).coerceAtLeast(0f)
        if (invulnerableSec > 0f) invulnerableSec = (invulnerableSec - dt).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - dt * 1.9f).coerceAtLeast(0f)

        if (comboTimerSec > 0f) {
            comboTimerSec -= dt
            if (comboTimerSec <= 0f) comboMultiplier = 1
        }

        val dx = targetPlayerXNorm - playerXNorm
        val stepMove = dx * (dt * steerResponsiveness).coerceAtMost(1f)
        playerXNorm = (playerXNorm + stepMove).coerceIn(0.11f, 0.89f)
        val targetTilt = (dx * 95f).coerceIn(-16f, 16f)
        playerTiltDeg += (targetTilt - playerTiltDeg) * (dt * 12f).coerceAtMost(1f)

        // Dynamic camera banking tilt, zoom pulse, and high-speed motion blur
        val driftIntensity = ((abs(playerTiltDeg) - 4.2f) / 11.8f).coerceIn(0f, 1f)
        val speedNorm = ((speedKmh - 160f) / 230f).coerceIn(0f, 1f)
        val targetCamTilt = (-playerTiltDeg * (0.20f + 0.15f * speedNorm)).coerceIn(-4.8f, 4.8f)
        cameraTiltDeg += (targetCamTilt - cameraTiltDeg) * (dt * 9.0f).coerceAtMost(1f)
        val targetPan = ((0.5f - playerXNorm) * 0.042f * (0.45f + speedNorm)).coerceIn(-0.04f, 0.04f)
        cameraPanXNorm += (targetPan - cameraPanXNorm) * (dt * 7.5f).coerceAtMost(1f)
        val targetZoom = 1.0f + speedNorm * 0.032f + (if (nitroRemainingSec > 0f) 0.038f else 0f) + driftIntensity * 0.015f
        cameraZoom += (targetZoom - cameraZoom) * (dt * 8.0f).coerceAtMost(1f)
        val targetBlur = (speedNorm * 0.56f + (if (nitroRemainingSec > 0f) 0.42f else 0f) + driftIntensity * 0.34f).coerceIn(0f, 1f)
        motionBlurIntensity += (targetBlur - motionBlurIntensity) * (dt * 10.0f).coerceAtMost(1f)

        // Record personal best ghost telemetry every 50ms (capped at 4000 samples / 200s)
        if (animTimeSec >= nextGhostSampleTimeSec && recordedGhostSamples.size < 4000) {
            recordedGhostSamples.add(
                GhostSample(
                    timeSec = animTimeSec,
                    xNorm = playerXNorm,
                    tiltDeg = playerTiltDeg,
                    distanceKm = distanceKm,
                    nitroActive = nitroRemainingSec > 0f
                )
            )
            nextGhostSampleTimeSec = animTimeSec + 0.05f
        }

        // Scroll & fade rubber skidmarks
        val skidScroll = worldSpeed * dt * 0.98f
        val skidIter = skidMarks.iterator()
        while (skidIter.hasNext()) {
            val s = skidIter.next()
            s.life -= dt
            s.y1Norm += skidScroll
            s.y2Norm += skidScroll
            if (s.life <= 0f || s.y1Norm > 1.15f) {
                skidIter.remove()
            }
        }

        // Emit reactive drift tire smoke / rain spray, asphalt skidmarks, and twin-exhaust nitro flames
        emitDriftAndNitroEffects(
            dt = dt,
            dx = dx,
            worldSpeed = worldSpeed,
            speedNorm = speedNorm,
            atmo = atmo
        )

        scoreRemainder += worldSpeed * dt * 140f * comboMultiplier
        val wholePts = scoreRemainder.toLong()
        if (wholePts > 0L) {
            score += wholePts
            scoreRemainder -= wholePts
        }

        trafficSpawnTimer -= dt
        if (trafficSpawnTimer <= 0f) {
            spawnTrafficWave(difficultyScale)
            trafficSpawnTimer = (0.95f / (difficultyScale * (if (nitroRemainingSec > 0f) 1.2f else 1f))).coerceIn(0.42f, 1.05f)
        }

        pickupSpawnTimer -= dt
        if (pickupSpawnTimer <= 0f) {
            spawnPickupPattern()
            pickupSpawnTimer = rng.nextFloat() * 0.55f + 0.45f
        }

        val playerHalfW = 0.072f
        val playerHalfH = 0.064f

        val trafficIter = traffic.iterator()
        while (trafficIter.hasNext()) {
            val t = trafficIter.next()
            val relSpeed = worldSpeed - (t.kind.speedFactor * 0.38f)
            t.yNorm += relSpeed * dt

            if (t.yNorm > 1.24f) {
                trafficIter.remove()
                continue
            }

            val tHalfW = t.kind.widthFactor * 0.115f
            val tHalfH = t.kind.heightFactor * 0.058f

            val distX = abs(playerXNorm - t.xNorm)
            val distY = abs(playerYNorm - t.yNorm)

            val hit = distX < (playerHalfW + tHalfW * 0.80f) && distY < (playerHalfH + tHalfH * 0.82f)
            if (hit && invulnerableSec <= 0f) {
                if (nitroRemainingSec > 0f) {
                    spawnBurst(t.xNorm, t.yNorm, Color(0xFF00E5FF), 18)
                    trafficIter.remove()
                    score += 120L * comboMultiplier
                    floatingBanners.add(
                        FloatingBanner(nextEntityId++, "SMASH +${120 * comboMultiplier}", t.xNorm, t.yNorm, 0.85f, Color(0xFF00E5FF))
                    )
                    screenShake = 0.45f
                    events.nearMissTriggered = true
                    continue
                } else if (shieldRemainingSec > 0f) {
                    shieldRemainingSec = 0f
                    invulnerableSec = 1.6f
                    screenShake = 0.6f
                    spawnBurst(playerXNorm, playerYNorm, Color(0xFF00E676), 24)
                    trafficIter.remove()
                    floatingBanners.add(
                        FloatingBanner(nextEntityId++, "SHIELD!", playerXNorm, playerYNorm - 0.08f, 0.9f, Color(0xFF00E676))
                    )
                    events.shieldBroken = true
                    continue
                } else {
                    screenShake = 1.0f
                    spawnBurst(playerXNorm, playerYNorm, Color(0xFFFF5252), 34)
                    phase = if (!usedRevive) RacePhase.CRASH_OFFER else RacePhase.FINISHED
                    events.crashed = true
                    return events.toEvents()
                }
            }

            if (!t.nearMissed && t.yNorm > playerYNorm - 0.03f && distY < (playerHalfH + tHalfH * 1.1f)) {
                val closeGap = (playerHalfW + tHalfW) + nearMissGrace
                if (distX < closeGap && distX >= (playerHalfW + tHalfW * 0.80f)) {
                    t.nearMissed = true
                    nearMisses++
                    comboMultiplier = (comboMultiplier + 1).coerceAtMost(8)
                    maxCombo = maxOf(maxCombo, comboMultiplier)
                    comboTimerSec = 3.6f
                    val bonus = 75L * comboMultiplier
                    score += bonus
                    nitroCharge = (nitroCharge + 0.16f).coerceAtMost(1f)
                    screenShake = maxOf(screenShake, 0.16f)
                    floatingBanners.add(
                        FloatingBanner(
                            id = nextEntityId++,
                            text = "NEAR MISS x$comboMultiplier +$bonus",
                            xNorm = (playerXNorm + t.xNorm) * 0.5f,
                            yNorm = playerYNorm - 0.09f,
                            life = 0.85f,
                            color = Color(0xFFFFB800)
                        )
                    )
                    events.nearMissTriggered = true
                }
            }
        }

        val magnetRadius = if (magnetRemainingSec > 0f) 0.45f else baseMagnetRadius
        val pickupIter = pickups.iterator()
        while (pickupIter.hasNext()) {
            val p = pickupIter.next()
            p.yNorm += worldSpeed * dt * 0.92f

            val dxP = playerXNorm - p.xNorm
            val dyP = playerYNorm - p.yNorm
            val distSq = dxP * dxP + dyP * dyP

            if (p.kind == PickupKind.COIN && distSq < magnetRadius * magnetRadius) {
                val pullSpeed = if (magnetRemainingSec > 0f) 7.5f else 4.2f
                p.xNorm += dxP * dt * pullSpeed
                p.yNorm += dyP * dt * pullSpeed
            }

            if (abs(playerXNorm - p.xNorm) < 0.085f && abs(playerYNorm - p.yNorm) < 0.075f) {
                when (p.kind) {
                    PickupKind.COIN -> {
                        val gained = if (comboMultiplier >= 4) 2L else 1L
                        coinsCollected += gained
                        score += 25L * comboMultiplier
                        spawnBurst(p.xNorm, p.yNorm, Color(0xFFFFD54F), 8)
                        events.coinPicked = true
                    }
                    PickupKind.NITRO -> {
                        nitroCharge = (nitroCharge + 0.45f).coerceAtMost(1f)
                        spawnBurst(p.xNorm, p.yNorm, Color(0xFF00E5FF), 14)
                        floatingBanners.add(
                            FloatingBanner(nextEntityId++, "+NITRO", p.xNorm, p.yNorm - 0.04f, 0.75f, Color(0xFF00E5FF))
                        )
                        events.powerupPicked = true
                    }
                    PickupKind.SHIELD -> {
                        shieldRemainingSec = 8.5f
                        spawnBurst(p.xNorm, p.yNorm, Color(0xFF00E676), 14)
                        floatingBanners.add(
                            FloatingBanner(nextEntityId++, "SHIELD!", p.xNorm, p.yNorm - 0.04f, 0.75f, Color(0xFF00E676))
                        )
                        events.powerupPicked = true
                    }
                    PickupKind.MAGNET -> {
                        magnetRemainingSec = 8.0f
                        spawnBurst(p.xNorm, p.yNorm, Color(0xFFFFB800), 14)
                        floatingBanners.add(
                            FloatingBanner(nextEntityId++, "MAGNET!", p.xNorm, p.yNorm - 0.04f, 0.75f, Color(0xFFFFB800))
                        )
                        events.powerupPicked = true
                    }
                }
                pickupIter.remove()
                continue
            }

            if (p.yNorm > 1.15f) {
                pickupIter.remove()
            }
        }

        val partIter = particles.iterator()
        while (partIter.hasNext()) {
            val pt = partIter.next()
            pt.life -= dt
            if (pt.life <= 0f) {
                partIter.remove()
            } else {
                if (pt.drag > 0f) {
                    val damp = (1f - pt.drag * dt).coerceAtLeast(0.4f)
                    pt.vx *= damp
                }
                if (pt.kind == ParticleKind.TIRE_SMOKE || pt.kind == ParticleKind.WATER_SPRAY) {
                    // Aerodynamic slipstream wake from nearby highway traffic pushes smoke outward
                    for (t in traffic) {
                        val dtx = pt.xNorm - t.xNorm
                        val dty = pt.yNorm - t.yNorm
                        if (abs(dtx) < 0.14f && abs(dty) < 0.11f) {
                            val pushDir = if (dtx >= 0f) 1f else -1f
                            pt.vx += pushDir * 0.55f * dt
                        }
                    }
                }
                pt.xNorm += pt.vx * dt
                pt.yNorm += pt.vy * dt
            }
        }

        val bannerIter = floatingBanners.iterator()
        while (bannerIter.hasNext()) {
            val b = bannerIter.next()
            b.life -= dt
            b.yNorm -= dt * 0.14f
            if (b.life <= 0f) bannerIter.remove()
        }

        return events.toEvents()
    }

    private fun spawnTrafficWave(difficultyScale: Float) {
        val lanes = listOf(0, 1, 2, 3).shuffled(rng)
        val count = if (difficultyScale > 1.25f && rng.nextFloat() < 0.45f) 2 else 1
        val chosen = lanes.take(count)
        for (lane in chosen) {
            val laneCenter = laneCenterX(lane)
            val blocked = traffic.any { it.lane == lane && it.yNorm < 0.16f }
            if (blocked) continue
            val kindRoll = rng.nextFloat()
            val kind = when {
                kindRoll < 0.38f -> TrafficKind.SEDAN
                kindRoll < 0.68f -> TrafficKind.SPORT
                kindRoll < 0.88f -> TrafficKind.SUV
                else -> TrafficKind.TRUCK
            }
            traffic.add(
                TrafficEntity(
                    id = nextEntityId++,
                    lane = lane,
                    xNorm = laneCenter,
                    yNorm = -0.16f - rng.nextFloat() * 0.08f,
                    kind = kind,
                    color = trafficPalette[rng.nextInt(trafficPalette.size)]
                )
            )
        }
    }

    private fun spawnPickupPattern() {
        val lane = rng.nextInt(4)
        val laneCenter = laneCenterX(lane)
        val roll = rng.nextFloat()
        when {
            roll < 0.72f -> {
                val coinCount = 3 + rng.nextInt(3)
                for (i in 0 until coinCount) {
                    pickups.add(
                        PickupEntity(
                            id = nextEntityId++,
                            xNorm = laneCenter,
                            yNorm = -0.08f - i * 0.075f,
                            kind = PickupKind.COIN
                        )
                    )
                }
            }
            roll < 0.84f -> {
                pickups.add(PickupEntity(nextEntityId++, laneCenter, -0.08f, PickupKind.NITRO))
            }
            roll < 0.93f -> {
                pickups.add(PickupEntity(nextEntityId++, laneCenter, -0.08f, PickupKind.SHIELD))
            }
            else -> {
                pickups.add(PickupEntity(nextEntityId++, laneCenter, -0.08f, PickupKind.MAGNET))
            }
        }
    }

    private fun emitDriftAndNitroEffects(
        dt: Float,
        dx: Float,
        worldSpeed: Float,
        speedNorm: Float,
        atmo: AtmosphereState
    ) {
        val rad = playerTiltDeg * (Math.PI.toFloat() / 180f)
        val cosA = cos(rad)
        val sinA = sin(rad)

        fun rotatePoint(lx: Float, ly: Float): Pair<Float, Float> {
            val rx = playerXNorm + lx * cosA - ly * sinA * 1.45f
            val ry = playerYNorm + lx * sinA * 0.55f + ly * cosA
            return rx to ry
        }

        val (rlX, rlY) = rotatePoint(-0.044f, 0.052f)
        val (rrX, rrY) = rotatePoint(0.044f, 0.052f)

        val tiltFactor = ((abs(playerTiltDeg) - 2.6f) / 13.4f).coerceIn(0f, 1f)
        val steerRateFactor = ((abs(dx) - 0.015f) / 0.18f).coerceIn(0f, 1f)
        val driftFactor = maxOf(tiltFactor, steerRateFactor * 0.85f).coerceIn(0f, 1f)
        val isRain = atmo.rainIntensity > 0.35f

        // Continuous rubber skid marks when drifting hard
        if (hasPrevRearWheels && driftFactor > 0.22f && skidMarks.size < 96) {
            val scrollY = worldSpeed * dt * 0.98f
            skidMarks.add(
                SkidMarkSegment(
                    x1Norm = prevRearLeftX,
                    y1Norm = prevRearLeftY + scrollY,
                    x2Norm = rlX,
                    y2Norm = rlY,
                    life = if (isRain) 0.36f else 0.72f,
                    maxLife = if (isRain) 0.36f else 0.72f,
                    intensity = (0.35f + 0.65f * driftFactor),
                    isWet = isRain
                )
            )
            skidMarks.add(
                SkidMarkSegment(
                    x1Norm = prevRearRightX,
                    y1Norm = prevRearRightY + scrollY,
                    x2Norm = rrX,
                    y2Norm = rrY,
                    life = if (isRain) 0.36f else 0.72f,
                    maxLife = if (isRain) 0.36f else 0.72f,
                    intensity = (0.35f + 0.65f * driftFactor),
                    isWet = isRain
                )
            )
        }
        prevRearLeftX = rlX
        prevRearLeftY = rlY
        prevRearRightX = rrX
        prevRearRightY = rrY
        hasPrevRearWheels = true

        // Dense interactive tire smoke (or rain water spray) scaled by drift angle & highway speed
        val emissionFactor = if (isRain) maxOf(driftFactor, 0.24f + speedNorm * 0.28f) else driftFactor
        if (emissionFactor > 0.06f && particles.size < 250) {
            val puffsPerWheel = when {
                emissionFactor > 0.68f -> 3
                emissionFactor > 0.30f -> 2
                rng.nextFloat() < emissionFactor * 2.8f -> 1
                else -> 0
            }
            val driftDir = if (playerTiltDeg >= 0f) 1f else -1f
            val baseSmokeColor = when {
                isRain -> Color(0xFFB3E5FC)
                atmo.activeMode == WeatherMode.SUNSET -> Color(0xFFDAD5D0)
                else -> Color(0xFFCBD5E1)
            }
            val warmSmokeShade = when {
                isRain -> Color(0xFFE1F5FE)
                nitroRemainingSec > 0f -> carSpec.accentGlow.copy(alpha = 0.65f)
                else -> Color(0xFF94A3B8)
            }

            listOf(rlX to rlY, rrX to rrY).forEachIndexed { wheelIdx, (wx, wy) ->
                val isLoadedOuterWheel = (driftDir > 0f && wheelIdx == 0) || (driftDir < 0f && wheelIdx == 1)
                val count = if (isLoadedOuterWheel) puffsPerWheel else (puffsPerWheel - 1).coerceAtLeast(if (emissionFactor > 0.2f) 1 else 0)
                repeat(count) {
                    if (particles.size >= 250) return@repeat
                    val spreadVx = -driftDir * (0.08f + 0.22f * emissionFactor) + (rng.nextFloat() - 0.5f) * (0.14f + 0.12f * speedNorm)
                    val ejectVy = worldSpeed * (0.48f + 0.32f * speedNorm) + rng.nextFloat() * 0.16f
                    val lifeMax = (if (isRain) 0.28f else 0.44f) + rng.nextFloat() * 0.24f + driftFactor * 0.18f
                    particles.add(
                        ParticleEntity(
                            xNorm = wx + (rng.nextFloat() - 0.5f) * 0.018f,
                            yNorm = wy + rng.nextFloat() * 0.012f,
                            vx = spreadVx,
                            vy = ejectVy,
                            life = lifeMax,
                            maxLife = lifeMax,
                            radius = (if (isRain) 4.2f else 6.0f) + driftFactor * 6.5f + speedNorm * 3.0f,
                            color = baseSmokeColor,
                            kind = if (isRain) ParticleKind.WATER_SPRAY else ParticleKind.TIRE_SMOKE,
                            growthRate = if (isRain) 14f else (22f + 16f * driftFactor),
                            drag = 2.4f,
                            secondaryColor = warmSmokeShade
                        )
                    )
                }
            }
        }

        // Twin-exhaust nitro flames & crackling sparks (amplified during drift boost!)
        if (nitroRemainingSec > 0f && particles.size < 270) {
            val (exLX, exLY) = rotatePoint(-0.020f, 0.072f)
            val (exRX, exRY) = rotatePoint(0.020f, 0.072f)
            val exhaustList = listOf(exLX to exLY, exRX to exRY)
            val slipVx = -sinA * (0.28f + 0.25f * driftFactor)

            exhaustList.forEach { (ex, ey) ->
                // Core plasma flame puff
                repeat(if (driftFactor > 0.35f) 2 else 1) {
                    if (particles.size >= 270) return@repeat
                    val flameLife = 0.13f + rng.nextFloat() * 0.09f
                    particles.add(
                        ParticleEntity(
                            xNorm = ex + (rng.nextFloat() - 0.5f) * 0.008f,
                            yNorm = ey + rng.nextFloat() * 0.010f,
                            vx = slipVx + (rng.nextFloat() - 0.5f) * 0.055f,
                            vy = worldSpeed * 0.85f + 0.42f + rng.nextFloat() * 0.22f,
                            life = flameLife,
                            maxLife = flameLife,
                            radius = 5.5f + rng.nextFloat() * 4.5f,
                            color = if (driftFactor > 0.35f) Color(0xFFFF6D00) else Color(0xFF00E5FF),
                            kind = ParticleKind.NITRO_FLAME,
                            growthRate = 10f,
                            drag = 1.5f,
                            secondaryColor = Color.White
                        )
                    )
                }

                // High-velocity glowing exhaust sparks & drift embers
                val sparkRoll = if (driftFactor > 0.35f) 0.92f else 0.65f
                if (rng.nextFloat() < sparkRoll && particles.size < 275) {
                    val sparkLife = 0.22f + rng.nextFloat() * 0.18f
                    val isHotDriftEmber = driftFactor > 0.30f && rng.nextFloat() < 0.65f
                    particles.add(
                        ParticleEntity(
                            xNorm = ex + (rng.nextFloat() - 0.5f) * 0.016f,
                            yNorm = ey + 0.01f,
                            vx = slipVx * 1.4f + (rng.nextFloat() - 0.5f) * (0.26f + 0.24f * driftFactor),
                            vy = worldSpeed * 0.72f + 0.55f + rng.nextFloat() * 0.42f,
                            life = sparkLife,
                            maxLife = sparkLife,
                            radius = if (isHotDriftEmber) 3.4f else 2.6f,
                            color = if (isHotDriftEmber) Color(0xFFFFAB00) else Color(0xFF80F3FF),
                            kind = ParticleKind.NITRO_EMBER,
                            growthRate = -2f,
                            drag = 0.9f,
                            secondaryColor = if (isHotDriftEmber) Color(0xFFFF2A54) else Color.White
                        )
                    )
                }
            }
        }
    }

    private fun spawnNitroIgnitionBurst() {
        val rad = playerTiltDeg * (Math.PI.toFloat() / 180f)
        val cosA = cos(rad)
        val sinA = sin(rad)
        listOf(-0.020f, 0.020f).forEach { lx ->
            val ex = playerXNorm + lx * cosA - 0.072f * sinA * 1.45f
            val ey = playerYNorm + lx * sinA * 0.55f + 0.072f * cosA
            repeat(8) {
                if (particles.size >= 275) return@repeat
                val life = 0.24f + rng.nextFloat() * 0.14f
                particles.add(
                    ParticleEntity(
                        xNorm = ex,
                        yNorm = ey,
                        vx = (rng.nextFloat() - 0.5f) * 0.36f,
                        vy = 0.55f + rng.nextFloat() * 0.48f,
                        life = life,
                        maxLife = life,
                        radius = 4f + rng.nextFloat() * 4.5f,
                        color = if (it % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFF9100),
                        kind = if (it < 4) ParticleKind.NITRO_FLAME else ParticleKind.NITRO_EMBER,
                        growthRate = 12f,
                        drag = 1.6f,
                        secondaryColor = Color.White
                    )
                )
            }
        }
    }

    private fun spawnBurst(xNorm: Float, yNorm: Float, color: Color, count: Int) {
        repeat(count) {
            val angle = rng.nextFloat() * 6.283f
            val speed = 0.18f + rng.nextFloat() * 0.55f
            particles.add(
                ParticleEntity(
                    xNorm = xNorm,
                    yNorm = yNorm,
                    vx = cos(angle) * speed * 0.65f,
                    vy = sin(angle) * speed,
                    life = 0.42f,
                    maxLife = 0.42f,
                    radius = 3.5f + rng.nextFloat() * 5.5f,
                    color = color,
                    kind = ParticleKind.BURST
                )
            )
        }
    }

    private fun laneCenterX(lane: Int): Float = 0.125f + lane * 0.25f

    private fun lerpAtmosphere(a: AtmosphereState, b: AtmosphereState, t: Float, mode: WeatherMode): AtmosphereState {
        return AtmosphereState(
            activeMode = mode,
            shoulderColor = lerp(a.shoulderColor, b.shoulderColor, t),
            asphaltEdgeColor = lerp(a.asphaltEdgeColor, b.asphaltEdgeColor, t),
            asphaltCenterColor = lerp(a.asphaltCenterColor, b.asphaltCenterColor, t),
            horizonGlowColor = lerp(a.horizonGlowColor, b.horizonGlowColor, t),
            lampPrimaryColor = lerp(a.lampPrimaryColor, b.lampPrimaryColor, t),
            lampSecondaryColor = lerp(a.lampSecondaryColor, b.lampSecondaryColor, t),
            sunGlintAlpha = a.sunGlintAlpha + (b.sunGlintAlpha - a.sunGlintAlpha) * t,
            headlightIntensity = a.headlightIntensity + (b.headlightIntensity - a.headlightIntensity) * t,
            wetReflectionIntensity = a.wetReflectionIntensity + (b.wetReflectionIntensity - a.wetReflectionIntensity) * t,
            rainIntensity = a.rainIntensity + (b.rainIntensity - a.rainIntensity) * t,
            streetLampAlpha = a.streetLampAlpha + (b.streetLampAlpha - a.streetLampAlpha) * t
        )
    }

    private class StepAccumulator {
        var coinPicked = false
        var nearMissTriggered = false
        var powerupPicked = false
        var shieldBroken = false
        var crashed = false

        fun toEvents() = FrameEvents(
            coinPicked = coinPicked,
            nearMissTriggered = nearMissTriggered,
            powerupPicked = powerupPicked,
            shieldBroken = shieldBroken,
            crashed = crashed
        )
    }

    private companion object {
        val sunsetAtmo = AtmosphereState(
            activeMode = WeatherMode.SUNSET,
            shoulderColor = Color(0xFF281622),
            asphaltEdgeColor = Color(0xFF261C2B),
            asphaltCenterColor = Color(0xFF3A2937),
            horizonGlowColor = Color(0xFFFF7043),
            lampPrimaryColor = Color(0xFFFFCA28),
            lampSecondaryColor = Color(0xFFFF5252),
            sunGlintAlpha = 0.42f,
            headlightIntensity = 0.30f,
            wetReflectionIntensity = 0.12f,
            rainIntensity = 0f,
            streetLampAlpha = 0.28f
        )

        val nightAtmo = AtmosphereState(
            activeMode = WeatherMode.NIGHT,
            shoulderColor = Color(0xFF060912),
            asphaltEdgeColor = Color(0xFF101622),
            asphaltCenterColor = Color(0xFF1C263B),
            horizonGlowColor = Color(0xFF1A237E),
            lampPrimaryColor = Color(0xFFFFB74D),
            lampSecondaryColor = Color(0xFF00E5FF),
            sunGlintAlpha = 0f,
            headlightIntensity = 1.0f,
            wetReflectionIntensity = 0.25f,
            rainIntensity = 0f,
            streetLampAlpha = 0.85f
        )

        val rainAtmo = AtmosphereState(
            activeMode = WeatherMode.RAIN,
            shoulderColor = Color(0xFF050A14),
            asphaltEdgeColor = Color(0xFF0C1524),
            asphaltCenterColor = Color(0xFF182A42),
            horizonGlowColor = Color(0xFF006064),
            lampPrimaryColor = Color(0xFF00E5FF),
            lampSecondaryColor = Color(0xFFFFB74D),
            sunGlintAlpha = 0f,
            headlightIntensity = 0.94f,
            wetReflectionIntensity = 1.0f,
            rainIntensity = 1.0f,
            streetLampAlpha = 0.95f
        )
    }
}
