package com.alsabyani.fakkir.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alsabyani.fakkir.FakkirApp
import com.alsabyani.fakkir.data.db.MatchHistoryEntity
import com.alsabyani.fakkir.data.db.PlayerProfileEntity
import com.alsabyani.fakkir.data.db.StageProgressEntity
import com.alsabyani.fakkir.data.model.AchievementItem
import com.alsabyani.fakkir.data.model.AiDifficulty
import com.alsabyani.fakkir.data.model.AvatarOption
import com.alsabyani.fakkir.data.model.Difficulty
import com.alsabyani.fakkir.data.model.GameMode
import com.alsabyani.fakkir.data.model.LifelineType
import com.alsabyani.fakkir.data.model.PraiseMessages
import com.alsabyani.fakkir.data.model.Question
import com.alsabyani.fakkir.data.prefs.GameSettings
import com.alsabyani.fakkir.domain.AiOpponentEngine
import com.alsabyani.fakkir.domain.QuestionEngine
import com.alsabyani.fakkir.domain.StageEngine
import com.alsabyani.fakkir.domain.ValidationReport
import com.alsabyani.fakkir.multiplayer.ConnectionStatus
import com.alsabyani.fakkir.multiplayer.DiscoveredHost
import com.alsabyani.fakkir.multiplayer.DuelMode
import com.alsabyani.fakkir.multiplayer.LanDiscoveryManager
import com.alsabyani.fakkir.multiplayer.LanMessage
import com.alsabyani.fakkir.multiplayer.MatchConfig
import com.alsabyani.fakkir.multiplayer.PublicQuestionPayload
import com.alsabyani.fakkir.multiplayer.RoundScoreGuard
import com.alsabyani.fakkir.multiplayer.TcpMultiplayerTransport
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ActiveQuizState(
    val mode: GameMode = GameMode.STAGE_JOURNEY,
    val stageNumber: Int = 1,
    val aiDifficulty: AiDifficulty = AiDifficulty.INTERMEDIATE,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val currentOptions: List<String> = emptyList(),
    val eliminatedOptions: Set<String> = emptySet(),
    val hintText: String? = null,
    val revealedLetterHint: String? = null,
    val secondChanceArmed: Boolean = false,
    val timeLeftSec: Int = 20,
    val globalMinuteLeftSec: Int = 60,
    val score: Int = 0,
    val aiScore: Int = 0,
    val aiStatusText: String = "",
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val currentStreak: Int = 0,
    val bestStreakInRun: Int = 0,
    val selectedAnswer: String? = null,
    val feedbackCorrect: Boolean? = null,
    val showExplanation: Boolean = false,
    val usedLifelines: Set<LifelineType> = emptySet(),
    val isFinished: Boolean = false,
    val earnedStars: Int = 0,
    val toastMessage: String? = null,
    val exhaustionNotice: String? = null
) {
    val currentQuestion: Question? get() = questions.getOrNull(currentIndex)
}

