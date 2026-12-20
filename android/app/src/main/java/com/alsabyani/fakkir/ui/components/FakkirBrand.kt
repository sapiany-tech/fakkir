package com.alsabyani.fakkir.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.ui.theme.ElectricBlue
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

@Composable
fun FakkirMascot(
    mood: MascotMood = MascotMood.IDLE,
    reduceMotion: Boolean = false,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "fakkour_bob")
    val bobOffset by if (!reduceMotion) {
        transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (mood == MascotMood.CELEBRATING) 480 else 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bob"
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    val auraColor = when (mood) {
        MascotMood.CELEBRATING -> Color(0xFF10B981)
        MascotMood.WRONG -> Color(0xFFEF4444)
        MascotMood.THINKING -> ElectricBlue
        MascotMood.IDLE -> LuxuryGold
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = bobOffset }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f

        // Halo glow
        drawCircle(
            brush = Brush.radialGradient(listOf(auraColor.copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), w * 0.48f),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )
        // Cloak/Body
        val cloak = Path().apply {
            moveTo(cx - w * 0.24f, cy + h * 0.42f)
            quadraticTo(cx, cy + h * 0.08f, cx + w * 0.24f, cy + h * 0.42f)
            close()
        }
        drawPath(cloak, brush = Brush.verticalGradient(listOf(RoyalPurple, NavyDeep)))
        drawPath(cloak, color = LuxuryGold, style = Stroke(width = w * 0.025f))

        // Glowing scholar head
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFF283568), NavyDeep), Offset(cx - w * 0.05f, cy - h * 0.14f), w * 0.28f),
            radius = w * 0.23f,
            center = Offset(cx, cy - h * 0.08f)
        )
        drawCircle(
            color = LuxuryGold,
            radius = w * 0.23f,
            center = Offset(cx, cy - h * 0.08f),
            style = Stroke(width = w * 0.03f)
        )

        // Crown / idea spark
        drawCircle(
            color = if (mood == MascotMood.THINKING) ElectricBlue else GoldLight,
            radius = w * 0.065f,
            center = Offset(cx, cy - h * 0.38f)
        )

        // Expressive eyes
        val eyeY = cy - h * 0.09f
        drawCircle(GoldLight, radius = w * 0.035f, center = Offset(cx - w * 0.08f, eyeY))
        drawCircle(GoldLight, radius = w * 0.035f, center = Offset(cx + w * 0.08f, eyeY))

        // Expression smile/line
        val mouthPath = Path().apply {
            when (mood) {
                MascotMood.CELEBRATING -> {
                    moveTo(cx - w * 0.08f, cy + h * 0.01f)
                    quadraticTo(cx, cy + h * 0.11f, cx + w * 0.08f, cy + h * 0.01f)
                }
                MascotMood.WRONG -> {
                    moveTo(cx - w * 0.07f, cy + h * 0.06f)
                    quadraticTo(cx, cy - h * 0.01f, cx + w * 0.07f, cy + h * 0.06f)
                }
                else -> {
                    moveTo(cx - w * 0.06f, cy + h * 0.03f)
                    quadraticTo(cx, cy + h * 0.07f, cx + w * 0.06f, cy + h * 0.03f)
                }
            }
        }
        drawPath(mouthPath, color = GoldLight, style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
    }
}
