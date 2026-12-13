package com.example.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Switch
import com.example.R
import com.example.ads.AdMobBanner
import com.example.ads.AdMobManager
import com.example.audio.SoundEffectsEngine
import com.example.auth.findActivity
import com.example.data.GhostReplayRepository
import com.example.data.GhostRunData
import com.example.model.AppLanguage
import com.example.model.AppStrings
import com.example.model.CarCatalog
import com.example.model.HudLayoutStyle
import com.example.model.NeonCatalog
import com.example.model.PlayerProfile
import com.example.model.SynthTrack
import com.example.model.WeatherMode
import com.example.ui.GameViewModel
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.CarbonMidnight
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCrimson
import com.example.ui.theme.PitCardBorder
import com.example.ui.theme.PitSlate
import com.example.ui.theme.SteelGray
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun RaceScreen(
    userId: String,
    profile: PlayerProfile,
    language: AppLanguage,
    weatherMode: WeatherMode,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    hudLayout: HudLayoutStyle,
    ghostEnabled: Boolean,
    onToggleMusic: (Boolean) -> Unit,
    onSelectTrack: (SynthTrack) -> Unit,
    onHudLayoutChange: (HudLayoutStyle) -> Unit,
    onToggleGhost: (Boolean) -> Unit,
    viewModel: GameViewModel,
    soundEngine: SoundEffectsEngine,
    adMobManager: AdMobManager,
    onExitToLobby: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val strings = AppStrings.forLanguage(language)

    val carSpec = remember(profile.selectedCarId) { CarCatalog.byId(profile.selectedCarId) }
    val neonPreset = remember(profile.neonColorId) { NeonCatalog.byId(profile.neonColorId) }
    val ghostRepo = remember(context) { GhostReplayRepository(context) }
    var runKey by remember { mutableIntStateOf(0) }
    var bestGhost by remember(userId, runKey) { mutableStateOf<GhostRunData?>(null) }
    LaunchedEffect(userId, runKey) {
        bestGhost = ghostRepo.loadBestGhost(userId)
    }

    val simulation = remember(
        runKey,
        carSpec.id,
        profile.engineLevel,
        profile.nitroLevel,
        profile.handlingLevel,
        profile.magnetLevel,
        weatherMode
    ) {
        RaceSimulation(
            carSpec = carSpec,
            engineLevel = profile.engineLevel,
            nitroLevel = profile.nitroLevel,
            handlingLevel = profile.handlingLevel,
            magnetLevel = profile.magnetLevel,
            weatherMode = weatherMode
        )
    }

    var frameTick by remember { mutableLongStateOf(0L) }
    var currentPhase by remember(runKey) { mutableStateOf(RacePhase.RUNNING) }
    var isNewHighScore by remember(runKey) { mutableStateOf(false) }
    var ghostSavedBanner by remember(runKey) { mutableStateOf(false) }
    var overtookGhost by remember(runKey) { mutableStateOf(false) }
    var runSaved by remember(runKey) { mutableStateOf(false) }
    var doubleCoinsClaimed by remember(runKey) { mutableStateOf(false) }
    var totalCoinsDisplay by remember(runKey) { mutableLongStateOf(0L) }
    var reviveCountdown by remember(runKey) { mutableIntStateOf(5) }
    var adStatusHint by remember(runKey) { mutableStateOf<String?>(null) }

    val isRewardedReady by adMobManager.isRewardedReady.collectAsState()

    fun finalizeRunIfNeeded() {
        if (runSaved) return
        runSaved = true
        val earned = simulation.coinsCollected
        totalCoinsDisplay = earned
        val ghostCandidate = simulation.buildGhostRunData(profile.neonColorId)
        scope.launch {
            val savedGhost = ghostRepo.saveBestGhostIfBetter(userId, ghostCandidate)
            ghostSavedBanner = savedGhost
            viewModel.recordCompletedRun(
                score = simulation.score,
                coinsEarned = earned,
                nearMisses = simulation.nearMisses,
                maxCombo = simulation.maxCombo.toLong(),
                distanceKm = simulation.distanceKm,
                carId = carSpec.id
            ).onSuccess { beat ->
                isNewHighScore = beat
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, currentPhase) {
        if (currentPhase == RacePhase.RUNNING) {
            soundEngine.startRaceAudio()
        } else {
            soundEngine.stopRaceAudio()
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                soundEngine.stopRaceAudio()
            } else if (event == Lifecycle.Event.ON_RESUME && currentPhase == RacePhase.RUNNING) {
                soundEngine.startRaceAudio()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundEngine.stopRaceAudio()
        }
    }

    LaunchedEffect(runKey, currentPhase) {
        if (currentPhase == RacePhase.RUNNING) {
            var lastNanos = 0L
            while (simulation.phase == RacePhase.RUNNING) {
                withFrameNanos { nanos ->
                    if (lastNanos == 0L) {
                        lastNanos = nanos
                    } else {
                        val dt = (nanos - lastNanos) / 1_000_000_000f
                        lastNanos = nanos
                        val events = simulation.step(dt)
                        val driftIntensity = ((abs(simulation.playerTiltDeg) - 6.0f) / 13.5f).coerceIn(0f, 1f)
                        soundEngine.updateRaceTelemetry(
                            speedKmh = simulation.speedKmh,
                            driftIntensity = driftIntensity,
                            nitroActive = simulation.nitroRemainingSec > 0f
                        )
                        if (events.coinPicked) soundEngine.playCoin()
                        if (events.nearMissTriggered) soundEngine.playNearMiss()
                        if (events.powerupPicked) soundEngine.playPowerup()
                        if (events.shieldBroken) soundEngine.playShieldBreak()
                        if (events.crashed) {
                            soundEngine.stopRaceAudio()
                            soundEngine.playCrash()
                            currentPhase = simulation.phase
                            if (simulation.phase == RacePhase.FINISHED) {
                                finalizeRunIfNeeded()
                            } else {
                                reviveCountdown = 5
                            }
                        }
                        frameTick++
                    }
                }
            }
        }
    }

    LaunchedEffect(currentPhase, runKey) {
        if (currentPhase == RacePhase.CRASH_OFFER) {
            while (reviveCountdown > 0 && currentPhase == RacePhase.CRASH_OFFER) {
                delay(1000L)
                reviveCountdown--
            }
            if (reviveCountdown <= 0 && currentPhase == RacePhase.CRASH_OFFER) {
                simulation.phase = RacePhase.FINISHED
                currentPhase = RacePhase.FINISHED
                finalizeRunIfNeeded()
            }
        }
    }

    BackHandler {
        when (currentPhase) {
            RacePhase.RUNNING -> {
                simulation.phase = RacePhase.PAUSED
                currentPhase = RacePhase.PAUSED
            }
            RacePhase.PAUSED -> {
                simulation.phase = RacePhase.RUNNING
                currentPhase = RacePhase.RUNNING
            }
            RacePhase.CRASH_OFFER -> {
                simulation.phase = RacePhase.FINISHED
                currentPhase = RacePhase.FINISHED
                finalizeRunIfNeeded()
            }
            RacePhase.FINISHED -> {
                adMobManager.showInterstitialEverySecondRun(activity) {
                    onExitToLobby()
                }
            }
        }
    }

    val currentAtmo = remember(frameTick) { simulation.currentAtmosphere() }
    val currentGhostFrame = remember(frameTick, ghostEnabled, bestGhost) {
        if (ghostEnabled) bestGhost?.sampleAt(simulation.animTimeSec) else null
    }
    val ghostDeltaKm = remember(frameTick, currentGhostFrame) {
        currentGhostFrame?.let { it.distanceKm - simulation.distanceKm }
    }

    LaunchedEffect(ghostDeltaKm, currentPhase) {
        val delta = ghostDeltaKm ?: return@LaunchedEffect
        if (currentPhase == RacePhase.RUNNING && !overtookGhost && simulation.animTimeSec > 1.2f && delta < -0.002) {
            overtookGhost = true
            simulation.triggerFloatingBanner(
                text = strings.ghostPassedBanner,
                xNorm = simulation.playerXNorm,
                yNorm = simulation.playerYNorm - 0.14f,
                color = EmeraldShield
            )
            soundEngine.playNearMiss()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonMidnight)
            .clipToBounds()
    ) {
        val canvasWidthPx = constraints.maxWidth.toFloat()
        val canvasHeightPx = constraints.maxHeight.toFloat()
        val roadLeftPx = canvasWidthPx * 0.085f
        val roadWidthPx = canvasWidthPx * 0.83f

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val cornerPaddingZoom = abs(simulation.cameraTiltDeg) * 0.026f
                    val totalZoom = simulation.cameraZoom + cornerPaddingZoom
                    rotationZ = simulation.cameraTiltDeg
                    scaleX = totalZoom
                    scaleY = totalZoom
                    translationX = simulation.cameraPanXNorm * canvasWidthPx
                }
                .pointerInput(runKey) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        if (roadWidthPx > 0f) {
                            simulation.dragByNormalizedDelta(dragAmount / roadWidthPx)
                        }
                    }
                }
                .pointerInput(runKey) {
                    detectTapGestures { offset ->
                        if (simulation.phase == RacePhase.RUNNING) {
                            val playerScreenX = roadLeftPx + simulation.playerXNorm * roadWidthPx
                            if (abs(offset.x - playerScreenX) > roadWidthPx * 0.08f) {
                                simulation.nudgeLane(if (offset.x < playerScreenX) -1 else 1)
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val atmo = simulation.currentAtmosphere()
            val shakeX = if (simulation.screenShake > 0f) {
                (Random.nextFloat() - 0.5f) * 20f * simulation.screenShake
            } else 0f
            val shakeY = if (simulation.screenShake > 0f) {
                (Random.nextFloat() - 0.5f) * 20f * simulation.screenShake
            } else 0f

            val rLeft = roadLeftPx + shakeX
            val rWidth = roadWidthPx
            val rRight = rLeft + rWidth

            // Dynamic roadside shoulder atmosphere
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        atmo.shoulderColor.copy(alpha = 0.9f),
                        atmo.shoulderColor,
                        atmo.shoulderColor.copy(alpha = 0.9f)
                    )
                ),
                size = size
            )

            // Highway asphalt roadbed (shifts smoothly from warm Sunset to deep Night to slick Rain!)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        atmo.asphaltEdgeColor,
                        atmo.asphaltCenterColor,
                        atmo.asphaltCenterColor,
                        atmo.asphaltEdgeColor
                    ),
                    startX = rLeft,
                    endX = rRight
                ),
                topLeft = Offset(rLeft, 0f),
                size = Size(rWidth, size.height)
            )

            // Subtle worn tire-groove tracks inside each of the 4 highway lanes for asphalt realism
            val laneW = rWidth / 4f
            for (laneIdx in 0..3) {
                val laneLeft = rLeft + laneIdx * laneW
                listOf(0.28f, 0.72f).forEach { trackFrac ->
                    drawRect(
                        color = Color.Black.copy(alpha = if (atmo.wetReflectionIntensity > 0.35f) 0.16f else 0.10f),
                        topLeft = Offset(laneLeft + laneW * trackFrac - laneW * 0.08f, 0f),
                        size = Size(laneW * 0.16f, size.height)
                    )
                }
            }

            // Sunset Golden Highway Sun-Glint Reflections along center lanes
            if (atmo.sunGlintAlpha > 0.02f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFF8A65).copy(alpha = atmo.sunGlintAlpha),
                            Color(0xFFFFCA28).copy(alpha = atmo.sunGlintAlpha * 0.55f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.85f
                    ),
                    topLeft = Offset(rLeft + rWidth * 0.12f, 0f),
                    size = Size(rWidth * 0.76f, size.height * 0.85f)
                )
            }

            // Atmospheric top horizon glow band
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        atmo.horizonGlowColor.copy(alpha = 0.45f),
                        atmo.horizonGlowColor.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.34f
                ),
                size = Size(size.width, size.height * 0.34f)
            )

            // Scrolling Streetlamp Pools & Wet Asphalt Reflections
            val lampSpacing = size.height * 0.48f
            val lampOffset = (simulation.roadScrollNorm * lampSpacing * 2.0f) % lampSpacing
            var ly = -lampSpacing + lampOffset
            while (ly < size.height + lampSpacing) {
                if (atmo.streetLampAlpha > 0.05f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                atmo.lampPrimaryColor.copy(alpha = 0.25f * atmo.streetLampAlpha),
                                atmo.lampPrimaryColor.copy(alpha = 0.06f * atmo.streetLampAlpha),
                                Color.Transparent
                            ),
                            center = Offset(rLeft + rWidth * 0.08f, ly),
                            radius = rWidth * 0.44f
                        ),
                        radius = rWidth * 0.44f,
                        center = Offset(rLeft + rWidth * 0.08f, ly)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                atmo.lampSecondaryColor.copy(alpha = 0.20f * atmo.streetLampAlpha),
                                Color.Transparent
                            ),
                            center = Offset(rRight - rWidth * 0.08f, ly + lampSpacing * 0.5f),
                            radius = rWidth * 0.40f
                        ),
                        radius = rWidth * 0.40f,
                        center = Offset(rRight - rWidth * 0.08f, ly + lampSpacing * 0.5f)
                    )
                    // Elongated wet-asphalt lamp reflections during Rain
                    if (atmo.wetReflectionIntensity > 0.3f) {
                        drawOval(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    atmo.lampPrimaryColor.copy(alpha = 0.26f * atmo.wetReflectionIntensity),
                                    Color.Transparent
                                ),
                                startY = ly,
                                endY = ly + 170f
                            ),
                            topLeft = Offset(rLeft + rWidth * 0.04f, ly),
                            size = Size(22f, 170f)
                        )
                        drawOval(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    atmo.lampSecondaryColor.copy(alpha = 0.24f * atmo.wetReflectionIntensity),
                                    Color.Transparent
                                ),
                                startY = ly + lampSpacing * 0.5f,
                                endY = ly + lampSpacing * 0.5f + 170f
                            ),
                            topLeft = Offset(rRight - rWidth * 0.07f, ly + lampSpacing * 0.5f),
                            size = Size(22f, 170f)
                        )
                    }
                }
                drawCircle(
                    color = atmo.lampPrimaryColor.copy(alpha = 0.5f + 0.5f * atmo.streetLampAlpha),
                    radius = 6f,
                    center = Offset(rLeft - 10f, ly)
                )
                drawCircle(
                    color = atmo.lampSecondaryColor.copy(alpha = 0.5f + 0.5f * atmo.streetLampAlpha),
                    radius = 5f,
                    center = Offset(rRight + 10f, ly + lampSpacing * 0.5f)
                )
                ly += lampSpacing
            }

            // Rain puddle ripples on asphalt
            if (atmo.rainIntensity > 0.1f) {
                for (rp in simulation.puddleRipples) {
                    val progress = (rp.age / rp.maxAge).coerceIn(0f, 1f)
                    val rx = rLeft + rp.xNorm * rWidth
                    val ry = rp.yNorm * size.height
                    drawCircle(
                        color = Color(0xFFB3E5FC).copy(alpha = (1f - progress) * 0.30f * atmo.rainIntensity),
                        radius = 6f + progress * 24f,
                        center = Offset(rx, ry),
                        style = Stroke(width = 1.6f)
                    )
                }
            }

            // Guardrails with metallic shoulder bevel & scrolling reflector posts
            drawLine(
                color = Color(0xFF283752),
                start = Offset(rLeft, 0f),
                end = Offset(rLeft, size.height),
                strokeWidth = 10f
            )
            drawLine(
                color = Color(0xFF283752),
                start = Offset(rRight, 0f),
                end = Offset(rRight, size.height),
                strokeWidth = 10f
            )
            drawLine(
                color = ElectricCyan.copy(alpha = 0.50f),
                start = Offset(rLeft + 6f, 0f),
                end = Offset(rLeft + 6f, size.height),
                strokeWidth = 2.5f
            )
            drawLine(
                color = NitroCrimson.copy(alpha = 0.50f),
                start = Offset(rRight - 6f, 0f),
                end = Offset(rRight - 6f, size.height),
                strokeWidth = 2.5f
            )

            // 4-Lane Dashed Dividers + Glowing Highway Cat's-Eye Studs
            val dashLength = 54f
            val gapLength = 54f
            val cycle = dashLength + gapLength
            val phaseOffset = simulation.roadScrollNorm * cycle * 3f
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(dashLength, gapLength), -phaseOffset)
            for (laneDivider in 1..3) {
                val x = rLeft + (rWidth * laneDivider / 4f)
                drawLine(
                    color = if (laneDivider == 2) ChampionshipGold.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.38f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = if (laneDivider == 2) 4f else 3f,
                    pathEffect = dashEffect
                )
            }
            val studSpacing = cycle * 2f
            val studOffset = (simulation.roadScrollNorm * cycle * 3f) % studSpacing
            var syStud = -studSpacing + studOffset
            while (syStud < size.height + studSpacing) {
                drawCircle(
                    color = ElectricCyan.copy(alpha = 0.72f),
                    radius = 2.5f,
                    center = Offset(rLeft + 10f, syStud)
                )
                drawCircle(
                    color = NitroCrimson.copy(alpha = 0.72f),
                    radius = 2.5f,
                    center = Offset(rRight - 10f, syStud)
                )
                syStud += studSpacing
            }

            // Passing overhead highway gantry shadows for high-speed depth
            val gantryCycle = size.height * 1.45f
            val gantryY = ((simulation.roadScrollNorm * gantryCycle * 1.5f) % gantryCycle) - size.height * 0.2f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.24f), Color.Transparent),
                    startY = gantryY,
                    endY = gantryY + 78f
                ),
                topLeft = Offset(rLeft, gantryY),
                size = Size(rWidth, 78f)
            )

            // Rubber Tire Skid Marks left on the asphalt during intense drifts
            for (s in simulation.skidMarks) {
                val alpha = (s.life / s.maxLife).coerceIn(0f, 1f) * s.intensity
                val skidColor = if (s.isWet) {
                    Color(0xFF90CAF9).copy(alpha = alpha * 0.30f)
                } else {
                    Color(0xFF06080D).copy(alpha = alpha * 0.62f)
                }
                drawLine(
                    color = skidColor,
                    start = Offset(rLeft + s.x1Norm * rWidth, s.y1Norm * size.height + shakeY),
                    end = Offset(rLeft + s.x2Norm * rWidth, s.y2Norm * size.height + shakeY),
                    strokeWidth = if (s.isWet) 7f else 9f,
                    cap = StrokeCap.Round
                )
            }

            // Pickups
            val laneWidth = rWidth / 4f
            for (p in simulation.pickups) {
                val px = rLeft + p.xNorm * rWidth
                val py = p.yNorm * size.height + shakeY
                when (p.kind) {
                    PickupKind.COIN -> {
                        val spinScale = (0.35f + 0.65f * abs(cos(simulation.animTimeSec * 5f + p.id)))
                        val coinR = laneWidth * 0.16f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ChampionshipGold.copy(alpha = 0.45f), Color.Transparent),
                                center = Offset(px, py),
                                radius = coinR * 1.9f
                            ),
                            radius = coinR * 1.9f,
                            center = Offset(px, py)
                        )
                        drawOval(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFFFF59D), ChampionshipGold, Color(0xFFFF8F00))
                            ),
                            topLeft = Offset(px - coinR * spinScale, py - coinR),
                            size = Size(coinR * 2f * spinScale, coinR * 2f)
                        )
                    }
                    PickupKind.NITRO -> {
                        val r = laneWidth * 0.21f
                        drawCircle(ElectricCyan.copy(alpha = 0.24f), r * 1.6f, Offset(px, py))
                        drawRoundRect(
                            color = ElectricCyan,
                            topLeft = Offset(px - r * 0.6f, py - r),
                            size = Size(r * 1.2f, r * 2f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(px - r * 0.28f, py - r * 0.55f),
                            size = Size(r * 0.56f, r * 1.1f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                    PickupKind.SHIELD -> {
                        val r = laneWidth * 0.22f
                        drawCircle(EmeraldShield.copy(alpha = 0.25f), r * 1.55f, Offset(px, py))
                        drawCircle(EmeraldShield, r, Offset(px, py), style = Stroke(width = 5f))
                        drawCircle(EmeraldShield.copy(alpha = 0.55f), r * 0.52f, Offset(px, py))
                    }
                    PickupKind.MAGNET -> {
                        val r = laneWidth * 0.21f
                        drawCircle(ChampionshipGold.copy(alpha = 0.24f), r * 1.55f, Offset(px, py))
                        drawArc(
                            color = NitroCrimson,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(px - r * 0.8f, py - r * 0.8f),
                            size = Size(r * 1.6f, r * 1.6f),
                            style = Stroke(width = 7f, cap = StrokeCap.Round)
                        )
                        drawCircle(IceWhite, 5f, Offset(px - r * 0.8f, py + 3f))
                        drawCircle(IceWhite, 5f, Offset(px + r * 0.8f, py + 3f))
                    }
                }
            }

            // Traffic Vehicles with dynamic headlights + rain reflections + high-speed motion trails
            for (t in simulation.traffic) {
                val tx = rLeft + t.xNorm * rWidth
                val ty = t.yNorm * size.height + shakeY
                val tw = laneWidth * t.kind.widthFactor
                val th = laneWidth * t.kind.heightFactor
                drawTrafficVehicle(
                    kind = t.kind,
                    primaryColor = t.color,
                    centerX = tx,
                    centerY = ty,
                    width = tw,
                    height = th,
                    headlightIntensity = atmo.headlightIntensity,
                    wetReflectionIntensity = atmo.wetReflectionIntensity,
                    motionBlurIntensity = simulation.motionBlurIntensity
                )
            }

            // Personal Best Ghost Racer Hologram
            val playerW = laneWidth * 0.66f
            val playerH = laneWidth * 1.28f
            val ghostSnap = currentGhostFrame
            val ghostMeta = bestGhost
            if (ghostSnap != null && ghostMeta != null) {
                val deltaKm = ghostSnap.distanceKm - simulation.distanceKm
                val ghostYNorm = simulation.playerYNorm - (deltaKm * 16.0).toFloat()
                if (ghostYNorm in -0.22f..1.22f) {
                    val ghostCar = CarCatalog.byId(ghostMeta.carId)
                    val ghostNeon = NeonCatalog.byId(ghostMeta.neonColorId)
                    drawPlayerSupercar(
                        car = ghostCar,
                        centerX = rLeft + ghostSnap.xNorm * rWidth,
                        centerY = ghostYNorm * size.height + shakeY,
                        carWidth = playerW,
                        carHeight = playerH,
                        tiltDegrees = ghostSnap.tiltDeg,
                        nitroActive = ghostSnap.nitroActive,
                        shieldActive = false,
                        animTimeSec = simulation.animTimeSec,
                        neonColor = ghostNeon.color,
                        isGhost = true
                    )
                }
            }

            // Volumetric Tire Smoke & Rain Water-Spray Clouds behind player wheels
            for (pt in simulation.particles) {
                if (pt.kind != ParticleKind.TIRE_SMOKE && pt.kind != ParticleKind.WATER_SPRAY) continue
                val lifeFrac = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val ageFrac = 1f - lifeFrac
                val cx = rLeft + pt.xNorm * rWidth
                val cy = pt.yNorm * size.height + shakeY
                val puffRadius = pt.radius + ageFrac * pt.growthRate
                val puffAlpha = if (pt.kind == ParticleKind.WATER_SPRAY) {
                    (lifeFrac * 0.42f).coerceIn(0f, 0.55f)
                } else {
                    (lifeFrac * 0.48f).coerceIn(0f, 0.55f)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            pt.color.copy(alpha = puffAlpha),
                            pt.secondaryColor.copy(alpha = puffAlpha * 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = puffRadius.coerceAtLeast(1f)
                    ),
                    radius = puffRadius.coerceAtLeast(1f),
                    center = Offset(cx, cy)
                )
            }

            // Player Supercar with Custom Neon Underglow + Dynamic Headlights + Wet Rain Reflection + Motion Trails + Brake Flare
            val playerX = rLeft + simulation.playerXNorm * rWidth
            val playerY = simulation.playerYNorm * size.height + shakeY
            val driftBrakeFlare = ((abs(simulation.playerTiltDeg) - 5.0f) / 11.0f).coerceIn(0f, 1f)

            drawPlayerSupercar(
                car = carSpec,
                centerX = playerX,
                centerY = playerY,
                carWidth = playerW,
                carHeight = playerH,
                tiltDegrees = simulation.playerTiltDeg,
                nitroActive = simulation.nitroRemainingSec > 0f,
                shieldActive = simulation.shieldRemainingSec > 0f,
                animTimeSec = simulation.animTimeSec,
                invulnerableBlink = simulation.invulnerableSec > 0f,
                neonColor = neonPreset.color,
                headlightIntensity = atmo.headlightIntensity,
                wetReflectionIntensity = atmo.wetReflectionIntensity,
                motionBlurIntensity = simulation.motionBlurIntensity,
                brakeFlare = driftBrakeFlare
            )

            // Nitro Exhaust Flames, Drift-Boost Embers & Impact Burst Particles
            for (pt in simulation.particles) {
                if (pt.kind == ParticleKind.TIRE_SMOKE || pt.kind == ParticleKind.WATER_SPRAY) continue
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                val ageFrac = 1f - alpha
                val cx = rLeft + pt.xNorm * rWidth
                val cy = pt.yNorm * size.height + shakeY
                when (pt.kind) {
                    ParticleKind.NITRO_FLAME -> {
                        val r = (pt.radius + ageFrac * pt.growthRate).coerceAtLeast(2f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    pt.secondaryColor.copy(alpha = alpha * 0.95f),
                                    pt.color.copy(alpha = alpha * 0.78f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = r * 1.45f
                            ),
                            radius = r * 1.45f,
                            center = Offset(cx, cy)
                        )
                    }
                    ParticleKind.NITRO_EMBER -> {
                        val r = (pt.radius * (0.45f + 0.55f * alpha)).coerceAtLeast(1.2f)
                        val tailX = cx - pt.vx * 22f
                        val tailY = cy - pt.vy * 22f
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(pt.secondaryColor.copy(alpha = 0f), pt.color.copy(alpha = alpha)),
                                start = Offset(tailX, tailY),
                                end = Offset(cx, cy)
                            ),
                            start = Offset(tailX, tailY),
                            end = Offset(cx, cy),
                            strokeWidth = r * 1.3f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = r * 0.7f,
                            center = Offset(cx, cy)
                        )
                    }
                    else -> {
                        val r = pt.radius * (0.5f + 0.5f * alpha)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = alpha * 0.7f), pt.color.copy(alpha = alpha), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = (r * 1.5f).coerceAtLeast(1f)
                            ),
                            radius = (r * 1.5f).coerceAtLeast(1f),
                            center = Offset(cx, cy)
                        )
                    }
                }
            }

            // Diagonal falling raindrop streaks in foreground
            if (atmo.rainIntensity > 0.05f) {
                val rainColor = Color(0xFFB3E5FC).copy(alpha = 0.34f * atmo.rainIntensity)
                for (r in simulation.rainStreaks) {
                    val sx = r.xNorm * size.width
                    val sy = r.yNorm * size.height
                    val len = 34f * r.lengthFactor
                    drawLine(
                        color = rainColor,
                        start = Offset(sx, sy),
                        end = Offset(sx - 6f * r.lengthFactor, sy + len),
                        strokeWidth = 1.8f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // High-speed Peripheral Motion Blur Streaks + Radial Tunnel Vignette
            val blur = simulation.motionBlurIntensity
            if (blur > 0.16f) {
                val streakCount = 14
                val streakColor = if (simulation.nitroRemainingSec > 0f) neonPreset.color else Color(0xFFCCE7FF)
                for (i in 0 until streakCount) {
                    val onLeft = i % 2 == 0
                    val laneBand = (i / 2) / 7f
                    val xPos = if (onLeft) {
                        rLeft * 0.25f + laneBand * (rWidth * 0.18f)
                    } else {
                        size.width - (rLeft * 0.25f + laneBand * (rWidth * 0.18f))
                    }
                    val speedPx = 1800f + blur * 2100f
                    val streakLen = 85f + blur * 185f
                    val yStart = ((simulation.animTimeSec * speedPx + i * 195f) % (size.height + streakLen * 2f)) - streakLen
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                streakColor.copy(alpha = 0.36f * blur),
                                Color.Transparent
                            ),
                            startY = yStart,
                            endY = yStart + streakLen
                        ),
                        start = Offset(xPos, yStart),
                        end = Offset(xPos, yStart + streakLen),
                        strokeWidth = 2.2f + blur * 2.2f,
                        cap = StrokeCap.Round
                    )
                }
                // Subtle high-speed tunnel vignette along edges
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            CarbonMidnight.copy(alpha = 0.38f * blur)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                        radius = size.maxDimension * 0.68f
                    ),
                    size = size
                )
            }
        }

        // Floating near-miss / bonus banners
        for (banner in simulation.floatingBanners) {
            val bx = (roadLeftPx + banner.xNorm * roadWidthPx).roundToInt()
            val by = (banner.yNorm * canvasHeightPx).roundToInt()
            Text(
                text = banner.text,
                style = MaterialTheme.typography.labelLarge,
                color = banner.color.copy(alpha = (banner.life / 0.85f).coerceIn(0f, 1f)),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.offset {
                    IntOffset(
                        (bx - 90).coerceIn(16, (canvasWidthPx - 200).toInt()),
                        by.coerceIn(120, (canvasHeightPx - 140).toInt())
                    )
                }
            )
        }

        RaceActiveHud(
            hudLayout = hudLayout,
            score = simulation.score,
            speedKmh = simulation.speedKmh,
            distanceKm = simulation.distanceKm,
            comboMultiplier = simulation.comboMultiplier,
            coinsCollected = simulation.coinsCollected,
            nitroCharge = simulation.nitroCharge,
            nitroRemainingSec = simulation.nitroRemainingSec,
            shieldRemainingSec = simulation.shieldRemainingSec,
            magnetRemainingSec = simulation.magnetRemainingSec,
            activeWeather = currentAtmo.activeMode,
            synthTrack = synthTrack,
            musicEnabled = musicEnabled,
            showBottomControls = currentPhase == RacePhase.RUNNING,
            ghostDeltaKm = ghostDeltaKm,
            strings = strings,
            onCycleOrEnableMusic = {
                soundEngine.playClick()
                if (musicEnabled) {
                    val nextIdx = (synthTrack.index + 1) % SynthTrack.entries.size
                    onSelectTrack(SynthTrack.byIndex(nextIdx))
                } else {
                    onToggleMusic(true)
                }
            },
            onPause = {
                if (simulation.phase == RacePhase.RUNNING) {
                    soundEngine.playClick()
                    simulation.phase = RacePhase.PAUSED
                    currentPhase = RacePhase.PAUSED
                }
            },
            onActivateNitro = {
                if (simulation.tryActivateNitro()) {
                    soundEngine.playNitro()
                }
            }
        )

        AnimatedVisibility(
            visible = simulation.animTimeSec < 3.4f && currentPhase == RacePhase.RUNNING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 136.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = CarbonMidnight.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
            ) {
                Text(
                    text = strings.steeringHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = IceWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
            }
        }

        if (currentPhase == RacePhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonMidnight.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 380.dp)
                        .padding(24.dp),
                    shape = MaterialTheme.shapes.large,
                    color = PitSlate,
                    border = BorderStroke(1.dp, PitCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.paused,
                            style = MaterialTheme.typography.headlineMedium,
                            color = IceWhite
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${strings.musicTrackLabel}: ${synthTrack.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SynthTrack.entries.forEach { track ->
                                val active = track == synthTrack && musicEnabled
                                Surface(
                                    onClick = {
                                        soundEngine.playClick()
                                        if (!musicEnabled) onToggleMusic(true)
                                        onSelectTrack(track)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pause_track_${track.index}"),
                                    shape = MaterialTheme.shapes.small,
                                    color = if (active) ElectricCyan.copy(alpha = 0.22f) else AsphaltDeep,
                                    border = BorderStroke(1.dp, if (active) ElectricCyan else PitCardBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = track.title.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) IceWhite else SteelGray,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                soundEngine.playClick()
                                onToggleMusic(!musicEnabled)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            border = BorderStroke(1.dp, if (musicEnabled) ElectricCyan else PitCardBorder)
                        ) {
                            Icon(
                                imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                                contentDescription = null,
                                tint = if (musicEnabled) ElectricCyan else SteelGray
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (musicEnabled) "${strings.musicLabel}: ON" else "${strings.musicLabel}: OFF",
                                color = if (musicEnabled) ElectricCyan else SteelGray,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.hudLayoutLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampionshipGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HudLayoutStyle.entries.forEach { style ->
                                val active = style == hudLayout
                                Surface(
                                    onClick = {
                                        soundEngine.playClick()
                                        onHudLayoutChange(style)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("pause_hud_${style.id}"),
                                    shape = MaterialTheme.shapes.small,
                                    color = if (active) ChampionshipGold.copy(alpha = 0.22f) else AsphaltDeep,
                                    border = BorderStroke(1.dp, if (active) ChampionshipGold else PitCardBorder)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = AppStrings.hudLayoutLabel(strings, style),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) IceWhite else SteelGray,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.ghostModeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = IceWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = ghostEnabled,
                                onCheckedChange = onToggleGhost,
                                modifier = Modifier.testTag("pause_ghost_toggle")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                soundEngine.playClick()
                                simulation.phase = RacePhase.RUNNING
                                currentPhase = RacePhase.RUNNING
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("resume_race_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = CarbonMidnight)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.resume, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                soundEngine.playClick()
                                onExitToLobby()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("quit_race_button"),
                            border = BorderStroke(1.dp, PitCardBorder)
                        ) {
                            Text(strings.quitRun, color = SteelGray, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        if (currentPhase == RacePhase.CRASH_OFFER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonMidnight.copy(alpha = 0.84f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 400.dp)
                        .padding(24.dp),
                    shape = MaterialTheme.shapes.large,
                    color = PitSlate,
                    border = BorderStroke(1.5.dp, NitroCrimson)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = NitroCrimson,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.crashTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = NitroCrimson
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = strings.reviveSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelGray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${reviveCountdown}s",
                            style = MaterialTheme.typography.displayMedium,
                            color = ChampionshipGold
                        )
                        if (adStatusHint != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = adStatusHint!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampionshipGold
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                soundEngine.playClick()
                                adMobManager.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        simulation.applyRevive()
                                        currentPhase = RacePhase.RUNNING
                                    },
                                    onDismissedWithoutReward = {
                                        simulation.phase = RacePhase.FINISHED
                                        currentPhase = RacePhase.FINISHED
                                        finalizeRunIfNeeded()
                                    },
                                    onNotReady = {
                                        adStatusHint = strings.adLoading
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("revive_ad_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldShield,
                                contentColor = CarbonMidnight
                            )
                        ) {
                            Icon(Icons.Rounded.PlayCircle, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isRewardedReady) strings.reviveWithAd else strings.adLoading,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                soundEngine.playClick()
                                simulation.phase = RacePhase.FINISHED
                                currentPhase = RacePhase.FINISHED
                                finalizeRunIfNeeded()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skip_revive_button"),
                            border = BorderStroke(1.dp, PitCardBorder)
                        ) {
                            Text(strings.skipRevive, color = SteelGray)
                        }
                    }
                }
            }
        }

        if (currentPhase == RacePhase.FINISHED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CarbonMidnight.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .padding(horizontal = 20.dp),
                        shape = MaterialTheme.shapes.large,
                        color = PitSlate,
                        border = BorderStroke(1.dp, PitCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isNewHighScore) {
                                Surface(
                                    shape = CircleShape,
                                    color = ChampionshipGold
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, null, tint = CarbonMidnight, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.newRecord,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CarbonMidnight,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            if (ghostSavedBanner) {
                                Surface(
                                    shape = CircleShape,
                                    color = ElectricCyan.copy(alpha = 0.20f),
                                    border = BorderStroke(1.dp, ElectricCyan)
                                ) {
                                    Text(
                                        text = strings.newGhostSaved,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Text(
                                text = strings.runSummary,
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                            Text(
                                text = "%,d".format(simulation.score),
                                style = MaterialTheme.typography.displayLarge,
                                color = IceWhite
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryStatTile(
                                    label = strings.coinsEarned,
                                    value = "+$totalCoinsDisplay",
                                    accent = ChampionshipGold,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatTile(
                                    label = strings.nearMisses,
                                    value = "${simulation.nearMisses}",
                                    accent = ElectricCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatTile(
                                    label = strings.maxCombo,
                                    value = "x${simulation.maxCombo}",
                                    accent = NitroCrimson,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            if (simulation.coinsCollected > 0L) {
                                if (!doubleCoinsClaimed) {
                                    Button(
                                        onClick = {
                                            soundEngine.playClick()
                                            adMobManager.showRewardedAd(
                                                activity = activity,
                                                onRewardEarned = {
                                                    doubleCoinsClaimed = true
                                                    totalCoinsDisplay = simulation.coinsCollected * 2L
                                                    viewModel.grantAdCoins(simulation.coinsCollected)
                                                    soundEngine.playPowerup()
                                                },
                                                onNotReady = {
                                                    adStatusHint = strings.adLoading
                                                }
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("double_coins_ad_button"),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ChampionshipGold,
                                            contentColor = CarbonMidnight
                                        )
                                    ) {
                                        Icon(Icons.Rounded.PlayCircle, null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isRewardedReady) strings.doubleCoinsAd else strings.adLoading,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                } else {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = EmeraldShield.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, EmeraldShield),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.doubledBadge,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmeraldShield,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        soundEngine.playClick()
                                        adMobManager.showInterstitialEverySecondRun(activity) {
                                            onExitToLobby()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("summary_lobby_button"),
                                    border = BorderStroke(1.dp, PitCardBorder)
                                ) {
                                    Text(strings.backToLobby, color = SteelGray, maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        soundEngine.playClick()
                                        adMobManager.showInterstitialEverySecondRun(activity) {
                                            runKey++
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("summary_race_again_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = CarbonMidnight
                                    )
                                ) {
                                    Icon(Icons.Rounded.Replay, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.raceAgain, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }

                    AdMobBanner()
                }
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = AsphaltDeep,
        border = BorderStroke(1.dp, PitCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = SteelGray,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
