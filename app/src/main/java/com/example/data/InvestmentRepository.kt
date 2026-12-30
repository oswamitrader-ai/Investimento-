package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class SnapshotResult<T>(
    val data: T,
    val hasPendingWrites: Boolean
)

class InvestmentRepository(
    private val db: FirebaseFirestore,
    private val networkMonitor: NetworkMonitor,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = createConfiguredFirestore(context.applicationContext),
        networkMonitor = NetworkMonitor(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Usuário precisa estar autenticado com o Google.")
    }

    suspend fun ensureProfileInitialized(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado divergente." }
            val docRef = db.collection("users").document(uid)
            val snapshot = withTimeoutOrNull(4000L) {
                docRef.get().await()
            }
            if (snapshot != null && snapshot.exists()) {
                return Result.success(Unit)
            }
            // If offline and not in cache yet, check local cache directly before writing default
            if (snapshot == null) {
                val cacheSnap = try {
                    docRef.get(com.google.firebase.firestore.Source.CACHE).await()
                } catch (_: Exception) {
                    null
                }
                if (cacheSnap != null && cacheSnap.exists()) {
                    return Result.success(Unit)
                }
            }

            val payload = mapOf(
                "userId" to uid,
                "investorName" to (auth.currentUser?.displayName?.trim()?.take(60) ?: ""),
                "payerEmail" to (auth.currentUser?.email?.trim()?.take(120) ?: ""),
                "phaseOneTargetCents" to 500_000L,
                "phaseTwoTargetCents" to 500_000L,
                "goalPhases" to listOf(
                    mapOf("id" to "phase_1", "title" to "Primeiros investimentos", "targetCents" to 500_000L),
                    mapOf("id" to "phase_2", "title" to "Segunda etapa", "targetCents" to 500_000L)
                ),
                "targetYear" to 2027L,
                "monthlyGoalCents" to 45_000L,
                "dailyReminderEnabled" to true,
                "reminderHour" to 20L,
                "reminderMinute" to 0L,
                "investorProfile" to InvestorProfile.MODERADO.name,
                "defaultCategory" to AssetCategory.TESOURO_SELIC.name,
                "enabledCategories" to AssetCategory.entries.map { it.name },
                "customAssetTypes" to emptyList<String>(),
                "hideBalances" to false,
                "depositChallengeMax" to 141L,
                "completedDeposits" to emptyList<Long>(),
                "monthlyPlanStartKey" to currentMonthKey(),
                "skippedMonths" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.set(payload)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4000L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<SnapshotResult<UserGoalProfile?>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val profile = if (snapshot.exists()) {
                        snapshot.toObject(
                            UserGoalProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                    SnapshotResult(
                        data = profile,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeContributions(userId: String): Flow<SnapshotResult<List<Contribution>>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/contributions"
        emitAll(
            db.collection("users").document(uid).collection("contributions")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snapshot ->
                    val items = snapshot.toObjects(
                        Contribution::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.investedDateMillis }
                    SnapshotResult(
                        data = items,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTips(userId: String): Flow<List<FinancialTipRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Usuário autenticado divergente." }
        val path = "users/$uid/tips"
        emitAll(
            db.collection("users").document(uid).collection("tips")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FinancialTipRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addContribution(
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> {
        var docPath = "users/unauthenticated/contributions"
        return try {
            val uid = requireUserId()
            require(amountCents in 1L..1_000_000_000L) { "Valor do investimento inválido." }
            val cleanNote = note.trim().take(120)
            val safeDateMillis = investedDateMillis.coerceAtLeast(1L)
            val monthKey = currentMonthKey(safeDateMillis)

            val docRef = db.collection("users").document(uid).collection("contributions").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "amountCents" to amountCents,
                "category" to category.name,
                "phase" to phase.name,
                "note" to cleanNote,
                "investedDateMillis" to safeDateMillis,
                "monthKey" to monthKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.set(payload)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateContribution(
        contributionId: String,
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ): Result<Unit> {
        var docPath = "users/unauthenticated/contributions/$contributionId"
        return try {
            val uid = requireUserId()
            require(contributionId.isNotBlank()) { "ID do investimento inválido." }
            require(amountCents in 1L..1_000_000_000L) { "Valor do investimento inválido." }
            val cleanNote = note.trim().take(120)
            val safeDateMillis = investedDateMillis.coerceAtLeast(1L)
            val monthKey = currentMonthKey(safeDateMillis)

            val docRef = db.collection("users").document(uid)
                .collection("contributions").document(contributionId)
            docPath = docRef.path

            val updates = mapOf(
                "amountCents" to amountCents,
                "category" to category.name,
                "phase" to phase.name,
                "note" to cleanNote,
                "investedDateMillis" to safeDateMillis,
                "monthKey" to monthKey,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.update(updates)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteContribution(contributionId: String): Result<Unit> {
        var docPath = "users/unauthenticated/contributions/$contributionId"
        return try {
            val uid = requireUserId()
            require(contributionId.isNotBlank()) { "ID do investimento inválido." }
            val docRef = db.collection("users").document(uid)
                .collection("contributions").document(contributionId)
            docPath = docRef.path

            val writeTask = docRef.delete()
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safePhases = goalPhases
                .filter { it.targetCents >= 10_000L }
                .take(10)
                .mapIndexed { idx, phase ->
                    mapOf(
                        "id" to phase.id.trim().ifBlank { "phase_${idx + 1}" }.take(40),
                        "title" to phase.title.trim().ifBlank { "Fase ${idx + 1}" }.take(50),
                        "targetCents" to phase.targetCents
                    )
                }
            require(safePhases.isNotEmpty()) { "Adicione pelo menos uma fase válida." }
            require(phaseOneTargetCents in 10_000L..1_000_000_000L) { "Meta Fase 1 inválida." }
            require(phaseTwoTargetCents in 0L..1_000_000_000L) { "Meta Fase 2 inválida." }
            require(targetYear in 2026L..2050L) { "Ano alvo inválido." }
            require(monthlyGoalCents in 100L..100_000_000L) { "Meta mensal inválida." }
            require(reminderHour in 0L..23L && reminderMinute in 0L..59L) { "Horário inválido." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mapOf(
                "phaseOneTargetCents" to phaseOneTargetCents,
                "phaseTwoTargetCents" to phaseTwoTargetCents,
                "goalPhases" to safePhases,
                "targetYear" to targetYear,
                "monthlyGoalCents" to monthlyGoalCents,
                "dailyReminderEnabled" to dailyReminderEnabled,
                "reminderHour" to reminderHour,
                "reminderMinute" to reminderMinute,
                "investorProfile" to investorProfile.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.update(updates)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDepositChallenge(
        depositChallengeMax: Long,
        completedDeposits: List<Long>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val safeMax = depositChallengeMax.coerceIn(50L, 200L)
            val safeList = completedDeposits
                .distinct()
                .filter { it in 1L..200L }
                .sorted()
                .take(200)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mapOf(
                "depositChallengeMax" to safeMax,
                "completedDeposits" to safeList,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.update(updates)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMonthlyPlan(
        monthlyPlanStartKey: String,
        skippedMonths: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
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

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mapOf(
                "monthlyPlanStartKey" to safeStart,
                "skippedMonths" to safeSkipped,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.update(updates)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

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
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = investorName.trim().take(60)
            val cleanEmail = payerEmail.trim().take(120)
            val safeEnabled = enabledCategories.distinct().ifEmpty { listOf(AssetCategory.TESOURO_SELIC) }
            val safeDefault = if (defaultCategory in safeEnabled) defaultCategory else safeEnabled.first()
            val safeCustom = customAssetTypes
                .map { it.trim().take(40) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(20)
            val safeHour = reminderHour.coerceIn(0L, 23L)
            val safeMinute = reminderMinute.coerceIn(0L, 59L)

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val updates = mapOf(
                "investorName" to cleanName,
                "payerEmail" to cleanEmail,
                "investorProfile" to investorProfile.name,
                "defaultCategory" to safeDefault.name,
                "enabledCategories" to safeEnabled.map { it.name },
                "customAssetTypes" to safeCustom,
                "hideBalances" to hideBalances,
                "dailyReminderEnabled" to dailyReminderEnabled,
                "reminderHour" to safeHour,
                "reminderMinute" to safeMinute,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.update(updates)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTip(
        title: String,
        summary: String,
        actionStep: String,
        focusTopic: String,
        estimatedImpact: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/tips"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("tips").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Dica de Investimento" }.take(120),
                "summary" to summary.trim().ifBlank { "Mantenha seus investimentos regulares." }.take(800),
                "actionStep" to actionStep.trim().ifBlank { "Registre seu próximo investimento esta semana." }.take(400),
                "focusTopic" to focusTopic.trim().ifBlank { "Estratégia" }.take(80),
                "estimatedImpact" to estimatedImpact.trim().ifBlank { "Acelera sua meta 2027" }.take(120),
                "bookmarked" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val writeTask = docRef.set(payload)
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.CREATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTipBookmark(tipId: String, bookmarked: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated/tips/$tipId"
        return try {
            val uid = requireUserId()
            require(tipId.isNotBlank()) { "ID da dica inválido." }
            val docRef = db.collection("users").document(uid).collection("tips").document(tipId)
            docPath = docRef.path
            val writeTask = docRef.update(
                mapOf(
                    "bookmarked" to bookmarked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.UPDATE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTip(tipId: String): Result<Unit> {
        var docPath = "users/unauthenticated/tips/$tipId"
        return try {
            val uid = requireUserId()
            require(tipId.isNotBlank()) { "ID da dica inválido." }
            val docRef = db.collection("users").document(uid).collection("tips").document(tipId)
            docPath = docRef.path
            val writeTask = docRef.delete()
            writeTask.addOnFailureListener { e ->
                handleFirestoreError(e, OperationType.DELETE, docPath)
            }
            if (networkMonitor.isCurrentlyOnline()) {
                withTimeoutOrNull(4500L) { writeTask.await() }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "InvestmentRepo"

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            try {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            } catch (e: IllegalStateException) {
                Log.d(TAG, "Firestore settings already initialized: ${e.message}")
            }
            return db
        }
    }
}
