package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ReceiptLong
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import kotlinx.coroutines.launch
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.Contribution
import com.example.data.FinancialAiRepository
import com.example.data.FirestorePortfolioAdapter
import com.example.data.GoalPhase
import com.example.data.InvestmentRepository
import com.example.data.LocalInvestmentRepository
import com.example.data.NetworkMonitor
import com.example.data.PendingContributionDraft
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
import com.example.ui.MercadoPagoCheckoutScreen
import com.example.ui.OverviewScreen
import com.example.ui.SettingsScreen
import com.example.ui.SyncStatusPill
import com.example.ui.TransactionsScreen
import com.example.security.AppLockHelper
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Meta10KTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW(R.string.nav_overview, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    CHARTS(R.string.nav_charts, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    MENTOR(R.string.nav_tips, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    GOALS(R.string.nav_goals, Icons.Filled.Flag, Icons.Outlined.Flag),
    SETTINGS(R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
    TRANSACTIONS(R.string.nav_transactions, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)
}

class MainActivity : ComponentActivity() {
    private val _checkoutReturnUri = MutableStateFlow<Uri?>(null)
    private val checkoutReturnUri: StateFlow<Uri?> = _checkoutReturnUri.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        captureCheckoutDeepLink(intent)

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
                    val pendingDeepLink by checkoutReturnUri.collectAsStateWithLifecycle()
                    var appUnlocked by rememberSaveable {
                        mutableStateOf(!AppLockHelper.isLockEnabled(this@MainActivity))
                    }
                    if (appUnlocked) {
                        AppContent(
                            checkoutReturnUri = pendingDeepLink,
                            onConsumeCheckoutReturnUri = { _checkoutReturnUri.value = null }
                        )
                    } else {
                        BiometricLockGate(
                            onUnlocked = { appUnlocked = true }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureCheckoutDeepLink(intent)
    }

    private fun captureCheckoutDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme.equals("meta10k", ignoreCase = true) &&
            uri.host.equals("checkout", ignoreCase = true) &&
            (uri.path.orEmpty().startsWith("/retorno"))
        ) {
            _checkoutReturnUri.value = uri
        }
    }
}

@Composable
private fun BiometricLockGate(
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val credentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onUnlocked()
        } else {
            errorMsg = "Autenticação necessária para acessar sua carteira."
        }
    }

    fun triggerAuth() {
        errorMsg = null
        if (activity == null) {
            onUnlocked()
            return
        }
        AppLockHelper.authenticate(
            activity = activity,
            title = "Meta 10K",
            subtitle = "Confirme sua identidade para acessar seu patrimônio",
            onSuccess = onUnlocked,
            onError = { msg ->
                if (msg.isNotBlank()) errorMsg = msg
            },
            onFallbackToCredential = {
                val intent = AppLockHelper.createDeviceCredentialIntent(
                    context = context,
                    title = "Meta 10K",
                    subtitle = "Use o PIN, padrão ou senha do aparelho"
                )
                if (intent != null) {
                    credentialLauncher.launch(intent)
                } else {
                    onUnlocked()
                }
            }
        )
    }

    LaunchedEffect(Unit) {
        triggerAuth()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(GoldSecondary)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.45f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Sessão bloqueada",
                                tint = GoldBright,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = "META 10K",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                    Text(
                        text = "Sessão protegida",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Confirme sua biometria ou credencial do dispositivo para visualizar seu patrimônio consolidado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { triggerAuth() },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("biometric_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text("Desbloquear acesso")
                    }
                }
            }
        }
    }
}

