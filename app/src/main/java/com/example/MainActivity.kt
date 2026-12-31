package com.example

import com.example.review.InAppReviewAndShareManager

import com.example.update.InAppUpdateController
import com.example.update.InAppUpdateHost

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.data.export.UserDataExporter
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.performSignOut
import com.example.data.locale.AppLocaleManager
import com.example.data.repository.AstralRepository
import com.example.data.security.AppLockManager
import com.example.domain.engagement.AppActionLauncher
import com.example.ui.components.AiPlanAndByokDialog
import com.example.ui.components.AnimatedSplashOverlay
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.AutoSuggestionDialog
import com.example.ui.components.BirthProfileDialog
import com.example.ui.components.DonationAutoPromptDialog
import com.example.ui.components.DonationDialog
import com.example.ui.components.EngagementInspectorDialog
import com.example.ui.components.HeaderSupportAction
import com.example.ui.components.LanguagePickerDialog
import com.example.ui.components.LocalAiLanguage
import com.example.ui.components.LocalVoiceNarrator
import com.example.ui.components.PulsingCosmicLoader
import com.example.ui.components.QuotaStatusPill
import com.example.ui.components.SmartQuotaRecoveryDialog
import com.example.widget.DailyEnergyWidgetProvider
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BondsScreen
import com.example.ui.screens.ChartsScreen
import com.example.ui.screens.InkStudioScreen
import com.example.ui.screens.OracleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.AstralInkTheme
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ThemePreferenceManager
import com.example.ui.viewmodel.AstralViewModel
import com.example.ui.viewmodel.DataUiState
import com.example.widget.DailyEnergyWidgetStore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_SETTINGS = "settings"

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
    private lateinit var inAppReviewAndShareManager: InAppReviewAndShareManager

    private lateinit var inAppUpdateController: InAppUpdateController

    private val inAppUpdateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        inAppUpdateController.handleActivityResult(result.resultCode)
    }

    private val pendingShortcutRoute = mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        inAppReviewAndShareManager = InAppReviewAndShareManager(this).also {
            it.recordAppLaunch()
        }
        inAppUpdateController = InAppUpdateController(this).also {
            it.attach(inAppUpdateLauncher)
        }
        inAppUpdateController.checkForUpdates(manual = false, autoLaunchFlow = true)
        // STEP 1: Configure Firebase App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        if (savedInstanceState == null) {
            pendingShortcutRoute.value = intent?.getStringExtra("shortcut_route")
            intent?.removeExtra("shortcut_route")
        }
        ThemePreferenceManager.load(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            InAppUpdateHost(controller = inAppUpdateController) {

            val selectedAccent by ThemePreferenceManager.accentFlow.collectAsStateWithLifecycle()
            AstralInkTheme(accent = selectedAccent) {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                LaunchedEffect(showSplash) {
                    if (showSplash) {
                        delay(1400L)
                        showSplash = false
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val shortcutRoute by pendingShortcutRoute
                        AppContent(
                            isSplashVisible = showSplash,
                            pendingShortcutRoute = shortcutRoute,
                            onShortcutHandled = { pendingShortcutRoute.value = null }
                        )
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("shortcut_route")?.let { route ->
            pendingShortcutRoute.value = route
            intent.removeExtra("shortcut_route")
        }
    }

    override fun onStart() {
        super.onStart()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStart()
    }

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) inAppUpdateController.resumeStalledUpdateIfNeeded()
    }

    override fun onStop() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onStop()
        super.onStop()
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) inAppUpdateController.onDestroy()
        super.onDestroy()
    }
}

