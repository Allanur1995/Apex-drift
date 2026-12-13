package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.model.CarSpec
import kotlin.math.sin

fun DrawScope.drawPlayerSupercar(
    car: CarSpec,
    centerX: Float,
    centerY: Float,
    carWidth: Float,
    carHeight: Float,
    tiltDegrees: Float,
    nitroActive: Boolean,
    shieldActive: Boolean,
    animTimeSec: Float,
    invulnerableBlink: Boolean = false,
    neonColor: Color = car.accentGlow,
    headlightIntensity: Float = 1.0f,
    wetReflectionIntensity: Float = 0.25f,
    motionBlurIntensity: Float = 0f,
    brakeFlare: Float = 0f,
    isGhost: Boolean = false
) {
    if (!isGhost && invulnerableBlink && ((animTimeSec * 14f).toInt() % 2 == 0)) {
        return
    }

    // High-speed motion-blur afterimage trails behind player car during intense drifts / nitro
    if (!isGhost && motionBlurIntensity > 0.20f) {
        val trailSteps = 3
        for (i in 1..trailSteps) {
            val frac = i.toFloat() / trailSteps
            val trailY = centerY + i * (carHeight * (0.11f + 0.14f * motionBlurIntensity))
            val trailAlpha = (0.18f * motionBlurIntensity * (1f - frac * 0.65f)).coerceIn(0f, 0.28f)
            rotate(degrees = tiltDegrees * (1f - frac * 0.25f), pivot = Offset(centerX, trailY)) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (nitroActive) neonColor else car.bodyPrimary).copy(alpha = trailAlpha),
                            Color.Transparent
                        ),
                        startY = trailY - carHeight * 0.48f,
                        endY = trailY + carHeight * 0.50f
                    ),
                    topLeft = Offset(centerX - carWidth * 0.46f, trailY - carHeight * 0.48f),
                    size = Size(carWidth * 0.92f, carHeight * 0.96f),
                    cornerRadius = CornerRadius(carWidth * 0.32f, carWidth * 0.32f)
                )
            }
        }
    }

    rotate(degrees = tiltDegrees, pivot = Offset(centerX, centerY)) {
        val left = centerX - carWidth * 0.5f
        val top = centerY - carHeight * 0.5f

        if (isGhost) {
            drawGhostSupercarInternal(
                centerX = centerX,
                centerY = centerY,
                left = left,
                top = top,
                carWidth = carWidth,
                carHeight = carHeight,
                animTimeSec = animTimeSec,
                ghostColor = neonColor,
                nitroActive = nitroActive
            )
            return@rotate
        }

        // Wet asphalt mirror reflections (taillight streaks + neon reflection)
        if (wetReflectionIntensity > 0.05f) {
            val reflHeight = carHeight * (0.48f + 0.58f * wetReflectionIntensity)
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        neonColor.copy(alpha = 0.44f * wetReflectionIntensity),
                        neonColor.copy(alpha = 0.14f * wetReflectionIntensity),
                        Color.Transparent
                    ),
                    startY = top + carHeight * 0.55f,
                    endY = top + carHeight + reflHeight * 0.80f
                ),
                topLeft = Offset(left - carWidth * 0.28f, top + carHeight * 0.55f),
                size = Size(carWidth * 1.56f, reflHeight * 0.92f)
            )
            listOf(centerX - carWidth * 0.27f, centerX + carWidth * 0.27f).forEach { rx ->
                drawOval(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFF1744).copy(alpha = 0.52f * wetReflectionIntensity),
                            Color(0xFFFF1744).copy(alpha = 0.15f * wetReflectionIntensity),
                            Color.Transparent
                        ),
                        startY = top + carHeight,
                        endY = top + carHeight + reflHeight
                    ),
                    topLeft = Offset(rx - carWidth * 0.12f, top + carHeight - 2f),
                    size = Size(carWidth * 0.24f, reflHeight)
                )
            }
        }

        // Volumetric dual headlight beams (outer scatter cone + bright inner core)
        if (headlightIntensity > 0.08f) {
            val beamLength = (if (nitroActive) carHeight * 3.25f else carHeight * 2.55f) * (0.65f + 0.35f * headlightIntensity)
            val leftOuterBeam = Path().apply {
                moveTo(centerX - carWidth * 0.38f, top + carHeight * 0.04f)
                lineTo(centerX - carWidth * 1.15f, top - beamLength)
                lineTo(centerX + carWidth * 0.04f, top - beamLength)
                lineTo(centerX - carWidth * 0.14f, top + carHeight * 0.04f)
                close()
            }
            val rightOuterBeam = Path().apply {
                moveTo(centerX + carWidth * 0.14f, top + carHeight * 0.04f)
                lineTo(centerX - carWidth * 0.04f, top - beamLength)
                lineTo(centerX + carWidth * 1.15f, top - beamLength)
                lineTo(centerX + carWidth * 0.38f, top + carHeight * 0.04f)
                close()
            }
            val outerBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    car.headlightTint.copy(alpha = 0.11f * headlightIntensity),
                    car.headlightTint.copy(alpha = 0.40f * headlightIntensity)
                ),
                startY = top - beamLength,
                endY = top + carHeight * 0.04f
            )
            drawPath(leftOuterBeam, outerBrush)
            drawPath(rightOuterBeam, outerBrush)

            val coreLength = beamLength * 0.74f
            val coreBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.22f * headlightIntensity),
                    Color.White.copy(alpha = 0.48f * headlightIntensity)
                ),
                startY = top - coreLength,
                endY = top + carHeight * 0.04f
            )
            listOf(centerX - carWidth * 0.26f, centerX + carWidth * 0.26f).forEach { hx ->
                val corePath = Path().apply {
                    moveTo(hx - carWidth * 0.06f, top + carHeight * 0.03f)
                    lineTo(hx - carWidth * 0.26f, top - coreLength)
                    lineTo(hx + carWidth * 0.26f, top - coreLength)
                    lineTo(hx + carWidth * 0.06f, top + carHeight * 0.03f)
                    close()
                }
                drawPath(corePath, coreBrush)
            }
        }

        // Custom Neon Underglow Kit + crisp ground contact shadow
        val neonPulse = 0.85f + 0.15f * sin(animTimeSec * 4.5f)
        val neonAlpha = (if (nitroActive) 0.80f else 0.54f) * neonPulse
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    neonColor.copy(alpha = neonAlpha),
                    neonColor.copy(alpha = neonAlpha * 0.42f),
                    Color.Black.copy(alpha = 0.70f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY + carHeight * 0.02f),
                radius = carHeight * 0.78f
            ),
            topLeft = Offset(left - carWidth * 0.36f, top - carHeight * 0.11f),
            size = Size(carWidth * 1.72f, carHeight * 1.26f)
        )
        // Tight chassis occlusion shadow
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.62f),
            topLeft = Offset(left - carWidth * 0.04f, top + carHeight * 0.03f),
            size = Size(carWidth * 1.08f, carHeight * 0.98f),
            cornerRadius = CornerRadius(carWidth * 0.36f, carWidth * 0.36f)
        )

        // Realistic low-profile wheels with front steering angle & brake caliper hints
        val wheelW = carWidth * 0.16f
        val wheelH = carHeight * 0.20f
        val frontSteerAngle = (tiltDegrees * 0.55f).coerceIn(-10f, 10f)
        val wheelPositions = listOf(
            Triple(left - wheelW * 0.24f, top + carHeight * 0.14f, frontSteerAngle),
            Triple(left + carWidth - wheelW * 0.76f, top + carHeight * 0.14f, frontSteerAngle),
            Triple(left - wheelW * 0.24f, top + carHeight * 0.67f, 0f),
            Triple(left + carWidth - wheelW * 0.76f, top + carHeight * 0.67f, 0f)
        )
        wheelPositions.forEach { (wx, wy, steerDeg) ->
            val wCenter = Offset(wx + wheelW * 0.5f, wy + wheelH * 0.5f)
            rotate(degrees = steerDeg, pivot = wCenter) {
                drawRoundRect(
                    color = Color(0xFF0A0D12),
                    topLeft = Offset(wx, wy),
                    size = Size(wheelW, wheelH),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                // Tire shoulder highlight
                drawRoundRect(
                    color = Color(0xFF2B3442),
                    topLeft = Offset(wx + wheelW * 0.15f, wy + wheelH * 0.12f),
                    size = Size(wheelW * 0.70f, wheelH * 0.76f),
                    cornerRadius = CornerRadius(3f, 3f),
                    style = Stroke(width = 1.2f)
                )
                // Glowing brake caliper accent inside arch + metallic spoke glint
                drawRoundRect(
                    color = Color(0xFFFF2A54).copy(alpha = 0.85f),
                    topLeft = Offset(wx + wheelW * 0.35f, wy + wheelH * 0.34f),
                    size = Size(wheelW * 0.30f, wheelH * 0.32f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawLine(
                    color = Color(0xFFB0BEC5).copy(alpha = 0.55f),
                    start = Offset(wx + wheelW * 0.22f, wy + wheelH * 0.50f),
                    end = Offset(wx + wheelW * 0.78f, wy + wheelH * 0.50f),
                    strokeWidth = 1.1f
                )
            }
        }

        // Front carbon aero splitter chin
        val splitterPath = Path().apply {
            moveTo(centerX - carWidth * 0.38f, top + carHeight * 0.04f)
            quadraticTo(centerX, top - carHeight * 0.03f, centerX + carWidth * 0.38f, top + carHeight * 0.04f)
            lineTo(centerX + carWidth * 0.34f, top + carHeight * 0.08f)
            lineTo(centerX - carWidth * 0.34f, top + carHeight * 0.08f)
            close()
        }
        drawPath(splitterPath, Color(0xFF121720))

        // Main sculpted widebody chassis with multi-stop metallic clearcoat gradient
        val highlightPaint = lerp(car.bodyPrimary, Color.White, 0.34f)
        val deepShadowPaint = lerp(car.bodySecondary, Color.Black, 0.25f)
        val chassisPath = Path().apply {
            moveTo(centerX, top)
            cubicTo(
                centerX + carWidth * 0.32f, top,
                left + carWidth * 0.99f, top + carHeight * 0.12f,
                left + carWidth * 0.95f, top + carHeight * 0.32f
            )
            // Side intake indentation & rear haunch flare
            lineTo(left + carWidth * 0.92f, top + carHeight * 0.56f)
            cubicTo(
                left + carWidth * 1.02f, top + carHeight * 0.66f,
                left + carWidth * 0.99f, top + carHeight * 0.88f,
                left + carWidth * 0.84f, top + carHeight * 0.985f
            )
            lineTo(left + carWidth * 0.16f, top + carHeight * 0.985f)
            cubicTo(
                left + carWidth * 0.01f, top + carHeight * 0.88f,
                left - carWidth * 0.02f, top + carHeight * 0.66f,
                left + carWidth * 0.08f, top + carHeight * 0.56f
            )
            lineTo(left + carWidth * 0.05f, top + carHeight * 0.32f)
            cubicTo(
                left + carWidth * 0.01f, top + carHeight * 0.12f,
                centerX - carWidth * 0.32f, top,
                centerX, top
            )
            close()
        }

        drawPath(
            path = chassisPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    deepShadowPaint,
                    car.bodyPrimary,
                    highlightPaint,
                    car.bodyPrimary,
                    deepShadowPaint
                ),
                startX = left,
                endX = left + carWidth
            )
        )

        // Subtle metallic rim outline for crisp silhouette
        drawPath(
            path = chassisPath,
            color = Color.White.copy(alpha = 0.20f),
            style = Stroke(width = 1.4f)
        )

        // Aerodynamic carbon side mirrors
        drawRoundRect(
            color = Color(0xFF141A24),
            topLeft = Offset(left - carWidth * 0.07f, top + carHeight * 0.32f),
            size = Size(carWidth * 0.12f, carHeight * 0.045f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFF141A24),
            topLeft = Offset(left + carWidth * 0.95f, top + carHeight * 0.32f),
            size = Size(carWidth * 0.12f, carHeight * 0.045f),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // Side intake dark carbon scoops
        listOf(left + carWidth * 0.07f, left + carWidth * 0.85f).forEach { sx ->
            drawRoundRect(
                color = Color(0xFF0C1119),
                topLeft = Offset(sx, top + carHeight * 0.54f),
                size = Size(carWidth * 0.08f, carHeight * 0.14f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }

        // Sculpted hood crease lines + dual NACA carbon hood vents
        drawLine(
            color = highlightPaint.copy(alpha = 0.55f),
            start = Offset(centerX - carWidth * 0.20f, top + carHeight * 0.05f),
            end = Offset(centerX - carWidth * 0.28f, top + carHeight * 0.26f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = highlightPaint.copy(alpha = 0.55f),
            start = Offset(centerX + carWidth * 0.20f, top + carHeight * 0.05f),
            end = Offset(centerX + carWidth * 0.28f, top + carHeight * 0.26f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        // Twin carbon hood heat extractors
        listOf(-1f, 1f).forEach { dir ->
            val ventPath = Path().apply {
                moveTo(centerX + dir * carWidth * 0.08f, top + carHeight * 0.11f)
                lineTo(centerX + dir * carWidth * 0.19f, top + carHeight * 0.14f)
                lineTo(centerX + dir * carWidth * 0.17f, top + carHeight * 0.22f)
                lineTo(centerX + dir * carWidth * 0.06f, top + carHeight * 0.20f)
                close()
            }
            drawPath(ventPath, Color(0xFF0E141F))
        }

        // Specular center hood & roof reflection
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent
                )
            ),
            topLeft = Offset(centerX - carWidth * 0.11f, top + carHeight * 0.03f),
            size = Size(carWidth * 0.22f, carHeight * 0.85f),
            cornerRadius = CornerRadius(10f, 10f)
        )

        // Subtle neon accent pinstripes along fender lines
        drawLine(
            color = neonColor.copy(alpha = 0.72f),
            start = Offset(centerX - carWidth * 0.25f, top + carHeight * 0.13f),
            end = Offset(centerX - carWidth * 0.30f, top + carHeight * 0.84f),
            strokeWidth = (carWidth * 0.025f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = neonColor.copy(alpha = 0.72f),
            start = Offset(centerX + carWidth * 0.25f, top + carHeight * 0.13f),
            end = Offset(centerX + carWidth * 0.30f, top + carHeight * 0.84f),
            strokeWidth = (carWidth * 0.025f).coerceAtLeast(1.4f),
            cap = StrokeCap.Round
        )

        // Realistic Panoramic Smoked Glass Canopy + A/B Pillars
        val canopyPath = Path().apply {
            moveTo(centerX, top + carHeight * 0.23f)
            quadraticTo(
                centerX + carWidth * 0.24f, top + carHeight * 0.24f,
                centerX + carWidth * 0.33f, top + carHeight * 0.38f
            )
            lineTo(centerX + carWidth * 0.28f, top + carHeight * 0.69f)
            lineTo(centerX - carWidth * 0.28f, top + carHeight * 0.69f)
            lineTo(centerX - carWidth * 0.33f, top + carHeight * 0.38f)
            quadraticTo(
                centerX - carWidth * 0.24f, top + carHeight * 0.24f,
                centerX, top + carHeight * 0.23f
            )
            close()
        }
        drawPath(
            path = canopyPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF284263),
                    Color(0xFF0A101B),
                    Color(0xFF101928)
                ),
                startY = top + carHeight * 0.23f,
                endY = top + carHeight * 0.69f
            )
        )
        // Curved windshield sky/horizon reflection streak
        val glarePath = Path().apply {
            moveTo(centerX - carWidth * 0.24f, top + carHeight * 0.35f)
            quadraticTo(centerX, top + carHeight * 0.26f, centerX + carWidth * 0.22f, top + carHeight * 0.33f)
            lineTo(centerX + carWidth * 0.17f, top + carHeight * 0.39f)
            quadraticTo(centerX, top + carHeight * 0.33f, centerX - carWidth * 0.19f, top + carHeight * 0.41f)
            close()
        }
        drawPath(
            path = glarePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.34f),
                    neonColor.copy(alpha = 0.22f)
                ),
                startX = centerX - carWidth * 0.24f,
                endX = centerX + carWidth * 0.22f
            )
        )

        // Roof center spine panel
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(highlightPaint, car.bodySecondary),
                startY = top + carHeight * 0.42f,
                endY = top + carHeight * 0.62f
            ),
            topLeft = Offset(centerX - carWidth * 0.19f, top + carHeight * 0.43f),
            size = Size(carWidth * 0.38f, carHeight * 0.18f),
            cornerRadius = CornerRadius(6f, 6f)
        )

        // Mid-Engine Carbon Louver Slats behind canopy
        for (i in 0..3) {
            val ly = top + carHeight * (0.715f + i * 0.036f)
            val halfSpan = carWidth * (0.23f - i * 0.015f)
            drawLine(
                color = Color(0xFF0A0F18),
                start = Offset(centerX - halfSpan, ly),
                end = Offset(centerX + halfSpan, ly),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = neonColor.copy(alpha = 0.25f),
                start = Offset(centerX - halfSpan * 0.6f, ly + 1f),
                end = Offset(centerX + halfSpan * 0.6f, ly + 1f),
                strokeWidth = 1f
            )
        }

        // Carbon Rear GT Wing with endplates
        drawRoundRect(
            color = Color(0xFF0B0F17),
            topLeft = Offset(left + carWidth * 0.03f, top + carHeight * 0.87f),
            size = Size(carWidth * 0.94f, carHeight * 0.085f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = neonColor.copy(alpha = 0.85f),
            topLeft = Offset(left + carWidth * 0.03f, top + carHeight * 0.87f),
            size = Size(carWidth * 0.94f, carHeight * 0.018f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        // Wing endplates
        drawRoundRect(
            color = car.bodyPrimary,
            topLeft = Offset(left + carWidth * 0.01f, top + carHeight * 0.85f),
            size = Size(carWidth * 0.06f, carHeight * 0.115f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = car.bodyPrimary,
            topLeft = Offset(left + carWidth * 0.93f, top + carHeight * 0.85f),
            size = Size(carWidth * 0.06f, carHeight * 0.115f),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Multi-element LED Headlight Clusters
        listOf(left + carWidth * 0.11f, left + carWidth * 0.69f).forEachIndexed { idx, hx ->
            val hw = carWidth * 0.20f
            val hh = carHeight * 0.06f
            drawRoundRect(
                color = Color(0xFF0D1420),
                topLeft = Offset(hx, top + carHeight * 0.035f),
                size = Size(hw, hh),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // DRL signature strip
            drawLine(
                color = car.headlightTint,
                start = Offset(if (idx == 0) hx + 2f else hx + hw - 2f, top + carHeight * 0.05f),
                end = Offset(if (idx == 0) hx + hw - 2f else hx + 2f, top + carHeight * 0.075f),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
            // Twin projector LEDs
            drawCircle(Color.White, radius = (carWidth * 0.032f).coerceAtLeast(1.8f), center = Offset(hx + hw * 0.45f, top + carHeight * 0.06f))
            drawCircle(car.headlightTint, radius = (carWidth * 0.028f).coerceAtLeast(1.5f), center = Offset(hx + hw * 0.75f, top + carHeight * 0.06f))
        }

        // Full-Width Smoked Rear Taillight Housing + Bright Dual Crimson LED Signatures + Drift Brake Flare
        val flareBoost = brakeFlare.coerceIn(0f, 1f)
        if (flareBoost > 0.05f) {
            listOf(left + carWidth * 0.27f, left + carWidth * 0.73f).forEach { tx ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFF1744).copy(alpha = 0.58f * flareBoost),
                            Color(0xFFFF1744).copy(alpha = 0.16f * flareBoost),
                            Color.Transparent
                        ),
                        center = Offset(tx, top + carHeight * 0.975f),
                        radius = carWidth * (0.28f + 0.14f * flareBoost)
                    ),
                    radius = carWidth * (0.28f + 0.14f * flareBoost),
                    center = Offset(tx, top + carHeight * 0.975f)
                )
            }
        }
        drawRoundRect(
            color = Color(0xFF140910),
            topLeft = Offset(left + carWidth * 0.14f, top + carHeight * 0.955f),
            size = Size(carWidth * 0.72f, carHeight * 0.036f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = if (flareBoost > 0.3f) Color(0xFFFF4060) else Color(0xFFFF1744),
            topLeft = Offset(left + carWidth * 0.15f, top + carHeight * 0.962f),
            size = Size(carWidth * 0.26f, carHeight * 0.025f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = if (flareBoost > 0.3f) Color(0xFFFF4060) else Color(0xFFFF1744),
            topLeft = Offset(left + carWidth * 0.59f, top + carHeight * 0.962f),
            size = Size(carWidth * 0.26f, carHeight * 0.025f),
            cornerRadius = CornerRadius(2f, 2f)
        )

        // Carbon Rear Diffuser Aero Fins + Titanium Exhaust Tips
        for (f in -1..1) {
            val fx = centerX + f * carWidth * 0.065f
            drawLine(
                color = Color(0xFF0A0F16),
                start = Offset(fx, top + carHeight * 0.975f),
                end = Offset(fx, top + carHeight * 1.005f),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
        }
        listOf(centerX - carWidth * 0.18f, centerX + carWidth * 0.18f).forEach { ex ->
            drawCircle(Color(0xFF90A4AE), radius = (carWidth * 0.048f).coerceAtLeast(2.3f), center = Offset(ex, top + carHeight * 0.992f))
            drawCircle(Color(0xFF10141C), radius = (carWidth * 0.030f).coerceAtLeast(1.5f), center = Offset(ex, top + carHeight * 0.992f))
        }

        // Multi-stage Nitro Afterburner Flames with Mach Shock Diamonds & Drift Slip Angle
        if (nitroActive) {
            val flicker = 0.84f + 0.16f * sin(animTimeSec * 58f) + 0.10f * sin(animTimeSec * 37f)
            val driftFactor = (kotlin.math.abs(tiltDegrees) / 16f).coerceIn(0f, 1f)
            val flameLen = carHeight * (0.58f + 0.16f * driftFactor) * flicker
            val lateralSweep = (-tiltDegrees * 0.58f).coerceIn(-12f, 12f)
            val outerFlameColor = if (driftFactor > 0.35f) Color(0xFFFF6D00) else neonColor
            val midFlameColor = if (driftFactor > 0.35f) Color(0xFF00E5FF) else neonColor

            // Rear diffuser afterburner ambient bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        outerFlameColor.copy(alpha = 0.45f),
                        midFlameColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(centerX, top + carHeight * 1.04f),
                    radius = carWidth * 0.72f
                ),
                radius = carWidth * 0.72f,
                center = Offset(centerX, top + carHeight * 1.04f)
            )

            listOf(centerX - carWidth * 0.18f, centerX + carWidth * 0.18f).forEach { ex ->
                val baseY = top + carHeight * 0.985f
                val tipY = baseY + flameLen
                val tipX = ex + lateralSweep

                // Outer combustion plume path
                val outerPlume = Path().apply {
                    moveTo(ex - carWidth * 0.09f, baseY)
                    quadraticTo(ex - carWidth * 0.11f + lateralSweep * 0.35f, baseY + flameLen * 0.42f, tipX, tipY)
                    quadraticTo(ex + carWidth * 0.11f + lateralSweep * 0.35f, baseY + flameLen * 0.42f, ex + carWidth * 0.09f, baseY)
                    close()
                }
                drawPath(
                    path = outerPlume,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            midFlameColor.copy(alpha = 0.88f),
                            outerFlameColor.copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        startY = baseY,
                        endY = tipY
                    )
                )

                // White-hot inner plasma core
                val innerPlume = Path().apply {
                    moveTo(ex - carWidth * 0.045f, baseY)
                    quadraticTo(ex + lateralSweep * 0.25f, baseY + flameLen * 0.36f, ex + lateralSweep * 0.58f, baseY + flameLen * 0.62f)
                    quadraticTo(ex + lateralSweep * 0.25f, baseY + flameLen * 0.36f, ex + carWidth * 0.045f, baseY)
                    close()
                }
                drawPath(innerPlume, Color.White.copy(alpha = 0.92f))

                // Mach shock diamonds along exhaust jet
                for (d in 1..3) {
                    val frac = d * 0.21f
                    val dx = ex + lateralSweep * frac * 0.75f
                    val dy = baseY + flameLen * frac
                    val dw = carWidth * (0.065f - d * 0.012f)
                    val dh = flameLen * 0.10f
                    drawOval(
                        color = Color.White.copy(alpha = (0.85f - d * 0.18f).coerceAtLeast(0.25f)),
                        topLeft = Offset(dx - dw * 0.5f, dy - dh * 0.5f),
                        size = Size(dw, dh)
                    )
                }
            }
        }
    }

    // Energy Shield Dome
    if (shieldActive) {
        val pulseAlpha = 0.45f + 0.25f * sin(animTimeSec * 8f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF00E676).copy(alpha = 0.18f),
                    Color(0xFF00E676).copy(alpha = pulseAlpha)
                ),
                center = Offset(centerX, centerY),
                radius = carHeight * 0.72f
            ),
            radius = carHeight * 0.72f,
            center = Offset(centerX, centerY)
        )
        drawCircle(
            color = Color(0xFF00E676).copy(alpha = 0.85f),
            radius = carHeight * 0.72f,
            center = Offset(centerX, centerY),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawGhostSupercarInternal(
    centerX: Float,
    centerY: Float,
    left: Float,
    top: Float,
    carWidth: Float,
    carHeight: Float,
    animTimeSec: Float,
    ghostColor: Color,
    nitroActive: Boolean
) {
    val shimmer = 0.65f + 0.35f * sin(animTimeSec * 6f)
    // Holographic beacon ring
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                ghostColor.copy(alpha = 0.28f * shimmer),
                Color.Transparent
            ),
            center = Offset(centerX, centerY),
            radius = carHeight * 0.72f
        ),
        radius = carHeight * 0.72f,
        center = Offset(centerX, centerY)
    )

    val chassisPath = Path().apply {
        moveTo(centerX, top)
        cubicTo(
            centerX + carWidth * 0.32f, top,
            left + carWidth * 0.99f, top + carHeight * 0.12f,
            left + carWidth * 0.95f, top + carHeight * 0.32f
        )
        lineTo(left + carWidth * 0.92f, top + carHeight * 0.56f)
        cubicTo(
            left + carWidth * 1.02f, top + carHeight * 0.66f,
            left + carWidth * 0.99f, top + carHeight * 0.88f,
            left + carWidth * 0.84f, top + carHeight * 0.985f
        )
        lineTo(left + carWidth * 0.16f, top + carHeight * 0.985f)
        cubicTo(
            left + carWidth * 0.01f, top + carHeight * 0.88f,
            left - carWidth * 0.02f, top + carHeight * 0.66f,
            left + carWidth * 0.08f, top + carHeight * 0.56f
        )
        lineTo(left + carWidth * 0.05f, top + carHeight * 0.32f)
        cubicTo(
            left + carWidth * 0.01f, top + carHeight * 0.12f,
            centerX - carWidth * 0.32f, top,
            centerX, top
        )
        close()
    }

    drawPath(
        path = chassisPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                ghostColor.copy(alpha = 0.34f * shimmer),
                ghostColor.copy(alpha = 0.16f * shimmer),
                ghostColor.copy(alpha = 0.30f * shimmer)
            ),
            startY = top,
            endY = top + carHeight
        )
    )
    drawPath(
        path = chassisPath,
        color = ghostColor.copy(alpha = 0.85f * shimmer),
        style = Stroke(width = 2.2f)
    )

    // Holographic cockpit outline
    val canopyPath = Path().apply {
        moveTo(centerX, top + carHeight * 0.24f)
        lineTo(centerX + carWidth * 0.31f, top + carHeight * 0.39f)
        lineTo(centerX + carWidth * 0.26f, top + carHeight * 0.68f)
        lineTo(centerX - carWidth * 0.26f, top + carHeight * 0.68f)
        lineTo(centerX - carWidth * 0.31f, top + carHeight * 0.39f)
        close()
    }
    drawPath(canopyPath, color = ghostColor.copy(alpha = 0.26f))
    drawPath(canopyPath, color = Color.White.copy(alpha = 0.65f * shimmer), style = Stroke(width = 1.4f))

    if (nitroActive) {
        listOf(centerX - carWidth * 0.18f, centerX + carWidth * 0.18f).forEach { ex ->
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.7f), ghostColor.copy(alpha = 0.45f), Color.Transparent),
                    startY = top + carHeight,
                    endY = top + carHeight + carHeight * 0.36f
                ),
                topLeft = Offset(ex - carWidth * 0.07f, top + carHeight - 2f),
                size = Size(carWidth * 0.14f, carHeight * 0.36f)
            )
        }
    }
}

