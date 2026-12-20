package com.alsabyani.fakkir.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.ui.theme.CrimsonError
import com.alsabyani.fakkir.ui.theme.ElectricBlue
import com.alsabyani.fakkir.ui.theme.ElectricBlueLight
import com.alsabyani.fakkir.ui.theme.EmeraldSuccess
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.RoyalPurple
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FakkirLogo(
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = w * 0.44f

        // Octagonal Islamic geometric frame
        val oct = Path().apply {
            for (i in 0 until 8) {
                val angle = (i * 45.0 - 22.5) * PI / 180.0
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(
            path = oct,
            brush = Brush.radialGradient(listOf(RoyalPurple, NavyDeep), Offset(cx, cy), r)
        )
        drawPath(
            path = oct,
            color = LuxuryGold,
            style = Stroke(width = w * 0.032f)
        )
        drawCircle(
            color = ElectricBlue.copy(alpha = 0.35f),
            radius = r * 0.72f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.015f)
        )

        // Merged brain + glowing lightbulb silhouette
        val bulb = Path().apply {
            moveTo(cx, cy - r * 0.46f)
            cubicTo(cx - r * 0.35f, cy - r * 0.46f, cx - r * 0.44f, cy - r * 0.14f, cx - r * 0.25f, cy + r * 0.14f)
            lineTo(cx - r * 0.16f, cy + r * 0.27f)
            lineTo(cx + r * 0.16f, cy + r * 0.27f)
            lineTo(cx + r * 0.25f, cy + r * 0.14f)
            cubicTo(cx + r * 0.44f, cy - r * 0.14f, cx + r * 0.35f, cy - r * 0.46f, cx, cy - r * 0.46f)
            close()
        }
        drawPath(
            path = bulb,
            brush = Brush.linearGradient(listOf(GoldLight, LuxuryGold)),
            style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Neural filament lines
        drawLine(
            color = GoldLight,
            start = Offset(cx, cy - r * 0.32f),
            end = Offset(cx, cy + r * 0.18f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = GoldLight,
            start = Offset(cx - r * 0.20f, cy - r * 0.12f),
            end = Offset(cx + r * 0.20f, cy - r * 0.12f),
            strokeWidth = w * 0.024f,
            cap = StrokeCap.Round
        )
        // Bulb base bars
        drawLine(LuxuryGold, Offset(cx - r * 0.14f, cy + r * 0.36f), Offset(cx + r * 0.14f, cy + r * 0.36f), w * 0.032f, cap = StrokeCap.Round)
        drawLine(LuxuryGold, Offset(cx - r * 0.10f, cy + r * 0.45f), Offset(cx + r * 0.10f, cy + r * 0.45f), w * 0.032f, cap = StrokeCap.Round)
    }
}

enum class MascotMood { IDLE, THINKING, CELEBRATING, WRONG }

/**
 * Signature brand beacon: Golden Astrolabe & Knowledge Compass ("بوصلة المعرفة").
 * Replaces the previous robot figure across Home, Adventure Map, and Victory summary
 * while preserving the existing composable signature for drop-in stability.
 */
@Composable
fun FakkirMascot(
    mood: MascotMood = MascotMood.IDLE,
    reduceMotion: Boolean = false,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    FakkirCompassEmblem(
        mood = mood,
        reduceMotion = reduceMotion,
        size = size,
        modifier = modifier
    )
}

@Composable
fun FakkirCompassEmblem(
    mood: MascotMood = MascotMood.IDLE,
    reduceMotion: Boolean = false,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "fakkir_compass")

    val orbitAngle by if (!reduceMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (mood) {
                        MascotMood.CELEBRATING -> 4200
                        MascotMood.THINKING -> 5500
                        else -> 16000
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit"
        )
    } else remember { mutableFloatStateOf(0f) }

    val needleSway by if (!reduceMotion) {
        transition.animateFloat(
            initialValue = if (mood == MascotMood.WRONG) -14f else -10f,
            targetValue = if (mood == MascotMood.WRONG) 14f else 10f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == MascotMood.CELEBRATING) 680 else 2200,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "needle"
        )
    } else remember { mutableFloatStateOf(0f) }

    val pulse by if (!reduceMotion) {
        transition.animateFloat(
            initialValue = 0.96f,
            targetValue = if (mood == MascotMood.CELEBRATING) 1.08f else 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (mood == MascotMood.CELEBRATING) 750 else 1800,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
    } else remember { mutableFloatStateOf(1f) }

    val auraColor = when (mood) {
        MascotMood.CELEBRATING -> EmeraldSuccess
        MascotMood.WRONG -> CrimsonError
        MascotMood.THINKING -> ElectricBlueLight
        MascotMood.IDLE -> LuxuryGold
    }

    val needleNorthColor = when (mood) {
        MascotMood.CELEBRATING -> EmeraldSuccess
        MascotMood.WRONG -> CrimsonError
        MascotMood.THINKING -> ElectricBlueLight
        MascotMood.IDLE -> GoldLight
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            }
    ) {
        val w = this.size.width
        val cx = w / 2f
        val cy = this.size.height / 2f
        val outerR = w * 0.45f
        val midR = w * 0.34f
        val starR = w * 0.255f

        // Ambient radial aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(auraColor.copy(alpha = 0.38f), RoyalPurple.copy(alpha = 0.12f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.50f
            ),
            radius = w * 0.50f,
            center = Offset(cx, cy)
        )

        // Outer rotating astrolabe ring with geometric graduations
        rotate(degrees = orbitAngle, pivot = Offset(cx, cy)) {
            drawCircle(
                color = LuxuryGold.copy(alpha = 0.65f),
                radius = outerR,
                center = Offset(cx, cy),
                style = Stroke(width = w * 0.022f)
            )
            for (i in 0 until 8) {
                val deg = i * 45.0 * PI / 180.0
                val isCardinal = i % 2 == 0
                val inner = outerR * if (isCardinal) 0.84f else 0.90f
                val sx = cx + (inner * cos(deg)).toFloat()
                val sy = cy + (inner * sin(deg)).toFloat()
                val ex = cx + (outerR * cos(deg)).toFloat()
                val ey = cy + (outerR * sin(deg)).toFloat()
                drawLine(
                    color = if (isCardinal) GoldLight else LuxuryGold.copy(alpha = 0.7f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = w * if (isCardinal) 0.026f else 0.015f,
                    cap = StrokeCap.Round
                )
            }
            // Orbiting star marker on ring
            drawCircle(
                color = GoldLight,
                radius = w * 0.036f,
                center = Offset(cx, cy - outerR)
            )
            drawCircle(
                color = auraColor.copy(alpha = 0.85f),
                radius = w * 0.022f,
                center = Offset(cx, cy + outerR)
            )
        }

        // Counter-rotating electric blue orbital arc
        rotate(degrees = -orbitAngle * 1.35f, pivot = Offset(cx, cy)) {
            val arcSize = Size(midR * 2f, midR * 2f)
            val topLeft = Offset(cx - midR, cy - midR)
            drawArc(
                color = ElectricBlueLight.copy(alpha = 0.72f),
                startAngle = 15f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
            )
            drawArc(
                color = auraColor.copy(alpha = 0.72f),
                startAngle = 195f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = w * 0.022f, cap = StrokeCap.Round)
            )
        }

        // Deep royal medallion disc
        drawCircle(
            brush = Brush.radialGradient(
                listOf(RoyalPurple, NavyDeep),
                center = Offset(cx, cy),
                radius = midR * 0.90f
            ),
            radius = midR * 0.88f,
            center = Offset(cx, cy)
        )

        // 8-pointed Rub el Hizb geometric star crest
        val star1 = Path().apply {
            for (i in 0 until 4) {
                val deg = (i * 90.0) * PI / 180.0
                val x = cx + (starR * cos(deg)).toFloat()
                val y = cy + (starR * sin(deg)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val star2 = Path().apply {
            for (i in 0 until 4) {
                val deg = (i * 90.0 + 45.0) * PI / 180.0
                val x = cx + (starR * cos(deg)).toFloat()
                val y = cy + (starR * sin(deg)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(star1, color = LuxuryGold.copy(alpha = 0.25f))
        drawPath(star2, color = LuxuryGold.copy(alpha = 0.25f))
        drawPath(star1, color = LuxuryGold, style = Stroke(width = w * 0.02f, join = StrokeJoin.Round))
        drawPath(star2, color = GoldLight.copy(alpha = 0.85f), style = Stroke(width = w * 0.02f, join = StrokeJoin.Round))

        // Magnetic compass needle pointing along the journey
        rotate(degrees = needleSway, pivot = Offset(cx, cy)) {
            val northNeedle = Path().apply {
                moveTo(cx, cy - starR * 0.92f)
                lineTo(cx - w * 0.055f, cy)
                lineTo(cx + w * 0.055f, cy)
                close()
            }
            val southNeedle = Path().apply {
                moveTo(cx, cy + starR * 0.78f)
                lineTo(cx - w * 0.048f, cy)
                lineTo(cx + w * 0.048f, cy)
                close()
            }
            drawPath(
                path = northNeedle,
                brush = Brush.verticalGradient(listOf(Color.White, needleNorthColor))
            )
            drawPath(
                path = southNeedle,
                color = ElectricBlue.copy(alpha = 0.92f)
            )
        }

        // Center jewel pivot
        drawCircle(color = NavyDeep, radius = w * 0.058f, center = Offset(cx, cy))
        drawCircle(color = GoldLight, radius = w * 0.042f, center = Offset(cx, cy))
        drawCircle(color = Color.White, radius = w * 0.018f, center = Offset(cx - w * 0.01f, cy - w * 0.01f))
    }
}
