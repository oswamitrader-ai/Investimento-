package com.example.ui

import androidx.compose.runtime.Immutable
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToLong

@Immutable
data class SimulationParams(
    val monthlyContributionCents: Long,
    val annualYieldPercent: Double,
    val annualBonusCents: Long = 0L,
    val oneTimeBoostCents: Long = 0L,
    val annualStepUpPercent: Double = 0.0,
    val skippedMonthsPerYear: Int = 0
)

@Immutable
data class SimulationPoint(
    val monthIndex: Int,
    val monthKey: String,
    val label: String,
    val balanceCents: Long,
    val principalCents: Long,
    val interestCents: Long
)

enum class ScenarioTone {
    EMERALD, GOLD, CYAN, CORAL, MUTED, VIOLET
}

@Immutable
data class FutureScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val tone: ScenarioTone,
    val monthlyStartCents: Long,
    val annualYieldPercent: Double,
    val monthsToGoal: Int?,
    val completionDateLabel: String,
    val monthsToPhaseOne: Int?,
    val phaseOneDateLabel: String,
    val totalDepositedAtGoalCents: Long,
    val interestEarnedAtGoalCents: Long,
    val postGoal12mBalanceCents: Long,
    val estimatedMonthlyPassiveCents: Long,
    val points: List<SimulationPoint>
)

@Immutable
data class MilestoneProjection(
    val id: String,
    val title: String,
    val targetCents: Long,
    val reachedNow: Boolean,
    val monthsAway: Int?,
    val dateLabel: String,
    val highlight: Boolean = false
)

@Immutable
data class ReverseTargetResult(
    val targetMonths: Int,
    val targetDateLabel: String,
    val requiredMonthlyCents: Long,
    val equivalentDailyCents: Long,
    val isAlreadyReached: Boolean
)

@Immutable
data class MatrixCell(
    val monthlyCents: Long,
    val annualYieldPercent: Double,
    val monthsToGoal: Int?,
    val dateLabel: String
)

@Immutable
data class SimulationSuite(
    val currentBalanceCents: Long,
    val totalTargetCents: Long,
    val phaseOneTargetCents: Long,
    val params: SimulationParams,
    val customScenario: FutureScenario,
    val zeroYieldScenario: FutureScenario,
    val allScenarios: List<FutureScenario>,
    val milestones: List<MilestoneProjection>,
    val reverseTargets: List<ReverseTargetResult>,
    val matrixAmountsCents: List<Long>,
    val matrixYields: List<Double>,
    val matrixCells: List<List<MatrixCell>>,
    val monthsSavedByInterest: Int,
    val daysSavedByInterest: Int,
    val skippedImpactMonths: Int,
    val skippedPenaltyDateLabel: String,
    val dailyEffortCents: Long,
    val extraPassiveAtGoalMonthlyCents: Long
)

object MentorSimulationEngine {
    private const val MAX_SIM_MONTHS = 180 // 15 years horizon

