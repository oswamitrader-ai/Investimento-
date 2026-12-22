package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.Contribution
import com.example.data.FinancialAiRepository
import com.example.data.FirestorePortfolioAdapter
import com.example.data.GoalPhase
import com.example.data.InvestmentRepository
import com.example.data.LocalInvestmentRepository
import com.example.data.NetworkMonitor
import com.example.data.SyncStatus
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.ReminderPreferences
import com.example.ui.AddContributionSheet
import com.example.ui.ChartsScreen
import com.example.ui.GoalsAndSettingsScreen
import com.example.ui.MainViewModel
import com.example.ui.MentorAiScreen
import com.example.ui.OverviewScreen
import com.example.ui.SettingsScreen
import com.example.ui.SyncStatusPill
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.Meta10KTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW(R.string.nav_overview, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CHARTS(R.string.nav_charts, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    MENTOR(R.string.nav_tips, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    GOALS(R.string.nav_goals, Icons.Filled.Flag, Icons.Outlined.Flag),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        DailyReminderScheduler.ensureNotificationChannel(this)
        if (ReminderPreferences.isEnabled(this)) {
            DailyReminderScheduler.scheduleDailyReminder(
                context = this,
                enabled = true,
                hour = ReminderPreferences.getHour(this),
                minute = ReminderPreferences.getMinute(this)
            )
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianSurface.toArgb())
        )

        setContent {
            Meta10KTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var testModeActive by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedAppShell(
                    sessionKey = user.uid,
                    isLocalTestMode = false,
                    userEmail = user.email,
                    onExitToWelcome = { testModeActive = false },
                    onGoogleConnected = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
        testModeActive -> {
            key(LocalInvestmentRepository.LOCAL_TEST_USER_ID) {
                AuthenticatedAppShell(
                    sessionKey = LocalInvestmentRepository.LOCAL_TEST_USER_ID,
                    isLocalTestMode = true,
                    userEmail = null,
                    onExitToWelcome = { testModeActive = false },
                    onGoogleConnected = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
        else -> {
            AuthScreen(
                onEnterApp = {
                    testModeActive = true
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    sessionKey: String,
    isLocalTestMode: Boolean,
    userEmail: String?,
    onExitToWelcome: () -> Unit,
    onGoogleConnected: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val networkMonitor = NetworkMonitor(app)
                val repository = if (isLocalTestMode) {
                    LocalInvestmentRepository(app)
                } else {
                    val db = InvestmentRepository.createConfiguredFirestore(app)
                    FirestorePortfolioAdapter(InvestmentRepository(db, networkMonitor))
                }
                val aiRepository = FinancialAiRepository()
                MainViewModel(
                    repository = repository,
                    aiRepository = aiRepository,
                    networkMonitor = networkMonitor,
                    appContext = app,
                    currentUserId = sessionKey
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val tipsState by viewModel.tipsState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiReportState by viewModel.aiReportState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.OVERVIEW) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingContribution by remember { mutableStateOf<Contribution?>(null) }

    BackHandler(enabled = currentTab != AppTab.OVERVIEW) {
        currentTab = AppTab.OVERVIEW
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val investorName = (dashboardState as? UiState.Success)?.data?.profile?.investorName.orEmpty().trim()
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBg,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Column {
                        Text(
                            text = if (currentTab == AppTab.SETTINGS) {
                                "Configurações"
                            } else {
                                stringResource(R.string.app_name)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = if (investorName.isNotEmpty() && currentTab != AppTab.SETTINGS) {
                                "Olá, $investorName!"
                            } else {
                                stringResource(R.string.tagline_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (!isLocalTestMode) {
                        Box(modifier = Modifier.padding(end = 4.dp)) {
                            SyncStatusPill(
                                syncStatus = syncStatus,
                                isLocalTestMode = false
                            )
                        }
                    }
                    if (currentTab != AppTab.SETTINGS) {
                        IconButton(
                            onClick = { currentTab = AppTab.SETTINGS },
                            modifier = Modifier.testTag("top_bar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Abrir configurações",
                                tint = TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (currentTab == AppTab.OVERVIEW || currentTab == AppTab.CHARTS) {
                FloatingActionButton(
                    onClick = {
                        editingContribution = null
                        showAddSheet = true
                    },
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_contribution_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.add_contribution)
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = ObsidianSurface,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldBright,
                            selectedTextColor = EmeraldBright,
                            indicatorColor = ObsidianSurfaceVariant,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        ),
                        modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = dashboardState) {
                UiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
                is UiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                is UiState.Success -> {
                    val metrics = state.data
                    val defaultPhase = if (metrics.totalInvestedCents < metrics.profile.phaseOneTargetCents) {
                        GoalPhase.BASE_5K
                    } else {
                        GoalPhase.META_2027
                    }

                    when (currentTab) {
                        AppTab.OVERVIEW -> {
                            OverviewScreen(
                                metrics = metrics,
                                syncStatus = if (isLocalTestMode) {
                                    SyncStatus(isOnline = false, hasPendingWrites = false)
                                } else {
                                    syncStatus
                                },
                                onQuickAdd = { cents ->
                                    viewModel.addContribution(
                                        amountCents = cents,
                                        category = metrics.profile.safeDefaultCategory(),
                                        phase = defaultPhase,
                                        note = "Aporte rápido"
                                    )
                                },
                                onOpenAddSheet = {
                                    editingContribution = null
                                    showAddSheet = true
                                },
                                onEditContribution = { item ->
                                    editingContribution = item
                                    showAddSheet = true
                                },
                                onDeleteContribution = { item ->
                                    viewModel.deleteContribution(item.id)
                                },
                                onOpenMentorTab = {
                                    currentTab = AppTab.MENTOR
                                },
                                onToggleProgressiveDeposit = { number ->
                                    viewModel.toggleProgressiveDeposit(
                                        number = number,
                                        profile = metrics.profile,
                                        contributions = metrics.contributions
                                    )
                                },
                                onAddMonthlyDeposit = { monthKey, amountCents ->
                                    viewModel.addMonthlyCalendarDeposit(
                                        monthKey = monthKey,
                                        amountCents = amountCents,
                                        profile = metrics.profile
                                    )
                                },
                                onRemoveMonthlyDeposit = { monthKey ->
                                    viewModel.removeMonthlyCalendarDeposit(
                                        monthKey = monthKey,
                                        contributions = metrics.contributions
                                    )
                                },
                                onToggleSkipMonth = { monthKey ->
                                    viewModel.toggleSkipMonth(
                                        monthKey = monthKey,
                                        profile = metrics.profile
                                    )
                                },
                                onResetMonthlyPlan = {
                                    viewModel.resetMonthlyPlanStart()
                                }
                            )
                        }
                        AppTab.CHARTS -> {
                            ChartsScreen(metrics = metrics)
                        }
                        AppTab.MENTOR -> {
                            MentorAiScreen(
                                metrics = metrics,
                                aiState = aiState,
                                aiReportState = aiReportState,
                                chatState = chatState,
                                tipsState = tipsState,
                                isOnline = syncStatus.isOnline,
                                onGenerateTip = { topic, question ->
                                    viewModel.generatePersonalizedAdvice(topic, question)
                                },
                                onAnalyzeSimulations = { summary ->
                                    viewModel.analyzeSimulations(summary)
                                },
                                onSendChatMessage = { msg, summary ->
                                    viewModel.sendChatMessage(msg, summary)
                                },
                                onClearChat = {
                                    viewModel.clearChatHistory()
                                },
                                onToggleBookmark = { id, bookmarked ->
                                    viewModel.toggleTipBookmark(id, bookmarked)
                                },
                                onDeleteTip = { id ->
                                    viewModel.deleteTip(id)
                                }
                            )
                        }
                        AppTab.GOALS -> {
                            GoalsAndSettingsScreen(
                                profile = metrics.profile,
                                onSaveGoals = { goalPhases, year, monthly, enabled, hour, minute, investorProf ->
                                    viewModel.updateGoalsAndReminder(
                                        goalPhases = goalPhases,
                                        targetYear = year,
                                        monthlyGoalCents = monthly,
                                        dailyReminderEnabled = enabled,
                                        reminderHour = hour,
                                        reminderMinute = minute,
                                        investorProfile = investorProf
                                    )
                                },
                                onOpenSettingsTab = {
                                    currentTab = AppTab.SETTINGS
                                }
                            )
                        }
                        AppTab.SETTINGS -> {
                            SettingsScreen(
                                profile = metrics.profile,
                                isLocalTestMode = isLocalTestMode,
                                userEmail = userEmail,
                                onSaveInvestorSettings = { name, invProf, defCat, enabledCats, customAssets, hide, remEnabled, remHour, remMin, feedback ->
                                    viewModel.updateInvestorSettings(
                                        investorName = name,
                                        investorProfile = invProf,
                                        defaultCategory = defCat,
                                        enabledCategories = enabledCats,
                                        customAssetTypes = customAssets,
                                        hideBalances = hide,
                                        dailyReminderEnabled = remEnabled,
                                        reminderHour = remHour,
                                        reminderMinute = remMin,
                                        feedbackMessage = feedback
                                    )
                                },
                                onGoogleConnected = onGoogleConnected,
                                onSignOut = {
                                    if (isLocalTestMode) {
                                        onExitToWelcome()
                                    } else {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onExitToWelcome
                                        )
                                    }
                                },
                                onExitApp = {
                                    (context as? Activity)?.finishAffinity()
                                },
                                onShowFeedback = { msg ->
                                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    if (showAddSheet) {
                        AddContributionSheet(
                            editing = editingContribution,
                            defaultPhase = defaultPhase,
                            enabledCategories = metrics.profile.safeEnabledCategories(),
                            defaultCategory = metrics.profile.safeDefaultCategory(),
                            customAssetTypes = metrics.profile.customAssetTypes,
                            onDismiss = {
                                showAddSheet = false
                                editingContribution = null
                            },
                            onConfirm = { amountCents, category, phase, note, dateMillis ->
                                val targetEdit = editingContribution
                                if (targetEdit != null && targetEdit.id.isNotBlank()) {
                                    viewModel.updateContribution(
                                        contributionId = targetEdit.id,
                                        amountCents = amountCents,
                                        category = category,
                                        phase = phase,
                                        note = note,
                                        investedDateMillis = dateMillis
                                    )
                                } else {
                                    viewModel.addContribution(
                                        amountCents = amountCents,
                                        category = category,
                                        phase = phase,
                                        note = note,
                                        investedDateMillis = dateMillis
                                    )
                                }
                                showAddSheet = false
                                editingContribution = null
                            }
                        )
                    }
                }
            }
        }
    }
}
