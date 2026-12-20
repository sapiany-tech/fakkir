package com.alsabyani.fakkir.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import com.alsabyani.fakkir.ui.components.PlayerAvatarBadge
import com.alsabyani.fakkir.ui.components.QuestionImageCard
import com.alsabyani.fakkir.ui.components.SecondaryActionButton
import com.alsabyani.fakkir.ui.components.StatInlineItem
import com.alsabyani.fakkir.ui.theme.AmberWarn
import com.alsabyani.fakkir.ui.theme.CrimsonError
import com.alsabyani.fakkir.ui.theme.ElectricBlueLight
import com.alsabyani.fakkir.ui.theme.EmeraldSuccess
import com.alsabyani.fakkir.ui.theme.GoldLight
import com.alsabyani.fakkir.ui.theme.HairlineBorder
import com.alsabyani.fakkir.ui.theme.LuxuryGold
import com.alsabyani.fakkir.ui.theme.NavyCard
import com.alsabyani.fakkir.ui.theme.NavyDeep
import com.alsabyani.fakkir.ui.theme.NavySurface
import com.alsabyani.fakkir.ui.theme.TextPrimary
import com.alsabyani.fakkir.ui.theme.TextSecondary
import com.alsabyani.fakkir.ui.viewmodel.MultiplayerUiState

@Composable
fun MultiplayerScreen(
    mp: MultiplayerUiState,
    status: ConnectionStatus,
    detail: String,
    playerName: String,
    myAvatarId: String,
    onRefreshIps: () -> Unit,
    onStartAutoScan: () -> Unit,
    onStopAutoScan: () -> Unit,
    onUpdateConfig: (MatchConfig) -> Unit,
    onHostRoom: () -> Unit,
    onDiscoverHosts: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartMatch: () -> Unit,
    onSubmitAnswer: (String) -> Unit,
    onDisconnect: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Keep screen awake during Hotspot lobby & duels so Android never suspends Wi-Fi sockets
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onStartAutoScan()
        onDispose {
            onStopAutoScan()
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(Unit) { onRefreshIps() }

    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(
            title = "تحدي الأصدقاء",
            onBack = {
                onDisconnect()
                onBack()
            }
        )

        when {
            mp.activeQuestion != null -> {
                HotspotActiveMatchView(
                    mp = mp,
                    playerName = playerName,
                    myAvatarId = myAvatarId,
                    onSubmitAnswer = onSubmitAnswer
                )
            }
            mp.winnerName != null -> {
                HotspotMatchSummaryView(
                    mp = mp,
                    playerName = playerName,
                    myAvatarId = myAvatarId,
                    onRematch = onStartMatch,
                    onLeave = {
                        onDisconnect()
                        onBack()
                    }
                )
            }
            else -> {
                HotspotLobbyView(
                    mp = mp,
                    status = status,
                    detail = detail,
                    playerName = playerName,
                    myAvatarId = myAvatarId,
                    onUpdateConfig = onUpdateConfig,
                    onHostRoom = onHostRoom,
                    onDiscoverHosts = onDiscoverHosts,
                    onJoinRoom = onJoinRoom,
                    onStartMatch = onStartMatch
                )
            }
        }
    }
}

