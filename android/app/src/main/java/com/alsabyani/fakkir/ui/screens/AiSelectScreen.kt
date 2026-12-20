package com.alsabyani.fakkir.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.model.AiDifficulty
import com.alsabyani.fakkir.ui.components.FakkirTopBar
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.TextSecondary

@Composable
fun AiSelectScreen(
    onBack: () -> Unit,
    onStartAiMatch: (AiDifficulty) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(title = "اللعب ضد الكمبيوتر", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    "اختر مستوى الخصم الافتراضي. يجيب الكمبيوتر بشكل مستقل وفق دقة وسرعة تفكير واقعية دون معرفة إجابتك مسبقاً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            items(AiDifficulty.entries) { diff ->
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(diff.botNameAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("المستوى: ${diff.labelAr} · دقة تقريبية ${(diff.accuracy * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        }
                        Text("${diff.minThinkMs / 1000}–${diff.maxThinkMs / 1000} ث", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    GoldPrimaryButton(
                        text = "ابدأ التحدي ضد ${diff.labelAr}",
                        onClick = { onStartAiMatch(diff) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
