package com.alsabyani.fakkir.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.db.PlayerProfileEntity
import com.alsabyani.fakkir.data.db.StageProgressEntity
import com.alsabyani.fakkir.domain.StageEngine
import com.alsabyani.fakkir.ui.components.FakkirCompassEmblem
import com.alsabyani.fakkir.ui.components.FakkirTopBar
import com.alsabyani.fakkir.ui.components.MascotMood
import com.alsabyani.fakkir.ui.theme.EmeraldSuccess
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AdventureMapScreen(
    profile: PlayerProfileEntity,
    progressMap: Map<Int, StageProgressEntity>,
    reduceMotion: Boolean,
    totalStages: Int = StageEngine.DEFAULT_TOTAL_STAGES,
    onBack: () -> Unit,
    onSelectStage: (Int) -> Unit
) {
    val stages = remember(totalStages, progressMap, profile.highestUnlockedStage) {
        StageEngine.buildStageList(totalStages, progressMap, profile.highestUnlockedStage)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentIndex = (profile.currentStage - 1).coerceIn(0, stages.lastIndex)

    val mapTransition = rememberInfiniteTransition(label = "map_fx")
    val rippleProgress by if (!reduceMotion) {
        mapTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ripple"
        )
    } else remember { mutableFloatStateOf(0.4f) }

    val markerFloat by if (!reduceMotion) {
        mapTransition.animateFloat(
            initialValue = -6f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "markerFloat"
        )
    } else remember { mutableFloatStateOf(0f) }

    LaunchedEffect(currentIndex) {
        listState.scrollToItem((currentIndex - 2).coerceAtLeast(0))
    }

    Box(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        Column(modifier = Modifier.fillMaxSize()) {
            FakkirTopBar(
                title = "رحلة المراحل ($totalStages)",
                onBack = onBack,
                trailing = {
                    Text(
                        text = "النجوم: ${profile.totalStars}",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                reverseLayout = false
            ) {
                itemsIndexed(stages, key = { _, s -> s.number }) { idx, stage ->
                    val isCurrent = stage.number == profile.currentStage
                    val isBiomeStart = (stage.number - 1) % 125 == 0
                    val xBias = sin(idx * 0.75).toFloat()
                    val nextBias = sin((idx + 1) * 0.75).toFloat()
                    val biomePrimary = Color(stage.biome.primaryColorHex)
                    val biomeSecondary = Color(stage.biome.secondaryColorHex)
                    val biomeAccent = Color(stage.biome.accentColorHex)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(biomePrimary, biomeSecondary.copy(alpha = 0.65f))))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (isBiomeStart) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = biomePrimary.copy(alpha = 0.92f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, biomeAccent.copy(alpha = 0.55f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Explore,
                                                contentDescription = null,
                                                tint = GoldLight,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text("عالم ${stage.biome.labelAr}", style = MaterialTheme.typography.headlineMedium, color = GoldLight)
                                                Text("المستوى: ${stage.difficulty.labelAr} · مراحل ${stage.number}–${minOf(stage.number + 124, totalStages)}", style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                        Text(
                                            text = if (stage.questionCount == 1) "سؤال أو لغز واحد/مرحلة" else "${stage.questionCount} أسئلة/مرحلة",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = biomeAccent
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCurrent) 136.dp else 108.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                // 2.5D glowing curved road segment + active compass ripples
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val startX = size.width * 0.5f + xBias * size.width * 0.28f
                                    val endX = size.width * 0.5f + nextBias * size.width * 0.28f
                                    val centerY = size.height * if (isCurrent) 0.56f else 0.5f
                                    if (idx < stages.lastIndex) {
                                        drawLine(
                                            color = biomeAccent.copy(alpha = if (stage.completed) 0.78f else 0.3f),
                                            start = Offset(startX, centerY),
                                            end = Offset(endX, size.height),
                                            strokeWidth = 20f
                                        )
                                        drawLine(
                                            color = if (stage.completed) GoldLight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.3f),
                                            start = Offset(startX, centerY),
                                            end = Offset(endX, size.height),
                                            strokeWidth = 4f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f))
                                        )
                                    }

                                    // Expanding golden ripple waves around active stage node
                                    if (isCurrent) {
                                        val r1 = 38.dp.toPx() + rippleProgress * 36.dp.toPx()
                                        val a1 = (1f - rippleProgress) * 0.72f
                                        drawCircle(
                                            color = GoldLight.copy(alpha = a1),
                                            radius = r1,
                                            center = Offset(startX, centerY),
                                            style = Stroke(width = 2.6.dp.toPx())
                                        )
                                        val p2 = (rippleProgress + 0.5f) % 1f
                                        val r2 = 38.dp.toPx() + p2 * 36.dp.toPx()
                                        val a2 = (1f - p2) * 0.58f
                                        drawCircle(
                                            color = LuxuryGold.copy(alpha = a2),
                                            radius = r2,
                                            center = Offset(startX, centerY),
                                            style = Stroke(width = 1.8.dp.toPx())
                                        )
                                    } else if (stage.isMilestone) {
                                        drawCircle(
                                            color = GoldLight.copy(alpha = 0.38f),
                                            radius = 44.dp.toPx(),
                                            center = Offset(startX, centerY),
                                            style = Stroke(
                                                width = 2.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                            )
                                        )
                                    }

                                    // Subtle 2.5D elliptical shadow platform
                                    drawOval(
                                        color = Color.Black.copy(alpha = 0.38f),
                                        topLeft = Offset(startX - 48f, centerY + 22f),
                                        size = androidx.compose.ui.geometry.Size(96f, 26f)
                                    )
                                }

                                // Node positioned along winding curve with floating astrolabe beacon
                                Row(
                                    modifier = Modifier.offset {
                                        IntOffset((xBias * 240f).roundToInt(), if (isCurrent) 8 else 0)
                                    },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCurrent) {
                                        FakkirCompassEmblem(
                                            mood = MascotMood.IDLE,
                                            reduceMotion = reduceMotion,
                                            size = 56.dp,
                                            modifier = Modifier.graphicsLayer { translationY = markerFloat }
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    val nodeSize = if (stage.isMilestone || isCurrent) 72.dp else 58.dp
                                    val bg = when {
                                        isCurrent -> LuxuryGold
                                        stage.completed -> EmeraldSuccess
                                        stage.unlocked -> biomeAccent
                                        else -> Color(0xFF28304E)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(nodeSize)
                                            .graphicsLayer {
                                                if (isCurrent && !reduceMotion) {
                                                    val s = 1f + sin(rippleProgress * Math.PI * 2).toFloat() * 0.035f
                                                    scaleX = s
                                                    scaleY = s
                                                }
                                            }
                                            .clip(CircleShape)
                                            .background(Brush.radialGradient(listOf(bg, bg.copy(alpha = 0.72f))))
                                            .border(
                                                width = if (isCurrent) 3.dp else 2.dp,
                                                color = if (isCurrent) Color.White else if (stage.isMilestone) GoldLight else Color.White.copy(alpha = 0.35f),
                                                shape = CircleShape
                                            )
                                            .clickable(enabled = stage.unlocked) { onSelectStage(stage.number) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            when {
                                                !stage.unlocked -> Icon(Icons.Default.Lock, contentDescription = "مغلق", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                                stage.isMilestone && !stage.completed -> Icon(Icons.Default.CardGiftcard, contentDescription = "محطة خاصة", tint = NavyDeep, modifier = Modifier.size(20.dp))
                                                stage.completed -> Icon(Icons.Default.Check, contentDescription = "مكتمل", tint = Color.White, modifier = Modifier.size(18.dp))
                                                else -> {}
                                            }
                                            Text(
                                                text = "${stage.number}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (isCurrent) NavyDeep else TextPrimary
                                            )
                                        }
                                    }
                                    if (stage.completed && stage.stars > 0) {
                                        Spacer(Modifier.width(4.dp))
                                        Row {
                                            repeat(stage.stars) {
                                                Icon(Icons.Default.Star, contentDescription = null, tint = GoldLight, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick jump to current stage FAB
        FloatingActionButton(
            onClick = {
                scope.launch { listState.animateScrollToItem((currentIndex - 2).coerceAtLeast(0)) }
            },
            containerColor = LuxuryGold,
            contentColor = NavyDeep,
            modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "الانتقال إلى المرحلة الحالية")
        }
    }
}
