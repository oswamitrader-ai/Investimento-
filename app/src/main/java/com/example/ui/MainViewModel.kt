package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiAgentReport
import com.example.data.AssetCategory
import com.example.data.Contribution
import com.example.data.FinancialAiRepository
import com.example.data.FinancialTipRecord
import com.example.data.FormatUtils
import com.example.data.GeneratedFinancialAdvice
import com.example.data.GoalPhase
import com.example.data.GoalPhaseConfig
import com.example.data.InvestmentRepository
import com.example.data.InvestorProfile
import com.example.data.MentorChatMessage
import com.example.data.MercadoPagoConfigMode
import com.example.data.MercadoPagoRepository
import com.example.data.NetworkMonitor
import com.example.data.PendingContributionDraft
import com.example.data.PortfolioRepository
import com.example.data.SnapshotResult
import com.example.data.SyncStatus
import com.example.data.UiState
import com.example.data.UserGoalProfile
import com.example.data.currentMonthKey
import com.example.notifications.DailyReminderScheduler
import com.example.notifications.ReminderPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class MonthlyBarPoint(
    val monthKey: String,
    val label: String,
    val totalCents: Long,
    val cumulativeCents: Long
)

data class CategorySlice(
    val category: AssetCategory,
    val amountCents: Long,
    val fraction: Float
)

data class DashboardMetrics(
    val profile: UserGoalProfile,
    val contributions: List<Contribution>,
    val totalInvestedCents: Long,
    val phaseOneInvestedCents: Long,
    val phaseTwoInvestedCents: Long,
    val phaseOneProgress: Float,
    val phaseTwoProgress: Float,
    val overallProgress: Float,
    val currentMonthCents: Long,
    val monthlyBars: List<MonthlyBarPoint>,
    val categorySlices: List<CategorySlice>,
    val distinctActiveMonths: Int,
    val averageMonthlyCents: Long,
    val estimatedMonthsRemaining: Int?
)

sealed interface AiTipUiState {
    data object Idle : AiTipUiState
    data object Loading : AiTipUiState
    data class Success(val advice: GeneratedFinancialAdvice) : AiTipUiState
    data class Error(val message: String) : AiTipUiState
}

sealed interface AiReportUiState {
    data object Idle : AiReportUiState
    data object Loading : AiReportUiState
    data class Success(val report: AiAgentReport) : AiReportUiState
    data class Error(val message: String) : AiReportUiState
}

data class MentorChatUiState(
    val messages: List<MentorChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val streamingText: String = "",
    val error: String? = null
)

