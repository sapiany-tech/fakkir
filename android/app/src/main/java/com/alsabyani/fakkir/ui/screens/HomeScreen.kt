package com.alsabyani.fakkir.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.db.PlayerProfileEntity
import com.alsabyani.fakkir.ui.components.FakkirLogo
import com.alsabyani.fakkir.ui.components.FakkirMascot
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.components.MascotMood
import com.alsabyani.fakkir.ui.components.StatInlineItem
import com.alsabyani.fakkir.ui.theme.ElectricBlue
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.HairlineBorder
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.RoyalPurple
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    profile: PlayerProfileEntity,
    actualQuestionCount: Int,
    reduceMotion: Boolean,
    onOpenMap: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onStartSurvival: () -> Unit,
    onStartMinute: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val shimmer by if (!reduceMotion) {
        rememberInfiniteTransition(label = "bg").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
            label = "shift"
        )
    } else remember { mutableFloatStateOf(0.5f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, RoyalPurple.copy(alpha = 0.55f), NavyDeep)))
    ) {
        // Lightweight ambient starfield
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stars = listOf(0.12f to 0.08f, 0.85f to 0.14f, 0.3f to 0.25f, 0.7f to 0.32f, 0.18f to 0.55f, 0.9f to 0.62f, 0.45f to 0.80f)
            stars.forEachIndexed { idx, (sx, sy) ->
                val drift = (shimmer - 0.5f) * (idx % 3 + 1) * 14f
                drawCircle(
                    color = if (idx % 2 == 0) GoldLight.copy(alpha = 0.28f) else ElectricBlue.copy(alpha = 0.26f),
                    radius = (idx % 3 + 2).dp.toPx(),
                    center = Offset(size.width * sx, size.height * sy + drift)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header brand + mascot
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        FakkirLogo(size = 64.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("فَكِّر – FAKKIR", style = MaterialTheme.typography.displayLarge, color = GoldLight)
                            Text("ليست مجرد أسئلة... إنها معركة العقول!", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FakkirMascot(mood = MascotMood.IDLE, reduceMotion = reduceMotion, size = 82.dp)
                }
            }

            // Player stats + XP progress
            item {
                val xpInLevel = profile.xp % 250
                val progress = (xpInLevel / 250f).coerceIn(0f, 1f)
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(profile.playerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${profile.activeTitle} · المستوى ${profile.level}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        }
                        Text("بنك موثّق: $actualQuestionCount سؤال", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatInlineItem("العملات", "${profile.coins}", GoldLight)
                        StatInlineItem("النجوم", "${profile.totalStars}", Color(0xFFFBBF24))
                        StatInlineItem("الخبرة", "${profile.xp}", Color(0xFF60A5FA))
                        StatInlineItem("المرحلة", "${profile.currentStage}", Color(0xFF34D399))
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = LuxuryGold,
                        trackColor = NavyDeep
                    )
                }
            }

            // Primary CTA: Stage Journey
            item {
                GoldPrimaryButton(
                    text = "ابدأ رحلة المراحل (المرحلة ${profile.currentStage})",
                    icon = Icons.Default.Explore,
                    onClick = onOpenMap,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Main game modes grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeTile("تحدي الأصدقاء", "عبر Hotspot محلياً", Icons.Default.WifiTethering, ElectricBlue, Modifier.weight(1f), onOpenMultiplayer)
                        HomeTile("ضد الكمبيوتر", "4 مستويات ذكاء", Icons.Default.SmartToy, Color(0xFFA855F7), Modifier.weight(1f), onOpenAi)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeTile("تحدي البقاء", "سلسلة حتى الخطأ", Icons.Default.Favorite, Color(0xFFEF4444), Modifier.weight(1f), onStartSurvival)
                        HomeTile("تحدي الدقيقة", "60 ثانية سريعة", Icons.Default.Timer, Color(0xFF10B981), Modifier.weight(1f), onStartMinute)
                    }
                }
            }

            // Meta & utility actions
            item {
                LuxuryCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        QuickNavAction("المكافآت", Icons.Default.CardGiftcard, onOpenRewards)
                        QuickNavAction("الإنجازات", Icons.Default.EmojiEvents, onOpenAchievements)
                        QuickNavAction("الملف", Icons.Default.Person, onOpenProfile)
                        QuickNavAction("الإعدادات", Icons.Default.Settings, onOpenSettings)
                        QuickNavAction("عن اللعبة", Icons.Default.Info, onOpenAbout)
                    }
                }
            }

            item {
                Text(
                    text = "تعمل دون إنترنت بالكامل · جميع البيانات محفوظة محلياً على جهازك",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = TextSecondary.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.height(104.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = NavyCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(26.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
private fun QuickNavAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = LuxuryGold, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
