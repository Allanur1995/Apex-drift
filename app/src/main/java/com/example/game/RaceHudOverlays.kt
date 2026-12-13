package com.example.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppStrings
import com.example.model.HudLayoutStyle
import com.example.model.LocalizedStrings
import com.example.model.SynthTrack
import com.example.model.WeatherMode
import com.example.ui.theme.CarbonMidnight
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.IceWhite
import com.example.ui.theme.NitroCrimson
import com.example.ui.theme.PitCardBorder
import com.example.ui.theme.PitSlate
import com.example.ui.theme.SteelGray
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RaceActiveHud(
    hudLayout: HudLayoutStyle,
    score: Long,
    speedKmh: Float,
    distanceKm: Double,
    comboMultiplier: Int,
    coinsCollected: Long,
    nitroCharge: Float,
    nitroRemainingSec: Float,
    shieldRemainingSec: Float,
    magnetRemainingSec: Float,
    activeWeather: WeatherMode,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    showBottomControls: Boolean,
    ghostDeltaKm: Double? = null,
    strings: LocalizedStrings,
    onCycleOrEnableMusic: () -> Unit,
    onPause: () -> Unit,
    onActivateNitro: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        when (hudLayout) {
            HudLayoutStyle.MINIMALIST -> {
                MinimalistTopHud(
                    score = score,
                    speedKmh = speedKmh,
                    comboMultiplier = comboMultiplier,
                    coinsCollected = coinsCollected,
                    synthTrack = synthTrack,
                    musicEnabled = musicEnabled,
                    onCycleOrEnableMusic = onCycleOrEnableMusic,
                    onPause = onPause
                )
            }
            HudLayoutStyle.DIGITAL_GAUGE -> {
                DigitalGaugeTopHud(
                    score = score,
                    speedKmh = speedKmh,
                    distanceKm = distanceKm,
                    comboMultiplier = comboMultiplier,
                    coinsCollected = coinsCollected,
                    activeWeather = activeWeather,
                    synthTrack = synthTrack,
                    musicEnabled = musicEnabled,
                    strings = strings,
                    onCycleOrEnableMusic = onCycleOrEnableMusic,
                    onPause = onPause
                )
            }
            HudLayoutStyle.CLASSIC_ANALOG -> {
                AnalogClusterTopHud(
                    score = score,
                    distanceKm = distanceKm,
                    comboMultiplier = comboMultiplier,
                    coinsCollected = coinsCollected,
                    activeWeather = activeWeather,
                    synthTrack = synthTrack,
                    musicEnabled = musicEnabled,
                    strings = strings,
                    onCycleOrEnableMusic = onCycleOrEnableMusic,
                    onPause = onPause
                )
            }
        }

        ActivePowerupPills(
            shieldRemainingSec = shieldRemainingSec,
            magnetRemainingSec = magnetRemainingSec,
            strings = strings,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 74.dp, end = 16.dp)
        )

        if (ghostDeltaKm != null && showBottomControls) {
            val isPlayerAhead = ghostDeltaKm <= 0.0
            val absMeters = kotlin.math.abs(ghostDeltaKm * 1000.0).toInt()
            val gapColor = if (isPlayerAhead) EmeraldShield else ElectricCyan
            val gapLabel = if (isPlayerAhead) "GHOST -${absMeters}m" else "GHOST +${absMeters}m"
            Surface(
                shape = CircleShape,
                color = CarbonMidnight.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, gapColor.copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp)
            ) {
                Text(
                    text = gapLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = gapColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (showBottomControls) {
            when (hudLayout) {
                HudLayoutStyle.MINIMALIST -> MinimalistBottomHud(
                    nitroCharge = nitroCharge,
                    nitroRemainingSec = nitroRemainingSec,
                    onActivateNitro = onActivateNitro,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                )
                HudLayoutStyle.DIGITAL_GAUGE -> DigitalGaugeBottomHud(
                    nitroCharge = nitroCharge,
                    nitroRemainingSec = nitroRemainingSec,
                    strings = strings,
                    onActivateNitro = onActivateNitro,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                )
                HudLayoutStyle.CLASSIC_ANALOG -> AnalogClusterBottomHud(
                    speedKmh = speedKmh,
                    distanceKm = distanceKm,
                    nitroCharge = nitroCharge,
                    nitroRemainingSec = nitroRemainingSec,
                    strings = strings,
                    onActivateNitro = onActivateNitro,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun MinimalistTopHud(
    score: Long,
    speedKmh: Float,
    comboMultiplier: Int,
    coinsCollected: Long,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    onCycleOrEnableMusic: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = CarbonMidnight.copy(alpha = 0.56f),
            border = BorderStroke(1.dp, IceWhite.copy(alpha = 0.16f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "%,d".format(score),
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceWhite,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "${speedKmh.toInt()} km/h",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                if (comboMultiplier > 1) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "x$comboMultiplier",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampionshipGold
                    )
                }
            }
        }

        HudTopRightControls(
            coinsCollected = coinsCollected,
            synthTrack = synthTrack,
            musicEnabled = musicEnabled,
            onCycleOrEnableMusic = onCycleOrEnableMusic,
            onPause = onPause
        )
    }
}

@Composable
private fun DigitalGaugeTopHud(
    score: Long,
    speedKmh: Float,
    distanceKm: Double,
    comboMultiplier: Int,
    coinsCollected: Long,
    activeWeather: WeatherMode,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    strings: LocalizedStrings,
    onCycleOrEnableMusic: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PitSlate.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                WeatherHeaderRow(activeWeather = activeWeather, strings = strings)
                Text(
                    text = "%,d".format(score),
                    style = MaterialTheme.typography.headlineLarge,
                    color = IceWhite
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${speedKmh.toInt()} KM/H",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format(Locale.US, "%.2f km", distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelGray
                    )
                    if (comboMultiplier > 1) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = ChampionshipGold) {
                            Text(
                                text = "x$comboMultiplier",
                                style = MaterialTheme.typography.labelLarge,
                                color = CarbonMidnight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                val rpmRatio = (speedKmh / 360f).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { rpmRatio },
                    modifier = Modifier
                        .width(136.dp)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = if (rpmRatio > 0.78f) NitroCrimson else ElectricCyan,
                    trackColor = CarbonMidnight
                )
            }
        }

        HudTopRightControls(
            coinsCollected = coinsCollected,
            synthTrack = synthTrack,
            musicEnabled = musicEnabled,
            onCycleOrEnableMusic = onCycleOrEnableMusic,
            onPause = onPause
        )
    }
}