@Composable
fun AppContent(
    checkoutReturnUri: Uri? = null,
    onConsumeCheckoutReturnUri: () -> Unit = {}
) {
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
                    checkoutReturnUri = checkoutReturnUri,
                    onConsumeCheckoutReturnUri = onConsumeCheckoutReturnUri,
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
                    checkoutReturnUri = checkoutReturnUri,
                    onConsumeCheckoutReturnUri = onConsumeCheckoutReturnUri,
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
    checkoutReturnUri: Uri?,
    onConsumeCheckoutReturnUri: () -> Unit,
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
    val checkoutState by viewModel.checkoutState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.OVERVIEW) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingContribution by remember { mutableStateOf<Contribution?>(null) }
    var pendingCheckoutDraft by remember { mutableStateOf<PendingContributionDraft?>(null) }

    LaunchedEffect(checkoutReturnUri, viewModel) {
        val uri = checkoutReturnUri ?: return@LaunchedEffect
        val rawPaymentId = uri.getQueryParameter("payment_id")
            ?: uri.getQueryParameter("collection_id")
            ?: ""
        val safePaymentId = rawPaymentId.filter(Char::isDigit).take(30)
        val statusParam = uri.getQueryParameter("status")
            ?: uri.getQueryParameter("collection_status")
            ?: ""
        val restoredDraft = pendingCheckoutDraft ?: viewModel.loadPendingCheckoutDraft()
        if (restoredDraft != null) {
            pendingCheckoutDraft = restoredDraft
            if (safePaymentId.isNotBlank()) {
                viewModel.checkMercadoPagoPaymentStatus(
                    draft = restoredDraft,
                    paymentId = safePaymentId,
                    methodLabel = "Pagamento Online"
                )
            } else if (statusParam.isNotBlank()) {
                snackbarHostState.showSnackbar("Retorno do Mercado Pago recebido (status: $statusParam).")
            }
        } else if (safePaymentId.isNotBlank()) {
            snackbarHostState.showSnackbar("Retorno recebido (#$safePaymentId), mas não há rascunho pendente.")
        }
        onConsumeCheckoutReturnUri()
    }

    BackHandler(enabled = currentTab != AppTab.OVERVIEW && pendingCheckoutDraft == null) {
        currentTab = AppTab.OVERVIEW
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (pendingCheckoutDraft != null) return@Scaffold
            val investorName = (dashboardState as? UiState.Success)?.data?.profile?.investorName.orEmpty().trim()
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBg,
                    titleContentColor = TextPrimary
                ),
                navigationIcon = {
                    if (currentTab == AppTab.TRANSACTIONS) {
                        IconButton(
                            onClick = { currentTab = AppTab.OVERVIEW },
                            modifier = Modifier.testTag("top_bar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar ao Painel",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                title = {
                    Column {
                        Text(
                            text = when (currentTab) {
                                AppTab.SETTINGS -> "Configurações"
                                AppTab.TRANSACTIONS -> "Transações"
                                else -> stringResource(R.string.app_name)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = when {
                                currentTab == AppTab.TRANSACTIONS -> "Extrato consolidado de operações"
                                investorName.isNotEmpty() && currentTab != AppTab.SETTINGS -> investorName
                                else -> stringResource(R.string.tagline_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    val hideBalances = (dashboardState as? UiState.Success)?.data?.profile?.hideBalances == true
                    if (!isLocalTestMode) {
                        Box(modifier = Modifier.padding(end = 2.dp)) {
                            SyncStatusPill(
                                syncStatus = syncStatus,
                                isLocalTestMode = false
                            )
                        }
                    }
                    if (dashboardState is UiState.Success) {
                        IconButton(
                            onClick = { viewModel.toggleHideBalances() },
                            modifier = Modifier.testTag("top_bar_privacy_button")
                        ) {
                            Icon(
                                imageVector = if (hideBalances) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (hideBalances) "Mostrar valores" else "Ocultar valores",
                                tint = if (hideBalances) com.example.ui.theme.EmeraldBright else TextSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    if (currentTab != AppTab.TRANSACTIONS) {
                        IconButton(
                            onClick = { currentTab = AppTab.TRANSACTIONS },
                            modifier = Modifier.testTag("top_bar_transactions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = "Ver todas as transações",
                                tint = TextSecondary,
                                modifier = Modifier.size(21.dp)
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
            if (pendingCheckoutDraft == null && (currentTab == AppTab.OVERVIEW || currentTab == AppTab.CHARTS)) {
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
            if (pendingCheckoutDraft != null) return@Scaffold
            NavigationBar(
                containerColor = ObsidianSurface,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.filter { it != AppTab.TRANSACTIONS && it != AppTab.SETTINGS }.forEach { tab ->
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
                                    viewModel.resetCheckoutState()
                                    pendingCheckoutDraft = PendingContributionDraft(
                                        amountCents = cents,
                                        category = metrics.profile.safeDefaultCategory(),
                                        phase = defaultPhase,
                                        note = "Investimento rápido",
                                        investedDateMillis = System.currentTimeMillis()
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
                                    viewModel.deleteContribution(item.id, emitFeedback = false)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Investimento removido.",
                                            actionLabel = "Desfazer",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreContribution(item)
                                        }
                                    }
                                },
                                onOpenMentorTab = {
                                    currentTab = AppTab.MENTOR
                                },
                                onOpenTransactionsTab = {
                                    currentTab = AppTab.TRANSACTIONS
                                },
                                onToggleProgressiveDeposit = { number ->
                                    val depositVal = number.toLong()
                                    val isCompleted = depositVal in metrics.profile.completedDeposits
                                    if (isCompleted) {
                                        viewModel.toggleProgressiveDeposit(
                                            number = number,
                                            profile = metrics.profile,
                                            contributions = metrics.contributions
                                        )
                                    } else if (depositVal in 1L..141L) {
                                        viewModel.resetCheckoutState()
                                        pendingCheckoutDraft = PendingContributionDraft(
                                            amountCents = depositVal * 100L,
                                            category = metrics.profile.safeDefaultCategory(),
                                            phase = if (number <= 100) GoalPhase.BASE_5K else GoalPhase.META_2027,
                                            note = "Depósito #$number do calendário",
                                            investedDateMillis = System.currentTimeMillis(),
                                            progressiveDepositNumber = number
                                        )
                                    }
                                },
                                onAddMonthlyDeposit = { monthKey, amountCents ->
                                    viewModel.resetCheckoutState()
                                    pendingCheckoutDraft = viewModel.buildMonthlyDraft(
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
                                onSaveInvestorSettings = { name, email, invProf, defCat, enabledCats, customAssets, hide, remEnabled, remHour, remMin, feedback ->
                                    viewModel.updateInvestorSettings(
                                        investorName = name,
                                        payerEmail = email,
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
                        AppTab.TRANSACTIONS -> {
                            TransactionsScreen(
                                metrics = metrics,
                                onEditContribution = { item ->
                                    editingContribution = item
                                    showAddSheet = true
                                },
                                onDeleteContribution = { item ->
                                    viewModel.deleteContribution(item.id, emitFeedback = false)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Investimento removido.",
                                            actionLabel = "Desfazer",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreContribution(item)
                                        }
                                    }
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
                                    // Open Mercado Pago checkout screen for new contributions
                                    viewModel.resetCheckoutState()
                                    pendingCheckoutDraft = PendingContributionDraft(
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

                    val activeDraft = pendingCheckoutDraft
                    if (activeDraft != null) {
                        MercadoPagoCheckoutScreen(
                            draft = activeDraft,
                            configMode = viewModel.mercadoPagoConfigMode,
                            isSandbox = viewModel.mercadoPagoIsSandbox,
                            defaultEmail = metrics.profile.payerEmail.ifBlank { userEmail.orEmpty() },
                            checkoutState = checkoutState,
                            onGeneratePix = { payerEmail ->
                                viewModel.startMercadoPagoPix(
                                    draft = activeDraft,
                                    payerEmail = payerEmail,
                                    investorName = metrics.profile.investorName
                                )
                            },
                            onGenerateCheckoutPro = { payerEmail ->
                                viewModel.startMercadoPagoCheckoutPro(
                                    draft = activeDraft,
                                    payerEmail = payerEmail
                                )
                            },
                            onCheckPaymentStatus = { paymentId, methodLabel ->
                                viewModel.checkMercadoPagoPaymentStatus(
                                    draft = activeDraft,
                                    paymentId = paymentId,
                                    methodLabel = methodLabel
                                )
                            },
                            onRegisterManually = {
                                viewModel.recordManualDraft(activeDraft)
                                viewModel.clearPendingCheckoutDraft()
                                viewModel.resetCheckoutState()
                                pendingCheckoutDraft = null
                            },
                            onShowMessage = { msg ->
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                            },
                            onBack = {
                                viewModel.clearPendingCheckoutDraft()
                                viewModel.resetCheckoutState()
                                pendingCheckoutDraft = null
                            }
                        )
                    }
                }
            }
        }
    }
}
