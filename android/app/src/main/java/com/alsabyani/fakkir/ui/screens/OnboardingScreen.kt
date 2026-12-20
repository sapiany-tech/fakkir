package com.alsabyani.fakkir.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.model.AgeGroup
import com.alsabyani.fakkir.data.model.CHARACTER_AVATARS_3D
import com.alsabyani.fakkir.ui.components.FakkirLogo
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.components.resolveCharacterAvatarRes
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.HairlineBorder
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.NavySurface
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary

@Composable
fun OnboardingScreen(
    initialName: String,
    initialAge: Int,
    initialAvatarId: String,
    onComplete: (name: String, age: Int, avatarId: String) -> Unit
) {
    var name by remember { mutableStateOf(if (initialName == "بطل فَكِّر") "" else initialName) }
    var age by remember { mutableIntStateOf(initialAge.coerceIn(6, 80)) }
    var selectedAvatar by remember { mutableStateOf(initialAvatarId) }
    val ageGroup = AgeGroup.fromAge(age)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Calm, focused brand greeting
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FakkirLogo(size = 72.dp)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "أهلاً بك في فَكِّر",
                        style = MaterialTheme.typography.headlineLarge,
                        color = GoldLight,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "أعدّ ملفك الشخصي لتتناسب الأسئلة والتجربة مع عمرك وأسلوبك.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Player name input
            item {
                LuxuryCard(
                    backgroundColor = NavySurface,
                    borderColor = HairlineBorder
                ) {
                    Text(
                        text = "اسمك في اللعبة",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) name = it },
                        placeholder = { Text("مثلاً: محمد، سارة، أحمد", color = TextSecondary.copy(alpha = 0.7f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedContainerColor = NavyDeep,
                            unfocusedContainerColor = NavyDeep
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "سيُستخدم اسمك في عبارات التشجيع والثناء عند إنهاء المراحل.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Age picker driving question difficulty adaptation
            item {
                LuxuryCard(
                    backgroundColor = NavySurface,
                    borderColor = HairlineBorder
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "العمر",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "الفئة: ${ageGroup.labelAr} (${ageGroup.rangeAr})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = GoldLight
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { if (age > 6) age-- },
                                color = NavyCard,
                                border = BorderStroke(1.dp, HairlineBorder),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Remove, contentDescription = "إنقاص العمر", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "$age",
                                style = MaterialTheme.typography.headlineMedium,
                                color = GoldLight,
                                modifier = Modifier.width(48.dp),
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable { if (age < 80) age++ },
                                color = NavyCard,
                                border = BorderStroke(1.dp, HairlineBorder),
                                shape = CircleShape
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "زيادة العمر", tint = TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Slider(
                        value = age.toFloat(),
                        onValueChange = { age = it.toInt().coerceIn(6, 80) },
                        valueRange = 6f..80f,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldLight,
                            activeTrackColor = LuxuryGold,
                            inactiveTrackColor = NavyDeep
                        )
                    )
                    Text(
                        text = ageGroup.descriptionAr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // 3D Character Avatar Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر شخصيتك ثلاثية الأبعاد",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    CHARACTER_AVATARS_3D.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { avatar ->
                                val isSelected = selectedAvatar == avatar.id
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedAvatar = avatar.id },
                                    shape = RoundedCornerShape(16.dp),
                                    color = NavySurface,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) LuxuryGold else HairlineBorder
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(NavyDeep)
                                        ) {
                                            Image(
                                                painter = painterResource(id = resolveCharacterAvatarRes(avatar.id)),
                                                contentDescription = avatar.titleAr,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(LuxuryGold),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = "مختار",
                                                        tint = NavyDeep,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = avatar.titleAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isSelected) GoldLight else TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Text(
                        text = "يمكنك تعديل الاسم والعمر والشخصية في أي وقت من الإعدادات.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                GoldPrimaryButton(
                    text = "ابدأ رحلتك في فَكِّر",
                    onClick = {
                        val finalName = name.trim().ifEmpty { "بطل فَكِّر" }
                        onComplete(finalName, age, selectedAvatar)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