data class MultiplayerUiState(
    val isHost: Boolean = false,
    val matchId: String = "",
    val config: MatchConfig = MatchConfig(),
    val localIps: List<String> = emptyList(),
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    val isScanning: Boolean = false,
    val opponentName: String = "",
    val opponentAvatarId: String = "avatar_3d_explorer",
    val hostScore: Int = 0,
    val guestScore: Int = 0,
    val roundIndex: Int = -1,
    val activeQuestion: PublicQuestionPayload? = null,
    val turnOwner: String = "BOTH",
    val mySubmittedAnswer: String? = null,
    val roundResultReveal: String? = null,
    val explanationReveal: String? = null,
    val winnerName: String? = null,
    val matchError: String? = null,
    val matchQuestions: List<Question> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FakkirApp
    private val questionRepo = app.questionRepository
    private val gameRepo = app.gameRepository
    private val settingsStore = app.settingsDataStore
    private val audio = app.audioManager
    private val aiEngine = AiOpponentEngine()
    private val scoreGuard = RoundScoreGuard()
    private val discovery = LanDiscoveryManager(application)

    val profile: StateFlow<PlayerProfileEntity> = gameRepo.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val stageProgress: StateFlow<Map<Int, StageProgressEntity>> = gameRepo.stageProgressFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val achievements: StateFlow<List<AchievementItem>> = gameRepo.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<MatchHistoryEntity>> = gameRepo.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GameSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettings())

    val questionCount: StateFlow<Int> = questionRepo.observeApprovedQuestionCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _quiz = MutableStateFlow(ActiveQuizState())
    val quiz: StateFlow<ActiveQuizState> = _quiz.asStateFlow()

    private val _mp = MutableStateFlow(MultiplayerUiState())
    val mp: StateFlow<MultiplayerUiState> = _mp.asStateFlow()

    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage: StateFlow<String?> = _importMessage.asStateFlow()

    private val _settingsLoaded = MutableStateFlow(false)
    val settingsLoaded: StateFlow<Boolean> = _settingsLoaded.asStateFlow()

    private val _praiseBanner = MutableStateFlow<String?>(null)
    val praiseBanner: StateFlow<String?> = _praiseBanner.asStateFlow()

    private val _usedHistoryCount = MutableStateFlow(0)
    val usedHistoryCount: StateFlow<Int> = _usedHistoryCount.asStateFlow()

    private var timerJob: Job? = null
    private var aiJob: Job? = null
    private var praiseJob: Job? = null
    private var discoveryBeaconJob: Job? = null
    private var autoScanJob: Job? = null
    private var roundAdvanceJob: Job? = null
    private var roundStartMs: Long = 0L
    private val pendingDirectAnswers = mutableMapOf<String, Pair<String, Long>>()

    val transport = TcpMultiplayerTransport { msg -> handleLanMessage(msg) }
    val connectionStatus: StateFlow<ConnectionStatus> = transport.status
    val connectionDetail: StateFlow<String> = transport.statusDetail

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect {
                _settingsLoaded.value = true
            }
        }
        viewModelScope.launch {
            questionRepo.ensureSeedLoaded()
            gameRepo.ensureProfileExists()
            _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
        }
    }

    fun startStage(stageNumber: Int) {
        viewModelScope.launch {
            val result = questionRepo.loadChallengeForStage(stageNumber)
            _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
            launchQuiz(GameMode.STAGE_JOURNEY, result.questions, stageNumber = stageNumber, exhaustionNotice = result.exhaustedNoticeAr)
        }
    }

    fun startVsAi(aiDifficulty: AiDifficulty) {
        viewModelScope.launch {
            val diff = when (aiDifficulty) {
                AiDifficulty.BEGINNER -> Difficulty.EASY
                AiDifficulty.INTERMEDIATE -> Difficulty.MEDIUM
                AiDifficulty.PRO -> Difficulty.HARD
                AiDifficulty.LEGENDARY -> Difficulty.EXPERT
            }
            val result = questionRepo.loadMixedQuestionsWithStatus(
                count = 7,
                targetDifficulty = diff,
                ageGroup = settings.value.ageGroup,
                allowInteractivePuzzles = true
            )
            _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
            launchQuiz(GameMode.VS_AI, result.questions, aiDifficulty = aiDifficulty, exhaustionNotice = result.exhaustedNoticeAr)
        }
    }

    fun startSurvival() {
        viewModelScope.launch {
            val result = questionRepo.loadMixedQuestionsWithStatus(
                count = 60,
                targetDifficulty = null,
                ageGroup = settings.value.ageGroup,
                allowInteractivePuzzles = true
            )
            _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
            launchQuiz(GameMode.SURVIVAL, result.questions, exhaustionNotice = result.exhaustedNoticeAr)
        }
    }

    fun startMinuteChallenge() {
        viewModelScope.launch {
            val result = questionRepo.loadMixedQuestionsWithStatus(
                count = 45,
                targetDifficulty = Difficulty.EASY,
                ageGroup = settings.value.ageGroup,
                allowInteractivePuzzles = false
            )
            _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
            launchQuiz(GameMode.MINUTE_CHALLENGE, result.questions, exhaustionNotice = result.exhaustedNoticeAr)
        }
    }

    private fun launchQuiz(
        mode: GameMode,
        questions: List<Question>,
        stageNumber: Int = 1,
        aiDifficulty: AiDifficulty = AiDifficulty.INTERMEDIATE,
        exhaustionNotice: String? = null
    ) {
        timerJob?.cancel()
        aiJob?.cancel()
        val first = questions.firstOrNull()
        _quiz.value = ActiveQuizState(
            mode = mode,
            stageNumber = stageNumber,
            aiDifficulty = aiDifficulty,
            questions = questions,
            currentIndex = 0,
            currentOptions = first?.shuffledOptions() ?: emptyList(),
            timeLeftSec = settings.value.questionSeconds,
            globalMinuteLeftSec = 60,
            exhaustionNotice = exhaustionNotice
        )
        if (first != null) {
            startTimers()
            if (mode == GameMode.VS_AI) scheduleAiTurn(first)
        }
    }

    private fun startTimers() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (!_quiz.value.isFinished && _quiz.value.feedbackCorrect == null) {
                delay(1000L)
                val cur = _quiz.value
                if (cur.mode == GameMode.MINUTE_CHALLENGE) {
                    val left = (cur.globalMinuteLeftSec - 1).coerceAtLeast(0)
                    _quiz.update { it.copy(globalMinuteLeftSec = left, timeLeftSec = left) }
                    if (left == 0) {
                        finishQuiz()
                        return@launch
                    }
                } else {
                    val left = (cur.timeLeftSec - 1).coerceAtLeast(0)
                    _quiz.update { it.copy(timeLeftSec = left) }
                    if (left == 0) {
                        submitAnswer("__TIMEOUT__")
                        return@launch
                    }
                }
            }
        }
    }

    private fun scheduleAiTurn(question: Question) {
        aiJob?.cancel()
        val state = _quiz.value
        val decision = aiEngine.decideAnswer(question, state.currentOptions, state.aiDifficulty, settings.value.questionSeconds)
        _quiz.update { it.copy(aiStatusText = "${state.aiDifficulty.botNameAr} يفكّر...") }
        aiJob = viewModelScope.launch {
            delay(decision.thinkDelayMs)
            val current = _quiz.value
            if (!current.isFinished && current.currentIndex == state.currentIndex) {
                val aiBonus = if (decision.isCorrect) question.difficulty.basePoints else 0
                _quiz.update {
                    it.copy(
                        aiScore = it.aiScore + aiBonus,
                        aiStatusText = if (decision.isCorrect) "${it.aiDifficulty.botNameAr} أجاب إجابة صحيحة!" else "${it.aiDifficulty.botNameAr} أخطأ في الإجابة"
                    )
                }
            }
        }
    }

    fun submitAnswer(answer: String) {
        val state = _quiz.value
        val q = state.currentQuestion ?: return
        if (state.isFinished || state.feedbackCorrect != null) return

        val isCorrect = answer != "__TIMEOUT__" && QuestionEngine.isAnswerCorrect(q, answer)
        if (!isCorrect && state.secondChanceArmed && answer != "__TIMEOUT__") {
            audio.playWrong(settings.value)
            _quiz.update {
                it.copy(
                    secondChanceArmed = false,
                    eliminatedOptions = it.eliminatedOptions + answer,
                    toastMessage = "فرصة ثانية! جرّب إجابة أخرى."
                )
            }
            return
        }

        timerJob?.cancel()
        val streak = if (isCorrect) state.currentStreak + 1 else 0
        val points = if (isCorrect) q.difficulty.basePoints + (state.timeLeftSec * 4) + (streak * 10) else 0

        if (isCorrect) audio.playCorrect(settings.value) else audio.playWrong(settings.value)

        _quiz.update {
            it.copy(
                selectedAnswer = answer,
                feedbackCorrect = isCorrect,
                showExplanation = it.mode != GameMode.MINUTE_CHALLENGE,
                score = it.score + points,
                correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                wrongCount = if (!isCorrect) it.wrongCount + 1 else it.wrongCount,
                currentStreak = streak,
                bestStreakInRun = maxOf(it.bestStreakInRun, streak),
                toastMessage = null
            )
        }

        if (state.mode == GameMode.MINUTE_CHALLENGE) {
            viewModelScope.launch {
                delay(420L)
                advanceQuestion()
            }
        } else if (state.mode == GameMode.SURVIVAL && !isCorrect) {
            viewModelScope.launch {
                delay(1200L)
                finishQuiz()
            }
        }
    }

    fun advanceQuestion() {
        val state = _quiz.value
        if (state.mode == GameMode.SURVIVAL && state.feedbackCorrect == false) {
            finishQuiz()
            return
        }
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            finishQuiz()
            return
        }
        val nextQ = state.questions[nextIndex]
        _quiz.update {
            it.copy(
                currentIndex = nextIndex,
                currentOptions = nextQ.shuffledOptions(),
                eliminatedOptions = emptySet(),
                hintText = null,
                revealedLetterHint = null,
                secondChanceArmed = false,
                selectedAnswer = null,
                feedbackCorrect = null,
                showExplanation = false,
                toastMessage = null,
                timeLeftSec = if (it.mode == GameMode.MINUTE_CHALLENGE) it.globalMinuteLeftSec else settings.value.questionSeconds
            )
        }
        startTimers()
        if (state.mode == GameMode.VS_AI) scheduleAiTurn(nextQ)
    }

    fun useLifeline(type: LifelineType) {
        val state = _quiz.value
        val q = state.currentQuestion ?: return
        if (state.feedbackCorrect != null || type in state.usedLifelines) return
        if (!QuestionEngine.isLifelineAllowed(type, q)) {
            _quiz.update { it.copy(toastMessage = "هذه المساعدة غير متاحة لهذا النوع من الأسئلة.") }
            return
        }
        viewModelScope.launch {
            if (!gameRepo.spendCoins(type.costCoins)) {
                _quiz.update { it.copy(toastMessage = "رصيد العملات الذهبية غير كافٍ (${type.costCoins}).") }
                return@launch
            }
            audio.playTap(settings.value)
            _quiz.update { cur ->
                when (type) {
                    LifelineType.REMOVE_TWO -> {
                        val toRemove = cur.currentOptions.filter { it != q.correctAnswer }.shuffled().take(2).toSet()
                        cur.copy(usedLifelines = cur.usedLifelines + type, eliminatedOptions = cur.eliminatedOptions + toRemove)
                    }
                    LifelineType.HINT -> cur.copy(usedLifelines = cur.usedLifelines + type, hintText = q.hint)
                    LifelineType.EXTRA_TIME -> cur.copy(
                        usedLifelines = cur.usedLifelines + type,
                        timeLeftSec = cur.timeLeftSec + 15,
                        globalMinuteLeftSec = if (cur.mode == GameMode.MINUTE_CHALLENGE) cur.globalMinuteLeftSec + 15 else cur.globalMinuteLeftSec
                    )
                    LifelineType.SECOND_CHANCE -> cur.copy(usedLifelines = cur.usedLifelines + type, secondChanceArmed = true)
                    LifelineType.REVEAL_LETTER -> cur.copy(
                        usedLifelines = cur.usedLifelines + type,
                        revealedLetterHint = QuestionEngine.revealFirstLetterHint(q.correctAnswer)
                    )
                }
            }
        }
    }

    fun finishQuiz() {
        timerJob?.cancel()
        aiJob?.cancel()
        val state = _quiz.value
        if (state.isFinished) return
        audio.playVictory(settings.value)
        viewModelScope.launch {
            var stars = 0
            when (state.mode) {
                GameMode.STAGE_JOURNEY -> {
                    stars = gameRepo.recordStageCompletion(
                        stageNumber = state.stageNumber,
                        score = state.score,
                        correctCount = state.correctCount,
                        wrongCount = state.wrongCount,
                        totalQuestions = state.questions.size,
                        bestStreakInRun = state.bestStreakInRun
                    )
                }
                GameMode.VS_AI -> {
                    val won = state.score >= state.aiScore
                    gameRepo.recordMatchResult(
                        mode = "VS_AI",
                        score = state.score,
                        opponentScore = state.aiScore,
                        won = won,
                        correctCount = state.correctCount,
                        wrongCount = state.wrongCount,
                        bestStreakInRun = state.bestStreakInRun,
                        isLegendaryAi = state.aiDifficulty == AiDifficulty.LEGENDARY
                    )
                }
                GameMode.SURVIVAL -> {
                    gameRepo.recordMatchResult("SURVIVAL", state.score, null, state.correctCount >= 3, state.correctCount, state.wrongCount, state.bestStreakInRun)
                }
                GameMode.MINUTE_CHALLENGE -> {
                    gameRepo.recordMatchResult("MINUTE_CHALLENGE", state.score, null, state.correctCount >= 5, state.correctCount, state.wrongCount, state.bestStreakInRun)
                }
                else -> {}
            }
            _quiz.update { it.copy(isFinished = true, earnedStars = stars) }
            if (state.mode == GameMode.STAGE_JOURNEY && settings.value.showPraiseBanner) {
                val msg = PraiseMessages.forStageResult(
                    playerName = profile.value.playerName,
                    stageNumber = state.stageNumber,
                    earnedStars = stars
                )
                triggerPraiseBanner(msg)
            }
        }
    }

    fun triggerPraiseBanner(message: String) {
        praiseJob?.cancel()
        _praiseBanner.value = message
        praiseJob = viewModelScope.launch {
            delay(4200L)
            _praiseBanner.value = null
        }
    }

    fun dismissPraiseBanner() {
        praiseJob?.cancel()
        _praiseBanner.value = null
    }

    // ---- Profile, Achievements, Settings, Offline JSON Pack Import ----

    fun completeOnboarding(name: String, age: Int, avatarId: String) {
        viewModelScope.launch {
            val cleanName = name.trim().take(24).ifEmpty { "بطل فَكِّر" }
            gameRepo.updatePlayerName(cleanName)
            settingsStore.update {
                it.copy(
                    onboardingCompleted = true,
                    playerAge = age.coerceIn(6, 99),
                    characterAvatarId = avatarId
                )
            }
            triggerPraiseBanner("أهلاً بك يا $cleanName! رحلة التحدي والذكاء تبدأ الآن.")
        }
    }

    fun updatePlayerProfile(name: String, age: Int, avatarId: String) {
        viewModelScope.launch {
            val cleanName = name.trim().take(24).ifEmpty { "بطل فَكِّر" }
            gameRepo.updatePlayerName(cleanName)
            settingsStore.update {
                it.copy(
                    playerAge = age.coerceIn(6, 99),
                    characterAvatarId = avatarId
                )
            }
            triggerPraiseBanner("تم تحديث ملفك يا $cleanName بنجاح.")
        }
    }

    fun claimAchievement(item: AchievementItem) {
        viewModelScope.launch {
            if (gameRepo.claimAchievement(item)) audio.playVictory(settings.value)
        }
    }

    fun updatePlayerName(name: String) {
        viewModelScope.launch { gameRepo.updatePlayerName(name) }
    }

    fun selectOrUnlockAvatar(avatar: AvatarOption) {
        viewModelScope.launch {
            if (gameRepo.selectOrUnlockAvatar(avatar)) audio.playTap(settings.value)
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsStore.resetDefaults() }
    }

    fun clearAllPlayerData() {
        viewModelScope.launch {
            gameRepo.clearAllPlayerData()
            questionRepo.clearUsedHistory()
            _usedHistoryCount.value = 0
        }
    }

    fun resetUsedQuestionsHistory() {
        viewModelScope.launch {
            questionRepo.clearUsedHistory()
            _usedHistoryCount.value = 0
            triggerPraiseBanner("تمت إعادة ضبط سجل الأسئلة المستخدمة بنجاح.")
        }
    }

    fun importJsonPack(rawJson: String) {
        viewModelScope.launch {
            val report: ValidationReport = questionRepo.importOfflineJsonPack(rawJson)
            _importMessage.value = buildString {
                append("تمت إضافة ${report.accepted.size} سؤال جديد.")
                if (report.duplicateCount > 0) append(" (تجاهل ${report.duplicateCount} مكرر)")
                if (report.rejectedCount > 0) append(" (رفض ${report.rejectedCount} غير مكتمل)")
                if (report.errors.isNotEmpty()) append("\n${report.errors.first()}")
            }
        }
    }

    fun clearImportMessage() {
        _importMessage.value = null
    }

    // ---- Local Hotspot Multiplayer (Crash-Proof & Auto-Discoverable) ----

    fun refreshLocalIps() {
        _mp.update { it.copy(localIps = discovery.localIpv4Addresses()) }
    }

    fun updateMatchConfig(config: MatchConfig) {
        _mp.update { it.copy(config = config) }
    }

    fun clearMultiplayerError() {
        _mp.update { it.copy(matchError = null) }
    }

    fun hostHotspotRoom() {
        stopAutoDiscovery()
        discoveryBeaconJob?.cancel()
        roundAdvanceJob?.cancel()
        val name = profile.value.playerName
        val avatarId = settings.value.characterAvatarId
        refreshLocalIps()
        _mp.update {
            it.copy(
                isHost = true,
                matchId = UUID.randomUUID().toString().take(8),
                hostScore = 0,
                guestScore = 0,
                roundIndex = -1,
                activeQuestion = null,
                winnerName = null,
                matchError = null,
                opponentName = ""
            )
        }
        transport.startHost(name, avatarId)
        discovery.registerHost(name)
        discoveryBeaconJob = viewModelScope.launch {
            discovery.startUdpBeaconResponder(name, avatarId)
        }
    }

    fun startAutoDiscovery() {
        if (autoScanJob?.isActive == true) return
        autoScanJob = viewModelScope.launch {
            while (true) {
                val cur = _mp.value
                if (cur.isHost || cur.activeQuestion != null || connectionStatus.value == ConnectionStatus.CONNECTED) {
                    delay(1500L)
                    continue
                }
                scanForHostsOnce()
                delay(2800L)
            }
        }
    }

    fun stopAutoDiscovery() {
        autoScanJob?.cancel()
        autoScanJob = null
        discovery.stopDiscovery()
        _mp.update { it.copy(isScanning = false) }
    }

    fun discoverHosts() {
        viewModelScope.launch {
            _mp.update { it.copy(discoveredHosts = emptyList(), matchError = null) }
            scanForHostsOnce()
        }
    }

    private suspend fun scanForHostsOnce() {
        _mp.update { it.copy(isScanning = true) }
        try {
            discovery.startNsdDiscovery { host ->
                _mp.update { state ->
                    if (state.discoveredHosts.any { it.ipAddress == host.ipAddress }) state
                    else state.copy(discoveredHosts = state.discoveredHosts + host)
                }
            }
            val found = discovery.discoverHostsComprehensive { host ->
                _mp.update { state ->
                    if (state.discoveredHosts.any { it.ipAddress == host.ipAddress }) state
                    else state.copy(discoveredHosts = state.discoveredHosts + host)
                }
            }
            _mp.update { state ->
                val merged = (state.discoveredHosts + found).distinctBy { it.ipAddress }
                state.copy(discoveredHosts = merged, isScanning = false)
            }
        } catch (_: Exception) {
            _mp.update { it.copy(isScanning = false) }
        }
    }

    fun joinHotspotRoom(ip: String) {
        val cleanIp = ip.trim()
        if (cleanIp.isEmpty()) {
            _mp.update { it.copy(matchError = "الرجاء اختيار غرفة صديقك أو إدخال عنوان IP صحيح.") }
            return
        }
        stopAutoDiscovery()
        discoveryBeaconJob?.cancel()
        roundAdvanceJob?.cancel()
        _mp.update {
            it.copy(
                isHost = false,
                winnerName = null,
                activeQuestion = null,
                matchError = null,
                hostScore = 0,
                guestScore = 0,
                roundIndex = -1
            )
        }
        transport.connectToHost(
            hostIp = cleanIp,
            guestName = profile.value.playerName,
            avatarId = settings.value.characterAvatarId
        )
    }

    fun startMultiplayerMatch() {
        val state = _mp.value
        if (!state.isHost) return
        roundAdvanceJob?.cancel()
        viewModelScope.launch {
            try {
                val cats = state.config.categories.toSet().ifEmpty { null }
                val ageGroup = settings.value.ageGroup
                val qs = questionRepo.loadMixedQuestions(
                    count = state.config.questionCount.coerceAtLeast(1),
                    targetDifficulty = state.config.difficulty,
                    allowedCategories = cats,
                    ageGroup = ageGroup,
                    allowInteractivePuzzles = false
                )
                _usedHistoryCount.value = questionRepo.getUsedHistoryCount()
                if (qs.isEmpty()) {
                    _mp.update { it.copy(matchError = "تعذر تحميل أسئلة المباراة حالياً. حاول مرة أخرى.") }
                    return@launch
                }
                val matchId = UUID.randomUUID().toString().take(8)
                scoreGuard.resetMatch()
                transport.updateMatchId(matchId)
                _mp.update {
                    it.copy(
                        matchId = matchId,
                        matchQuestions = qs,
                        hostScore = 0,
                        guestScore = 0,
                        roundIndex = -1,
                        winnerName = null,
                        matchError = null
                    )
                }
                transport.send(LanMessage(kind = "CONFIG", matchId = matchId, config = state.config))
                sendNextMultiplayerRound(0)
            } catch (_: Exception) {
                _mp.update { it.copy(matchError = "حدث خطأ غير متوقع أثناء بدء المباراة. جرّب البدء مجدداً.") }
            }
        }
    }

    private fun sendNextMultiplayerRound(index: Int) {
        try {
            val state = _mp.value
            if (index < 0 || index >= state.matchQuestions.size) {
                val hostName = profile.value.playerName
                val guestName = state.opponentName.ifEmpty { "الصديق" }
                val winner = when {
                    state.hostScore > state.guestScore -> hostName
                    state.guestScore > state.hostScore -> guestName
                    else -> "تعادل"
                }
                transport.send(
                    LanMessage(
                        kind = "MATCH_END",
                        matchId = state.matchId,
                        hostScore = state.hostScore,
                        guestScore = state.guestScore,
                        winnerName = winner
                    )
                )
                _mp.update { it.copy(winnerName = winner, activeQuestion = null) }
                viewModelScope.launch {
                    runCatching {
                        gameRepo.recordMatchResult("HOTSPOT", state.hostScore, state.guestScore, state.hostScore >= state.guestScore, state.hostScore / 100, 0, 0)
                    }
                }
                return
            }

            val q = state.matchQuestions[index]
            val safeOptions = q.shuffledOptions().ifEmpty { listOf(q.correctAnswer) }
            val publicPayload = PublicQuestionPayload(
                questionId = q.id,
                text = q.text,
                category = q.category,
                type = q.type,
                difficulty = q.difficulty,
                options = safeOptions,
                hint = q.hint,
                imageKey = q.imageKey
            )
            val turnOwner = if (state.config.duelMode == DuelMode.DIRECT) "BOTH" else if (index % 2 == 0) "HOST" else "GUEST"
            pendingDirectAnswers.clear()
            roundStartMs = System.currentTimeMillis()
            _mp.update {
                it.copy(
                    roundIndex = index,
                    activeQuestion = publicPayload,
                    turnOwner = turnOwner,
                    mySubmittedAnswer = null,
                    roundResultReveal = null,
                    explanationReveal = null,
                    matchError = null
                )
            }
            // Host-authoritative: never leak correctAnswer before round resolution!
            transport.send(
                LanMessage(
                    kind = "QUESTION",
                    matchId = state.matchId,
                    roundIndex = index,
                    questionId = q.id,
                    turnOwner = turnOwner,
                    question = publicPayload
                )
            )
        } catch (_: Exception) {
            _mp.update { it.copy(matchError = "تعذر إرسال السؤال التالي — تحقّق من الاتصال.") }
        }
    }

    fun submitMultiplayerAnswer(answer: String) {
        val state = _mp.value
        val q = state.activeQuestion ?: return
        if (state.mySubmittedAnswer != null || state.roundResultReveal != null) return
        if (state.config.duelMode == DuelMode.TURN_BASED) {
            val myTurn = (state.isHost && state.turnOwner == "HOST") || (!state.isHost && state.turnOwner == "GUEST")
            if (!myTurn) return
        }
        val elapsed = (System.currentTimeMillis() - roundStartMs).coerceAtLeast(0L)
        _mp.update { it.copy(mySubmittedAnswer = answer) }

        if (state.isHost) {
            handleHostAnswer("HOST", state.roundIndex, q.questionId, answer, elapsed)
        } else {
            transport.send(
                LanMessage(
                    kind = "ANSWER",
                    matchId = state.matchId,
                    roundIndex = state.roundIndex,
                    questionId = q.questionId,
                    senderName = profile.value.playerName,
                    senderAvatarId = settings.value.characterAvatarId,
                    answer = answer,
                    elapsedMs = elapsed
                )
            )
        }
    }

    private fun handleHostAnswer(playerRole: String, roundIndex: Int, questionId: String, answer: String, elapsedMs: Long) {
        try {
            val state = _mp.value
            val realQ = state.matchQuestions.getOrNull(roundIndex) ?: return
            if (realQ.id != questionId) return
            if (!scoreGuard.acceptSubmission(state.matchId, roundIndex, playerRole)) return

            val correct = QuestionEngine.isAnswerCorrect(realQ, answer)
            if (state.config.duelMode == DuelMode.TURN_BASED) {
                val bonus = if (correct) realQ.difficulty.basePoints else 0
                val newHost = if (playerRole == "HOST") state.hostScore + bonus else state.hostScore
                val newGuest = if (playerRole == "GUEST") state.guestScore + bonus else state.guestScore
                resolveHostRound(newHost, newGuest, realQ.correctAnswer, realQ.explanation ?: "")
            } else {
                pendingDirectAnswers[playerRole] = answer to elapsedMs
                if (correct) {
                    val bonus = realQ.difficulty.basePoints
                    val newHost = if (playerRole == "HOST") state.hostScore + bonus else state.hostScore
                    val newGuest = if (playerRole == "GUEST") state.guestScore + bonus else state.guestScore
                    resolveHostRound(newHost, newGuest, realQ.correctAnswer, realQ.explanation ?: "")
                } else if (pendingDirectAnswers.size >= 2) {
                    resolveHostRound(state.hostScore, state.guestScore, realQ.correctAnswer, realQ.explanation ?: "")
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun resolveHostRound(newHost: Int, newGuest: Int, correctAnswer: String, explanation: String) {
        val state = _mp.value
        val currentRound = state.roundIndex
        _mp.update {
            it.copy(
                hostScore = newHost,
                guestScore = newGuest,
                roundResultReveal = correctAnswer,
                explanationReveal = explanation
            )
        }
        transport.send(
            LanMessage(
                kind = "ROUND_RESULT",
                matchId = state.matchId,
                roundIndex = currentRound,
                hostScore = newHost,
                guestScore = newGuest,
                correctAnswerReveal = correctAnswer,
                explanationReveal = explanation
            )
        )
        roundAdvanceJob?.cancel()
        roundAdvanceJob = viewModelScope.launch {
            delay(2100L)
            if (_mp.value.activeQuestion != null && _mp.value.roundIndex == currentRound) {
                sendNextMultiplayerRound(currentRound + 1)
            }
        }
    }

    private fun handleLanMessage(msg: LanMessage) {
        try {
            when (msg.kind) {
                "HELLO", "RECONNECT" -> {
                    _mp.update {
                        it.copy(
                            opponentName = msg.senderName.ifEmpty { "الصديق" },
                            opponentAvatarId = msg.senderAvatarId.ifEmpty { "avatar_3d_explorer" },
                            matchError = null
                        )
                    }
                    if (_mp.value.isHost) {
                        transport.send(
                            LanMessage(
                                kind = "WELCOME",
                                matchId = _mp.value.matchId,
                                senderName = profile.value.playerName,
                                senderAvatarId = settings.value.characterAvatarId
                            )
                        )
                    }
                }
                "WELCOME" -> _mp.update {
                    it.copy(
                        opponentName = msg.senderName.ifEmpty { "المضيف" },
                        opponentAvatarId = msg.senderAvatarId.ifEmpty { "avatar_3d_explorer" },
                        matchError = null
                    )
                }
                "CONFIG" -> msg.config?.let { cfg -> _mp.update { it.copy(config = cfg, matchId = msg.matchId) } }
                "QUESTION" -> {
                    val incomingQ = msg.question ?: return
                    roundStartMs = System.currentTimeMillis()
                    _mp.update {
                        it.copy(
                            matchId = msg.matchId,
                            roundIndex = msg.roundIndex,
                            activeQuestion = incomingQ,
                            turnOwner = msg.turnOwner,
                            mySubmittedAnswer = null,
                            roundResultReveal = null,
                            explanationReveal = null,
                            winnerName = null,
                            matchError = null
                        )
                    }
                }
                "ANSWER" -> if (_mp.value.isHost) {
                    handleHostAnswer("GUEST", msg.roundIndex, msg.questionId, msg.answer, msg.elapsedMs)
                }
                "ROUND_RESULT" -> _mp.update {
                    it.copy(
                        hostScore = msg.hostScore,
                        guestScore = msg.guestScore,
                        roundResultReveal = msg.correctAnswerReveal,
                        explanationReveal = msg.explanationReveal
                    )
                }
                "MATCH_END" -> {
                    _mp.update {
                        it.copy(
                            hostScore = msg.hostScore,
                            guestScore = msg.guestScore,
                            winnerName = msg.winnerName,
                            activeQuestion = null
                        )
                    }
                    viewModelScope.launch {
                        runCatching {
                            val won = msg.guestScore >= msg.hostScore
                            gameRepo.recordMatchResult("HOTSPOT", msg.guestScore, msg.hostScore, won, msg.guestScore / 100, 0, 0)
                        }
                    }
                }
                "BYE" -> {
                    _mp.update {
                        it.copy(
                            activeQuestion = null,
                            matchError = "غادر صديقك الغرفة."
                        )
                    }
                }
            }
        } catch (_: Exception) {
            _mp.update { it.copy(matchError = "وصلت رسالة غير مكتملة وتم تجاوزها بأمان.") }
        }
    }

    fun disconnectMultiplayer() {
        stopAutoDiscovery()
        discoveryBeaconJob?.cancel()
        discoveryBeaconJob = null
        roundAdvanceJob?.cancel()
        roundAdvanceJob = null
        runCatching { transport.send(LanMessage(kind = "BYE", matchId = _mp.value.matchId)) }
        discovery.releaseAll()
        transport.close()
        _mp.update {
            it.copy(
                activeQuestion = null,
                winnerName = null,
                roundResultReveal = null,
                matchError = null,
                isScanning = false,
                opponentName = ""
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        aiJob?.cancel()
        praiseJob?.cancel()
        discoveryBeaconJob?.cancel()
        autoScanJob?.cancel()
        roundAdvanceJob?.cancel()
        discovery.releaseAll()
        transport.close()
        super.onCleared()
    }
}

