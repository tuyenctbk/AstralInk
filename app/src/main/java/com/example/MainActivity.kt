package com.example

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.AiLanguage
import com.example.data.ai.AstralAiService
import com.example.data.analytics.AppEventType
import com.example.data.analytics.AutoSuggestionType
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.performSignOut
import com.example.data.repository.AstralRepository
import com.example.data.repository.LocalGuestStore
import com.example.domain.engagement.AppActionLauncher
import com.example.ui.components.AiPlanAndByokDialog
import com.example.ui.components.AnimatedSplashOverlay
import com.example.ui.components.AutoSuggestionDialog
import com.example.ui.components.BirthProfileDialog
import com.example.ui.components.BirthProfileOnboardingScreen
import com.example.ui.components.DonationAutoPromptDialog
import com.example.ui.components.DonationDialog
import com.example.ui.components.EngagementInspectorDialog
import com.example.ui.components.LocalAiLanguage
import com.example.ui.components.LocalVoiceNarrator
import com.example.ui.components.PulsingCosmicLoader
import com.example.ui.components.SmartQuotaRecoveryDialog
import com.example.widget.DailyEnergyWidgetProvider
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BondsScreen
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.InkStudioScreen
import com.example.ui.screens.OracleScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AstralInkTheme
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.ElevatedIndigo
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.viewmodel.AstralViewModel
import com.example.ui.viewmodel.DataUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

