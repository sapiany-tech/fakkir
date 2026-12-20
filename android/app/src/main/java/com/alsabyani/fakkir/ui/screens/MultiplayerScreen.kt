package com.alsabyani.fakkir.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.multiplayer.ConnectionStatus
import com.alsabyani.fakkir.multiplayer.DuelMode
import com.alsabyani.fakkir.multiplayer.MatchConfig
import com.alsabyani.fakkir.ui.components.FakkirTopBar
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.components.QuestionImageCard
import com.alsabyani.fakkir.ui.components.SecondaryActionButton
import com.alsabyani.fakkir.ui.components.StatInlineItem
import com.alsabyani.fakkir.ui.theme.AmberWarn
import com.alsabyani.fakkir.ui.theme.ElectricBlue
import com.alsabyani.fakkir.ui.theme.EmeraldSuccess
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.HairlineBorder
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.RoyalPurple
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary
import com.alsabyani.fakkir.ui.viewmodel.MultiplayerUiState

@Composable
fun MultiplayerScreen(
    mp: MultiplayerUiState,
    status: ConnectionStatus,
    detail: String,
    playerName: String,
    onRefreshIps: () -> Unit,
    onUpdateConfig: (MatchConfig) -> Unit,
    onHostRoom: () -> Unit,
    onDiscoverHosts: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartMatch: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit
) {
    var manualIp by remember { mutableStateOf("192.168.43.1") }

    LaunchedEffect(Unit) { onRefreshIps() }

    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(
            title = "تحدي الأصدقاء (Hotspot)",
            onBack = {
                onDisconnect()
                onBack()
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Connection status banner
            item {
                val color = when (status) {
                    ConnectionStatus.CONNECTED -> EmeraldSuccess
                    ConnectionStatus.RECONNECTING -> AmberWarn
                    ConnectionStatus.HOSTING_WAITING, ConnectionStatus.CONNECTING -> ElectricBlue
                    else -> TextSecondary
                }
                LuxuryCard(borderColor = color.copy(alpha = 0.65f)) {
                    Text("حالة الاتصال: ${status.labelAr}", style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
                    if (detail.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(detail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    if (mp.localIps.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("عنوان جهازك المحلي: ${mp.localIps.joinToString(" · ")}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    }
                }
            }

            // Active synchronized match screen
            if (mp.activeQuestion != null) {
                val q = mp.activeQuestion
                val isMyTurn = mp.config.duelMode == DuelMode.DIRECT ||
                    (mp.isHost && mp.turnOwner == "HOST") ||
                    (!mp.isHost && mp.turnOwner == "GUEST")

                item {
                    LuxuryCard(borderColor = LuxuryGold) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatInlineItem(if (mp.isHost) playerName else mp.opponentName.ifEmpty { "المضيف" }, "${mp.hostScore}", GoldLight)
                            StatInlineItem("الجولة", "${mp.roundIndex + 1}/${mp.config.questionCount}", TextPrimary)
                            StatInlineItem(if (!mp.isHost) playerName else mp.opponentName.ifEmpty { "الصديق" }, "${mp.guestScore}", ElectricBlue)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (mp.config.duelMode == DuelMode.DIRECT) "مواجهة مباشرة: أول إجابة صحيحة تكسب!" else if (isMyTurn) "دورك الآن — أجب!" else "دور الخصم — انتظر...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isMyTurn) EmeraldSuccess else AmberWarn,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    LuxuryCard {
                        Text("${q.category.labelAr} · ${q.difficulty.labelAr}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        Spacer(Modifier.height(8.dp))
                        if (!q.imageKey.isNullOrBlank()) {
                            QuestionImageCard(
                                imageKey = q.imageKey,
                                contentDescription = q.text
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        Text(q.text, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }

                items(q.options) { opt ->
                    val selected = mp.mySubmittedAnswer == opt
                    val revealed = mp.roundResultReveal != null
                    val border = when {
                        revealed && opt == mp.roundResultReveal -> EmeraldSuccess
                        selected -> LuxuryGold
                        else -> HairlineBorder
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isMyTurn && mp.mySubmittedAnswer == null && !revealed) { onSubmitAnswer(opt) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) RoyalPurple else NavyCard,
                        border = BorderStroke(1.5.dp, border)
                    ) {
                        Text(opt, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(14.dp))
                    }
                }

                mp.roundResultReveal?.let { correct ->
                    item {
                        LuxuryCard(borderColor = EmeraldSuccess) {
                            Text("الإجابة الصحيحة: $correct", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                            mp.explanationReveal?.takeIf { it.isNotBlank() }?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(it, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                return@LazyColumn
            }

            // Match End summary
            mp.winnerName?.let { winner ->
                item {
                    LuxuryCard(borderColor = LuxuryGold) {
                        Text("انتهت المباراة!", style = MaterialTheme.typography.headlineMedium, color = GoldLight, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(6.dp))
                        Text("الفائز: $winner", style = MaterialTheme.typography.headlineLarge, color = EmeraldSuccess, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            StatInlineItem("المضيف", "${mp.hostScore}", GoldLight)
                            StatInlineItem("الصديق", "${mp.guestScore}", ElectricBlue)
                        }
                    }
                }
            }

            // Hotspot step-by-step instructions
            item {
                LuxuryCard {
                    Text("تعليمات الربط المحلي دون إنترنت (Hotspot)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldLight)
                    Spacer(Modifier.height(6.dp))
                    Text("1. يشغّل المضيف نقطة الاتصال (Hotspot) من إعدادات الهاتف.", style = MaterialTheme.typography.bodyMedium)
                    Text("2. يتصل الصديق بشبكة الـ Wi-Fi الخاصة بالمضيف.", style = MaterialTheme.typography.bodyMedium)
                    Text("3. يضغط المضيف «إنشاء غرفة» ويضغط الصديق «بحث» أو يدخل عنوان IP يدوياً.", style = MaterialTheme.typography.bodyMedium)
                    Text("• لا تستخدم هذه الميزة أي بيانات إنترنت أو خوادم خارجية.", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                }
            }

            // Host settings + create room
            item {
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.4f)) {
                    Text("إعدادات المباراة (للمضيف)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        DuelMode.entries.forEach { mode ->
                            val active = mp.config.duelMode == mode
                            Surface(
                                modifier = Modifier.weight(1f).clickable { onUpdateConfig(mp.config.copy(duelMode = mode)) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) LuxuryGold else NavyDeep,
                                border = BorderStroke(1.dp, if (active) LuxuryGold else HairlineBorder)
                            ) {
                                Text(
                                    mode.labelAr,
                                    color = if (active) NavyDeep else TextPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).forEach { diff ->
                            val active = mp.config.difficulty == diff
                            Surface(
                                modifier = Modifier.weight(1f).clickable { onUpdateConfig(mp.config.copy(difficulty = diff)) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RoyalPurple else NavyDeep,
                                border = BorderStroke(1.dp, if (active) GoldLight else HairlineBorder)
                            ) {
                                Text(diff.labelAr, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GoldPrimaryButton("إنشاء غرفة", onClick = onHostRoom, icon = Icons.Default.WifiTethering, modifier = Modifier.weight(1f))
                        if (mp.isHost && status == ConnectionStatus.CONNECTED) {
                            SecondaryActionButton("بدء المباراة", onClick = onStartMatch, modifier = Modifier.weight(1f), containerColor = EmeraldSuccess)
                        }
                    }
                }
            }

            // Guest join: NSD/UDP discovery + manual IP fallback
            item {
                LuxuryCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                    Text("الانضمام إلى غرفة مضيف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton(
                        text = "البحث التلقائي عن الغرف (NSD / UDP)",
                        icon = Icons.Default.Search,
                        onClick = onDiscoverHosts,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (mp.discoveredHosts.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        mp.discoveredHosts.forEach { host ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onJoinRoom(host.ipAddress) },
                                shape = RoundedCornerShape(10.dp),
                                color = NavyDeep,
                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f))
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${host.hostName} (${host.via})", style = MaterialTheme.typography.bodyLarge)
                                    Text(host.ipAddress, color = GoldLight, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = manualIp,
                        onValueChange = { manualIp = it },
                        label = { Text("أو أدخل عنوان IP يدوياً") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    GoldPrimaryButton(
                        text = "اتصال بالمضيف",
                        onClick = { onJoinRoom(manualIp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
