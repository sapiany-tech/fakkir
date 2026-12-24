package com.alsabyani.fakkir.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.db.PlayerProfileEntity
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.alsabyani.fakkir.data.model.AchievementItem
import com.alsabyani.fakkir.data.model.AgeGroup
import com.alsabyani.fakkir.data.model.AvatarOption
import com.alsabyani.fakkir.data.model.CHARACTER_AVATARS_3D
import com.alsabyani.fakkir.data.model.DEFAULT_AVATARS
import com.alsabyani.fakkir.data.prefs.GameSettings
import com.alsabyani.fakkir.ui.components.FakkirLogo
import com.alsabyani.fakkir.ui.components.FakkirTopBar
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.components.PlayerAvatarBadge
import com.alsabyani.fakkir.ui.components.SecondaryActionButton
import com.alsabyani.fakkir.ui.components.StatInlineItem
import com.alsabyani.fakkir.ui.components.resolveCharacterAvatarRes
import com.alsabyani.fakkir.ui.theme.CrimsonError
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

@Composable
fun RewardsScreen(
    profile: PlayerProfileEntity,
    onSelectAvatar: (AvatarOption) -> Unit,
    onBack: () -> Unit
) {
    val unlocked = remember(profile.unlockedAvatarsCsv) {
        profile.unlockedAvatarsCsv.split(',').filter { it.isNotBlank() }.toSet()
    }
    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(title = "المكافآت والشخصيات", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.5f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatInlineItem("العملات الذهبية", "${profile.coins}", GoldLight)
                        StatInlineItem("النجوم", "${profile.totalStars}", LuxuryGold)
                        StatInlineItem("اللقب النشط", profile.activeTitle, ElectricBlue)
                    }
                }
            }
            items(DEFAULT_AVATARS) { avatar ->
                val isOwned = avatar.id in unlocked
                val isActive = profile.avatarId == avatar.id
                LuxuryCard(
                    borderColor = if (isActive) LuxuryGold else HairlineBorder,
                    onClick = { onSelectAvatar(avatar) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(avatar.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    isActive -> "مفعّل حالياً"
                                    isOwned -> "مملوك — اضغط للتفعيل"
                                    else -> "التكلفة: ${avatar.unlockCost} عملة ذهبية"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isActive) EmeraldSuccess else GoldLight
                            )
                        }
                        if (isActive) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
            item {
                Text("لا توجد مشتريات بأموال حقيقية أو إعلانات — كل المكافآت تُكتسب باللعب.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    items: List<AchievementItem>,
    onClaim: (AchievementItem) -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(title = "الإنجازات والأوسمة", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { it.id }) { item ->
                val ratio = (item.current.toFloat() / item.target.coerceAtLeast(1)).coerceIn(0f, 1f)
                LuxuryCard(borderColor = if (item.unlocked) LuxuryGold.copy(alpha = 0.65f) else HairlineBorder) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("+${item.rewardCoins} عملة", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(item.descriptionAr, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (item.unlocked) EmeraldSuccess else ElectricBlue,
                        trackColor = NavyDeep
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${minOf(item.current, item.target)} / ${item.target}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        if (item.claimed) {
                            Text("تم الاستلام", style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess, fontWeight = FontWeight.Bold)
                        } else if (item.unlocked) {
                            GoldPrimaryButton("استلام المكافأة", onClick = { onClaim(item) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileScreen(
    profile: PlayerProfileEntity,
    avatarId: String,
    ageGroup: AgeGroup,
    questionCount: Int,
    importMessage: String?,
    onSaveName: (String) -> Unit,
    onImportJson: (String) -> Unit,
    onClearImportMessage: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var nameDraft by remember(profile.playerName) { mutableStateOf(profile.playerName) }
    val totalAns = profile.correctAnswers + profile.wrongAnswers
    val accuracy = if (totalAns > 0) ((profile.correctAnswers * 100) / totalAns) else 0

    val jsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        try {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            if (!content.isNullOrBlank()) onImportJson(content)
        } catch (_: Exception) {
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(title = "الملف الشخصي والإحصائيات", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.5f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        PlayerAvatarBadge(avatarId = avatarId, size = 60.dp, borderWidth = 1.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(profile.playerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("الفئة العمرية: ${ageGroup.labelAr} (${ageGroup.rangeAr})", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        }
                    }
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("اسم اللاعب المحلي") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton("حفظ الاسم", onClick = { onSaveName(nameDraft) }, modifier = Modifier.fillMaxWidth())
                }
            }
            item {
                LuxuryCard {
                    Text("الإحصائيات المحفوظة محلياً", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldLight)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatInlineItem("المستوى", "${profile.level}", GoldLight)
                        StatInlineItem("نسبة الدقة", "$accuracy%", EmeraldSuccess)
                        StatInlineItem("أفضل سلسلة", "${profile.bestStreak}", ElectricBlue)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatInlineItem("تحدي البقاء", "${profile.survivalBest}", GoldLight)
                        StatInlineItem("تحدي الدقيقة", "${profile.minuteBest}", ElectricBlue)
                        StatInlineItem("فوز ثنائي", "${profile.multiplayerWins}", EmeraldSuccess)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatInlineItem("صحيحة", "${profile.correctAnswers}", EmeraldSuccess)
                        StatInlineItem("خاطئة", "${profile.wrongAnswers}", CrimsonError)
                        StatInlineItem("فوز AI", "${profile.aiWins}", GoldLight)
                    }
                }
            }
            item {
                LuxuryCard(borderColor = ElectricBlue.copy(alpha = 0.45f)) {
                    Text("توسيع بنك الأسئلة دون إنترنت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text("العدد الفعلي الموثّق حالياً في قاعدة البيانات: $questionCount سؤال.", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    Text("يمكنك استيراد حزم أسئلة JSON إضافية محلياً مع التحقق الآلي ومنع التكرار.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    SecondaryActionButton(
                        text = "استيراد حزمة أسئلة JSON",
                        icon = Icons.Default.UploadFile,
                        onClick = { jsonPicker.launch(arrayOf("application/json", "text/plain")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    importMessage?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = EmeraldSuccess)
                        TextButton(onClick = onClearImportMessage) { Text("إخفاء الرسالة", color = GoldLight) }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    playerName: String,
    settings: GameSettings,
    usedHistoryCount: Int = 0,
    totalQuestionCount: Int = 0,
    onSavePlayerProfile: (name: String, age: Int, avatarId: String) -> Unit,
    onUpdate: ((GameSettings) -> GameSettings) -> Unit,
    onResetUsedHistory: () -> Unit = {},
    onResetSettings: () -> Unit,
    onClearPlayerData: () -> Unit,
    onBack: () -> Unit
) {
    var showPrivacy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetHistoryConfirm by remember { mutableStateOf(false) }
    var nameDraft by remember(playerName) { mutableStateOf(playerName) }
    var ageDraft by remember(settings.playerAge) { mutableIntStateOf(settings.playerAge.coerceIn(6, 80)) }
    var avatarDraft by remember(settings.characterAvatarId) { mutableStateOf(settings.characterAvatarId) }
    val draftAgeGroup = AgeGroup.fromAge(ageDraft)

    Column(modifier = Modifier.fillMaxSize().background(NavyDeep)) {
        FakkirTopBar(title = "الإعدادات", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Editable player name, age (question difficulty adaptation), and 3D character
            item {
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                    Text(
                        text = "ملف اللاعب والشخصية ثلاثية الأبعاد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { if (it.length <= 24) nameDraft = it },
                        label = { Text("اسم اللاعب") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("العمر: $ageDraft سنة", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text("الفئة: ${draftAgeGroup.labelAr}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    }
                    Slider(
                        value = ageDraft.toFloat(),
                        onValueChange = { ageDraft = it.toInt().coerceIn(6, 80) },
                        valueRange = 6f..80f
                    )
                    Text(draftAgeGroup.descriptionAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Text("اختر شخصيتك", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CHARACTER_AVATARS_3D.forEach { avatar ->
                            val selected = avatarDraft == avatar.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { avatarDraft = avatar.id },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) LuxuryGold else HairlineBorder,
                                            shape = CircleShape
                                        )
                                ) {
                                    Image(
                                        painter = painterResource(id = resolveCharacterAvatarRes(avatar.id)),
                                        contentDescription = avatar.titleAr,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = avatar.titleAr,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) GoldLight else TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    GoldPrimaryButton(
                        text = "حفظ تعديلات اللاعب",
                        onClick = { onSavePlayerProfile(nameDraft, ageDraft, avatarDraft) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                LuxuryCard {
                    ToggleRow("الموسيقى التصويرية", settings.musicEnabled) { checked -> onUpdate { it.copy(musicEnabled = checked) } }
                    ToggleRow("المؤثرات الصوتية", settings.sfxEnabled) { checked -> onUpdate { it.copy(sfxEnabled = checked) } }
                    ToggleRow("الاهتزاز التفاعلي", settings.vibrationEnabled) { checked -> onUpdate { it.copy(vibrationEnabled = checked) } }
                    ToggleRow("رسائل التشجيع والثناء التلقائية", settings.showPraiseBanner) { checked -> onUpdate { it.copy(showPraiseBanner = checked) } }
                    ToggleRow("تخفيف المؤثرات البصرية", settings.reduceEffects) { checked -> onUpdate { it.copy(reduceEffects = checked) } }
                    ToggleRow("تقليل الحركة", settings.reduceMotion) { checked -> onUpdate { it.copy(reduceMotion = checked) } }
                    Spacer(Modifier.height(8.dp))
                    Text("مستوى الصوت: ${(settings.volume * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.volume,
                        onValueChange = { v -> onUpdate { it.copy(volume = v) } }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("زمن السؤال الافتراضي: ${settings.questionSeconds} ثانية", style = MaterialTheme.typography.bodyMedium)
                    Slider(
                        value = settings.questionSeconds.toFloat(),
                        onValueChange = { v -> onUpdate { it.copy(questionSeconds = v.toInt()) } },
                        valueRange = 10f..45f
                    )
                }
            }
            item {
                LuxuryCard {
                    Text("إدارة البيانات والخصوصية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = GoldLight)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "سجل منع التكرار: تم عرض $usedHistoryCount من أصل $totalQuestionCount سؤال ولغز",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    SecondaryActionButton(
                        text = "إعادة ضبط سجل التكرار",
                        onClick = { showResetHistoryConfirm = true },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = RoyalPurple
                    )
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton("عرض سياسة الخصوصية", onClick = { showPrivacy = true }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton("إعادة الإعدادات الافتراضية", onClick = onResetSettings, modifier = Modifier.fillMaxWidth(), containerColor = NavyCard)
                    Spacer(Modifier.height(8.dp))
                    SecondaryActionButton("حذف جميع بيانات اللاعب", onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth(), containerColor = CrimsonError.copy(alpha = 0.8f))
                    Spacer(Modifier.height(8.dp))
                    Text("الإصدار 1.0.0 — Android Native (Kotlin / Jetpack Compose)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            title = { Text("سياسة الخصوصية") },
            text = { Text("تحترم لعبة فَكِّر – FAKKIR خصوصيتك بالكامل: لا يوجد تسجيل دخول، ولا Firebase، ولا إعلانات، ولا تحليلات خارجية، ولا جمع لبيانات المستخدمين أو الأطفال. جميع البيانات تحفظ محلياً على جهازك فقط. صلاحيات الشبكة مخصصة حصراً للمنافسة المحلية عبر Hotspot.") },
            confirmButton = { TextButton(onClick = { showPrivacy = false }) { Text("حسناً") } }
        )
    }

    if (showResetHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showResetHistoryConfirm = false },
            title = { Text("إعادة ضبط سجل التكرار") },
            text = { Text("سيتم تصفير قائمة الأسئلة والألغاز التي سبق عرضها فقط مع الاحتفاظ الكامل بالنجوم والعملات وتقدّم المراحل. هل تريد المتابعة؟") },
            confirmButton = {
                TextButton(onClick = {
                    showResetHistoryConfirm = false
                    onResetUsedHistory()
                }) { Text("نعم، أعد الضبط", color = GoldLight) }
            },
            dismissButton = {
                TextButton(onClick = { showResetHistoryConfirm = false }) { Text("إلغاء") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("تأكيد حذف البيانات") },
            text = { Text("هل أنت متأكد من حذف جميع المراحل المكتملة، العملات، النجوم، الإنجازات، والإحصائيات نهائياً من هذا الجهاز؟") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onClearPlayerData()
                }) { Text("نعم، احذف", color = CrimsonError) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val facebookUrl = "https://www.facebook.com/share/1FqGoWqQXH/"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, RoyalPurple.copy(alpha = 0.5f), NavyDeep)))
    ) {
        FakkirTopBar(title = "عن اللعبة", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    FakkirLogo(size = 96.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("فَكِّر – FAKKIR", style = MaterialTheme.typography.displayLarge, color = GoldLight)
                    Text("ليست مجرد أسئلة... إنها معركة العقول!", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                }
            }
            item {
                LuxuryCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                    Text(
                        "لعبة عربية تفاعلية تعمل دون إنترنت بالكامل، تجمع بين المسابقات الثقافية والدينية والرياضية والعلمية والألغاز الذهنية في رحلة مغامرة متدرجة عبر أكثر من 1000 مرحلة وتحديات ثنائية محلية عبر Hotspot.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            item {
                LuxuryCard(borderColor = ElectricBlue.copy(alpha = 0.5f)) {
                    Text("المطور", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    Text("عبدالمجيد الصبياني", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Developed by Abdulmajeed Al-Sabyani", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Text("المركز", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    Text("مركز الصبياني فون", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("لبرمجة وصيانة الأجهزة الذكية", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("الموقع", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    Text("المعرص – الشارع العام – أمام صيدلية دواكم المركزية.", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(16.dp))
                    GoldPrimaryButton(
                        text = "زيارة صفحة المطور",
                        icon = Icons.Default.OpenInBrowser,
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(facebookUrl))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