    private val MONTH_NAMES = arrayOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )

    fun monthlyRateFromAnnual(annualPercent: Double): Double {
        if (annualPercent <= 0.0) return 0.0
        return (1.0 + annualPercent / 100.0).pow(1.0 / 12.0) - 1.0
    }

    fun formatFutureDate(monthsFromNow: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthsFromNow.coerceAtLeast(0))
        }
        val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val y = cal.get(Calendar.YEAR) % 100
        return "${MONTH_NAMES[m]}/${y.toString().padStart(2, '0')}"
    }

    fun formatMonthKey(monthsFromNow: Int): String {
        val cal = Calendar.getInstance().apply {
            add(Calendar.MONTH, monthsFromNow.coerceAtLeast(0))
        }
        val m = cal.get(Calendar.MONTH) + 1
        val y = cal.get(Calendar.YEAR)
        return "$y-${m.toString().padStart(2, '0')}"
    }

    fun runScenario(
        id: String,
        title: String,
        subtitle: String,
        tone: ScenarioTone,
        currentBalanceCents: Long,
        phaseOneTargetCents: Long,
        totalTargetCents: Long,
        params: SimulationParams
    ): FutureScenario {
        val monthlyRate = monthlyRateFromAnnual(params.annualYieldPercent)
        val startBalance = (currentBalanceCents + params.oneTimeBoostCents).coerceAtLeast(0L)
        var balance = startBalance.toDouble()
        var principal = startBalance.toDouble()
        var currentMonthly = params.monthlyContributionCents.coerceAtLeast(0L).toDouble()

        val points = mutableListOf(
            SimulationPoint(
                monthIndex = 0,
                monthKey = formatMonthKey(0),
                label = "Hoje",
                balanceCents = startBalance,
                principalCents = startBalance,
                interestCents = 0L
            )
        )

        var monthsToPhaseOne: Int? = if (startBalance >= phaseOneTargetCents) 0 else null
        var monthsToGoal: Int? = if (startBalance >= totalTargetCents) 0 else null
        var depositedAtGoal: Long = startBalance
        var interestAtGoal: Long = 0L

        val baseCal = Calendar.getInstance()
        val maxHorizon = 60 // Keep chart curves snappy & focused

        for (month in 1..MAX_SIM_MONTHS) {
            val simCal = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, month) }
            val monthOfYear = simCal.get(Calendar.MONTH) // 0=Jan, 11=Dec

            // Annual step-up every January (or every 12 months)
            if (month > 1 && month % 12 == 1 && params.annualStepUpPercent > 0.0) {
                currentMonthly *= (1.0 + params.annualStepUpPercent / 100.0)
            }

            // Skip logic distributed evenly inside each 12-month cycle
            val posInYear = (month - 1) % 12
            val isSkipped = when {
                params.skippedMonthsPerYear <= 0 -> false
                params.skippedMonthsPerYear == 1 -> posInYear == 6
                params.skippedMonthsPerYear == 2 -> posInYear == 3 || posInYear == 9
                params.skippedMonthsPerYear >= 3 -> posInYear % 4 == 2
                else -> false
            }

            val bonusThisMonth = if (monthOfYear == Calendar.DECEMBER && params.annualBonusCents > 0L) {
                params.annualBonusCents.toDouble()
            } else {
                0.0
            }

            val contributionThisMonth = (if (isSkipped) 0.0 else currentMonthly) + bonusThisMonth

            // Apply monthly compounding + contribution
            balance = balance * (1.0 + monthlyRate) + contributionThisMonth
            principal += contributionThisMonth

            val balLong = balance.roundToLong()
            val prinLong = principal.roundToLong()
            val intLong = (balLong - prinLong).coerceAtLeast(0L)

            if (monthsToPhaseOne == null && balLong >= phaseOneTargetCents) {
                monthsToPhaseOne = month
            }
            if (monthsToGoal == null && balLong >= totalTargetCents) {
                monthsToGoal = month
                depositedAtGoal = prinLong
                interestAtGoal = intLong
            }

            if (month <= maxHorizon && (monthsToGoal == null || month <= monthsToGoal + 12)) {
                points.add(
                    SimulationPoint(
                        monthIndex = month,
                        monthKey = formatMonthKey(month),
                        label = formatFutureDate(month),
                        balanceCents = balLong,
                        principalCents = prinLong,
                        interestCents = intLong
                    )
                )
            }

            // Stop early once we have post-goal 12m data
            if (monthsToGoal != null && month >= monthsToGoal + 12 && month >= 12) {
                break
            }
        }

        val postGoalBalance = if (monthsToGoal != null) {
            val postIdx = monthsToGoal + 12
            points.firstOrNull { it.monthIndex == postIdx }?.balanceCents
                ?: projectBalance(
                    startBalanceCents = totalTargetCents,
                    monthlyContributionCents = params.monthlyContributionCents,
                    annualYieldPercent = params.annualYieldPercent,
                    months = 12,
                    annualBonusCents = params.annualBonusCents
                )
        } else {
            points.lastOrNull()?.balanceCents ?: startBalance
        }

        val monthlyPassiveAtGoal = (totalTargetCents.toDouble() * monthlyRate).roundToLong()

        return FutureScenario(
            id = id,
            title = title,
            subtitle = subtitle,
            tone = tone,
            monthlyStartCents = params.monthlyContributionCents,
            annualYieldPercent = params.annualYieldPercent,
            monthsToGoal = monthsToGoal,
            completionDateLabel = when (monthsToGoal) {
                null -> "+15 anos"
                0 -> "Atingida!"
                else -> formatFutureDate(monthsToGoal)
            },
            monthsToPhaseOne = monthsToPhaseOne,
            phaseOneDateLabel = when (monthsToPhaseOne) {
                null -> "+15 anos"
                0 -> "Meta atingida"
                else -> formatFutureDate(monthsToPhaseOne)
            },
            totalDepositedAtGoalCents = depositedAtGoal,
            interestEarnedAtGoalCents = interestAtGoal,
            postGoal12mBalanceCents = postGoalBalance,
            estimatedMonthlyPassiveCents = monthlyPassiveAtGoal,
            points = points
        )
    }

    fun projectBalance(
        startBalanceCents: Long,
        monthlyContributionCents: Long,
        annualYieldPercent: Double,
        months: Int,
        annualBonusCents: Long = 0L
    ): Long {
        val rate = monthlyRateFromAnnual(annualYieldPercent)
        var bal = startBalanceCents.toDouble()
        for (m in 1..months) {
            val bonus = if (m % 12 == 0) annualBonusCents.toDouble() else 0.0
            bal = bal * (1.0 + rate) + monthlyContributionCents + bonus
        }
        return bal.roundToLong()
    }

    fun requiredMonthlyForMonths(
        currentBalanceCents: Long,
        targetCents: Long,
        annualYieldPercent: Double,
        months: Int
    ): Long {
        if (months <= 0 || currentBalanceCents >= targetCents) return 0L
        val r = monthlyRateFromAnnual(annualYieldPercent)
        if (r <= 0.0) {
            return ceil((targetCents - currentBalanceCents).toDouble() / months.toDouble()).toLong()
        }
        val compound = (1.0 + r).pow(months.toDouble())
        val futureCurrent = currentBalanceCents.toDouble() * compound
        if (futureCurrent >= targetCents.toDouble()) return 0L
        val numerator = targetCents.toDouble() - futureCurrent
        val denominator = (compound - 1.0) / r
        return ceil(numerator / denominator).toLong().coerceAtLeast(0L)
    }

    fun buildSuite(
        currentBalanceCents: Long,
        phaseOneTargetCents: Long,
        totalTargetCents: Long,
        averageMonthlyCents: Long,
        monthlyGoalCents: Long,
        params: SimulationParams
    ): SimulationSuite {
        val safeTarget = totalTargetCents.coerceAtLeast(100_000L)
        val safePhaseOne = phaseOneTargetCents.coerceIn(10_000L, safeTarget)
        val realPaceMonthly = averageMonthlyCents.coerceAtLeast(monthlyGoalCents.coerceAtLeast(10_000L))

        val customScenario = runScenario(
            id = "custom",
            title = "Seu Plano",
            subtitle = "Configuração atual do simulador",
            tone = ScenarioTone.EMERALD,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params
        )

        val zeroYieldScenario = runScenario(
            id = "zero_yield",
            title = "Sem Juros (0%)",
            subtitle = "Só guardando na conta corrente",
            tone = ScenarioTone.MUTED,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(annualYieldPercent = 0.0)
        )

        val realPaceScenario = runScenario(
            id = "current_pace",
            title = "Ritmo Atual",
            subtitle = "Média real + ${formatYield(params.annualYieldPercent)}",
            tone = ScenarioTone.CYAN,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(
                monthlyContributionCents = realPaceMonthly,
                oneTimeBoostCents = 0L,
                annualBonusCents = 0L,
                annualStepUpPercent = 0.0,
                skippedMonthsPerYear = 0
            )
        )

        val turboBonus = if (params.annualBonusCents > 0L) params.annualBonusCents else 100_000L
        val turboScenario = runScenario(
            id = "turbo",
            title = "Modo Turbo",
            subtitle = "+50% no investimento + 13º anual",
            tone = ScenarioTone.GOLD,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(
                monthlyContributionCents = (params.monthlyContributionCents * 1.5).roundToLong(),
                annualBonusCents = turboBonus,
                skippedMonthsPerYear = 0
            )
        )

        val snowballScenario = runScenario(
            id = "snowball",
            title = "Bola de Neve",
            subtitle = "Sobe o investimento +10% todo ano",
            tone = ScenarioTone.VIOLET,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(
                annualStepUpPercent = maxOf(params.annualStepUpPercent, 10.0),
                skippedMonthsPerYear = 0
            )
        )

        val economicScenario = runScenario(
            id = "economic",
            title = "Modo Seguro",
            subtitle = "-25% no investimento (se apertar)",
            tone = ScenarioTone.CORAL,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(
                monthlyContributionCents = (params.monthlyContributionCents * 0.75).roundToLong()
                    .coerceAtLeast(5_000L),
                annualBonusCents = 0L,
                oneTimeBoostCents = 0L,
                skippedMonthsPerYear = 0
            )
        )

        val skippedScenario = runScenario(
            id = "skipped_2",
            title = "Pulando 2 meses/ano",
            subtitle = "Impacto de pausas no ritmo",
            tone = ScenarioTone.CORAL,
            currentBalanceCents = currentBalanceCents,
            phaseOneTargetCents = safePhaseOne,
            totalTargetCents = safeTarget,
            params = params.copy(skippedMonthsPerYear = 2)
        )

        val monthsSaved = if (zeroYieldScenario.monthsToGoal != null && customScenario.monthsToGoal != null) {
            (zeroYieldScenario.monthsToGoal - customScenario.monthsToGoal).coerceAtLeast(0)
        } else 0

        val skippedImpact = if (skippedScenario.monthsToGoal != null && customScenario.monthsToGoal != null) {
            (skippedScenario.monthsToGoal - customScenario.monthsToGoal).coerceAtLeast(0)
        } else 0

        // Milestones timeline
        val rawThresholds = listOf(
            "m_1k" to ("Primeiros R$ 1.000" to 100_000L),
            "m_25k" to ("Fôlego de R$ 2.500" to 250_000L),
            "m_p1" to ("1º Marco" to safePhaseOne),
            "m_75k" to ("Reta Final 75%" to (safeTarget * 3L) / 4L),
            "m_goal" to ("Meta Principal" to safeTarget),
            "m_post" to ("+50% Pós-Meta" to (safeTarget * 3L) / 2L)
        ).distinctBy { it.second.second }.sortedBy { it.second.second }

        val milestones = rawThresholds.map { (id, pair) ->
            val (label, target) = pair
            val reachedNow = currentBalanceCents >= target
            val foundMonth = if (reachedNow) 0 else {
                customScenario.points.firstOrNull { it.balanceCents >= target }?.monthIndex
                    ?: findMonthToReach(currentBalanceCents, target, params)
            }
            MilestoneProjection(
                id = id,
                title = label,
                targetCents = target,
                reachedNow = reachedNow,
                monthsAway = foundMonth,
                dateLabel = when {
                    reachedNow -> "Conquistado"
                    foundMonth == null -> "+15 anos"
                    else -> formatFutureDate(foundMonth)
                },
                highlight = id == "m_goal" || id == "m_p1"
            )
        }

        // Reverse Goal Calculator
        val horizonMonths = listOf(6, 12, 18, 24, 36)
        val reverseTargets = horizonMonths.map { months ->
            val req = requiredMonthlyForMonths(
                currentBalanceCents = currentBalanceCents + params.oneTimeBoostCents,
                targetCents = safeTarget,
                annualYieldPercent = params.annualYieldPercent,
                months = months
            )
            ReverseTargetResult(
                targetMonths = months,
                targetDateLabel = formatFutureDate(months),
                requiredMonthlyCents = req,
                equivalentDailyCents = (req / 30.0).roundToLong(),
                isAlreadyReached = (currentBalanceCents + params.oneTimeBoostCents) >= safeTarget
            )
        }

        // Possibilities Matrix (Deposit amounts x Yields)
        val matrixAmounts = listOf(15_000L, 30_000L, 50_000L, 85_000L, 120_000L)
        val matrixYields = listOf(0.0, 10.5, 13.0)
        val matrixCells = matrixAmounts.map { amt ->
            matrixYields.map { yieldPct ->
                val m = findMonthToReach(
                    currentBalanceCents = currentBalanceCents + params.oneTimeBoostCents,
                    targetCents = safeTarget,
                    params = SimulationParams(
                        monthlyContributionCents = amt,
                        annualYieldPercent = yieldPct,
                        annualBonusCents = params.annualBonusCents
                    )
                )
                MatrixCell(
                    monthlyCents = amt,
                    annualYieldPercent = yieldPct,
                    monthsToGoal = m,
                    dateLabel = when (m) {
                        null -> "+15a"
                        0 -> "Hoje!"
                        else -> formatFutureDate(m)
                    }
                )
            }
        }

        return SimulationSuite(
            currentBalanceCents = currentBalanceCents,
            totalTargetCents = safeTarget,
            phaseOneTargetCents = safePhaseOne,
            params = params,
            customScenario = customScenario,
            zeroYieldScenario = zeroYieldScenario,
            allScenarios = listOf(
                customScenario,
                turboScenario,
                snowballScenario,
                realPaceScenario,
                economicScenario,
                zeroYieldScenario
            ),
            milestones = milestones,
            reverseTargets = reverseTargets,
            matrixAmountsCents = matrixAmounts,
            matrixYields = matrixYields,
            matrixCells = matrixCells,
            monthsSavedByInterest = monthsSaved,
            daysSavedByInterest = monthsSaved * 30,
            skippedImpactMonths = skippedImpact,
            skippedPenaltyDateLabel = skippedScenario.completionDateLabel,
            dailyEffortCents = (params.monthlyContributionCents / 30.0).roundToLong(),
            extraPassiveAtGoalMonthlyCents = customScenario.estimatedMonthlyPassiveCents
        )
    }

    private fun findMonthToReach(
        currentBalanceCents: Long,
        targetCents: Long,
        params: SimulationParams
    ): Int? {
        if (currentBalanceCents >= targetCents) return 0
        val rate = monthlyRateFromAnnual(params.annualYieldPercent)
        var bal = currentBalanceCents.toDouble()
        var currentMonthly = params.monthlyContributionCents.coerceAtLeast(0L).toDouble()
        val baseCal = Calendar.getInstance()
        for (m in 1..MAX_SIM_MONTHS) {
            val simCal = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, m) }
            if (m > 1 && m % 12 == 1 && params.annualStepUpPercent > 0.0) {
                currentMonthly *= (1.0 + params.annualStepUpPercent / 100.0)
            }
            val bonus = if (simCal.get(Calendar.MONTH) == Calendar.DECEMBER && params.annualBonusCents > 0L) {
                params.annualBonusCents.toDouble()
            } else 0.0
            bal = bal * (1.0 + rate) + currentMonthly + bonus
            if (bal >= targetCents.toDouble()) return m
        }
        return null
    }

    fun formatYield(annualPercent: Double): String {
        return if (annualPercent % 1.0 == 0.0) {
            "${annualPercent.toInt()}% a.a."
        } else {
            String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f%% a.a.", annualPercent)
        }
    }
}