fun DrawScope.drawTrafficVehicle(
    kind: TrafficKind,
    primaryColor: Color,
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    headlightIntensity: Float = 1.0f,
    wetReflectionIntensity: Float = 0.25f,
    motionBlurIntensity: Float = 0f
) {
    val left = centerX - width * 0.5f
    val top = centerY - height * 0.5f

    // High-speed vertical motion streak trail above fast-passing traffic
    if (motionBlurIntensity > 0.22f) {
        val streakLen = height * (0.35f + 0.45f * motionBlurIntensity)
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, primaryColor.copy(alpha = 0.22f * motionBlurIntensity)),
                startY = top - streakLen,
                endY = top + height * 0.2f
            ),
            topLeft = Offset(left + width * 0.08f, top - streakLen),
            size = Size(width * 0.84f, streakLen + height * 0.2f),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }

    // Rain wet-asphalt taillight reflections behind traffic cars
    if (wetReflectionIntensity > 0.05f) {
        val reflLen = height * (0.42f + 0.55f * wetReflectionIntensity)
        listOf(left + width * 0.22f, left + width * 0.78f).forEach { tx ->
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFF2A54).copy(alpha = 0.50f * wetReflectionIntensity),
                        Color(0xFFFF2A54).copy(alpha = 0.14f * wetReflectionIntensity),
                        Color.Transparent
                    ),
                    startY = top + height,
                    endY = top + height + reflLen
                ),
                topLeft = Offset(tx - width * 0.14f, top + height - 2f),
                size = Size(width * 0.28f, reflLen)
            )
        }
    }

    // Subtle headlight glow ahead of traffic car
    if (headlightIntensity > 0.08f) {
        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFFF3CC).copy(alpha = 0.24f * headlightIntensity)
                ),
                startY = top - height * 0.88f,
                endY = top
            ),
            topLeft = Offset(left - width * 0.22f, top - height * 0.88f),
            size = Size(width * 1.44f, height * 0.92f)
        )
    }

    // Realistic contact shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.58f),
        topLeft = Offset(left - 5f, top + 6f),
        size = Size(width + 10f, height),
        cornerRadius = CornerRadius(15f, 15f)
    )

    val lightTint = lerp(primaryColor, Color.White, 0.28f)
    val darkTint = lerp(primaryColor, Color.Black, 0.38f)

    when (kind) {
        TrafficKind.TRUCK -> {
            // Wheel arches peeking from heavy trailer
            listOf(0.10f, 0.34f, 0.68f, 0.84f).forEach { yf ->
                drawRoundRect(
                    color = Color(0xFF0A0D12),
                    topLeft = Offset(left - 4f, top + height * yf),
                    size = Size(8f, height * 0.11f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = Color(0xFF0A0D12),
                    topLeft = Offset(left + width - 4f, top + height * yf),
                    size = Size(8f, height * 0.11f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            // Sleeper Cab
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1A2230), Color(0xFF334157), Color(0xFF1A2230))
                ),
                topLeft = Offset(left + width * 0.07f, top),
                size = Size(width * 0.86f, height * 0.24f),
                cornerRadius = CornerRadius(11f, 11f)
            )
            // Truck Side Mirrors
            drawRoundRect(Color(0xFF0C121C), Offset(left - 4f, top + height * 0.08f), Size(6f, height * 0.055f), CornerRadius(2f, 2f))
            drawRoundRect(Color(0xFF0C121C), Offset(left + width - 2f, top + height * 0.08f), Size(6f, height * 0.055f), CornerRadius(2f, 2f))
            // Cab Windshield + Amber Roof Clearance Lights
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF284161), Color(0xFF0A101B))),
                topLeft = Offset(left + width * 0.13f, top + height * 0.045f),
                size = Size(width * 0.74f, height * 0.095f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            listOf(0.26f, 0.50f, 0.74f).forEach { xf ->
                drawCircle(Color(0xFFFFB300), radius = 2.6f, center = Offset(left + width * xf, top + height * 0.16f))
            }

            // Articulated Cargo Trailer with Metallic 3D Shading + Ribbed Roof Seams
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(darkTint, primaryColor, lightTint, primaryColor, darkTint),
                    startX = left,
                    endX = left + width
                ),
                topLeft = Offset(left, top + height * 0.21f),
                size = Size(width, height * 0.79f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            for (r in 1..6) {
                val ry = top + height * (0.24f + r * 0.105f)
                drawLine(
                    color = Color.Black.copy(alpha = 0.24f),
                    start = Offset(left + width * 0.08f, ry),
                    end = Offset(left + width * 0.92f, ry),
                    strokeWidth = 1.6f
                )
            }
            // Rear hazard bumper stripe
            drawLine(
                color = Color(0xFFFFB300).copy(alpha = 0.85f),
                start = Offset(left + width * 0.10f, top + height * 0.965f),
                end = Offset(left + width * 0.90f, top + height * 0.965f),
                strokeWidth = 3.2f
            )
        }
        else -> {
            val radius = if (kind == TrafficKind.SPORT) 18f else 14f
            // Side mirrors
            drawRoundRect(darkTint, Offset(left - width * 0.05f, top + height * 0.31f), Size(width * 0.09f, height * 0.055f), CornerRadius(3f, 3f))
            drawRoundRect(darkTint, Offset(left + width * 0.96f, top + height * 0.31f), Size(width * 0.09f, height * 0.055f), CornerRadius(3f, 3f))

            // Metallic 3D Curved Body
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(darkTint, primaryColor, lightTint, primaryColor, darkTint),
                    startX = left,
                    endX = left + width
                ),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(radius, radius)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(left, top),
                size = Size(width, height),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.2f)
            )

            // Hood creases
            drawLine(
                color = lightTint.copy(alpha = 0.45f),
                start = Offset(left + width * 0.26f, top + height * 0.06f),
                end = Offset(left + width * 0.22f, top + height * 0.24f),
                strokeWidth = 1.4f
            )
            drawLine(
                color = lightTint.copy(alpha = 0.45f),
                start = Offset(left + width * 0.74f, top + height * 0.06f),
                end = Offset(left + width * 0.78f, top + height * 0.24f),
                strokeWidth = 1.4f
            )

            // Smoked Cabin Glass
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF284263), Color(0xFF0A101B), Color(0xFF152033)),
                    startY = top + height * 0.24f,
                    endY = top + height * 0.74f
                ),
                topLeft = Offset(left + width * 0.14f, top + height * 0.24f),
                size = Size(width * 0.72f, height * 0.50f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Windshield glare highlight
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(left + width * 0.24f, top + height * 0.31f),
                end = Offset(left + width * 0.72f, top + height * 0.28f),
                strokeWidth = 2.4f,
                cap = StrokeCap.Round
            )

            // Roof panel (plus SUV roof rails or SPORT carbon scoop + spoiler)
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(lightTint, primaryColor)),
                topLeft = Offset(left + width * 0.19f, top + height * 0.37f),
                size = Size(width * 0.62f, height * 0.24f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            if (kind == TrafficKind.SUV) {
                // Panoramic sunroof + side roof rails
                drawRoundRect(
                    color = Color(0xFF0D1420),
                    topLeft = Offset(left + width * 0.26f, top + height * 0.41f),
                    size = Size(width * 0.48f, height * 0.14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawLine(Color(0xFFB0BEC5), Offset(left + width * 0.20f, top + height * 0.36f), Offset(left + width * 0.20f, top + height * 0.68f), strokeWidth = 2.2f)
                drawLine(Color(0xFFB0BEC5), Offset(left + width * 0.80f, top + height * 0.36f), Offset(left + width * 0.80f, top + height * 0.68f), strokeWidth = 2.2f)
            } else if (kind == TrafficKind.SPORT) {
                // Carbon hood vent + rear wing
                drawRoundRect(
                    color = Color(0xFF10151E),
                    topLeft = Offset(centerX - width * 0.14f, top + height * 0.09f),
                    size = Size(width * 0.28f, height * 0.08f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
                drawRoundRect(
                    color = Color(0xFF0D111A),
                    topLeft = Offset(left + width * 0.06f, top + height * 0.89f),
                    size = Size(width * 0.88f, height * 0.055f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }

            // Front Headlight Lenses
            drawRoundRect(
                color = Color(0xFFFFF8E1),
                topLeft = Offset(left + width * 0.11f, top + 2f),
                size = Size(width * 0.20f, 5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
            drawRoundRect(
                color = Color(0xFFFFF8E1),
                topLeft = Offset(left + width * 0.69f, top + 2f),
                size = Size(width * 0.20f, 5f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }

    // Glowing Dual-Segment LED Taillights (facing player)
    drawRoundRect(
        color = Color(0xFF180A10),
        topLeft = Offset(left + width * 0.08f, top + height - 7f),
        size = Size(width * 0.84f, 6f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFFFF1744),
        topLeft = Offset(left + width * 0.10f, top + height - 6f),
        size = Size(width * 0.25f, 4.5f),
        cornerRadius = CornerRadius(2f, 2f)
    )
    drawRoundRect(
        color = Color(0xFFFF1744),
        topLeft = Offset(left + width * 0.65f, top + height - 6f),
        size = Size(width * 0.25f, 4.5f),
        cornerRadius = CornerRadius(2f, 2f)
    )
}
