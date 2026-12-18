package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.chess.BoardTheme
import com.example.chess.BotDifficulty
import com.example.chess.PieceColor
import com.example.coach.AiCoachRepository
import com.example.coach.CoachVoiceManager
import com.example.data.ChessCloudRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BotsScreen
import com.example.ui.screens.CoachesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayGameScreen
import com.example.ui.screens.ProfileHistoryScreen
import com.example.ui.screens.PuzzlesScreen
import com.example.ui.theme.GambitClubTheme
import com.example.viewmodel.ClubViewModel
import com.example.viewmodel.MatchmakingState
import com.example.viewmodel.OfflinePracticeViewModel
import com.example.viewmodel.PlayMode
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class ClubTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CLUB("Club", Icons.Filled.Home, Icons.Outlined.Home),
    PLAY("Play", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    PUZZLES("Puzzles", Icons.Filled.Extension, Icons.Outlined.Extension),
    COACHES("Coaches", Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
    ARCHIVE("Archive", Icons.Filled.History, Icons.Outlined.History)
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val voiceManager = remember(context) { CoachVoiceManager(context) }

    DisposableEffect(voiceManager) {
        onDispose { voiceManager.release() }
    }

    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var isOfflinePractice by remember { mutableStateOf(false) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (firebaseAuth.currentUser != null) {
                isOfflinePractice = false
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        if (isOfflinePractice) {
            GambitClubTheme(darkTheme = true) {
                BackHandler { isOfflinePractice = false }
                OfflinePracticeHost(
                    voiceManager = voiceManager,
                    onExitToSignIn = { isOfflinePractice = false }
                )
            }
        } else {
            GambitClubTheme(darkTheme = true) {
                AuthScreen(
                    onAuthSuccess = { currentUser = auth.currentUser },
                    onEnterOfflinePractice = { isOfflinePractice = true }
                )
            }
        }
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Chess Player"
        key(uid) {
            AuthenticatedClubHost(
                currentUserId = uid,
                displayName = displayName,
                voiceManager = voiceManager,
                onSignOut = {
                    signOut(credentialManager = credentialManager, scope = scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedClubHost(
    currentUserId: String,
    displayName: String,
    voiceManager: CoachVoiceManager,
    onSignOut: () -> Unit
) {
    val vm: ClubViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ClubViewModel(
                    cloudRepo = ChessCloudRepository(db),
                    aiCoachRepo = AiCoachRepository(),
                    voiceManager = voiceManager,
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val historyState by vm.gameHistoryState.collectAsStateWithLifecycle()
    val gameState by vm.gameState.collectAsStateWithLifecycle()
    val puzzleState by vm.puzzleState.collectAsStateWithLifecycle()
    val coachState by vm.coachState.collectAsStateWithLifecycle()
    val matchmakingState by vm.matchmakingState.collectAsStateWithLifecycle()
    val appearance by vm.appearanceState.collectAsStateWithLifecycle()
    val isMuted by vm.voiceManager.isMuted.collectAsStateWithLifecycle()
    val bannerMessage by vm.actionBanner.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(ClubTab.CLUB) }
    var showBotsScreen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.dismissBanner()
        }
    }

    // Automatically jump to Play tab when online match attaches
    LaunchedEffect(gameState.matchId) {
        if (gameState.mode == PlayMode.ONLINE && gameState.matchId != null) {
            showBotsScreen = false
            selectedTab = ClubTab.PLAY
        }
    }

    if (showBotsScreen) {
        BackHandler { showBotsScreen = false }
    } else if (selectedTab != ClubTab.CLUB) {
        BackHandler { selectedTab = ClubTab.CLUB }
    }

    val profile = (profileState as? UiState.Success)?.data

    GambitClubTheme(darkTheme = appearance.darkTheme) {
        AdaptiveClubScaffold(
            selectedTab = selectedTab,
            onSelectTab = {
                showBotsScreen = false
                selectedTab = it
            },
            snackbarHostState = snackbarHostState
        ) { modifier ->
            Box(modifier = modifier.fillMaxSize()) {
                if (showBotsScreen) {
                    BotsScreen(
                        activeBotId = gameState.activeBot?.id,
                        onChallengeBot = { bot, color ->
                            vm.startChessBotGame(bot, color)
                            showBotsScreen = false
                            selectedTab = ClubTab.PLAY
                        },
                        onAuditionBotVoiceline = { bot, line ->
                            vm.voiceManager.speakBot(line, bot, flushQueue = true)
                        },
                        onBack = { showBotsScreen = false }
                    )
                } else when (selectedTab) {
                    ClubTab.CLUB -> HomeScreen(
                        isOnlineMode = true,
                        userProfile = profile,
                        activeCoach = coachState.activeCoach,
                        matchmakingState = matchmakingState,
                        puzzleStreak = puzzleState.localStreak,
                        puzzleRating = puzzleState.localPuzzleRating,
                        onSelectTimeControl = vm::setMatchmakingTimeControl,
                        onFindOnlineMatch = vm::findOnlineMatch,
                        onCancelMatchmaking = vm::cancelOnlineMatchmaking,
                        onStartChessBotMatch = { bot, color ->
                            vm.startChessBotGame(bot, color)
                            selectedTab = ClubTab.PLAY
                        },
                        onStartBotMatch = { coach, diff, color ->
                            vm.startBotGame(coach, diff, color)
                            selectedTab = ClubTab.PLAY
                        },
                        onStartPassAndPlay = {
                            vm.startPassAndPlay()
                            selectedTab = ClubTab.PLAY
                        },
                        onOpenBots = { showBotsScreen = true },
                        onOpenPuzzles = { selectedTab = ClubTab.PUZZLES },
                        onOpenCoaches = { selectedTab = ClubTab.COACHES },
                        onPromptSignIn = {}
                    )
                    ClubTab.PLAY -> PlayGameScreen(
                        gameState = gameState,
                        coachState = coachState,
                        boardTheme = appearance.boardTheme,
                        isMuted = isMuted,
                        isOnlineSupported = true,
                        currentUserId = currentUserId,
                        playerName = profile?.displayName ?: displayName,
                        playerRating = (profile?.rating ?: 1200L).toInt(),
                        onSquareClick = vm::onBoardSquareClicked,
                        onPromotionSelected = vm::onPromotionSelected,
                        onDismissPromotion = vm::dismissPromotionDialog,
                        onFlipBoard = vm::flipBoard,
                        onResign = vm::resignGame,
                        onNewBotGame = vm::rematchCurrentLocalGame,
                        onOfferDraw = vm::offerDrawOnline,
                        onAcceptDraw = vm::acceptDrawOnline,
                        onDeclineDraw = vm::declineDrawOnline,
                        onToggleMute = vm.voiceManager::toggleMute,
                        onReplayVoiceline = vm::replayCurrentVoiceline,
                        onAskAiCoach = { vm.askAiCoachLiveAnalysis() },
                        onRequestPostGameReview = vm::requestPostGameAiReview,
                        onChangeBot = { showBotsScreen = true },
                        onToggleAutoLiveAi = vm::toggleAutoLiveAi,
                        onReplayBotBanter = vm::replayBotBanter,
                        onToggleArrowMode = vm::toggleGameArrowMode,
                        onSelectAnnotationColor = vm::selectGameAnnotationColor,
                        onToggleArrow = vm::toggleGameArrow,
                        onToggleHighlight = vm::toggleGameHighlight,
                        onClearAnnotations = vm::clearGameAnnotations
                    )
                    ClubTab.PUZZLES -> PuzzlesScreen(
                        puzzleState = puzzleState,
                        coachState = coachState,
                        boardTheme = appearance.boardTheme,
                        isAiEnabled = true,
                        onSquareClick = vm::onPuzzleSquareClicked,
                        onShowHint = vm::showPuzzleHint,
                        onResetPuzzle = { vm.loadPuzzleAt(puzzleState.currentIndex) },
                        onNextPuzzle = { vm.loadPuzzleAt(puzzleState.currentIndex + 1) },
                        onAskCoachExplain = vm::requestPuzzleAiExplanation,
                        onToggleArrowMode = vm::togglePuzzleArrowMode,
                        onSelectAnnotationColor = vm::selectPuzzleAnnotationColor,
                        onToggleArrow = vm::togglePuzzleArrow,
                        onToggleHighlight = vm::togglePuzzleHighlight,
                        onClearAnnotations = vm::clearPuzzleAnnotations
                    )
                    ClubTab.COACHES -> CoachesScreen(
                        activeCoach = coachState.activeCoach,
                        onSelectCoach = { vm.selectCoach(it, speakGreeting = true) },
                        onAuditionVoiceline = { coach, line -> vm.speakLine(line, coach) },
                        onPlayVsCoachBot = { coach ->
                            vm.selectCoach(coach, speakGreeting = false)
                            vm.startBotGame(coach, BotDifficulty.CLUB, PieceColor.WHITE)
                            selectedTab = ClubTab.PLAY
                        }
                    )
                    ClubTab.ARCHIVE -> ProfileHistoryScreen(
                        isOnlineMode = true,
                        profile = profile,
                        historyState = historyState,
                        boardTheme = appearance.boardTheme,
                        darkTheme = appearance.darkTheme,
                        onSelectBoardTheme = vm::setBoardTheme,
                        onToggleDarkTheme = vm::toggleDarkTheme,
                        onSignOut = onSignOut,
                        onPromptSignIn = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflinePracticeHost(
    voiceManager: CoachVoiceManager,
    onExitToSignIn: () -> Unit
) {
    val vm: OfflinePracticeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { OfflinePracticeViewModel(voiceManager) }
        }
    )

    val gameState by vm.gameState.collectAsStateWithLifecycle()
    val puzzleState by vm.puzzleState.collectAsStateWithLifecycle()
    val coachState by vm.coachState.collectAsStateWithLifecycle()
    val boardTheme by vm.boardTheme.collectAsStateWithLifecycle()
    val isMuted by vm.voiceManager.isMuted.collectAsStateWithLifecycle()
    var darkTheme by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableStateOf(ClubTab.CLUB) }
    var showBotsScreen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    if (showBotsScreen) {
        BackHandler { showBotsScreen = false }
    } else if (selectedTab != ClubTab.CLUB) {
        BackHandler { selectedTab = ClubTab.CLUB }
    }

    GambitClubTheme(darkTheme = darkTheme) {
        AdaptiveClubScaffold(
            selectedTab = selectedTab,
            onSelectTab = {
                showBotsScreen = false
                selectedTab = it
            },
            snackbarHostState = snackbarHostState
        ) { modifier ->
            Box(modifier = modifier.fillMaxSize()) {
                if (showBotsScreen) {
                    BotsScreen(
                        activeBotId = gameState.activeBot?.id,
                        onChallengeBot = { bot, color ->
                            vm.startChessBotGame(bot, color)
                            showBotsScreen = false
                            selectedTab = ClubTab.PLAY
                        },
                        onAuditionBotVoiceline = { bot, line ->
                            vm.voiceManager.speakBot(line, bot, flushQueue = true)
                        },
                        onBack = { showBotsScreen = false }
                    )
                } else when (selectedTab) {
                    ClubTab.CLUB -> HomeScreen(
                        isOnlineMode = false,
                        userProfile = null,
                        activeCoach = coachState.activeCoach,
                        matchmakingState = MatchmakingState(),
                        puzzleStreak = puzzleState.localStreak,
                        puzzleRating = puzzleState.localPuzzleRating,
                        onSelectTimeControl = {},
                        onFindOnlineMatch = {},
                        onCancelMatchmaking = {},
                        onStartChessBotMatch = { bot, color ->
                            vm.startChessBotGame(bot, color)
                            selectedTab = ClubTab.PLAY
                        },
                        onStartBotMatch = { coach, diff, color ->
                            vm.startBotGame(coach, diff, color)
                            selectedTab = ClubTab.PLAY
                        },
                        onStartPassAndPlay = {
                            vm.startPassAndPlay()
                            selectedTab = ClubTab.PLAY
                        },
                        onOpenBots = { showBotsScreen = true },
                        onOpenPuzzles = { selectedTab = ClubTab.PUZZLES },
                        onOpenCoaches = { selectedTab = ClubTab.COACHES },
                        onPromptSignIn = onExitToSignIn
                    )
                    ClubTab.PLAY -> PlayGameScreen(
                        gameState = gameState,
                        coachState = coachState,
                        boardTheme = boardTheme,
                        isMuted = isMuted,
                        isOnlineSupported = false,
                        currentUserId = "",
                        playerName = "You (Offline)",
                        playerRating = 1200,
                        onSquareClick = vm::onSquareClicked,
                        onPromotionSelected = vm::onPromotionSelected,
                        onDismissPromotion = vm::dismissPromotion,
                        onFlipBoard = vm::flipBoard,
                        onResign = vm::resignGame,
                        onNewBotGame = vm::rematchCurrentLocalGame,
                        onOfferDraw = {},
                        onAcceptDraw = {},
                        onDeclineDraw = {},
                        onToggleMute = vm.voiceManager::toggleMute,
                        onReplayVoiceline = vm::replayVoiceline,
                        onAskAiCoach = null,
                        onRequestPostGameReview = null,
                        onChangeBot = { showBotsScreen = true },
                        onReplayBotBanter = vm::replayBotBanter,
                        onToggleArrowMode = vm::toggleGameArrowMode,
                        onSelectAnnotationColor = vm::selectGameAnnotationColor,
                        onToggleArrow = vm::toggleGameArrow,
                        onToggleHighlight = vm::toggleGameHighlight,
                        onClearAnnotations = vm::clearGameAnnotations
                    )
                    ClubTab.PUZZLES -> PuzzlesScreen(
                        puzzleState = puzzleState,
                        coachState = coachState,
                        boardTheme = boardTheme,
                        isAiEnabled = false,
                        onSquareClick = vm::onPuzzleSquareClicked,
                        onShowHint = vm::showPuzzleHint,
                        onResetPuzzle = { vm.loadPuzzleAt(puzzleState.currentIndex) },
                        onNextPuzzle = { vm.loadPuzzleAt(puzzleState.currentIndex + 1) },
                        onAskCoachExplain = null,
                        onToggleArrowMode = vm::togglePuzzleArrowMode,
                        onSelectAnnotationColor = vm::selectPuzzleAnnotationColor,
                        onToggleArrow = vm::togglePuzzleArrow,
                        onToggleHighlight = vm::togglePuzzleHighlight,
                        onClearAnnotations = vm::clearPuzzleAnnotations
                    )
                    ClubTab.COACHES -> CoachesScreen(
                        activeCoach = coachState.activeCoach,
                        onSelectCoach = vm::selectCoach,
                        onAuditionVoiceline = { coach, line -> vm.voiceManager.speak(line, coach) },
                        onPlayVsCoachBot = { coach ->
                            vm.startBotGame(coach, BotDifficulty.CLUB, PieceColor.WHITE)
                            selectedTab = ClubTab.PLAY
                        }
                    )
                    ClubTab.ARCHIVE -> ProfileHistoryScreen(
                        isOnlineMode = false,
                        profile = null,
                        historyState = UiState.Success(emptyList()),
                        boardTheme = boardTheme,
                        darkTheme = darkTheme,
                        onSelectBoardTheme = vm::setBoardTheme,
                        onToggleDarkTheme = { darkTheme = !darkTheme },
                        onSignOut = onExitToSignIn,
                        onPromptSignIn = onExitToSignIn
                    )
                }
            }
        }
    }
}

@Composable
private fun AdaptiveClubScaffold(
    selectedTab: ClubTab,
    onSelectTab: (ClubTab) -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        ClubTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                    content(Modifier.weight(1f))
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        ClubTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                content(Modifier.padding(innerPadding))
            }
        }
    }
}
