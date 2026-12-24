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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alsabyani.fakkir.data.model.GameMode
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.QuestionType
import com.alsabyani.fakkir.domain.QuestionEngine
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.zIndex
import com.alsabyani.fakkir.ui.components.FakkirMascot
import com.alsabyani.fakkir.ui.components.FakkirTopBar
import com.alsabyani.fakkir.ui.components.GoldPrimaryButton
import com.alsabyani.fakkir.ui.components.LuxuryCard
import com.alsabyani.fakkir.ui.components.MascotMood
import com.alsabyani.fakkir.ui.components.MiniCrosswordBoard
import com.alsabyani.fakkir.ui.components.PlayerAvatarBadge
import com.alsabyani.fakkir.ui.components.PraiseToastBanner
import com.alsabyani.fakkir.ui.components.QuestionImageCard
import com.alsabyani.fakkir.ui.components.ScrambledLettersStrip
import com.alsabyani.fakkir.ui.components.SecondaryActionButton
import com.alsabyani.fakkir.ui.components.StatInlineItem
import com.alsabyani.fakkir.ui.components.WordMatchPuzzleBoard
import com.alsabyani.fakkir.ui.theme.AmberWarn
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
import com.alsabyani.fakkir.ui.viewmodel.ActiveQuizState

@Composable
fun QuizScreen(
    state: ActiveQuizState,
    playerName: String,
    avatarId: String,
    praiseMessage: String?,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onAnswer: (String) -> Unit,
    onNext: () -> Unit,
    onLifeline: (LifelineType) -> Unit,
    onRetry: () -> Unit,
    onNextStage: (() -> Unit)? = null
) {
    var openText by remember(state.currentIndex) { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, NavyCard.copy(alpha = 0.45f), NavyDeep)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            val headerTitle = when (state.mode) {
                GameMode.STAGE_JOURNEY -> "المرحلة ${state.stageNumber}"
                else -> state.mode.labelAr
            }
            FakkirTopBar(
                title = headerTitle,
                onBack = onBack,
                trailing = {
                    Text(
                        text = "${state.timeLeftSec} ث",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.timeLeftSec <= 5) CrimsonError else GoldLight,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )

            if (state.isFinished) {
                QuizSummaryView(
                    state = state,
                    playerName = playerName,
                    avatarId = avatarId,
                    reduceMotion = reduceMotion,
                    onNext = onBack,
                    onRetry = onRetry,
                    onNextStage = onNextStage
                )
                return@Column
            }

        val q = state.currentQuestion
        if (q == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("جارٍ تجهيز الأسئلة...", style = MaterialTheme.typography.titleMedium)
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Progress & Score header
            item {
                LuxuryCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatInlineItem("النقاط", "${state.score}", GoldLight)
                        if (state.mode == GameMode.STAGE_JOURNEY && state.questions.size == 1) {
                            StatInlineItem("المرحلة", "${state.stageNumber}/1000", TextPrimary)
                        } else {
                            StatInlineItem("السؤال", "${state.currentIndex + 1}/${state.questions.size}", TextPrimary)
                        }
                        StatInlineItem("السلسلة", "${state.currentStreak}", EmeraldSuccess)
                        if (state.mode == GameMode.VS_AI) {
                            StatInlineItem(state.aiDifficulty.botNameAr, "${state.aiScore}", ElectricBlue)
                        }
                    }
                    if (state.mode == GameMode.VS_AI && state.aiStatusText.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(state.aiStatusText, style = MaterialTheme.typography.bodyMedium, color = ElectricBlue, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ((state.currentIndex + 1).toFloat() / state.questions.size.coerceAtLeast(1)) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = LuxuryGold,
                        trackColor = NavyDeep
                    )
                }
            }

            // Clear notice shown ONLY when the entire unseen question bank has been exhausted
            if (!state.exhaustionNotice.isNullOrBlank()) {
                item {
                    LuxuryCard(
                        borderColor = AmberWarn.copy(alpha = 0.7f),
                        backgroundColor = AmberWarn.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = state.exhaustionNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Question Card adapted by type
            item {
                val isAyah = q.type == QuestionType.COMPLETE_AYAH
                LuxuryCard(
                    borderColor = if (isAyah) GoldLight.copy(alpha = 0.7f) else HairlineBorder,
                    backgroundColor = if (isAyah) RoyalPurple.copy(alpha = 0.65f) else NavyCard
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${q.category.labelAr} · ${q.type.labelAr}", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        Text(q.difficulty.labelAr, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (!q.imageKey.isNullOrBlank()) {
                        QuestionImageCard(
                            imageKey = q.imageKey,
                            contentDescription = q.text
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(
                        text = q.text,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Structured helper note for proverbs and logic puzzles when available
                    val proverbStart = q.payload?.proverbStart
                    if (q.type == QuestionType.PROVERB && !proverbStart.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "« $proverbStart »",
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldLight,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val scrambled = q.payload?.scrambledLetters.orEmpty()
                    if (q.type == QuestionType.SCRAMBLED_WORD && scrambled.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        ScrambledLettersStrip(letters = scrambled)
                    }
                    if (q.type == QuestionType.ODD_ONE_OUT) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "ثلاثة خيارات تنتمي لمجموعة واحدة — اكتشف الدخيل بينها",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (q.type == QuestionType.SEQUENCE_PATTERN) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "تحدّي الأنماط: استنتج القاعدة الرياضية للحد التالي",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricBlue,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val logicSteps = q.payload?.logicSteps.orEmpty()
                    if (q.type == QuestionType.LOGIC_PUZZLE && logicSteps.isNotEmpty() && state.hintText != null) {
                        Spacer(Modifier.height(8.dp))
                        logicSteps.forEach { step ->
                            Text("· $step", style = MaterialTheme.typography.bodyMedium, color = ElectricBlue)
                        }
                    }
                    state.hintText?.let {
                        Spacer(Modifier.height(8.dp))
                        Text("تلميح: $it", style = MaterialTheme.typography.bodyMedium, color = AmberWarn)
                    }
                    state.revealedLetterHint?.let {
                        Spacer(Modifier.height(6.dp))
                        Text("كشف الحرف الأول: $it", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    }
                    state.toastMessage?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                    }
                }
            }

            // Specialized interactive puzzle boards with automatic safe MCQ fallback if payload is incomplete
            val useWordMatchBoard = q.type == QuestionType.WORD_MATCH && q.hasValidWordMatchPayload()
            val useCrosswordBoard = q.type == QuestionType.MINI_CROSSWORD && q.hasValidCrosswordPayload()

            if (useWordMatchBoard) {
                item {
                    WordMatchPuzzleBoard(
                        questionKey = "${state.stageNumber}_${state.currentIndex}_${q.id}",
                        pairs = q.payload!!.pairs,
                        correctAnswerToken = q.correctAnswer,
                        locked = state.feedbackCorrect != null,
                        onCompleted = { token -> onAnswer(token) }
                    )
                }
            } else if (useCrosswordBoard) {
                item {
                    MiniCrosswordBoard(
                        questionKey = "${state.stageNumber}_${state.currentIndex}_${q.id}",
                        gridSize = q.payload!!.crosswordSize,
                        gridRows = q.payload.crosswordGrid,
                        clues = q.payload.crosswordClues,
                        fallbackOptions = state.currentOptions,
                        correctAnswerToken = q.correctAnswer,
                        locked = state.feedbackCorrect != null,
                        onCompleted = { token -> onAnswer(token) }
                    )
                }
            } else if (state.currentOptions.isEmpty()) {
                item {
                    OutlinedTextField(
                        value = openText,
                        onValueChange = { openText = it },
                        label = { Text("اكتب إجابتك هنا") },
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
                    GoldPrimaryButton(
                        text = "اعتماد الإجابة",
                        onClick = { onAnswer(openText) },
                        enabled = openText.isNotBlank() && state.feedbackCorrect == null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                items(state.currentOptions) { opt ->
                    val eliminated = opt in state.eliminatedOptions
                    val isSelected = state.selectedAnswer == opt
                    val isCorrectOpt = opt == q.correctAnswer
                    val revealed = state.feedbackCorrect != null
                    val border = when {
                        revealed && isCorrectOpt -> EmeraldSuccess
                        revealed && isSelected && !isCorrectOpt -> CrimsonError
                        isSelected -> LuxuryGold
                        else -> HairlineBorder
                    }
                    val bg = when {
                        revealed && isCorrectOpt -> EmeraldSuccess.copy(alpha = 0.18f)
                        revealed && isSelected && !isCorrectOpt -> CrimsonError.copy(alpha = 0.18f)
                        eliminated -> NavyDeep.copy(alpha = 0.45f)
                        else -> NavyCard
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !eliminated && !revealed) { onAnswer(opt) },
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(1.5.dp, border)
                    ) {
                        Text(
                            text = if (eliminated) "—" else opt,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (eliminated) TextSecondary.copy(alpha = 0.4f) else TextPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 15.dp, horizontal = 12.dp)
                        )
                    }
                }
            }

            // Lifelines bar
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LifelineType.entries) { life ->
                        val allowed = QuestionEngine.isLifelineAllowed(life, q)
                        val used = life in state.usedLifelines
                        Surface(
                            modifier = Modifier.clickable(enabled = allowed && !used && state.feedbackCorrect == null) { onLifeline(life) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (used || !allowed) NavyDeep.copy(alpha = 0.5f) else RoyalPurple,
                            border = BorderStroke(1.dp, if (used || !allowed) HairlineBorder else LuxuryGold.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(life.labelAr, style = MaterialTheme.typography.bodyMedium, color = if (used || !allowed) TextSecondary else TextPrimary)
                                Text("${life.costCoins} عملة", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                            }
                        }
                    }
                }
            }

            // Explanation / Source & Next button
            if (state.showExplanation && state.feedbackCorrect != null) {
                item {
                    LuxuryCard(
                        borderColor = if (state.feedbackCorrect) EmeraldSuccess else CrimsonError
                    ) {
                        Text(
                            text = if (state.feedbackCorrect) "أحسنت! إجابة صحيحة" else "الإجابة الصحيحة: ${q.correctAnswer}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (state.feedbackCorrect) EmeraldSuccess else CrimsonError
                        )
                        q.explanation?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.bodyLarge)
                        }
                        q.source?.let {
                            Spacer(Modifier.height(4.dp))
                            Text("المصدر: $it", style = MaterialTheme.typography.bodyMedium, color = GoldLight)
                        }
                        Spacer(Modifier.height(12.dp))
                        GoldPrimaryButton(
                            text = if (state.currentIndex + 1 >= state.questions.size) "عرض النتيجة" else "السؤال التالي",
                            onClick = onNext,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        }

        // Floating temporary motivational banner
        PraiseToastBanner(
            visible = state.isFinished && !praiseMessage.isNullOrBlank(),
            message = praiseMessage,
            avatarId = avatarId,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .zIndex(5f)
        )
    }
}

@Composable
private fun QuizSummaryView(
    state: ActiveQuizState,
    playerName: String,
    avatarId: String,
    reduceMotion: Boolean,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onNextStage: (() -> Unit)? = null
) {
    val mood = if (state.earnedStars >= 1 || state.score >= state.aiScore) MascotMood.CELEBRATING else MascotMood.WRONG
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PlayerAvatarBadge(avatarId = avatarId, size = 76.dp, borderWidth = 2.dp)
            FakkirMascot(mood = mood, reduceMotion = reduceMotion, size = 76.dp)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = when (state.mode) {
                GameMode.STAGE_JOURNEY -> if (state.earnedStars >= 1) "أحسنت يا $playerName! اكتملت المرحلة ${state.stageNumber}" else "حاول مجدداً يا $playerName"
                GameMode.VS_AI -> if (state.score >= state.aiScore) "انتصرت يا $playerName!" else "فاز ${state.aiDifficulty.botNameAr}"
                else -> "ملخص الجولة"
            },
            style = MaterialTheme.typography.headlineMedium,
            color = GoldLight,
            textAlign = TextAlign.Center
        )
        if (state.mode == GameMode.STAGE_JOURNEY) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { idx ->
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = if (idx < state.earnedStars) GoldLight else TextSecondary.copy(alpha = 0.25f),
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        LuxuryCard(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatInlineItem("النقاط", "${state.score}", GoldLight)
                StatInlineItem("صحيحة", "${state.correctCount}", EmeraldSuccess)
                StatInlineItem("خاطئة", "${state.wrongCount}", CrimsonError)
                StatInlineItem("أفضل سلسلة", "${state.bestStreakInRun}", ElectricBlueLightOrFallback)
            }
        }
        Spacer(Modifier.height(20.dp))
        if (state.mode == GameMode.STAGE_JOURNEY && state.earnedStars >= 1 && onNextStage != null && state.stageNumber < 1000) {
            GoldPrimaryButton(
                text = "المرحلة التالية (${state.stageNumber + 1})",
                onClick = onNextStage,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            SecondaryActionButton(text = "العودة إلى الخريطة", onClick = onNext, modifier = Modifier.fillMaxWidth())
        } else {
            GoldPrimaryButton(text = "العودة", onClick = onNext, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            SecondaryActionButton(text = "إعادة المحاولة", onClick = onRetry, modifier = Modifier.fillMaxWidth())
        }
    }
}

private val ElectricBlueLightOrFallback = ElectricBlue