class MainViewModel(
    private val repository: PortfolioRepository,
    private val aiRepository: FinancialAiRepository,
    private val networkMonitor: NetworkMonitor,
    private val appContext: Context,
    private val currentUserId: String,
    private val mercadoPagoRepository: MercadoPagoRepository = MercadoPagoRepository()
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _aiState = MutableStateFlow<AiTipUiState>(AiTipUiState.Idle)
    val aiState: StateFlow<AiTipUiState> = _aiState.asStateFlow()

    private val _aiReportState = MutableStateFlow<AiReportUiState>(AiReportUiState.Idle)
    val aiReportState: StateFlow<AiReportUiState> = _aiReportState.asStateFlow()

    private val _chatState = MutableStateFlow(MentorChatUiState())
    val chatState: StateFlow<MentorChatUiState> = _chatState.asStateFlow()

    private val _checkoutState = MutableStateFlow<CheckoutPhaseState>(CheckoutPhaseState.Idle)
    val checkoutState: StateFlow<CheckoutPhaseState> = _checkoutState.asStateFlow()

    val mercadoPagoConfigMode: MercadoPagoConfigMode
        get() = mercadoPagoRepository.configMode

    val mercadoPagoIsSandbox: Boolean
        get() = mercadoPagoRepository.isSandboxToken

    private var approvedPaymentIds = mutableSetOf<String>()

    private val profileFlow = repository.observeProfile(currentUserId)
        .map<SnapshotResult<UserGoalProfile?>, UiState<SnapshotResult<UserGoalProfile?>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar perfil."))
        }

    private val contributionsFlow = repository.observeContributions(currentUserId)
        .map<SnapshotResult<List<Contribution>>, UiState<SnapshotResult<List<Contribution>>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing contributions", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar investimentos."))
        }

    val tipsState: StateFlow<UiState<List<FinancialTipRecord>>> = repository.observeTips(currentUserId)
        .map<List<FinancialTipRecord>, UiState<List<FinancialTipRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing tips", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Erro ao carregar dicas."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val syncStatus: StateFlow<SyncStatus> = combine(
        networkMonitor.observeOnlineStatus(),
        profileFlow,
        contributionsFlow
    ) { isOnline, profState, contribState ->
        val pendingProf = (profState as? UiState.Success)?.data?.hasPendingWrites == true
        val pendingContrib = (contribState as? UiState.Success)?.data?.hasPendingWrites == true
        SyncStatus(
            isOnline = isOnline,
            hasPendingWrites = pendingProf || pendingContrib
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SyncStatus(isOnline = networkMonitor.isCurrentlyOnline(), hasPendingWrites = false)
    )

    val dashboardState: StateFlow<UiState<DashboardMetrics>> = combine(
        profileFlow,
        contributionsFlow
    ) { profState, contribState ->
        when {
            profState is UiState.Error -> UiState.Error(profState.message)
            contribState is UiState.Error -> UiState.Error(contribState.message)
            profState is UiState.Success && contribState is UiState.Success -> {
                val profile = profState.data.data ?: UserGoalProfile(userId = currentUserId)
                val contributions = contribState.data.data
                val metrics = computeMetrics(profile, contributions)
                ReminderPreferences.saveProgressSnapshot(
                    context = appContext,
                    totalCents = metrics.totalInvestedCents,
                    phaseOneCents = profile.phaseOneTargetCents,
                    totalTargetCents = profile.totalTargetCents
                )
                UiState.Success(metrics)
            }
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(currentUserId)
        }
    }

    private fun computeMetrics(
        profile: UserGoalProfile,
        contributions: List<Contribution>
    ): DashboardMetrics {
        val totalCents = contributions.sumOf { it.amountCents }
        val phases = profile.safeGoalPhases()
        val p1Target = phases.first().targetCents.coerceAtLeast(1L)
        val p2Target = phases.drop(1).sumOf { it.targetCents }.coerceAtLeast(0L)
        val totalTarget = (p1Target + p2Target).coerceAtLeast(1L)

        val p1Invested = totalCents.coerceAtMost(p1Target)
        val p2Invested = (totalCents - p1Target).coerceAtLeast(0L).coerceAtMost(p2Target)

        val p1Progress = (p1Invested.toFloat() / p1Target.toFloat()).coerceIn(0f, 1f)
        val p2Progress = if (p2Target > 0L) (p2Invested.toFloat() / p2Target.toFloat()).coerceIn(0f, 1f) else 1f
        val overallProgress = (totalCents.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)

        val thisMonthKey = currentMonthKey()
        val currentMonthCents = contributions.filter { it.monthKey == thisMonthKey }.sumOf { it.amountCents }

        val groupedByMonth = contributions.groupBy { it.monthKey }
        val sortedMonthKeys = buildRollingMonthKeys(groupedByMonth.keys)
        var runningSum = 0L
        val monthlyBars = sortedMonthKeys.map { key ->
            val monthSum = groupedByMonth[key]?.sumOf { it.amountCents } ?: 0L
            runningSum += monthSum
            MonthlyBarPoint(
                monthKey = key,
                label = FormatUtils.formatMonthLabel(key),
                totalCents = monthSum,
                cumulativeCents = runningSum
            )
        }

        val categorySlices = if (totalCents > 0L) {
            contributions
                .groupBy { it.safeCategory() }
                .map { (cat, list) ->
                    val sum = list.sumOf { it.amountCents }
                    CategorySlice(
                        category = cat,
                        amountCents = sum,
                        fraction = sum.toFloat() / totalCents.toFloat()
                    )
                }
                .sortedByDescending { it.amountCents }
        } else {
            emptyList()
        }

        val activeMonths = groupedByMonth.keys.size
        val averageMonthly = if (activeMonths > 0) {
            totalCents / activeMonths
        } else {
            profile.monthlyGoalCents
        }
        val remaining = (totalTarget - totalCents).coerceAtLeast(0L)
        val paceBasis = if (averageMonthly > 0L) averageMonthly else profile.monthlyGoalCents
        val monthsLeft = if (remaining == 0L) {
            0
        } else if (paceBasis > 0L) {
            kotlin.math.ceil(remaining.toDouble() / paceBasis.toDouble()).toInt()
        } else {
            null
        }

        return DashboardMetrics(
            profile = profile,
            contributions = contributions,
            totalInvestedCents = totalCents,
            phaseOneInvestedCents = p1Invested,
            phaseTwoInvestedCents = p2Invested,
            phaseOneProgress = p1Progress,
            phaseTwoProgress = p2Progress,
            overallProgress = overallProgress,
            currentMonthCents = currentMonthCents,
            monthlyBars = monthlyBars,
            categorySlices = categorySlices,
            distinctActiveMonths = activeMonths,
            averageMonthlyCents = averageMonthly,
            estimatedMonthsRemaining = monthsLeft
        )
    }

    private fun buildRollingMonthKeys(existingKeys: Set<String>): List<String> {
        val cal = Calendar.getInstance()
        val recentKeys = mutableSetOf<String>()
        for (i in 0 until 6) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            recentKeys.add(currentMonthKey(c.timeInMillis))
        }
        return (recentKeys + existingKeys).sorted()
    }

    fun addContribution(
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            val result = repository.addContribution(
                amountCents = amountCents,
                category = category,
                phase = phase,
                note = note,
                investedDateMillis = investedDateMillis
            )
            result.onSuccess {
                val msg = if (networkMonitor.isCurrentlyOnline()) {
                    "Investimento de ${FormatUtils.formatBrl(amountCents)} registrado!"
                } else {
                    "Salvo offline! Será sincronizado ao reconectar."
                }
                _events.tryEmit(msg)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Não foi possível salvar o investimento.")
            }
        }
    }

    fun updateContribution(
        contributionId: String,
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ) {
        viewModelScope.launch {
            val result = repository.updateContribution(
                contributionId = contributionId,
                amountCents = amountCents,
                category = category,
                phase = phase,
                note = note,
                investedDateMillis = investedDateMillis
            )
            result.onSuccess {
                _events.tryEmit("Investimento atualizado!")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao atualizar investimento.")
            }
        }
    }

    fun deleteContribution(contributionId: String, emitFeedback: Boolean = true) {
        viewModelScope.launch {
            val result = repository.deleteContribution(contributionId)
            result.onSuccess {
                if (emitFeedback) {
                    _events.tryEmit("Investimento removido.")
                }
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao remover investimento.")
            }
        }
    }

    fun restoreContribution(contribution: Contribution) {
        viewModelScope.launch {
            val result = repository.addContribution(
                amountCents = contribution.amountCents,
                category = contribution.safeCategory(),
                phase = contribution.safePhase(),
                note = contribution.note,
                investedDateMillis = contribution.investedDateMillis
            )
            result.onSuccess {
                _events.tryEmit("Investimento restaurado!")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Não foi possível restaurar o investimento.")
            }
        }
    }

    fun toggleHideBalances() {
        val profile = (dashboardState.value as? UiState.Success)?.data?.profile ?: return
        val nextHide = !profile.hideBalances
        updateInvestorSettings(
            investorName = profile.investorName,
            payerEmail = profile.payerEmail,
            investorProfile = profile.safeInvestorProfile(),
            defaultCategory = profile.safeDefaultCategory(),
            enabledCategories = profile.safeEnabledCategories(),
            customAssetTypes = profile.customAssetTypes,
            hideBalances = nextHide,
            dailyReminderEnabled = profile.dailyReminderEnabled,
            reminderHour = profile.reminderHour.toInt(),
            reminderMinute = profile.reminderMinute.toInt(),
            feedbackMessage = if (nextHide) "Valores ocultados." else "Valores visíveis."
        )
    }

    fun updateGoalsAndReminder(
        goalPhases: List<GoalPhaseConfig>,
        targetYear: Long,
        monthlyGoalCents: Long,
        dailyReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        investorProfile: InvestorProfile
    ) {
        viewModelScope.launch {
            val cleanedPhases = goalPhases
                .filter { it.targetCents >= 10_000L }
                .take(10)
                .mapIndexed { idx, p ->
                    GoalPhaseConfig(
                        id = p.id.trim().ifBlank { "phase_${idx + 1}" }.take(40),
                        title = p.title.trim().ifBlank { "Fase ${idx + 1}" }.take(50),
                        targetCents = p.targetCents
                    )
                }
            if (cleanedPhases.isEmpty()) {
                _events.tryEmit("Adicione pelo menos uma fase com valor mínimo de R$ 100.")
                return@launch
            }
            val derivedP1 = cleanedPhases.first().targetCents
            val derivedP2 = cleanedPhases.drop(1).sumOf { it.targetCents }

            DailyReminderScheduler.scheduleDailyReminder(
                context = appContext,
                enabled = dailyReminderEnabled,
                hour = reminderHour,
                minute = reminderMinute
            )
            val result = repository.updateProfile(
                phaseOneTargetCents = derivedP1,
                phaseTwoTargetCents = derivedP2,
                goalPhases = cleanedPhases,
                targetYear = targetYear,
                monthlyGoalCents = monthlyGoalCents,
                dailyReminderEnabled = dailyReminderEnabled,
                reminderHour = reminderHour.toLong(),
                reminderMinute = reminderMinute.toLong(),
                investorProfile = investorProfile
            )
            result.onSuccess {
                _events.tryEmit(
                    if (networkMonitor.isCurrentlyOnline()) {
                        "Metas e fases salvas na nuvem!"
                    } else {
                        "Metas salvas offline e prontas para sincronizar."
                    }
                )
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao salvar configurações.")
            }
        }
    }

    fun updateInvestorSettings(
        investorName: String,
        payerEmail: String,
        investorProfile: InvestorProfile,
        defaultCategory: AssetCategory,
        enabledCategories: List<AssetCategory>,
        customAssetTypes: List<String>,
        hideBalances: Boolean,
        dailyReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        feedbackMessage: String? = "Configurações salvas!"
    ) {
        viewModelScope.launch {
            DailyReminderScheduler.scheduleDailyReminder(
                context = appContext,
                enabled = dailyReminderEnabled,
                hour = reminderHour,
                minute = reminderMinute
            )
            val result = repository.updateInvestorSettings(
                investorName = investorName,
                payerEmail = payerEmail.trim().take(120),
                investorProfile = investorProfile,
                defaultCategory = defaultCategory,
                enabledCategories = enabledCategories,
                customAssetTypes = customAssetTypes,
                hideBalances = hideBalances,
                dailyReminderEnabled = dailyReminderEnabled,
                reminderHour = reminderHour.toLong(),
                reminderMinute = reminderMinute.toLong()
            )
            result.onSuccess {
                if (!feedbackMessage.isNullOrBlank()) {
                    _events.tryEmit(feedbackMessage)
                }
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao salvar configurações.")
            }
        }
    }

    private suspend fun savePayerEmailIfNeeded(rawEmail: String) {
        val clean = rawEmail.trim().take(120)
        if (!MercadoPagoRepository.isValidEmail(clean)) return
        val profile = (dashboardState.value as? UiState.Success)?.data?.profile ?: return
        if (profile.payerEmail.equals(clean, ignoreCase = true)) return
        repository.updateInvestorSettings(
            investorName = profile.investorName,
            payerEmail = clean,
            investorProfile = profile.safeInvestorProfile(),
            defaultCategory = profile.safeDefaultCategory(),
            enabledCategories = profile.safeEnabledCategories(),
            customAssetTypes = profile.customAssetTypes,
            hideBalances = profile.hideBalances,
            dailyReminderEnabled = profile.dailyReminderEnabled,
            reminderHour = profile.reminderHour,
            reminderMinute = profile.reminderMinute
        )
    }

    fun persistPendingCheckoutDraft(draft: PendingContributionDraft) {
        runCatching {
            val prefs = appContext.getSharedPreferences(CHECKOUT_PREFS, Context.MODE_PRIVATE)
            val editor = prefs.edit()
                .putLong("amount_cents", draft.amountCents)
                .putString("category", draft.category.name)
                .putString("phase", draft.phase.name)
                .putString("note", draft.note.take(120))
                .putLong("date_millis", draft.investedDateMillis)
                .putLong("saved_at", System.currentTimeMillis())
            if (draft.progressiveDepositNumber != null) {
                editor.putInt("progressive_deposit_number", draft.progressiveDepositNumber)
            } else {
                editor.remove("progressive_deposit_number")
            }
            if (!draft.monthlyPlanKey.isNullOrBlank()) {
                editor.putString("monthly_plan_key", draft.monthlyPlanKey)
            } else {
                editor.remove("monthly_plan_key")
            }
            editor.apply()
        }
    }

    fun loadPendingCheckoutDraft(): PendingContributionDraft? {
        val prefs = appContext.getSharedPreferences(CHECKOUT_PREFS, Context.MODE_PRIVATE)
        val savedAt = prefs.getLong("saved_at", 0L)
        if (savedAt <= 0L || System.currentTimeMillis() - savedAt > PENDING_DRAFT_TTL_MS) {
            clearPendingCheckoutDraft()
            return null
        }
        val amountCents = prefs.getLong("amount_cents", 0L)
        if (amountCents < 100L) return null
        val categoryName = prefs.getString("category", AssetCategory.TESOURO_SELIC.name)
        val phaseName = prefs.getString("phase", GoalPhase.BASE_5K.name)
        val category = AssetCategory.entries.firstOrNull { it.name == categoryName }
            ?: AssetCategory.TESOURO_SELIC
        val phase = GoalPhase.entries.firstOrNull { it.name == phaseName }
            ?: GoalPhase.BASE_5K
        val depositNum = prefs.getInt("progressive_deposit_number", -1).takeIf { it in 1..141 }
        val monthlyKey = prefs.getString("monthly_plan_key", null)?.takeIf { it.isNotBlank() }
        return PendingContributionDraft(
            amountCents = amountCents,
            category = category,
            phase = phase,
            note = prefs.getString("note", "").orEmpty(),
            investedDateMillis = prefs.getLong("date_millis", System.currentTimeMillis()),
            progressiveDepositNumber = depositNum,
            monthlyPlanKey = monthlyKey
        )
    }

    fun buildMonthlyDraft(
        monthKey: String,
        amountCents: Long,
        profile: UserGoalProfile
    ): PendingContributionDraft {
        val safeCents = amountCents.coerceAtLeast(100L)
        val totalInvested = (dashboardState.value as? UiState.Success)?.data?.totalInvestedCents ?: 0L
        val phase = if (totalInvested < profile.phaseOneTargetCents) {
            GoalPhase.BASE_5K
        } else {
            GoalPhase.META_2027
        }
        return PendingContributionDraft(
            amountCents = safeCents,
            category = profile.safeDefaultCategory(),
            phase = phase,
            note = "Investimento mensal (${FormatUtils.formatMonthLabel(monthKey)})",
            investedDateMillis = monthKeyToMillis(monthKey),
            monthlyPlanKey = monthKey
        )
    }

    fun recordManualDraft(draft: PendingContributionDraft) {
        viewModelScope.launch {
            val result = repository.addContribution(
                amountCents = draft.amountCents,
                category = draft.category,
                phase = draft.phase,
                note = draft.note,
                investedDateMillis = draft.investedDateMillis
            )
            result.onSuccess {
                applyDraftCalendarMetadata(draft)
                val msg = if (networkMonitor.isCurrentlyOnline()) {
                    "Investimento de ${FormatUtils.formatBrl(draft.amountCents)} registrado!"
                } else {
                    "Salvo offline! Será sincronizado ao reconectar."
                }
                _events.tryEmit(msg)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Não foi possível salvar o investimento.")
            }
        }
    }

    private suspend fun applyDraftCalendarMetadata(draft: PendingContributionDraft) {
        val profile = (dashboardState.value as? UiState.Success)?.data?.profile ?: return
        val depositNum = draft.progressiveDepositNumber?.toLong()
        if (depositNum != null && depositNum in 1L..141L) {
            val currentCompleted = profile.completedDeposits.filter { it in 1L..141L }
            if (depositNum !in currentCompleted) {
                val updated = (currentCompleted + depositNum).distinct().sorted()
                repository.updateDepositChallenge(
                    depositChallengeMax = 141L,
                    completedDeposits = updated
                )
            }
        }
        val monthKey = draft.monthlyPlanKey
        if (!monthKey.isNullOrBlank() && monthKey in profile.skippedMonths) {
            repository.updateMonthlyPlan(
                monthlyPlanStartKey = profile.monthlyPlanStartKey.ifBlank { currentMonthKey() },
                skippedMonths = profile.skippedMonths.filterNot { it == monthKey }
            )
        }
    }

    fun clearPendingCheckoutDraft() {
        appContext.getSharedPreferences(CHECKOUT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun toggleProgressiveDeposit(
        number: Int,
        profile: UserGoalProfile,
        contributions: List<Contribution>
    ) {
        viewModelScope.launch {
            val depositVal = number.toLong()
            if (depositVal !in 1L..141L) return@launch

            val calendarNote = "Depósito #$number do calendário"
            val currentCompleted = profile.completedDeposits.filter { it in 1L..141L }
            val isAlreadyCompleted = depositVal in currentCompleted

            if (isAlreadyCompleted) {
                val updatedList = currentCompleted.filterNot { it == depositVal }
                val updateResult = repository.updateDepositChallenge(
                    depositChallengeMax = 141L,
                    completedDeposits = updatedList
                )
                updateResult.onSuccess {
                    val matchingContribution = contributions.firstOrNull {
                        it.note == calendarNote && it.amountCents == depositVal * 100L
                    }
                    if (matchingContribution != null && matchingContribution.id.isNotBlank()) {
                        repository.deleteContribution(matchingContribution.id)
                    }
                    _events.tryEmit("Depósito de R$ $number desmarcado.")
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao atualizar calendário.")
                }
            } else {
                val updatedList = (currentCompleted + depositVal).distinct().sorted()
                val updateResult = repository.updateDepositChallenge(
                    depositChallengeMax = 141L,
                    completedDeposits = updatedList
                )
                updateResult.onSuccess {
                    val phase = if (number <= 100) GoalPhase.BASE_5K else GoalPhase.META_2027
                    repository.addContribution(
                        amountCents = depositVal * 100L,
                        category = profile.safeDefaultCategory(),
                        phase = phase,
                        note = calendarNote,
                        investedDateMillis = System.currentTimeMillis()
                    )
                    _events.tryEmit("Depósito de R$ $number marcado e somado!")
                }.onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Erro ao marcar depósito.")
                }
            }
        }
    }

    fun addMonthlyCalendarDeposit(
        monthKey: String,
        amountCents: Long,
        profile: UserGoalProfile
    ) {
        viewModelScope.launch {
            val safeCents = amountCents.coerceAtLeast(100L)
            val dateMillis = monthKeyToMillis(monthKey)
            val totalInvested = (dashboardState.value as? UiState.Success)?.data?.totalInvestedCents ?: 0L
            val phase = if (totalInvested < profile.phaseOneTargetCents) {
                GoalPhase.BASE_5K
            } else {
                GoalPhase.META_2027
            }

            if (monthKey in profile.skippedMonths) {
                repository.updateMonthlyPlan(
                    monthlyPlanStartKey = profile.monthlyPlanStartKey.ifBlank { currentMonthKey() },
                    skippedMonths = profile.skippedMonths.filterNot { it == monthKey }
                )
            }

            val result = repository.addContribution(
                amountCents = safeCents,
                category = profile.safeDefaultCategory(),
                phase = phase,
                note = "Investimento mensal (${FormatUtils.formatMonthLabel(monthKey)})",
                investedDateMillis = dateMillis
            )
            result.onSuccess {
                _events.tryEmit(
                    "Investimento de ${FormatUtils.formatBrl(safeCents)} registrado em ${FormatUtils.formatMonthLabel(monthKey)}!"
                )
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao registrar investimento mensal.")
            }
        }
    }

    fun removeMonthlyCalendarDeposit(
        monthKey: String,
        contributions: List<Contribution>
    ) {
        viewModelScope.launch {
            val matching = contributions.filter { it.monthKey == monthKey && it.id.isNotBlank() }
            if (matching.isEmpty()) return@launch

            var hadFailure = false
            matching.forEach { item ->
                repository.deleteContribution(item.id).onFailure {
                    hadFailure = true
                }
            }
            if (hadFailure) {
                _events.tryEmit("Não foi possível desmarcar todos os investimentos de ${FormatUtils.formatMonthLabel(monthKey)}.")
            } else {
                _events.tryEmit("Depósito de ${FormatUtils.formatMonthLabel(monthKey)} desmarcado.")
            }
        }
    }

    fun toggleSkipMonth(
        monthKey: String,
        profile: UserGoalProfile
    ) {
        viewModelScope.launch {
            val startKey = profile.monthlyPlanStartKey.ifBlank { currentMonthKey() }
            val currentSkipped = profile.skippedMonths
            val isSkipped = monthKey in currentSkipped
            val updatedSkipped = if (isSkipped) {
                currentSkipped.filterNot { it == monthKey }
            } else {
                (currentSkipped + monthKey).distinct().sorted()
            }
            val result = repository.updateMonthlyPlan(
                monthlyPlanStartKey = startKey,
                skippedMonths = updatedSkipped
            )
            result.onSuccess {
                _events.tryEmit(
                    if (isSkipped) {
                        "${FormatUtils.formatMonthLabel(monthKey)} reativado no plano mensal."
                    } else {
                        "${FormatUtils.formatMonthLabel(monthKey)} marcado sem investimento — sugestão recalculada!"
                    }
                )
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao atualizar plano mensal.")
            }
        }
    }

    fun resetMonthlyPlanStart() {
        viewModelScope.launch {
            val result = repository.updateMonthlyPlan(
                monthlyPlanStartKey = currentMonthKey(),
                skippedMonths = emptyList()
            )
            result.onSuccess {
                _events.tryEmit("Novo ciclo de 12 meses iniciado!")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Erro ao reiniciar ciclo mensal.")
            }
        }
    }

    private fun monthKeyToMillis(monthKey: String): Long {
        if (monthKey == currentMonthKey()) return System.currentTimeMillis()
        val parts = monthKey.split("-")
        if (parts.size != 2) return System.currentTimeMillis()
        val year = parts[0].toIntOrNull() ?: return System.currentTimeMillis()
        val month = (parts[1].toIntOrNull() ?: return System.currentTimeMillis()) - 1
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 15)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun generatePersonalizedAdvice(focusTopic: String, customQuestion: String) {
        val currentMetrics = (dashboardState.value as? UiState.Success)?.data
        if (currentMetrics == null) {
            _aiState.value = AiTipUiState.Error("Aguarde o carregamento do seu painel para gerar a dica.")
            return
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            _aiState.value = AiTipUiState.Error(
                "Você está no modo offline. Conecte-se à internet para gerar novas dicas com a IA — suas dicas salvas continuam disponíveis abaixo."
            )
            return
        }

        viewModelScope.launch {
            _aiState.value = AiTipUiState.Loading
            try {
                val advice = aiRepository.generatePersonalizedTip(
                    investorName = currentMetrics.profile.investorName,
                    totalInvestedCents = currentMetrics.totalInvestedCents,
                    phaseOneTargetCents = currentMetrics.profile.phaseOneTargetCents,
                    phaseTwoTargetCents = currentMetrics.profile.phaseTwoTargetCents,
                    monthlyGoalCents = currentMetrics.profile.monthlyGoalCents,
                    investorProfile = currentMetrics.profile.safeInvestorProfile(),
                    enabledCategories = currentMetrics.profile.safeEnabledCategories(),
                    topCategory = currentMetrics.categorySlices.firstOrNull()?.category,
                    contributionsCount = currentMetrics.contributions.size,
                    focusTopic = focusTopic,
                    customQuestion = customQuestion
                )
                _aiState.value = AiTipUiState.Success(advice)
                repository.saveTip(
                    title = advice.title,
                    summary = advice.summary,
                    actionStep = advice.actionStep,
                    focusTopic = advice.focusTopic,
                    estimatedImpact = advice.estimatedImpact
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI tip generation timed out", e)
                _aiState.value = AiTipUiState.Error("A IA demorou mais que o esperado. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI tip generation failed", e)
                _aiState.value = AiTipUiState.Error(
                    e.localizedMessage ?: "Não foi possível gerar sua dica financeira."
                )
            }
        }
    }

    fun analyzeSimulations(simulationSummary: String) {
        val currentMetrics = (dashboardState.value as? UiState.Success)?.data
        if (currentMetrics == null) {
            _aiReportState.value = AiReportUiState.Error("Aguarde o carregamento do painel.")
            return
        }
        if (!networkMonitor.isCurrentlyOnline()) {
            _aiReportState.value = AiReportUiState.Error(
                "Sem internet no momento. O simulador continua 100% funcional offline, e a análise da IA volta quando você reconectar."
            )
            return
        }
        viewModelScope.launch {
            _aiReportState.value = AiReportUiState.Loading
            try {
                val report = aiRepository.analyzeSimulationsWithAi(
                    investorName = currentMetrics.profile.investorName,
                    investorProfile = currentMetrics.profile.safeInvestorProfile(),
                    enabledCategories = currentMetrics.profile.safeEnabledCategories(),
                    simulationContextSummary = simulationSummary
                )
                _aiReportState.value = AiReportUiState.Success(report)
                // Save strategic report headline as a tip for offline access
                repository.saveTip(
                    title = report.headline,
                    summary = "${report.verdict}\n\nMelhor cenário: ${report.bestScenarioName} — ${report.bestScenarioReason}",
                    actionStep = report.weeklyMission.ifBlank { report.tacticalTips.firstOrNull().orEmpty() },
                    focusTopic = "Análise de Simulação",
                    estimatedImpact = report.estimatedBoost.ifBlank { "Estratégia personalizada" }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI simulation report timed out", e)
                _aiReportState.value = AiReportUiState.Error("A análise demorou mais que o esperado. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI simulation report failed", e)
                _aiReportState.value = AiReportUiState.Error(
                    e.localizedMessage ?: "Não foi possível analisar suas simulações."
                )
            }
        }
    }

    fun sendChatMessage(question: String, simulationSummary: String) {
        val clean = question.trim()
        if (clean.isEmpty() || _chatState.value.isSending) return
        if (!networkMonitor.isCurrentlyOnline()) {
            _chatState.value = _chatState.value.copy(
                error = "Sem conexão no momento. Conecte-se à internet para conversar com o Agente IA."
            )
            return
        }
        val historyBefore = _chatState.value.messages
        val userMsg = MentorChatMessage(isUser = true, text = clean)
        _chatState.value = MentorChatUiState(
            messages = historyBefore + userMsg,
            isSending = true,
            streamingText = "",
            error = null
        )

        viewModelScope.launch {
            try {
                val reply = aiRepository.chatWithMentorAgent(
                    history = historyBefore,
                    userMessage = clean,
                    simulationContextSummary = simulationSummary,
                    onPartialReply = { partial ->
                        _chatState.value = _chatState.value.copy(
                            streamingText = partial,
                            isSending = true
                        )
                    }
                )
                val botMsg = MentorChatMessage(isUser = false, text = reply.trim())
                _chatState.value = _chatState.value.copy(
                    messages = _chatState.value.messages + botMsg,
                    isSending = false,
                    streamingText = "",
                    error = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mentor chat timed out", e)
                _chatState.value = _chatState.value.copy(
                    isSending = false,
                    streamingText = "",
                    error = "O agente demorou para responder. Tente enviar novamente."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mentor chat failed", e)
                _chatState.value = _chatState.value.copy(
                    isSending = false,
                    streamingText = "",
                    error = e.localizedMessage ?: "Não foi possível obter resposta do agente."
                )
            }
        }
    }

    fun clearChatHistory() {
        _chatState.value = MentorChatUiState()
    }

    fun resetCheckoutState() {
        _checkoutState.value = CheckoutPhaseState.Idle
    }

    fun startMercadoPagoPix(
        draft: PendingContributionDraft,
        payerEmail: String,
        investorName: String
    ) {
        if (!networkMonitor.isCurrentlyOnline()) {
            _checkoutState.value = CheckoutPhaseState.Error(
                "Sem conexão com a internet. Conecte-se para gerar o QR Code Pix."
            )
            return
        }
        viewModelScope.launch {
            _checkoutState.value = CheckoutPhaseState.Creating
            persistPendingCheckoutDraft(draft)
            savePayerEmailIfNeeded(payerEmail)
            val result = mercadoPagoRepository.createPixPayment(
                draft = draft,
                payerEmail = payerEmail,
                investorName = investorName
            )
            result.onSuccess { pix ->
                if (pix.isApproved) {
                    finalizeApprovedCheckout(draft, pix.paymentId, "Pix")
                } else {
                    _checkoutState.value = CheckoutPhaseState.PixReady(pix)
                }
            }.onFailure { err ->
                _checkoutState.value = CheckoutPhaseState.Error(
                    err.localizedMessage ?: "Não foi possível criar a cobrança Pix."
                )
            }
        }
    }

    fun startMercadoPagoCheckoutPro(
        draft: PendingContributionDraft,
        payerEmail: String
    ) {
        if (!networkMonitor.isCurrentlyOnline()) {
            _checkoutState.value = CheckoutPhaseState.Error(
                "Sem conexão com a internet. Conecte-se para gerar o checkout online."
            )
            return
        }
        viewModelScope.launch {
            _checkoutState.value = CheckoutPhaseState.Creating
            persistPendingCheckoutDraft(draft)
            savePayerEmailIfNeeded(payerEmail)
            val result = mercadoPagoRepository.createCheckoutPreference(
                draft = draft,
                payerEmail = payerEmail
            )
            result.onSuccess { pref ->
                _checkoutState.value = CheckoutPhaseState.CheckoutProReady(pref)
            }.onFailure { err ->
                _checkoutState.value = CheckoutPhaseState.Error(
                    err.localizedMessage ?: "Não foi possível criar o link de checkout."
                )
            }
        }
    }

    fun checkMercadoPagoPaymentStatus(
        draft: PendingContributionDraft,
        paymentId: String,
        methodLabel: String
    ) {
        val current = _checkoutState.value
        if (current is CheckoutPhaseState.Approved) return
        when (current) {
            is CheckoutPhaseState.PixReady -> _checkoutState.value = current.copy(checkingStatus = true)
            is CheckoutPhaseState.CheckoutProReady -> _checkoutState.value = current.copy(checkingStatus = true)
            else -> Unit
        }
        viewModelScope.launch {
            val result = mercadoPagoRepository.fetchPaymentStatus(paymentId)
            result.onSuccess { status ->
                if (status.isApproved) {
                    finalizeApprovedCheckout(draft, status.paymentId, methodLabel)
                } else if (status.isRejected) {
                    _checkoutState.value = CheckoutPhaseState.Error(
                        "Pagamento $paymentId foi recusado ou cancelado (${status.statusDetail})."
                    )
                } else {
                    when (val latest = _checkoutState.value) {
                        is CheckoutPhaseState.PixReady -> {
                            _checkoutState.value = latest.copy(
                                payment = latest.payment.copy(
                                    status = status.status,
                                    statusDetail = status.statusDetail
                                ),
                                checkingStatus = false
                            )
                        }
                        is CheckoutPhaseState.CheckoutProReady -> {
                            _checkoutState.value = latest.copy(checkingStatus = false)
                            _events.tryEmit("Status atual do pagamento: ${status.status}.")
                        }
                        else -> Unit
                    }
                }
            }.onFailure { err ->
                when (val latest = _checkoutState.value) {
                    is CheckoutPhaseState.PixReady -> _checkoutState.value = latest.copy(checkingStatus = false)
                    is CheckoutPhaseState.CheckoutProReady -> _checkoutState.value = latest.copy(checkingStatus = false)
                    else -> _checkoutState.value = CheckoutPhaseState.Error(
                        err.localizedMessage ?: "Erro ao consultar pagamento."
                    )
                }
                _events.tryEmit(err.localizedMessage ?: "Erro ao consultar status do pagamento.")
            }
        }
    }

    private suspend fun finalizeApprovedCheckout(
        draft: PendingContributionDraft,
        paymentId: String,
        methodLabel: String
    ) {
        if (approvedPaymentIds.add(paymentId)) {
            val suffix = "Pago via MP $methodLabel (#$paymentId)"
            val mergedNote = if (draft.note.isBlank()) suffix else "${draft.note.trim()} • $suffix"
            repository.addContribution(
                amountCents = draft.amountCents,
                category = draft.category,
                phase = draft.phase,
                note = mergedNote.take(120),
                investedDateMillis = draft.investedDateMillis
            )
            applyDraftCalendarMetadata(draft)
            _events.tryEmit("Pagamento aprovado! Investimento de ${FormatUtils.formatBrl(draft.amountCents)} salvo.")
        }
        clearPendingCheckoutDraft()
        _checkoutState.value = CheckoutPhaseState.Approved(
            paymentId = paymentId,
            methodLabel = methodLabel
        )
    }

    fun toggleTipBookmark(tipId: String, bookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleTipBookmark(tipId, bookmarked)
        }
    }

    fun deleteTip(tipId: String) {
        viewModelScope.launch {
            repository.deleteTip(tipId)
        }
    }

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val CHECKOUT_PREFS = "meta10k_pending_checkout"
        const val PENDING_DRAFT_TTL_MS = 2 * 60 * 60 * 1000L
    }
}