@Composable
private fun AppContent(
    isSplashVisible: Boolean,
    pendingShortcutRoute: String? = null,
    onShortcutHandled: () -> Unit = {}
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AstralMainShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                isSplashVisible = isSplashVisible,
                pendingShortcutRoute = pendingShortcutRoute,
                onShortcutHandled = onShortcutHandled
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AstralMainShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    isSplashVisible: Boolean,
    pendingShortcutRoute: String? = null,
    onShortcutHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: AstralViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                AstralViewModel(
                    appContext = app.applicationContext,
                    repository = AstralRepository(app.applicationContext),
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
    val moodCheckIns by viewModel.moodCheckIns.collectAsStateWithLifecycle()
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
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val ritualStreakDays by viewModel.ritualStreakDays.collectAsStateWithLifecycle()
    val byokVerifyStatus by viewModel.byokVerifyStatus.collectAsStateWithLifecycle()
    val byokVerifying by viewModel.byokVerifying.collectAsStateWithLifecycle()
    val engagementStats by viewModel.engagementStats.collectAsStateWithLifecycle()
    val recentAppEvents by viewModel.recentAppEvents.collectAsStateWithLifecycle()
    val lastSuggestionDecision by viewModel.lastSuggestionDecision.collectAsStateWithLifecycle()
    val activeAutoSuggestion by viewModel.activeAutoSuggestion.collectAsStateWithLifecycle()
    val simulateUpdateAvailable by viewModel.simulateUpdateAvailable.collectAsStateWithLifecycle()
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
                viewModel.showSnackbarMessage(resources.getString(R.string.widget_pin_confirm))
            } else {
                viewModel.showSnackbarMessage(resources.getString(R.string.widget_pin_manual))
            }
        } else {
            viewModel.showSnackbarMessage(resources.getString(R.string.widget_pin_manual))
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AstralRoute.TODAY.route

    val snackbarHostState = remember { SnackbarHostState() }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAiPlanDialog by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var showEngagementInspector by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }
    var hasPromptedOnboarding by rememberSaveable(currentUserId) { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppUnlocked by rememberSaveable(currentUserId) {
        mutableStateOf(!(AppLockManager.isLockEnabled(context) && AppLockManager.isDeviceSecure(context)))
    }
    var launchUnlockRequested by remember { mutableStateOf(false) }
    var isLifecycleResumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }

    val unlockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            isAppUnlocked = true
        }
    }

    val requestDeviceUnlock: () -> Unit = {
        val intent = AppLockManager.createUnlockIntent(
            context = context,
            title = resources.getString(R.string.app_lock_prompt_title),
            description = resources.getString(R.string.app_lock_prompt_desc)
        )
        if (intent != null) {
            runCatching { unlockLauncher.launch(intent) }
        } else {
            isAppUnlocked = true
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleResumed = true
                    if (!AppLockManager.isLockEnabled(context) || !AppLockManager.isDeviceSecure(context)) {
                        isAppUnlocked = true
                    }
                }
                Lifecycle.Event.ON_PAUSE -> isLifecycleResumed = false
                Lifecycle.Event.ON_STOP -> {
                    val isConfigChange = unwrapMainActivity(context)?.isChangingConfigurations == true
                    if (!isConfigChange && AppLockManager.isLockEnabled(context) && AppLockManager.isDeviceSecure(context)) {
                        isAppUnlocked = false
                        launchUnlockRequested = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isAppUnlocked, isSplashVisible, isLifecycleResumed) {
        if (!AppLockManager.isLockEnabled(context) || !AppLockManager.isDeviceSecure(context)) {
            isAppUnlocked = true
            return@LaunchedEffect
        }
        if (!isAppUnlocked && !isSplashVisible && isLifecycleResumed && !launchUnlockRequested) {
            launchUnlockRequested = true
            requestDeviceUnlock()
        }
    }

    val applyAppAndAiLocale: (String) -> Unit = { tag ->
        viewModel.syncAiLanguageFromLocaleTag(tag)
        AppLocaleManager.applyLocale(context, tag)
    }

    val openDonationSheet: (String) -> Unit = { source ->
        showDonationDialog = true
        viewModel.logDonationEvent(AppEventType.DONATION_SHEET_OPENED, source)
    }

    val hasAnyModalOpen = showEditProfileDialog ||
        showAiPlanDialog ||
        showLanguagePickerDialog ||
        quotaRecovery != null ||
        showEngagementInspector ||
        showDonationDialog ||
        !isAppUnlocked

    LaunchedEffect(currentRoute, hasAnyModalOpen, isSplashVisible) {
        viewModel.updateUiEngagementState(
            currentScreen = currentRoute,
            hasModalOpen = hasAnyModalOpen,
            isSplashVisible = isSplashVisible
        )
    }

    val bundleForOnboarding = (chartBundleState as? DataUiState.Success)?.data
    LaunchedEffect(bundleForOnboarding?.profile?.createdAt) {
        if (bundleForOnboarding != null && bundleForOnboarding.profile.createdAt == null && !hasPromptedOnboarding) {
            hasPromptedOnboarding = true
            showEditProfileDialog = true
        }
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

    LaunchedEffect(pendingShortcutRoute, chartBundleState is DataUiState.Success) {
        val target = pendingShortcutRoute ?: return@LaunchedEffect
        if (chartBundleState !is DataUiState.Success) return@LaunchedEffect
        val dest = AstralRoute.entries.firstOrNull { it.route == target }
        if (dest != null) {
            navigateTo(dest)
        }
        onShortcutHandled()
    }

    CompositionLocalProvider(
        LocalVoiceNarrator provides viewModel.voiceNarrator,
        LocalAiLanguage provides aiLanguage
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 600.dp
        val isSettingsScreen = currentRoute == ROUTE_SETTINGS
        val activeMainRoute = AstralRoute.entries.firstOrNull { it.route == currentRoute }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isSettingsScreen) {
                    Column {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (activeMainRoute != null) {
                                        Text(
                                            text = "· ${stringResource(activeMainRoute.labelRes)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MutedStarlight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            actions = {
                                HeaderSupportAction(
                                    isActiveSupporter = engagementStats.donationState.isActiveSupporter,
                                    onClick = { openDonationSheet("top_bar") }
                                )
                                QuotaStatusPill(
                                    quota = quotaState,
                                    onClick = { showAiPlanDialog = true }
                                )
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        navController.navigate(ROUTE_SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier.testTag("top_bar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = stringResource(R.string.settings_title),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    }
                }
            },
            bottomBar = {
                if (!useRail && !isSettingsScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AstralRoute.entries.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val destLabel = stringResource(dest.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = destLabel
                                    )
                                },
                                label = { Text(destLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MutedStarlight,
                                    unselectedTextColor = MutedStarlight
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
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
                if (useRail && !isSettingsScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            IconButton(
                                onClick = { navigateTo(AstralRoute.TODAY) },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = stringResource(R.string.app_name),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        Spacer(Modifier.height(6.dp))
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
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MutedStarlight,
                                    unselectedTextColor = MutedStarlight
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.settings_title)
                                )
                            },
                            label = { Text(stringResource(R.string.settings_title), maxLines = 1) },
                            colors = NavigationRailItemDefaults.colors(
                                unselectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedTextColor = MutedStarlight
                            ),
                            modifier = Modifier
                                .padding(bottom = 10.dp)
                                .testTag("rail_settings")
                        )
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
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
                                        moodCheckIns = moodCheckIns,
                                        onSaveMoodCheckIn = viewModel::saveDailyMoodCheckIn,
                                        synthesisState = synthesisState,
                                        chatMessages = chatMessages,
                                        chatLoading = chatLoading,
                                        onEditProfile = { showEditProfileDialog = true },
                                        onOpenLanguagePicker = { showLanguagePickerDialog = true },
                                        onRunSynthesis = { q -> viewModel.runCrossSystemSynthesis(q) },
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
                                        onAnalyzeSignaturePhoto = viewModel::analyzeSignaturePhoto,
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
                                        onCastIChingLine = viewModel::castIChingCoinLine,
                                        onCastFullIChing = viewModel::castFullIChingHexagram,
                                        onResetIChing = viewModel::resetIChing,
                                        onInterpretIChing = { d -> viewModel.interpretIChing(d) },
                                        onInterpretDream = { text, mood -> viewModel.interpretDream(text, mood) },
                                        onGenerateTalisman = viewModel::generateVisualTalisman,
                                        onOpenByokSettings = { showAiPlanDialog = true },
                                        onToggleFavorite = viewModel::toggleOracleFavorite,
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
                                        activeBond = activeBond,
                                        bondAiState = bondAiState,
                                        historyState = compatibilityHistory,
                                        onEvaluateBond = { name, y, m, d, type, ai ->
                                            viewModel.evaluateBond(name, y, m, d, type, ai)
                                        },
                                        onLoadSavedBond = viewModel::loadSavedBond,
                                        onDeleteSavedBond = viewModel::deleteCompatibility,
                                        onFlagAi = { reason, excerpt ->
                                            viewModel.submitAiFlag("COMPATIBILITY", reason, excerpt)
                                        },
                                        onCardShared = { viewModel.recordCardShared("compatibility") },
                                        showPostOpSupportCard = donationPlacement.showPostOperationCard,
                                        onOpenDonationDialog = { openDonationSheet("bonds") },
                                        onDismissPostOpSupport = viewModel::dismissPostOperationSupportNudge
                                    )
                                }
                                composable(ROUTE_SETTINGS) {
                                    val selectedAccent by ThemePreferenceManager.accentFlow.collectAsStateWithLifecycle()
                                    SettingsScreen(
                                        profile = bundle.profile,
                                        userEmail = userEmail,
                                        quota = quotaState,
                                        isActiveSupporter = engagementStats.donationState.isActiveSupporter,
                                        supporterChannel = engagementStats.donationState.supporterChannel,
                                        isDeletingAccount = isDeletingAccount,
                                        onBack = { navController.popBackStack() },
                                        onLocaleSelected = applyAppAndAiLocale,
                                        selectedAccent = selectedAccent,
                                        onSelectAccent = { palette ->
                                            ThemePreferenceManager.setAccent(context, palette)
                                        },
                                        onOpenAiPlan = { showAiPlanDialog = true },
                                        onEditProfile = { showEditProfileDialog = true },
                                        onPinDailyWidget = pinDailyEnergyWidget,
                                        onCheckUpdate = {
                                            viewModel.recordManualSuggestionAction(AutoSuggestionType.UPDATE_APP)
                                            AppActionLauncher.openPlayStoreListing(context)
                                        },
                                        onShareApp = {
                                            viewModel.recordManualSuggestionAction(AutoSuggestionType.SHARE_APP)
                                            AppActionLauncher.shareApp(context)
                                        },
                                        onRateApp = {
                                            viewModel.recordManualSuggestionAction(AutoSuggestionType.RATE_APP)
                                            AppActionLauncher.openPlayStoreListing(context)
                                        },
                                        onOpenEngagementInspector = { showEngagementInspector = true },
                                        onOpenDonationDialog = { openDonationSheet("settings") },
                                        onStatusMessage = viewModel::showSnackbarMessage,
                                        onExportData = {
                                            val chooserTitle = resources.getString(R.string.settings_export_chooser)
                                            val bonds = (compatibilityHistory as? DataUiState.Success)?.data.orEmpty()
                                            val oracles = (oracleHistory as? DataUiState.Success)?.data.orEmpty()
                                            val sigs = (signatureHistory as? DataUiState.Success)?.data.orEmpty()
                                            scope.launch {
                                                val exportDate = com.example.domain.engine.MoodAlignmentEngine.todayIso()
                                                val uri = withContext(Dispatchers.IO) {
                                                    val json = UserDataExporter.buildExportJson(
                                                        profile = bundle.profile,
                                                        moodCheckIns = moodCheckIns,
                                                        savedBonds = bonds,
                                                        oracleReadings = oracles,
                                                        signatureReadings = sigs,
                                                        exportedAtIso = exportDate
                                                    )
                                                    UserDataExporter.writeExportFile(
                                                        context = context,
                                                        jsonContent = json,
                                                        dateIso = exportDate
                                                    )
                                                }
                                                val ok = uri != null && UserDataExporter.launchShareChooser(
                                                    context = context,
                                                    uri = uri,
                                                    chooserTitle = chooserTitle,
                                                    dateIso = exportDate
                                                )
                                                viewModel.showSnackbarMessage(
                                                    resources.getString(
                                                        if (ok) R.string.settings_export_success else R.string.settings_export_error
                                                    )
                                                )
                                            }
                                        },
                                        onRestoreBackup = viewModel::restoreBackupBundle,
                                        onDeleteAccount = {
                                            viewModel.deleteAccountAndData {
                                                DailyEnergyWidgetStore.clearAll(context)
                                                performSignOut(credentialManager, scope)
                                            }
                                        },
                                        onSignOut = {
                                            viewModel.voiceNarrator.stop()
                                            DailyEnergyWidgetStore.clearAll(context)
                                            performSignOut(credentialManager, scope)
                                        }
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
                                    onOpenLanguagePicker = {
                                        showAiPlanDialog = false
                                        showLanguagePickerDialog = true
                                    },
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

                            if (showLanguagePickerDialog) {
                                LanguagePickerDialog(
                                    selectedTag = AppLocaleManager.getSelectedLocaleTag(context),
                                    onSelectLocale = { tag ->
                                        showLanguagePickerDialog = false
                                        applyAppAndAiLocale(tag)
                                    },
                                    onDismiss = { showLanguagePickerDialog = false }
                                )
                            }

                            if (showEngagementInspector) {
                                EngagementInspectorDialog(
                                    stats = engagementStats,
                                    decision = lastSuggestionDecision,
                                    recentEvents = recentAppEvents,
                                    updateInfo = viewModel.currentUpdateAvailability(),
                                    simulateUpdateAvailable = simulateUpdateAvailable,
                                    onToggleSimulateUpdate = viewModel::toggleSimulateUpdateAvailable,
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
    if (!isAppUnlocked && !isSplashVisible) {
        AppLockOverlay(onUnlockClick = requestDeviceUnlock)
    }
    }
    }
}

private fun unwrapMainActivity(context: Context): Activity? {
    var current: Context? = context
    while (current is ContextWrapper) {
        if (current is Activity) return current
        val next = current.baseContext
        if (next === current) return null
        current = next
    }
    return null
}
