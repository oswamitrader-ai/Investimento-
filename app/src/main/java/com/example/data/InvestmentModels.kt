package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AssetCategory(
    val displayName: String,
    val shortName: String
) {
    TESOURO_SELIC("Tesouro Selic", "Tesouro"),
    CDB_RENDA_FIXA("CDB / Renda Fixa", "CDB / RF"),
    LCI_LCA("LCI / LCA", "LCI/LCA"),
    FIIS("Fundos Imobiliários", "FIIs"),
    ACOES("Ações & ETFs", "Ações"),
    CRIPTO("Criptomoedas", "Cripto"),
    CAIXINHA("Caixinha / Reserva", "Caixinha"),
    OUTROS("Outros Ativos", "Outros");

    companion object {
        fun fromRaw(raw: String): AssetCategory =
            entries.firstOrNull { it.name == raw } ?: TESOURO_SELIC
    }
}

enum class GoalPhase(val label: String, val badgeText: String) {
    BASE_5K("Primeiros investimentos", "Fase 1"),
    META_2027("Expansão patrimonial", "Fase 2+");

    companion object {
        fun fromRaw(raw: String): GoalPhase =
            entries.firstOrNull { it.name == raw } ?: BASE_5K
    }
}

@Keep
@IgnoreExtraProperties
data class GoalPhaseConfig(
    val id: String = "",
    val title: String = "",
    val targetCents: Long = 0L
)

enum class InvestorProfile(val displayName: String, val description: String) {
    CONSERVADOR("Conservador", "Foco em liquidez, Tesouro Selic e CDBs com proteção"),
    MODERADO("Moderado", "Equilíbrio entre renda fixa, FIIs e crescimento gradual"),
    ARROJADO("Arrojado", "Maior exposição a renda variável pensando no longo prazo");

    companion object {
        fun fromRaw(raw: String): InvestorProfile =
            entries.firstOrNull { it.name == raw } ?: MODERADO
    }
}

@Keep
@IgnoreExtraProperties
data class UserGoalProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val investorName: String = "",
    val payerEmail: String = "",
    val phaseOneTargetCents: Long = 500_000L,
    val phaseTwoTargetCents: Long = 500_000L,
    val goalPhases: List<GoalPhaseConfig> = emptyList(),
    val targetYear: Long = 2027L,
    val monthlyGoalCents: Long = 45_000L,
    val dailyReminderEnabled: Boolean = true,
    val reminderHour: Long = 20L,
    val reminderMinute: Long = 0L,
    val investorProfile: String = InvestorProfile.MODERADO.name,
    val defaultCategory: String = AssetCategory.TESOURO_SELIC.name,
    val enabledCategories: List<String> = AssetCategory.entries.map { it.name },
    val customAssetTypes: List<String> = emptyList(),
    val hideBalances: Boolean = false,
    val depositChallengeMax: Long = 141L,
    val completedDeposits: List<Long> = emptyList(),
    val monthlyPlanStartKey: String = currentMonthKey(),
    val skippedMonths: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun safeInvestorProfile(): InvestorProfile = InvestorProfile.fromRaw(investorProfile)
    fun safeGoalPhases(): List<GoalPhaseConfig> {
        val cleaned = goalPhases
            .filter { it.targetCents >= 10_000L }
            .mapIndexed { idx, p ->
                GoalPhaseConfig(
                    id = p.id.ifBlank { "phase_${idx + 1}" },
                    title = p.title.trim().ifBlank { "Fase ${idx + 1}" }.take(50),
                    targetCents = p.targetCents
                )
            }
        if (cleaned.isNotEmpty()) return cleaned
        return buildList {
            add(
                GoalPhaseConfig(
                    id = "phase_1",
                    title = "Primeiros investimentos",
                    targetCents = phaseOneTargetCents.coerceAtLeast(10_000L)
                )
            )
            if (phaseTwoTargetCents > 0L) {
                add(
                    GoalPhaseConfig(
                        id = "phase_2",
                        title = "Segunda etapa",
                        targetCents = phaseTwoTargetCents
                    )
                )
            }
        }
    }
    fun safeEnabledCategories(): List<AssetCategory> {
        val mapped = enabledCategories
            .mapNotNull { raw -> AssetCategory.entries.firstOrNull { it.name == raw } }
            .distinct()
        return mapped.ifEmpty { AssetCategory.entries.toList() }
    }
    fun safeDefaultCategory(): AssetCategory {
        val candidate = AssetCategory.fromRaw(defaultCategory)
        val enabled = safeEnabledCategories()
        return if (candidate in enabled) candidate else enabled.first()
    }
    val totalTargetCents: Long
        get() = if (goalPhases.any { it.targetCents >= 10_000L }) {
            safeGoalPhases().sumOf { it.targetCents }
        } else {
            phaseOneTargetCents + phaseTwoTargetCents
        }
}

@Keep
@IgnoreExtraProperties
data class Contribution(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amountCents: Long = 0L,
    val category: String = AssetCategory.TESOURO_SELIC.name,
    val phase: String = GoalPhase.BASE_5K.name,
    val note: String = "",
    val investedDateMillis: Long = System.currentTimeMillis(),
    val monthKey: String = currentMonthKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun safeCategory(): AssetCategory = AssetCategory.fromRaw(category)
    fun safePhase(): GoalPhase = GoalPhase.fromRaw(phase)
}

@Keep
@IgnoreExtraProperties
data class FinancialTipRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val actionStep: String = "",
    val focusTopic: String = "",
    val estimatedImpact: String = "",
    val bookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SyncStatus(
    val isOnline: Boolean = true,
    val hasPendingWrites: Boolean = false
)

object FormatUtils {
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")

    fun formatBrl(cents: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(ptBrLocale)
        return formatter.format(cents / 100.0)
    }

    fun formatBrlWhole(cents: Long): String {
        val formatter = NumberFormat.getCurrencyInstance(ptBrLocale).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
        return formatter.format(cents / 100.0)
    }

    fun formatBrlCompact(cents: Long): String {
        val value = cents / 100.0
        return if (value >= 1000.0) {
            val k = value / 1000.0
            if (k % 1.0 == 0.0) "R$ ${k.toInt()}k" else String.format(ptBrLocale, "R$ %.1fk", k)
        } else {
            formatBrlWhole(cents)
        }
    }

    fun formatDateShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", ptBrLocale)
        return sdf.format(Date(millis))
    }

    fun formatMonthLabel(monthKey: String): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val yearShort = parts[0].takeLast(2)
        val monthName = when (parts[1]) {
            "01" -> "Jan"
            "02" -> "Fev"
            "03" -> "Mar"
            "04" -> "Abr"
            "05" -> "Mai"
            "06" -> "Jun"
            "07" -> "Jul"
            "08" -> "Ago"
            "09" -> "Set"
            "10" -> "Out"
            "11" -> "Nov"
            "12" -> "Dez"
            else -> parts[1]
        }
        return "$monthName/$yearShort"
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format(ptBrLocale, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

fun currentMonthKey(millis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
    return sdf.format(Date(millis))
}