@Composable
private fun AnalogClusterTopHud(
    score: Long,
    distanceKm: Double,
    comboMultiplier: Int,
    coinsCollected: Long,
    activeWeather: WeatherMode,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    strings: LocalizedStrings,
    onCycleOrEnableMusic: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PitSlate.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                WeatherHeaderRow(activeWeather = activeWeather, strings = strings)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "%,d".format(score),
                        style = MaterialTheme.typography.headlineLarge,
                        color = IceWhite
                    )
                    if (comboMultiplier > 1) {
                        Spacer(Modifier.width(8.dp))
                        Surface(shape = CircleShape, color = ChampionshipGold) {
                            Text(
                                text = "x$comboMultiplier",
                                style = MaterialTheme.typography.labelLarge,
                                color = CarbonMidnight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Text(
                    text = String.format(Locale.US, "%.2f km", distanceKm),
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampionshipGold
                )
            }
        }

        HudTopRightControls(
            coinsCollected = coinsCollected,
            synthTrack = synthTrack,
            musicEnabled = musicEnabled,
            onCycleOrEnableMusic = onCycleOrEnableMusic,
            onPause = onPause
        )
    }
}

@Composable
private fun WeatherHeaderRow(
    activeWeather: WeatherMode,
    strings: LocalizedStrings
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = strings.score,
            style = MaterialTheme.typography.labelSmall,
            color = SteelGray
        )
        Spacer(Modifier.width(8.dp))
        val wIcon = when (activeWeather) {
            WeatherMode.SUNSET -> Icons.Rounded.WbTwilight
            WeatherMode.RAIN -> Icons.Rounded.WaterDrop
            else -> Icons.Rounded.Nightlight
        }
        val wColor = when (activeWeather) {
            WeatherMode.SUNSET -> ChampionshipGold
            WeatherMode.RAIN -> ElectricCyan
            else -> SteelGray
        }
        Icon(wIcon, null, tint = wColor, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = AppStrings.weatherLabel(strings, activeWeather),
            style = MaterialTheme.typography.labelSmall,
            color = wColor
        )
    }
}

