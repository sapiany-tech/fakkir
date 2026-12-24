package com.alsabyani.fakkir.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alsabyani.fakkir.data.model.GameMode
import com.alsabyani.fakkir.ui.screens.AboutScreen
import com.alsabyani.fakkir.ui.screens.AchievementsScreen
import com.alsabyani.fakkir.ui.screens.AdventureMapScreen
import com.alsabyani.fakkir.ui.screens.AiSelectScreen
import com.alsabyani.fakkir.ui.screens.HomeScreen
import com.alsabyani.fakkir.ui.screens.MultiplayerScreen
import com.alsabyani.fakkir.ui.screens.OnboardingScreen
import com.alsabyani.fakkir.ui.screens.ProfileScreen
import com.alsabyani.fakkir.ui.screens.QuizScreen
import com.alsabyani.fakkir.ui.screens.RewardsScreen
import com.alsabyani.fakkir.ui.screens.SettingsScreen
import com.alsabyani.fakkir.ui.theme.NavyDeep
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.alsabyani.fakkir.ui.viewmodel.MainViewModel

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Map : Screen("map")
    data object Quiz : Screen("quiz")
    data object AiSelect : Screen("ai_select")
    data object Multiplayer : Screen("multiplayer")
    data object Rewards : Screen("rewards")
    data object Achievements : Screen("achievements")
    data object Profile : Screen("profile")
    data object Settings : Screen("settings")
    data object About : Screen("about")
}

