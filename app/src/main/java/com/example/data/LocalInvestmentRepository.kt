package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

interface PortfolioRepository {
    suspend fun ensureProfileInitialized(userId: String): Result<Unit>
    fun observeProfile(userId: String): Flow<SnapshotResult<UserGoalProfile?>>
    fun observeContributions(userId: String): Flow<SnapshotResult<List<Contribution>>>
    fun observeTips(userId: String): Flow<List<FinancialTipRecord>>
    suspend fun addContribution(
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit>
    suspend fun updateContribution(
        contributionId: String,
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit>
    suspend fun deleteContribution(contributionId: String): Result<Unit>
    suspend fun updateProfile(
        phaseOneTargetCents: Long,
        phaseTwoTargetCents: Long,
        goalPhases: List<GoalPhaseConfig>,
        targetYear: Long,
        monthlyGoalCents: Long,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long,
        investorProfile: InvestorProfile
    ): Result<Unit>
    suspend fun updateDepositChallenge(
        depositChallengeMax: Long,
        completedDeposits: List<Long>
    ): Result<Unit>
    suspend fun updateMonthlyPlan(
        monthlyPlanStartKey: String,
        skippedMonths: List<String>
    ): Result<Unit>
    suspend fun updateInvestorSettings(
        investorName: String,
        payerEmail: String,
        investorProfile: InvestorProfile,
        defaultCategory: AssetCategory,
        enabledCategories: List<AssetCategory>,
        customAssetTypes: List<String>,
        hideBalances: Boolean,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long
    ): Result<Unit>
    suspend fun saveTip(
        title: String,
        summary: String,
        actionStep: String,
        focusTopic: String,
        estimatedImpact: String
    ): Result<Unit>
    suspend fun toggleTipBookmark(tipId: String, bookmarked: Boolean): Result<Unit>
    suspend fun deleteTip(tipId: String): Result<Unit>
}

class FirestorePortfolioAdapter(
    private val delegate: InvestmentRepository
) : PortfolioRepository {
    override suspend fun ensureProfileInitialized(userId: String): Result<Unit> =
        delegate.ensureProfileInitialized(userId)

    override fun observeProfile(userId: String): Flow<SnapshotResult<UserGoalProfile?>> =
        delegate.observeProfile(userId)

    override fun observeContributions(userId: String): Flow<SnapshotResult<List<Contribution>>> =
        delegate.observeContributions(userId)

    override fun observeTips(userId: String): Flow<List<FinancialTipRecord>> =
        delegate.observeTips(userId)

    override suspend fun addContribution(
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> = delegate.addContribution(amountCents, category, phase, note, investedDateMillis)

    override suspend fun updateContribution(
        contributionId: String,
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> =
        delegate.updateContribution(contributionId, amountCents, category, phase, note, investedDateMillis)

    override suspend fun deleteContribution(contributionId: String): Result<Unit> =
        delegate.deleteContribution(contributionId)

    override suspend fun updateProfile(
        phaseOneTargetCents: Long,
        phaseTwoTargetCents: Long,
        goalPhases: List<GoalPhaseConfig>,
        targetYear: Long,
        monthlyGoalCents: Long,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long,
        investorProfile: InvestorProfile
    ): Result<Unit> = delegate.updateProfile(
        phaseOneTargetCents,
        phaseTwoTargetCents,
        goalPhases,
        targetYear,
        monthlyGoalCents,
        dailyReminderEnabled,
        reminderHour,
        reminderMinute,
        investorProfile
    )

    override suspend fun updateDepositChallenge(
        depositChallengeMax: Long,
        completedDeposits: List<Long>
    ): Result<Unit> = delegate.updateDepositChallenge(depositChallengeMax, completedDeposits)

    override suspend fun updateMonthlyPlan(
        monthlyPlanStartKey: String,
        skippedMonths: List<String>
    ): Result<Unit> = delegate.updateMonthlyPlan(monthlyPlanStartKey, skippedMonths)

    override suspend fun updateInvestorSettings(
        investorName: String,
        payerEmail: String,
        investorProfile: InvestorProfile,
        defaultCategory: AssetCategory,
        enabledCategories: List<AssetCategory>,
        customAssetTypes: List<String>,
        hideBalances: Boolean,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long
    ): Result<Unit> = delegate.updateInvestorSettings(
        investorName = investorName,
        payerEmail = payerEmail,
        investorProfile = investorProfile,
        defaultCategory = defaultCategory,
        enabledCategories = enabledCategories,
        customAssetTypes = customAssetTypes,
        hideBalances = hideBalances,
        dailyReminderEnabled = dailyReminderEnabled,
        reminderHour = reminderHour,
        reminderMinute = reminderMinute
    )

    override suspend fun saveTip(
        title: String,
        summary: String,
        actionStep: String,
        focusTopic: String,
        estimatedImpact: String
    ): Result<Unit> = delegate.saveTip(title, summary, actionStep, focusTopic, estimatedImpact)

    override suspend fun toggleTipBookmark(tipId: String, bookmarked: Boolean): Result<Unit> =
        delegate.toggleTipBookmark(tipId, bookmarked)

    override suspend fun deleteTip(tipId: String): Result<Unit> =
        delegate.deleteTip(tipId)
}

class LocalInvestmentRepository(
    context: Context
) : PortfolioRepository {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    private val _contributions = MutableStateFlow(loadContributions())
    private val _tips = MutableStateFlow(loadTips())

    override suspend fun ensureProfileInitialized(userId: String): Result<Unit> {
        if (!prefs.contains(KEY_PROFILE)) {
            saveProfileToPrefs(_profile.value.copy(userId = userId))
        }
        return Result.success(Unit)
    }

    override fun observeProfile(userId: String): Flow<SnapshotResult<UserGoalProfile?>> =
        _profile.asStateFlow().map { SnapshotResult(data = it, hasPendingWrites = false) }

    override fun observeContributions(userId: String): Flow<SnapshotResult<List<Contribution>>> =
        _contributions.asStateFlow().map { list ->
            SnapshotResult(
                data = list.sortedByDescending { it.investedDateMillis },
                hasPendingWrites = false
            )
        }

    override fun observeTips(userId: String): Flow<List<FinancialTipRecord>> =
        _tips.asStateFlow().map { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    override suspend fun addContribution(
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> {
        if (amountCents !in 1L..1_000_000_000L) {
            return Result.failure(IllegalArgumentException("Valor do investimento inválido."))
        }
        val safeMillis = investedDateMillis.coerceAtLeast(1L)
        val item = Contribution(
            id = UUID.randomUUID().toString(),
            userId = LOCAL_TEST_USER_ID,
            amountCents = amountCents,
            category = category.name,
            phase = phase.name,
            note = note.trim().take(120),
            investedDateMillis = safeMillis,
            monthKey = currentMonthKey(safeMillis),
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = listOf(item) + _contributions.value
        saveContributionsToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun updateContribution(
        contributionId: String,
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> {
        if (amountCents !in 1L..1_000_000_000L) {
            return Result.failure(IllegalArgumentException("Valor do investimento inválido."))
        }
        val safeMillis = investedDateMillis.coerceAtLeast(1L)
        val updated = _contributions.value.map { existing ->
            if (existing.id == contributionId) {
                existing.copy(
                    amountCents = amountCents,
                    category = category.name,
                    phase = phase.name,
                    note = note.trim().take(120),
                    investedDateMillis = safeMillis,
                    monthKey = currentMonthKey(safeMillis),
                    updatedAt = Timestamp.now()
                )
            } else {
                existing
            }
        }
        saveContributionsToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteContribution(contributionId: String): Result<Unit> {
        val updated = _contributions.value.filterNot { it.id == contributionId }
        saveContributionsToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        phaseOneTargetCents: Long,
        phaseTwoTargetCents: Long,
        goalPhases: List<GoalPhaseConfig>,
        targetYear: Long,
        monthlyGoalCents: Long,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long,
        investorProfile: InvestorProfile
    ): Result<Unit> {
        val safePhases = goalPhases
            .filter { it.targetCents >= 10_000L }
            .take(10)
            .mapIndexed { idx, phase ->
                GoalPhaseConfig(
                    id = phase.id.trim().ifBlank { "phase_${idx + 1}" }.take(40),
                    title = phase.title.trim().ifBlank { "Fase ${idx + 1}" }.take(50),
                    targetCents = phase.targetCents
                )
            }
        val updated = _profile.value.copy(
            phaseOneTargetCents = phaseOneTargetCents,
            phaseTwoTargetCents = phaseTwoTargetCents,
            goalPhases = safePhases,
            targetYear = targetYear,
            monthlyGoalCents = monthlyGoalCents,
            dailyReminderEnabled = dailyReminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            investorProfile = investorProfile.name,
            updatedAt = Timestamp.now()
        )
        saveProfileToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun updateDepositChallenge(
        depositChallengeMax: Long,
        completedDeposits: List<Long>
    ): Result<Unit> {
        val safeMax = depositChallengeMax.coerceIn(50L, 200L)
        val safeList = completedDeposits.distinct().filter { it in 1L..200L }.sorted().take(200)
        val updated = _profile.value.copy(
            depositChallengeMax = safeMax,
            completedDeposits = safeList,
            updatedAt = Timestamp.now()
        )
        saveProfileToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun updateMonthlyPlan(
        monthlyPlanStartKey: String,
        skippedMonths: List<String>
    ): Result<Unit> {
        val safeStart = if (Regex("^[0-9]{4}-[0-9]{2}$").matches(monthlyPlanStartKey)) {
            monthlyPlanStartKey
        } else {
            currentMonthKey()
        }
        val safeSkipped = skippedMonths
            .distinct()
            .filter { Regex("^[0-9]{4}-[0-9]{2}$").matches(it) }
            .sorted()
            .take(24)
        val updated = _profile.value.copy(
            monthlyPlanStartKey = safeStart,
            skippedMonths = safeSkipped,
            updatedAt = Timestamp.now()
        )
        saveProfileToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun updateInvestorSettings(
        investorName: String,
        payerEmail: String,
        investorProfile: InvestorProfile,
        defaultCategory: AssetCategory,
        enabledCategories: List<AssetCategory>,
        customAssetTypes: List<String>,
        hideBalances: Boolean,
        dailyReminderEnabled: Boolean,
        reminderHour: Long,
        reminderMinute: Long
    ): Result<Unit> {
        val cleanName = investorName.trim().take(60)
        val cleanEmail = payerEmail.trim().take(120)
        val safeEnabled = enabledCategories.distinct().ifEmpty { listOf(AssetCategory.TESOURO_SELIC) }
        val safeDefault = if (defaultCategory in safeEnabled) defaultCategory else safeEnabled.first()
        val safeCustom = customAssetTypes
            .map { it.trim().take(40) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(20)
        val updated = _profile.value.copy(
            investorName = cleanName,
            payerEmail = cleanEmail,
            investorProfile = investorProfile.name,
            defaultCategory = safeDefault.name,
            enabledCategories = safeEnabled.map { it.name },
            customAssetTypes = safeCustom,
            hideBalances = hideBalances,
            dailyReminderEnabled = dailyReminderEnabled,
            reminderHour = reminderHour.coerceIn(0L, 23L),
            reminderMinute = reminderMinute.coerceIn(0L, 59L),
            updatedAt = Timestamp.now()
        )
        saveProfileToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun saveTip(
        title: String,
        summary: String,
        actionStep: String,
        focusTopic: String,
        estimatedImpact: String
    ): Result<Unit> {
        val tip = FinancialTipRecord(
            id = UUID.randomUUID().toString(),
            userId = LOCAL_TEST_USER_ID,
            title = title.trim().ifBlank { "Dica de Investimento" }.take(120),
            summary = summary.trim().take(800),
            actionStep = actionStep.trim().take(400),
            focusTopic = focusTopic.trim().take(80),
            estimatedImpact = estimatedImpact.trim().take(120),
            bookmarked = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        saveTipsToPrefs(listOf(tip) + _tips.value)
        return Result.success(Unit)
    }

    override suspend fun toggleTipBookmark(tipId: String, bookmarked: Boolean): Result<Unit> {
        val updated = _tips.value.map { tip ->
            if (tip.id == tipId) tip.copy(bookmarked = bookmarked, updatedAt = Timestamp.now()) else tip
        }
        saveTipsToPrefs(updated)
        return Result.success(Unit)
    }

    override suspend fun deleteTip(tipId: String): Result<Unit> {
        saveTipsToPrefs(_tips.value.filterNot { it.id == tipId })
        return Result.success(Unit)
    }

    fun seedDemoContributionsIfEmpty() {
        if (_contributions.value.isNotEmpty()) return
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val samples = listOf(
            Contribution(
                id = UUID.randomUUID().toString(),
                userId = LOCAL_TEST_USER_ID,
                amountCents = 45_000L,
                category = AssetCategory.TESOURO_SELIC.name,
                phase = GoalPhase.BASE_5K.name,
                note = "Investimento inicial de teste",
                investedDateMillis = now - 90L * dayMs,
                monthKey = currentMonthKey(now - 90L * dayMs),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Contribution(
                id = UUID.randomUUID().toString(),
                userId = LOCAL_TEST_USER_ID,
                amountCents = 50_000L,
                category = AssetCategory.CDB_RENDA_FIXA.name,
                phase = GoalPhase.BASE_5K.name,
                note = "CDB liquidez diária",
                investedDateMillis = now - 60L * dayMs,
                monthKey = currentMonthKey(now - 60L * dayMs),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Contribution(
                id = UUID.randomUUID().toString(),
                userId = LOCAL_TEST_USER_ID,
                amountCents = 40_000L,
                category = AssetCategory.FIIS.name,
                phase = GoalPhase.BASE_5K.name,
                note = "Dividendos reinvestidos",
                investedDateMillis = now - 30L * dayMs,
                monthKey = currentMonthKey(now - 30L * dayMs),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ),
            Contribution(
                id = UUID.randomUUID().toString(),
                userId = LOCAL_TEST_USER_ID,
                amountCents = 50_000L,
                category = AssetCategory.TESOURO_SELIC.name,
                phase = GoalPhase.BASE_5K.name,
                note = "Investimento do mês",
                investedDateMillis = now - 2L * dayMs,
                monthKey = currentMonthKey(now - 2L * dayMs),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        )
        saveContributionsToPrefs(samples)
    }

    private fun saveProfileToPrefs(profile: UserGoalProfile) {
        _profile.value = profile
        val obj = JSONObject().apply {
            put("userId", profile.userId)
            put("investorName", profile.investorName)
            put("payerEmail", profile.payerEmail)
            put("phaseOneTargetCents", profile.phaseOneTargetCents)
            put("phaseTwoTargetCents", profile.phaseTwoTargetCents)
            val phasesArr = JSONArray()
            profile.goalPhases.forEach { phase ->
                phasesArr.put(
                    JSONObject().apply {
                        put("id", phase.id)
                        put("title", phase.title)
                        put("targetCents", phase.targetCents)
                    }
                )
            }
            put("goalPhases", phasesArr)
            put("targetYear", profile.targetYear)
            put("monthlyGoalCents", profile.monthlyGoalCents)
            put("dailyReminderEnabled", profile.dailyReminderEnabled)
            put("reminderHour", profile.reminderHour)
            put("reminderMinute", profile.reminderMinute)
            put("investorProfile", profile.investorProfile)
            put("defaultCategory", profile.defaultCategory)
            put("enabledCategories", JSONArray(profile.enabledCategories))
            put("customAssetTypes", JSONArray(profile.customAssetTypes))
            put("hideBalances", profile.hideBalances)
            put("depositChallengeMax", profile.depositChallengeMax)
            put("completedDeposits", JSONArray(profile.completedDeposits))
            put("monthlyPlanStartKey", profile.monthlyPlanStartKey)
            put("skippedMonths", JSONArray(profile.skippedMonths))
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun loadProfile(): UserGoalProfile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return UserGoalProfile(userId = LOCAL_TEST_USER_ID)
        return try {
            val obj = JSONObject(raw)
            val depositsArray = obj.optJSONArray("completedDeposits")
            val deposits = if (depositsArray != null) {
                (0 until depositsArray.length()).map { depositsArray.optLong(it) }.filter { it > 0L }
            } else {
                emptyList()
            }
            val skippedArray = obj.optJSONArray("skippedMonths")
            val skipped = if (skippedArray != null) {
                (0 until skippedArray.length())
                    .map { skippedArray.optString(it) }
                    .filter { Regex("^[0-9]{4}-[0-9]{2}$").matches(it) }
            } else {
                emptyList()
            }
            val enabledArray = obj.optJSONArray("enabledCategories")
            val enabledCats = if (enabledArray != null) {
                (0 until enabledArray.length())
                    .map { enabledArray.optString(it) }
                    .filter { rawCat -> AssetCategory.entries.any { it.name == rawCat } }
                    .distinct()
                    .ifEmpty { AssetCategory.entries.map { it.name } }
            } else {
                AssetCategory.entries.map { it.name }
            }
            val customArray = obj.optJSONArray("customAssetTypes")
            val customTypes = if (customArray != null) {
                (0 until customArray.length())
                    .map { customArray.optString(it).trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            } else {
                emptyList()
            }
            val phasesArray = obj.optJSONArray("goalPhases")
            val parsedPhases = if (phasesArray != null) {
                (0 until phasesArray.length()).mapNotNull { i ->
                    val pObj = phasesArray.optJSONObject(i) ?: return@mapNotNull null
                    val target = pObj.optLong("targetCents", 0L)
                    if (target < 10_000L) return@mapNotNull null
                    GoalPhaseConfig(
                        id = pObj.optString("id", "phase_${i + 1}").ifBlank { "phase_${i + 1}" },
                        title = pObj.optString("title", "Fase ${i + 1}").ifBlank { "Fase ${i + 1}" },
                        targetCents = target
                    )
                }.take(10)
            } else {
                emptyList()
            }
            UserGoalProfile(
                id = LOCAL_TEST_USER_ID,
                userId = obj.optString("userId", LOCAL_TEST_USER_ID),
                investorName = obj.optString("investorName", ""),
                payerEmail = obj.optString("payerEmail", ""),
                phaseOneTargetCents = obj.optLong("phaseOneTargetCents", 500_000L),
                phaseTwoTargetCents = obj.optLong("phaseTwoTargetCents", 500_000L),
                goalPhases = parsedPhases,
                targetYear = obj.optLong("targetYear", 2027L),
                monthlyGoalCents = obj.optLong("monthlyGoalCents", 45_000L),
                dailyReminderEnabled = obj.optBoolean("dailyReminderEnabled", true),
                reminderHour = obj.optLong("reminderHour", 20L),
                reminderMinute = obj.optLong("reminderMinute", 0L),
                investorProfile = obj.optString("investorProfile", InvestorProfile.MODERADO.name),
                defaultCategory = obj.optString("defaultCategory", AssetCategory.TESOURO_SELIC.name),
                enabledCategories = enabledCats,
                customAssetTypes = customTypes,
                hideBalances = obj.optBoolean("hideBalances", false),
                depositChallengeMax = obj.optLong("depositChallengeMax", 141L),
                completedDeposits = deposits,
                monthlyPlanStartKey = obj.optString("monthlyPlanStartKey", currentMonthKey())
                    .ifBlank { currentMonthKey() },
                skippedMonths = skipped
            )
        } catch (_: Exception) {
            UserGoalProfile(userId = LOCAL_TEST_USER_ID)
        }
    }

    private fun saveContributionsToPrefs(items: List<Contribution>) {
        _contributions.value = items
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("userId", item.userId)
                    put("amountCents", item.amountCents)
                    put("category", item.category)
                    put("phase", item.phase)
                    put("note", item.note)
                    put("investedDateMillis", item.investedDateMillis)
                    put("monthKey", item.monthKey)
                }
            )
        }
        prefs.edit().putString(KEY_CONTRIBUTIONS, arr.toString()).apply()
    }

    private fun loadContributions(): List<Contribution> {
        val raw = prefs.getString(KEY_CONTRIBUTIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val millis = obj.optLong("investedDateMillis", System.currentTimeMillis())
                Contribution(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    userId = obj.optString("userId", LOCAL_TEST_USER_ID),
                    amountCents = obj.optLong("amountCents", 0L),
                    category = obj.optString("category", AssetCategory.TESOURO_SELIC.name),
                    phase = obj.optString("phase", GoalPhase.BASE_5K.name),
                    note = obj.optString("note", ""),
                    investedDateMillis = millis,
                    monthKey = obj.optString("monthKey", currentMonthKey(millis))
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveTipsToPrefs(items: List<FinancialTipRecord>) {
        _tips.value = items
        val arr = JSONArray()
        items.forEach { tip ->
            arr.put(
                JSONObject().apply {
                    put("id", tip.id)
                    put("userId", tip.userId)
                    put("title", tip.title)
                    put("summary", tip.summary)
                    put("actionStep", tip.actionStep)
                    put("focusTopic", tip.focusTopic)
                    put("estimatedImpact", tip.estimatedImpact)
                    put("bookmarked", tip.bookmarked)
                    put("createdSeconds", tip.createdAt?.seconds ?: (System.currentTimeMillis() / 1000L))
                }
            )
        }
        prefs.edit().putString(KEY_TIPS, arr.toString()).apply()
    }

    private fun loadTips(): List<FinancialTipRecord> {
        val raw = prefs.getString(KEY_TIPS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val sec = obj.optLong("createdSeconds", 0L)
                FinancialTipRecord(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    userId = obj.optString("userId", LOCAL_TEST_USER_ID),
                    title = obj.optString("title", ""),
                    summary = obj.optString("summary", ""),
                    actionStep = obj.optString("actionStep", ""),
                    focusTopic = obj.optString("focusTopic", ""),
                    estimatedImpact = obj.optString("estimatedImpact", ""),
                    bookmarked = obj.optBoolean("bookmarked", false),
                    createdAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val LOCAL_TEST_USER_ID = "local_test_user"
        private const val PREFS_NAME = "meta10k_local_test_store"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_CONTRIBUTIONS = "contributions_json"
        private const val KEY_TIPS = "tips_json"
    }
}