private enum class AstralRoute(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("today", R.string.nav_today, Icons.Rounded.WbTwilight, Icons.Outlined.WbTwilight),
    CHARTS("charts", R.string.nav_charts, Icons.Rounded.Public, Icons.Outlined.Public),
    INK("ink_studio", R.string.nav_ink, Icons.Rounded.Draw, Icons.Outlined.Draw),
    ORACLE("oracle", R.string.nav_oracle, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    BONDS("bonds", R.string.nav_bond, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            AstralInkTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(showSplash) {
                    if (showSplash) {
                        delay(1400L)
                        showSplash = false
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = ObsidianNight
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppContent(isSplashVisible = showSplash)
                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 1.06f,
                                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                                )
                        ) {
                            AnimatedSplashOverlay(onSkip = { showSplash = false })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppContent(isSplashVisible: Boolean) {
    val context = LocalContext.current
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var isGuestMode by remember { mutableStateOf(LocalGuestStore.isGuestSessionEnabled(context)) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
                if (auth.currentUser != null) {
                    LocalGuestStore.setGuestSessionEnabled(context, false)
                    isGuestMode = false
                }
            }
            firebaseAuth.addAuthStateListener(listener)
            onDispose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AstralMainShell(
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty(),
                    userEmail = user.email,
                    isGuestMode = false,
                    isSplashVisible = isSplashVisible,
                    onExitGuestMode = {
                        LocalGuestStore.setGuestSessionEnabled(context, false)
                        isGuestMode = false
                    },
                    onSignedIn = {
                        currentUser = firebaseAuth?.currentUser
                    }
                )
            }
        }
        isGuestMode -> {
            key(LocalGuestStore.GUEST_USER_ID) {
                AstralMainShell(
                    currentUserId = LocalGuestStore.GUEST_USER_ID,
                    userDisplayName = "",
                    userEmail = null,
                    isGuestMode = true,
                    isSplashVisible = isSplashVisible,
                    onExitGuestMode = {
                        LocalGuestStore.setGuestSessionEnabled(context, false)
                        isGuestMode = false
                    },
                    onSignedIn = {
                        currentUser = firebaseAuth?.currentUser
                        if (currentUser != null) {
                            LocalGuestStore.setGuestSessionEnabled(context, false)
                            isGuestMode = false
                        }
                    }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = firebaseAuth?.currentUser
                    LocalGuestStore.setGuestSessionEnabled(context, false)
                    isGuestMode = false
                },
                onContinueAsGuest = {
                    LocalGuestStore.setGuestSessionEnabled(context, true)
                    isGuestMode = true
                }
            )
        }
    }
}

@Composable
private fun AstralMainShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    isGuestMode: Boolean,
    isSplashVisible: Boolean,
    onExitGuestMode: () -> Unit,
    onSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AstralViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id).trim()
                val db = if (isGuestMode || databaseId.isBlank()) null else runCatching { FirebaseFirestore.getInstance(databaseId) }.getOrNull()
                val auth = runCatching { Firebase.auth }.getOrNull()
                val guestStore = LocalGuestStore(app.applicationContext)
                AstralViewModel(
                    appContext = app.applicationContext,
                    repository = AstralRepository(db = db, auth = auth, localGuestStore = guestStore),
                    aiService = AstralAiService(),
                    currentUserId = currentUserId,
                    defaultDisplayName = userDisplayName
                )
            }
        }
    )

    val quotaState by viewModel.quotaState.collectAsStateWithLifecycle()
    val chartBundleState by viewModel.chartBundleState.collectAsStateWithLifecycle()
    val signatureHistory by viewModel.signatureHistory.collectAsStateWithLifecycle()
    val oracleHistory by viewModel.oracleHistory.collectAsStateWithLifecycle()
    val compatibilityHistory by viewModel.compatibilityHistory.collectAsStateWithLifecycle()
    val synthesisState by viewModel.synthesisState.collectAsStateWithLifecycle()
    val signatureAiState by viewModel.signatureAiState.collectAsStateWithLifecycle()
    val drawnTarot by viewModel.drawnTarot.collectAsStateWithLifecycle()
    val tarotAiState by viewModel.tarotAiState.collectAsStateWithLifecycle()
    val iChingLines by viewModel.iChingLines.collectAsStateWithLifecycle()
    val iChingResult by viewModel.iChingResult.collectAsStateWithLifecycle()
    val iChingAiState by viewModel.iChingAiState.collectAsStateWithLifecycle()
    val dreamAiState by viewModel.dreamAiState.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatLoading by viewModel.chatLoading.collectAsStateWithLifecycle()
    val activeBond by viewModel.activeBond.collectAsStateWithLifecycle()
    val bondAiState by viewModel.bondAiState.collectAsStateWithLifecycle()
    val quotaRecovery by viewModel.quotaRecovery.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val aiLanguage by viewModel.aiLanguage.collectAsStateWithLifecycle()
    val ritualStreakDays by viewModel.ritualStreakDays.collectAsStateWithLifecycle()
    val byokVerifyStatus by viewModel.byokVerifyStatus.collectAsStateWithLifecycle()
    val byokVerifying by viewModel.byokVerifying.collectAsStateWithLifecycle()
    val engagementStats by viewModel.engagementStats.collectAsStateWithLifecycle()
    val recentAppEvents by viewModel.recentAppEvents.collectAsStateWithLifecycle()
    val lastSuggestionDecision by viewModel.lastSuggestionDecision.collectAsStateWithLifecycle()
    val activeAutoSuggestion by viewModel.activeAutoSuggestion.collectAsStateWithLifecycle()
    val donationPlacement by viewModel.donationPlacement.collectAsStateWithLifecycle()
    val showDonationAutoPrompt by viewModel.showDonationAutoPrompt.collectAsStateWithLifecycle()
    val activeMilestone by viewModel.activeMilestone.collectAsStateWithLifecycle()
    val talismanState by viewModel.talismanState.collectAsStateWithLifecycle()

    val pinDailyEnergyWidget: () -> Unit = {
        val manager = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, DailyEnergyWidgetProvider::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val accepted = runCatching { manager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
            if (accepted) {
                viewModel.showSnackbarMessage(context.getString(R.string.widget_pin_confirm))
            } else {
                viewModel.showSnackbarMessage(context.getString(R.string.widget_pin_manual))
            }
        } else {
            viewModel.showSnackbarMessage(context.getString(R.string.widget_pin_manual))
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AstralRoute.TODAY.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAiPlanDialog by remember { mutableStateOf(false) }
    var showEngagementInspector by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }

    val openDonationSheet: (String) -> Unit = { source ->
        showDonationDialog = true
        viewModel.logDonationEvent(AppEventType.DONATION_SHEET_OPENED, source)
    }

    val hasConfiguredProfile = (chartBundleState as? DataUiState.Success)?.data != null

    val hasAnyModalOpen = showEditProfileDialog ||
        showAiPlanDialog ||
        quotaRecovery != null ||
        showEngagementInspector ||
        showDonationDialog ||
        !hasConfiguredProfile

    LaunchedEffect(currentRoute, hasAnyModalOpen, isSplashVisible) {
        viewModel.updateUiEngagementState(
            currentScreen = currentRoute,
            hasModalOpen = hasAnyModalOpen,
            isSplashVisible = isSplashVisible
        )
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navigateTo: (AstralRoute) -> Unit = { dest ->
        if (currentRoute != dest.route) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(
        LocalVoiceNarrator provides viewModel.voiceNarrator,
        LocalAiLanguage provides aiLanguage
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianNight,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                        color = ElevatedIndigo,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Snackbar(
                            snackbarData = data,
                            containerColor = ElevatedIndigo,
                            contentColor = IvoryInk,
                            actionColor = LuminousAmber,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail && hasConfiguredProfile) {
                    Column {
                        HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.45f), thickness = 0.8.dp)
                        NavigationBar(
                            containerColor = DeepCelestial,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AstralRoute.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                val destLabel = stringResource(dest.labelRes)
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 1.0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "nav_icon_scale_${dest.route}"
                                )
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = destLabel,
                                            modifier = Modifier.scale(iconScale)
                                        )
                                    },
                                    label = { Text(destLabel, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = LuminousAmber,
                                        selectedTextColor = LuminousAmber,
                                        indicatorColor = DeepBronze,
                                        unselectedIconColor = MutedStarlight,
                                        unselectedTextColor = MutedStarlight
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && hasConfiguredProfile) {
                    NavigationRail(
                        containerColor = DeepCelestial,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        AstralRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val destLabel = stringResource(dest.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = destLabel
                                    )
                                },
                                label = { Text(destLabel) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuminousAmber,
                                    selectedTextColor = LuminousAmber,
                                    indicatorColor = DeepBronze,
                                    unselectedIconColor = MutedStarlight,
                                    unselectedTextColor = MutedStarlight
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val state = chartBundleState) {
                        DataUiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                PulsingCosmicLoader(size = 44.dp)
                            }
                        }
                        is DataUiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        is DataUiState.Success -> {
                            val bundle = state.data
                            if (bundle == null) {
                                BirthProfileOnboardingScreen(
                                    initialDisplayName = userDisplayName,
                                    isGuestMode = isGuestMode,
                                    onSave = { name, year, month, day, hour ->
                                        viewModel.updateBirthProfile(name, year, month, day, hour)
                                    },
                                    onSwitchAccount = {
                                        viewModel.voiceNarrator.stop()
                                        if (isGuestMode) {
                                            onExitGuestMode()
                                        } else {
                                            performSignOut(credentialManager, scope)
                                        }
                                    }
                                )
                            } else {
                            NavHost(
                                navController = navController,
                                startDestination = AstralRoute.TODAY.route,
                                enterTransition = { fadeIn(tween(220)) },
                                exitTransition = { fadeOut(tween(180)) },
                                popEnterTransition = { fadeIn(tween(220)) },
                                popExitTransition = { fadeOut(tween(180)) },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(AstralRoute.TODAY.route) {
                                    TodayScreen(
                                        bundle = bundle,
                                        quota = quotaState,
                                        aiLanguage = aiLanguage,
                                        ritualStreakDays = ritualStreakDays,
                                        synthesisState = synthesisState,
                                        chatMessages = chatMessages,
                                        chatLoading = chatLoading,
                                        onEditProfile = { showEditProfileDialog = true },
                                        onToggleLanguage = {
                                            viewModel.setAiLanguage(
                                                if (aiLanguage == AiLanguage.EN) AiLanguage.VI else AiLanguage.EN
                                            )
                                        },
                                        onRunSynthesis = { q -> viewModel.runCrossSystemSynthesis(q) },
                                        onRunLocalSynthesis = { q -> viewModel.runCrossSystemSynthesis(q, forceLocal = true) },
                                        onSendChatMessage = { m -> viewModel.sendAstralChatMessage(m) },
                                        onClearChat = viewModel::clearAstralChat,
                                        onEnableEcoLite = { viewModel.setEcoLiteMode(true) },
                                        onOpenAiPlan = { showAiPlanDialog = true },
                                        onOpenInkStudio = { navigateTo(AstralRoute.INK) },
                                        onOpenCharts = { navigateTo(AstralRoute.CHARTS) },
                                        onFlagAi = { reason, excerpt ->
                                            viewModel.submitAiFlag("SYNTHESIS", reason, excerpt)
                                        },
                                        onCardShared = { viewModel.recordCardShared("synthesis") },
                                        isActiveSupporter = engagementStats.donationState.isActiveSupporter,
                                        showHomeDonationBanner = donationPlacement.showHomeBanner,
                                        showPostOpSupportCard = donationPlacement.showPostOperationCard,
                                        activeMilestone = activeMilestone,
                                        onOpenDonationDialog = { openDonationSheet("today") },
                                        onDismissHomeDonationBanner = viewModel::dismissHomeDonationBanner,
                                        onDismissPostOpSupport = viewModel::dismissPostOperationSupportNudge,
                                        onDismissMilestone = viewModel::dismissMilestoneCelebration
                                    )
                                }
                                composable(AstralRoute.CHARTS.route) {
                                    ChartsScreen(
                                        bundle = bundle,
                                        onEditProfile = { showEditProfileDialog = true }
                                    )
                                }
                                composable(AstralRoute.INK.route) {
                                    InkStudioScreen(
                                        userName = bundle.profile.displayName,
                                        signatureAiState = signatureAiState,
                                        historyState = signatureHistory,
                                        onAnalyzeSignature = { strokes, w, h ->
                                            viewModel.analyzeSignature(strokes, w, h)
                                        },
                                        onAnalyzeSignatureLocal = { strokes, w, h ->
                                            viewModel.analyzeSignature(strokes, w, h, forceLocal = true)
                                        },
                                        onDeleteSignature = viewModel::deleteSignatureReading,
                                        onFlagAi = { reason, excerpt ->
                                            viewModel.submitAiFlag("SIGNATURE", reason, excerpt)
                                        },
                                        onDrawingStateChanged = { drawing ->
                                            viewModel.updateUiEngagementState(isUserDrawing = drawing)
                                        },
                                        onMakeoverMilestone = { score ->
                                            viewModel.recordMakeoverHighMatch(score)
                                        },
                                        onCardShared = { viewModel.recordCardShared("signature") },
                                        showPostOpSupportCard = donationPlacement.showPostOperationCard,
                                        onOpenDonationDialog = { openDonationSheet("ink_studio") },
                                        onDismissPostOpSupport = viewModel::dismissPostOperationSupportNudge
                                    )
                                }
                                composable(AstralRoute.ORACLE.route) {
                                    OracleScreen(
                                        bundle = bundle,
                                        hasByokKey = quotaState.byokActive,
                                        talismanState = talismanState,
                                        drawnTarot = drawnTarot,
                                        tarotAiState = tarotAiState,
                                        iChingLines = iChingLines,
                                        iChingResult = iChingResult,
                                        iChingAiState = iChingAiState,
                                        dreamAiState = dreamAiState,
                                        oracleHistory = oracleHistory,
                                        onDrawTarot = viewModel::drawTarotSpread,
                                        onInterpretTarot = { d -> viewModel.interpretTarot(d) },
                                        onInterpretTarotLocal = { d -> viewModel.interpretTarot(d, forceLocal = true) },
                                        onCastIChingLine = viewModel::castIChingCoinLine,
                                        onCastFullIChing = viewModel::castFullIChingHexagram,
                                        onResetIChing = viewModel::resetIChing,
                                        onInterpretIChing = { d -> viewModel.interpretIChing(d) },
                                        onInterpretIChingLocal = { d -> viewModel.interpretIChing(d, forceLocal = true) },
                                        onInterpretDream = { text, mood -> viewModel.interpretDream(text, mood) },
                                        onInterpretDreamLocal = { text, mood -> viewModel.interpretDream(text, mood, forceLocal = true) },
                                        onGenerateTalisman = viewModel::generateVisualTalisman,
                                        onOpenByokSettings = { showAiPlanDialog = true },
                                        onDeleteReading = viewModel::deleteOracleReading,
                                        onFlagAi = viewModel::submitAiFlag,
                                        onCardShared = { viewModel.recordCardShared("oracle") },
                                        showPostOpSupportCard = donationPlacement.showPostOperationCard,
                                        onOpenDonationDialog = { openDonationSheet("oracle") },
                                        onDismissPostOpSupport = viewModel::dismissPostOperationSupportNudge
                                    )
                                }
                                composable(AstralRoute.BONDS.route) {
                                    BondsScreen(
                                        userName = bundle.profile.displayName,
                                        userEmail = userEmail,
                                        isGuestMode = isGuestMode,
                                        quota = quotaState,
                                        activeBond = activeBond,
                                        bondAiState = bondAiState,
                                        historyState = compatibilityHistory,
                                        onEvaluateBond = { name, y, m, d, type, ai ->
                                            viewModel.evaluateBond(name, y, m, d, type, ai)
                                        },
                                        onEvaluateBondLocal = { name, y, m, d, type ->
                                            viewModel.evaluateBond(name, y, m, d, type, requestAiSynthesis = true, forceLocal = true)
                                        },
                                        onLoadSavedBond = viewModel::loadSavedBond,
                                        onDeleteSavedBond = viewModel::deleteCompatibility,
                                        onOpenAiPlan = { showAiPlanDialog = true },
                                        onEditProfile = { showEditProfileDialog = true },
                                        onPinDailyWidget = pinDailyEnergyWidget,
                                        onSignInWithGoogle = {
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = onSignedIn,
                                                onAuthError = { msg -> viewModel.showSnackbarMessage(msg) },
                                                scope = scope
                                            )
                                        },
                                        onSignOut = {
                                            viewModel.voiceNarrator.stop()
                                            if (isGuestMode) {
                                                onExitGuestMode()
                                            } else {
                                                performSignOut(credentialManager, scope)
                                            }
                                        },
                                        onFlagAi = { reason, excerpt ->
                                            viewModel.submitAiFlag("COMPATIBILITY", reason, excerpt)
                                        },
                                        onOpenEngagementInspector = { showEngagementInspector = true },
                                        onCardShared = { viewModel.recordCardShared("compatibility") },
                                        isActiveSupporter = engagementStats.donationState.isActiveSupporter,
                                        supporterChannel = engagementStats.donationState.supporterChannel,
                                        showPostOpSupportCard = donationPlacement.showPostOperationCard,
                                        onOpenDonationDialog = { openDonationSheet("settings_bonds") },
                                        onDismissPostOpSupport = viewModel::dismissPostOperationSupportNudge
                                    )
                                }
                            }

                            if (showEditProfileDialog) {
                                BirthProfileDialog(
                                    profile = bundle.profile,
                                    isFirstRun = bundle.profile.createdAt == null,
                                    onDismiss = { showEditProfileDialog = false },
                                    onSave = { name, year, month, day, hour ->
                                        showEditProfileDialog = false
                                        viewModel.updateBirthProfile(name, year, month, day, hour)
                                    }
                                )
                            }

                            val activeRecovery = quotaRecovery
                            if (activeRecovery != null) {
                                SmartQuotaRecoveryDialog(
                                    recovery = activeRecovery,
                                    quota = quotaState,
                                    onClaimGrace = viewModel::claimGraceCreditsAndRetry,
                                    onOpenPlanAndByok = { showAiPlanDialog = true },
                                    onDismiss = viewModel::dismissQuotaRecovery
                                )
                            }

                            if (showAiPlanDialog) {
                                AiPlanAndByokDialog(
                                    quota = quotaState,
                                    selectedLanguage = aiLanguage,
                                    byokVerifyStatus = byokVerifyStatus,
                                    byokVerifying = byokVerifying,
                                    onSelectLanguage = viewModel::setAiLanguage,
                                    onToggleEcoLite = viewModel::setEcoLiteMode,
                                    onClaimGrace = viewModel::claimGraceCreditsAndRetry,
                                    onVerifyByokKey = viewModel::verifyByokKey,
                                    onSaveByokKey = viewModel::saveByokKey,
                                    onDismiss = {
                                        showAiPlanDialog = false
                                        viewModel.clearByokVerifyStatus()
                                    }
                                )
                            }

                            if (showEngagementInspector) {
                                EngagementInspectorDialog(
                                    stats = engagementStats,
                                    decision = lastSuggestionDecision,
                                    recentEvents = recentAppEvents,
                                    updateInfo = viewModel.currentUpdateAvailability(),
                                    onManualCheckUpdate = {
                                        viewModel.recordManualSuggestionAction(AutoSuggestionType.UPDATE_APP)
                                        AppActionLauncher.openPlayStoreListing(context)
                                    },
                                    onManualShareApp = {
                                        viewModel.recordManualSuggestionAction(AutoSuggestionType.SHARE_APP)
                                        AppActionLauncher.shareApp(context)
                                    },
                                    onManualRateApp = {
                                        viewModel.recordManualSuggestionAction(AutoSuggestionType.RATE_APP)
                                        AppActionLauncher.openPlayStoreListing(context)
                                    },
                                    onRunEvaluationCheck = {
                                        showEngagementInspector = false
                                        viewModel.updateUiEngagementState(hasModalOpen = false)
                                        viewModel.runManualSchedulerCheck()
                                    },
                                    onDismiss = { showEngagementInspector = false }
                                )
                            }

                            val pendingSuggestion = activeAutoSuggestion
                            if (pendingSuggestion != null && !hasAnyModalOpen && !isSplashVisible) {
                                AutoSuggestionDialog(
                                    suggestion = pendingSuggestion,
                                    onAccept = {
                                        when (pendingSuggestion.type) {
                                            AutoSuggestionType.UPDATE_APP,
                                            AutoSuggestionType.RATE_APP -> AppActionLauncher.openPlayStoreListing(context)
                                            AutoSuggestionType.SHARE_APP -> AppActionLauncher.shareApp(context)
                                        }
                                        viewModel.onAutoSuggestionAccepted()
                                    },
                                    onDismissLater = viewModel::onAutoSuggestionDismissed,
                                    onOptOut = viewModel::onAutoSuggestionOptedOut
                                )
                            } else if (showDonationAutoPrompt && !hasAnyModalOpen && !isSplashVisible) {
                                DonationAutoPromptDialog(
                                    totalOperations = engagementStats.totalPositiveActions,
                                    onExploreSupport = {
                                        viewModel.onDonationAutoPromptAccepted()
                                        openDonationSheet("smart_auto_prompt")
                                    },
                                    onDismissLater = { viewModel.onDonationAutoPromptDismissed(optOut = false) },
                                    onOptOut = { viewModel.onDonationAutoPromptDismissed(optOut = true) }
                                )
                            }

                            if (showDonationDialog) {
                                DonationDialog(
                                    isActiveSupporter = engagementStats.donationState.isActiveSupporter,
                                    supporterChannel = engagementStats.donationState.supporterChannel,
                                    onSupporterActivated = viewModel::activateActiveSupporter,
                                    onStatusMessage = viewModel::showSnackbarMessage,
                                    onLogEvent = viewModel::logDonationEvent,
                                    onDismiss = { showDonationDialog = false }
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}