@Composable
fun FakkirNavHost(vm: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val progressMap by vm.stageProgress.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val questionCount by vm.questionCount.collectAsStateWithLifecycle()
    val quizState by vm.quiz.collectAsStateWithLifecycle()
    val mpState by vm.mp.collectAsStateWithLifecycle()
    val connStatus by vm.connectionStatus.collectAsStateWithLifecycle()
    val connDetail by vm.connectionDetail.collectAsStateWithLifecycle()
    val importMessage by vm.importMessage.collectAsStateWithLifecycle()
    val settingsLoaded by vm.settingsLoaded.collectAsStateWithLifecycle()
    val praiseBanner by vm.praiseBanner.collectAsStateWithLifecycle()
    val usedHistoryCount by vm.usedHistoryCount.collectAsStateWithLifecycle()

    if (!settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(NavyDeep))
        return
    }

    if (!settings.onboardingCompleted) {
        OnboardingScreen(
            initialName = profile.playerName,
            initialAge = settings.playerAge,
            initialAvatarId = settings.characterAvatarId,
            onComplete = { name, age, avatarId ->
                vm.completeOnboarding(name, age, avatarId)
            }
        )
        return
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition = {
            if (settings.reduceMotion) EnterTransition.None
            else fadeIn(tween(260)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { -it / 5 }
        },
        exitTransition = {
            if (settings.reduceMotion) ExitTransition.None
            else fadeOut(tween(220)) + slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 6 }
        },
        popEnterTransition = {
            if (settings.reduceMotion) EnterTransition.None
            else fadeIn(tween(240)) + slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 6 }
        },
        popExitTransition = {
            if (settings.reduceMotion) ExitTransition.None
            else fadeOut(tween(220)) + slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 5 }
        }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                profile = profile,
                avatarId = settings.characterAvatarId,
                ageGroup = settings.ageGroup,
                praiseMessage = praiseBanner,
                actualQuestionCount = questionCount,
                reduceMotion = settings.reduceMotion,
                onOpenMap = { navController.navigate(Screen.Map.route) },
                onOpenAi = { navController.navigate(Screen.AiSelect.route) },
                onOpenMultiplayer = { navController.navigate(Screen.Multiplayer.route) },
                onStartSurvival = {
                    vm.startSurvival()
                    navController.navigate(Screen.Quiz.route)
                },
                onStartMinute = {
                    vm.startMinuteChallenge()
                    navController.navigate(Screen.Quiz.route)
                },
                onOpenRewards = { navController.navigate(Screen.Rewards.route) },
                onOpenAchievements = { navController.navigate(Screen.Achievements.route) },
                onOpenProfile = { navController.navigate(Screen.Profile.route) },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
                onOpenAbout = { navController.navigate(Screen.About.route) }
            )
        }
        composable(Screen.Map.route) {
            AdventureMapScreen(
                profile = profile,
                progressMap = progressMap,
                reduceMotion = settings.reduceMotion,
                onBack = { navController.popBackStack() },
                onSelectStage = { stageNum ->
                    vm.startStage(stageNum)
                    navController.navigate(Screen.Quiz.route)
                }
            )
        }
        composable(Screen.AiSelect.route) {
            AiSelectScreen(
                onBack = { navController.popBackStack() },
                onStartAiMatch = { diff ->
                    vm.startVsAi(diff)
                    navController.navigate(Screen.Quiz.route)
                }
            )
        }
        composable(Screen.Quiz.route) {
            QuizScreen(
                state = quizState,
                playerName = profile.playerName,
                avatarId = settings.characterAvatarId,
                praiseMessage = praiseBanner,
                reduceMotion = settings.reduceMotion,
                onBack = { navController.popBackStack() },
                onAnswer = { vm.submitAnswer(it) },
                onNext = { vm.advanceQuestion() },
                onLifeline = { vm.useLifeline(it) },
                onRetry = {
                    when (quizState.mode) {
                        GameMode.STAGE_JOURNEY -> vm.startStage(quizState.stageNumber)
                        GameMode.VS_AI -> vm.startVsAi(quizState.aiDifficulty)
                        GameMode.SURVIVAL -> vm.startSurvival()
                        GameMode.MINUTE_CHALLENGE -> vm.startMinuteChallenge()
                        else -> {}
                    }
                },
                onNextStage = if (quizState.mode == GameMode.STAGE_JOURNEY && quizState.stageNumber < 1000) {
                    { vm.startStage(quizState.stageNumber + 1) }
                } else null
            )
        }
        composable(Screen.Multiplayer.route) {
            MultiplayerScreen(
                mp = mpState,
                status = connStatus,
                detail = connDetail,
                playerName = profile.playerName,
                myAvatarId = settings.characterAvatarId,
                onRefreshIps = { vm.refreshLocalIps() },
                onStartAutoScan = { vm.startAutoDiscovery() },
                onStopAutoScan = { vm.stopAutoDiscovery() },
                onUpdateConfig = { vm.updateMatchConfig(it) },
                onHostRoom = { vm.hostHotspotRoom() },
                onDiscoverHosts = { vm.discoverHosts() },
                onJoinRoom = { vm.joinHotspotRoom(it) },
                onStartMatch = { vm.startMultiplayerMatch() },
                onSubmitAnswer = { vm.submitMultiplayerAnswer(it) },
                onDisconnect = { vm.disconnectMultiplayer() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Rewards.route) {
            RewardsScreen(
                profile = profile,
                onSelectAvatar = { vm.selectOrUnlockAvatar(it) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Achievements.route) {
            AchievementsScreen(
                items = achievements,
                onClaim = { vm.claimAchievement(it) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                profile = profile,
                avatarId = settings.characterAvatarId,
                ageGroup = settings.ageGroup,
                questionCount = questionCount,
                importMessage = importMessage,
                onSaveName = { vm.updatePlayerName(it) },
                onImportJson = { vm.importJsonPack(it) },
                onClearImportMessage = { vm.clearImportMessage() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                playerName = profile.playerName,
                settings = settings,
                usedHistoryCount = usedHistoryCount,
                totalQuestionCount = questionCount,
                onSavePlayerProfile = { name, age, avatarId -> vm.updatePlayerProfile(name, age, avatarId) },
                onUpdate = { vm.updateSettings(it) },
                onResetUsedHistory = { vm.resetUsedQuestionsHistory() },
                onResetSettings = { vm.resetSettings() },
                onClearPlayerData = { vm.clearAllPlayerData() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.About.route) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