@Composable
private fun HudTopRightControls(
    coinsCollected: Long,
    synthTrack: SynthTrack,
    musicEnabled: Boolean,
    onCycleOrEnableMusic: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = PitSlate.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = null,
                    tint = ChampionshipGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "$coinsCollected",
                    style = MaterialTheme.typography.labelLarge,
                    color = IceWhite
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = PitSlate.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, if (musicEnabled) ElectricCyan.copy(alpha = 0.55f) else PitCardBorder)
        ) {
            IconButton(
                onClick = onCycleOrEnableMusic,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("race_music_button")
            ) {
                Icon(
                    imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                    contentDescription = synthTrack.title,
                    tint = if (musicEnabled) ElectricCyan else SteelGray
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = PitSlate.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, PitCardBorder)
        ) {
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("race_pause_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.cd_pause),
                    tint = IceWhite
                )
            }
        }
    }
}

@Composable
private fun ActivePowerupPills(
    shieldRemainingSec: Float,
    magnetRemainingSec: Float,
    strings: LocalizedStrings,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.End
    ) {
        if (shieldRemainingSec > 0f) {
            Surface(
                shape = CircleShape,
                color = EmeraldShield.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, EmeraldShield)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = EmeraldShield, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${strings.shieldActive} ${shieldRemainingSec.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldShield
                    )
                }
            }
        }
        if (magnetRemainingSec > 0f) {
            Surface(
                shape = CircleShape,
                color = ChampionshipGold.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, ChampionshipGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.WifiTethering, null, tint = ChampionshipGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${strings.magnetActive} ${magnetRemainingSec.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampionshipGold
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalistBottomHud(
    nitroCharge: Float,
    nitroRemainingSec: Float,
    onActivateNitro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (nitroRemainingSec > 0f) {
        (nitroRemainingSec / 4.2f).coerceIn(0f, 1f)
    } else {
        nitroCharge
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .width(120.dp)
                .height(6.dp)
                .clip(CircleShape),
            color = if (nitroRemainingSec > 0f) NitroCrimson else ElectricCyan,
            trackColor = CarbonMidnight.copy(alpha = 0.6f)
        )
        Spacer(Modifier.width(10.dp))
        NitroActionButton(
            nitroCharge = nitroCharge,
            nitroRemainingSec = nitroRemainingSec,
            onActivateNitro = onActivateNitro
        )
    }
}

@Composable
private fun DigitalGaugeBottomHud(
    nitroCharge: Float,
    nitroRemainingSec: Float,
    strings: LocalizedStrings,
    onActivateNitro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (nitroRemainingSec > 0f) {
        (nitroRemainingSec / 4.2f).coerceIn(0f, 1f)
    } else {
        nitroCharge
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = PitSlate.copy(alpha = 0.82f),
            border = BorderStroke(1.dp, PitCardBorder),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = if (nitroRemainingSec > 0f) strings.nitroActive else strings.nitroReady,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (nitroRemainingSec > 0f || nitroCharge >= 0.35f) ElectricCyan else SteelGray
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = if (nitroRemainingSec > 0f) NitroCrimson else ElectricCyan,
                    trackColor = CarbonMidnight
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        NitroActionButton(
            nitroCharge = nitroCharge,
            nitroRemainingSec = nitroRemainingSec,
            onActivateNitro = onActivateNitro
        )
    }
}

@Composable
private fun AnalogClusterBottomHud(
    speedKmh: Float,
    distanceKm: Double,
    nitroCharge: Float,
    nitroRemainingSec: Float,
    strings: LocalizedStrings,
    onActivateNitro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nitroProgress = if (nitroRemainingSec > 0f) {
        (nitroRemainingSec / 4.2f).coerceIn(0f, 1f)
    } else {
        nitroCharge
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Classic Analog Speedometer Dial
        Surface(
            shape = CircleShape,
            color = CarbonMidnight.copy(alpha = 0.86f),
            border = BorderStroke(2.dp, PitCardBorder),
            modifier = Modifier.size(116.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f
                    val startAngleDeg = 145f
                    val sweepDeg = 250f

                    // Track arc
                    drawArc(
                        color = PitSlate,
                        startAngle = startAngleDeg,
                        sweepAngle = sweepDeg,
                        useCenter = false,
                        topLeft = Offset(center.x - radius + 4f, center.y - radius + 4f),
                        size = Size((radius - 4f) * 2f, (radius - 4f) * 2f),
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )

                    // Redline danger zone (top 25%)
                    drawArc(
                        color = NitroCrimson.copy(alpha = 0.85f),
                        startAngle = startAngleDeg + sweepDeg * 0.75f,
                        sweepAngle = sweepDeg * 0.25f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius + 4f, center.y - radius + 4f),
                        size = Size((radius - 4f) * 2f, (radius - 4f) * 2f),
                        style = Stroke(width = 8f, cap = StrokeCap.Round)
                    )

                    // Tick marks
                    for (i in 0..8) {
                        val frac = i / 8f
                        val angleRad = (startAngleDeg + frac * sweepDeg) * (PI / 180.0)
                        val innerR = radius - 17f
                        val outerR = radius - 6f
                        val tickColor = if (i >= 6) NitroCrimson else ChampionshipGold
                        drawLine(
                            color = tickColor,
                            start = Offset(
                                center.x + (cos(angleRad) * innerR).toFloat(),
                                center.y + (sin(angleRad) * innerR).toFloat()
                            ),
                            end = Offset(
                                center.x + (cos(angleRad) * outerR).toFloat(),
                                center.y + (sin(angleRad) * outerR).toFloat()
                            ),
                            strokeWidth = if (i % 2 == 0) 3.5f else 2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Needle
                    val speedNorm = (speedKmh / 400f).coerceIn(0f, 1f)
                    val needleRad = (startAngleDeg + speedNorm * sweepDeg) * (PI / 180.0)
                    val needleLen = radius - 14f
                    drawLine(
                        color = if (nitroRemainingSec > 0f) ElectricCyan else NitroCrimson,
                        start = center,
                        end = Offset(
                            center.x + (cos(needleRad) * needleLen).toFloat(),
                            center.y + (sin(needleRad) * needleLen).toFloat()
                        ),
                        strokeWidth = 4.5f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = ChampionshipGold, radius = 7f, center = center)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 46.dp)
                ) {
                    Text(
                        text = "${speedKmh.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        color = IceWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f km", distanceKm),
                        style = MaterialTheme.typography.labelSmall,
                        color = SteelGray,
                        fontSize = 9.sp
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = PitSlate.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, PitCardBorder),
                modifier = Modifier.width(126.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        text = if (nitroRemainingSec > 0f) strings.nitroActive else strings.nitroReady,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nitroRemainingSec > 0f || nitroCharge >= 0.35f) ChampionshipGold else SteelGray,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { nitroProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = if (nitroRemainingSec > 0f) NitroCrimson else ChampionshipGold,
                        trackColor = CarbonMidnight
                    )
                }
            }

            NitroActionButton(
                nitroCharge = nitroCharge,
                nitroRemainingSec = nitroRemainingSec,
                onActivateNitro = onActivateNitro
            )
        }
    }
}

@Composable
private fun NitroActionButton(
    nitroCharge: Float,
    nitroRemainingSec: Float,
    onActivateNitro: () -> Unit
) {
    val nitroAvailable = nitroCharge >= 0.35f && nitroRemainingSec <= 0f
    Button(
        onClick = onActivateNitro,
        enabled = nitroAvailable,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = ElectricCyan,
            contentColor = CarbonMidnight,
            disabledContainerColor = PitSlate.copy(alpha = 0.7f),
            disabledContentColor = SteelGray
        ),
        modifier = Modifier
            .size(64.dp)
            .testTag("race_nitro_button"),
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = stringResource(R.string.cd_nitro),
            modifier = Modifier.size(30.dp)
        )
    }
}