@Composable
private fun HotspotActiveMatchView(
    mp: MultiplayerUiState,
    playerName: String,
    myAvatarId: String,
    onSubmitAnswer: (String) -> Unit
) {
    val q = mp.activeQuestion ?: return
    val isMyTurn = mp.config.duelMode == DuelMode.DIRECT ||
        (mp.isHost && mp.turnOwner == "HOST") ||
        (!mp.isHost && mp.turnOwner == "GUEST")
    val hostAvatar = if (mp.isHost) myAvatarId else mp.opponentAvatarId
    val guestAvatar = if (!mp.isHost) myAvatarId else mp.opponentAvatarId
    val hostName = if (mp.isHost) playerName else mp.opponentName.ifEmpty { "المضيف" }
    val guestName = if (!mp.isHost) playerName else mp.opponentName.ifEmpty { "الصديق" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "scoreboard") {
            LuxuryCard(backgroundColor = NavySurface, borderColor = LuxuryGold.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        PlayerAvatarBadge(avatarId = hostAvatar, size = 42.dp, borderWidth = 1.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(hostName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1)
                        Text("${mp.hostScore}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = GoldLight)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("السؤال", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("${mp.roundIndex + 1}/${mp.config.questionCount}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        PlayerAvatarBadge(avatarId = guestAvatar, size = 42.dp, borderWidth = 1.dp, borderColor = ElectricBlueLight)
                        Spacer(Modifier.height(4.dp))
                        Text(guestName, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, maxLines = 1)
                        Text("${mp.guestScore}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ElectricBlueLight)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (mp.config.duelMode == DuelMode.DIRECT) "مواجهة مباشرة: أول إجابة صحيحة تكسب!" else if (isMyTurn) "دورك الآن — اختر إجابتك!" else "دور صديقك — انتظر قليلاً...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMyTurn) EmeraldSuccess else AmberWarn,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item(key = "question_${mp.roundIndex}_${q.questionId}") {
            LuxuryCard(backgroundColor = NavySurface, borderColor = HairlineBorder) {
                Text("${q.category.labelAr} · ${q.difficulty.labelAr}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                Spacer(Modifier.height(8.dp))
                if (!q.imageKey.isNullOrBlank()) {
                    QuestionImageCard(imageKey = q.imageKey, contentDescription = q.text)
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    text = q.text,
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        itemsIndexed(
            items = q.options,
            key = { idx, opt -> "opt_${mp.roundIndex}_${idx}_${opt.hashCode()}" }
        ) { _, opt ->
            val selected = mp.mySubmittedAnswer == opt
            val revealed = mp.roundResultReveal != null
            val isCorrect = revealed && opt == mp.roundResultReveal
            val border = when {
                isCorrect -> EmeraldSuccess
                selected && revealed && !isCorrect -> CrimsonError
                selected -> LuxuryGold
                else -> HairlineBorder
            }
            val bg = when {
                isCorrect -> EmeraldSuccess.copy(alpha = 0.2f)
                selected -> NavyCard
                else -> NavySurface
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = isMyTurn && mp.mySubmittedAnswer == null && !revealed) { onSubmitAnswer(opt) },
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.5.dp, border)
            ) {
                Text(
                    text = opt,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        mp.roundResultReveal?.let { correct ->
            item(key = "reveal_${mp.roundIndex}") {
                LuxuryCard(backgroundColor = NavySurface, borderColor = EmeraldSuccess) {
                    Text(
                        text = "الإجابة الصحيحة: $correct",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldSuccess,
                        fontWeight = FontWeight.Bold
                    )
                    mp.explanationReveal?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun HotspotMatchSummaryView(
    mp: MultiplayerUiState,
    playerName: String,
    myAvatarId: String,
    onRematch: () -> Unit,
    onLeave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlayerAvatarBadge(avatarId = myAvatarId, size = 72.dp, borderWidth = 2.dp)
            PlayerAvatarBadge(avatarId = mp.opponentAvatarId, size = 72.dp, borderWidth = 2.dp, borderColor = ElectricBlueLight)
        }
        Spacer(Modifier.height(16.dp))
        Text("انتهت المباراة!", style = MaterialTheme.typography.headlineMedium, color = GoldLight)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (mp.winnerName == "تعادل") "تعادل رائع بينكما!" else "الفائز: ${mp.winnerName}",
            style = MaterialTheme.typography.headlineLarge,
            color = EmeraldSuccess,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        LuxuryCard(backgroundColor = NavySurface, borderColor = HairlineBorder, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatInlineItem(if (mp.isHost) playerName else mp.opponentName.ifEmpty { "المضيف" }, "${mp.hostScore}", GoldLight)
                StatInlineItem(if (!mp.isHost) playerName else mp.opponentName.ifEmpty { "الصديق" }, "${mp.guestScore}", ElectricBlueLight)
            }
        }
        Spacer(Modifier.height(20.dp))
        if (mp.isHost) {
            GoldPrimaryButton(text = "العب مجدداً", icon = Icons.Default.Refresh, onClick = onRematch, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
        }
        SecondaryActionButton(text = "العودة للرئيسية", onClick = onLeave, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun HotspotLobbyView(
    mp: MultiplayerUiState,
    status: ConnectionStatus,
    detail: String,
    playerName: String,
    myAvatarId: String,
    onUpdateConfig: (MatchConfig) -> Unit,
    onHostRoom: () -> Unit,
    onDiscoverHosts: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onStartMatch: () -> Unit
) {
    var showManualIp by remember { mutableStateOf(false) }
    var manualIp by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Simple 2-line kid-friendly guide
        item(key = "guide") {
            LuxuryCard(backgroundColor = NavySurface, borderColor = HairlineBorder) {
                Text(
                    text = "كيف تلعبان معاً بدون إنترنت؟",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldLight
                )
                Spacer(Modifier.height(6.dp))
                Text("1. يشغّل الأول نقطة الاتصال (Hotspot) ويضغط «إنشاء غرفة».", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text("2. يتصل الثاني بالشبكة وستظهر غرفة صديقه تلقائياً بضغطة واحدة.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
        }

        // Error or Connection banner
        mp.matchError?.let { err ->
            item(key = "err") {
                LuxuryCard(backgroundColor = NavySurface, borderColor = CrimsonError.copy(alpha = 0.7f)) {
                    Text(err, style = MaterialTheme.typography.bodyMedium, color = CrimsonError, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (status != ConnectionStatus.IDLE) {
            item(key = "status") {
                val color = when (status) {
                    ConnectionStatus.CONNECTED -> EmeraldSuccess
                    ConnectionStatus.RECONNECTING -> AmberWarn
                    ConnectionStatus.ERROR -> CrimsonError
                    else -> GoldLight
                }
                LuxuryCard(backgroundColor = NavySurface, borderColor = color.copy(alpha = 0.65f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (status == ConnectionStatus.CONNECTED) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(22.dp))
                        } else if (status == ConnectionStatus.HOSTING_WAITING || status == ConnectionStatus.CONNECTING) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = GoldLight)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(status.labelAr, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
                            if (detail.isNotBlank()) {
                                Text(detail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }

                    if (mp.isHost && status == ConnectionStatus.CONNECTED) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            PlayerAvatarBadge(avatarId = myAvatarId, size = 38.dp, borderWidth = 1.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(playerName, color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text("  ×  ", color = GoldLight, fontWeight = FontWeight.Bold)
                            PlayerAvatarBadge(avatarId = mp.opponentAvatarId, size = 38.dp, borderWidth = 1.dp, borderColor = ElectricBlueLight)
                            Spacer(Modifier.width(8.dp))
                            Text(mp.opponentName.ifEmpty { "صديقك" }, color = TextPrimary, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        GoldPrimaryButton(
                            text = "ابدأ التحدي الآن!",
                            icon = Icons.Default.PlayArrow,
                            onClick = onStartMatch,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // AUTO-DISCOVERED ROOMS (Always active — zero IP typing needed!)
        item(key = "rooms") {
            LuxuryCard(backgroundColor = NavySurface, borderColor = LuxuryGold.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الغرف القريبة (تلقائي)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                    if (mp.isScanning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = GoldLight)
                            Spacer(Modifier.width(6.dp))
                            Text("جارٍ البحث...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    } else {
                        TextButton(onClick = onDiscoverHosts) {
                            Text("تحديث", color = GoldLight)
                        }
                    }
                }

                if (mp.discoveredHosts.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "تأكد أنكما على نفس الشبكة وأن صديقك ضغط «إنشاء غرفة»، وستظهر غرفته هنا تلقائياً.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    mp.discoveredHosts.forEach { host ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onJoinRoom(host.ipAddress) },
                            shape = RoundedCornerShape(14.dp),
                            color = NavyCard,
                            border = BorderStroke(1.2.dp, LuxuryGold.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatarBadge(avatarId = host.avatarId, size = 46.dp, borderWidth = 1.5.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("غرفة ${host.hostName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text("اضغط للانضمام فوراً", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                                    }
                                }
                                Icon(Icons.Default.PlayArrow, contentDescription = "انضمام", tint = GoldLight, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }

        // HOST ROOM CARD
        item(key = "host") {
            LuxuryCard(backgroundColor = NavySurface, borderColor = HairlineBorder) {
                Text("أو أنشئ غرفتك ليظهر اسمك لصديقك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(Modifier.height(10.dp))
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(Difficulty.EASY, Difficulty.MEDIUM, Difficulty.HARD).forEach { diff ->
                        val active = mp.config.difficulty == diff
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onUpdateConfig(mp.config.copy(difficulty = diff)) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) NavyCard else NavyDeep,
                            border = BorderStroke(1.dp, if (active) LuxuryGold else HairlineBorder)
                        ) {
                            Text(diff.labelAr, color = if (active) GoldLight else TextSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GoldPrimaryButton(
                    text = if (mp.isHost && status == ConnectionStatus.HOSTING_WAITING) "الغرفة مفتوحة — إعادة بثها" else "إنشاء غرفة جديدة",
                    icon = Icons.Default.WifiTethering,
                    onClick = onHostRoom,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // OPTIONAL HIDDEN FALLBACK (so kids never see confusing IP numbers unless needed)
        item(key = "fallback") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { showManualIp = !showManualIp }) {
                    Text(
                        text = if (showManualIp) "إخفاء الإدخال اليدوي" else "لم تظهر الغرفة؟ إدخال عنوان IP يدوياً (اختياري)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                AnimatedVisibility(visible = showManualIp) {
                    LuxuryCard(backgroundColor = NavySurface, borderColor = HairlineBorder) {
                        if (mp.localIps.isNotEmpty()) {
                            Text("عنوان هذا الجهاز: ${mp.localIps.first()}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = manualIp,
                            onValueChange = { manualIp = it },
                            label = { Text("عنوان IP الخاص بصاحب الغرفة") },
                            placeholder = { Text("مثلاً: 192.168.43.1") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = LuxuryGold,
                                unfocusedBorderColor = HairlineBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        SecondaryActionButton(
                            text = "اتصال بالعنوان اليدوي",
                            onClick = { onJoinRoom(manualIp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
