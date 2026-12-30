package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiAgentReport
import com.example.data.FormatUtils
import com.example.ui.theme.CategoryAcoes
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MentorSimulatorTab(
    metrics: DashboardMetrics,
    params: SimulationParams,
    suite: SimulationSuite,
    reportState: AiReportUiState,
    isOnline: Boolean,
    onParamsChange: (SimulationParams) -> Unit,
    onAnalyzeWithAi: () -> Unit,
    onAskAgentAboutScenario: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedScenarioId by rememberSaveable { mutableStateOf("custom") }
    var selectedReverseIdx by rememberSaveable { mutableStateOf(1) } // 12m default
    val activeScenario = suite.allScenarios.firstOrNull { it.id == selectedScenarioId } ?: suite.customScenario
    val hideBalances = metrics.profile.hideBalances

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .testTag("mentor_simulator_tab"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Projected Completion Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.16f),
                                    CyanTertiary.copy(alpha = 0.08f),
                                    ObsidianSurface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = EmeraldPrimary.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "PREVISÃO DO SEU PLANO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "Esforço: ${FormatUtils.formatBrl(suite.dailyEffortCents)}/dia",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = GoldBright
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = suite.customScenario.completionDateLabel,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 30.sp,
                                    color = TextPrimary,
                                    modifier = Modifier.testTag("sim_projected_date_text")
                                )
                                Text(
                                    text = when (val m = suite.customScenario.monthsToGoal) {
                                        null -> "Acima de 15 anos neste ritmo"
                                        0 -> "Meta já alcançada!"
                                        1 -> "Falta apenas 1 mês para ${FormatUtils.formatBrlCompact(suite.totalTargetCents)}"
                                        else -> "Faltam $m meses para ${FormatUtils.formatBrlCompact(suite.totalTargetCents)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Hoje",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Text(
                                    text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.totalInvestedCents),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = EmeraldBright
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickPillMetric(
                                label = "1º Marco",
                                value = suite.customScenario.phaseOneDateLabel,
                                accent = EmeraldBright,
                                modifier = Modifier.weight(1f)
                            )
                            QuickPillMetric(
                                label = "Juros ganhos",
                                value = "+${FormatUtils.formatBrlCompact(suite.customScenario.interestEarnedAtGoalCents)}",
                                accent = GoldBright,
                                modifier = Modifier.weight(1f)
                            )
                            QuickPillMetric(
                                label = "+12m Pós-meta",
                                value = FormatUtils.formatBrlCompact(suite.customScenario.postGoal12mBalanceCents),
                                accent = CyanTertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Interactive Controls Laboratory
        item {
            SimulationControlsCard(
                params = params,
                onParamsChange = onParamsChange
            )
        }

        // 3. Multi-Scenario Race Chart
        item {
            MultiScenarioTrajectoryChart(
                suite = suite,
                selectedScenarioId = selectedScenarioId,
                onSelectScenario = { selectedScenarioId = it }
            )
        }

        // 4. All 6 Scenarios Horizontal Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "6 Cenários Comparados",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    suite.allScenarios.forEach { sc ->
                        val isSelected = sc.id == selectedScenarioId
                        val color = scenarioColor(sc.tone)
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = if (isSelected) color.copy(alpha = 0.14f) else ObsidianSurface,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) color else ObsidianOutline
                            ),
                            modifier = Modifier
                                .width(168.dp)
                                .clip(MaterialTheme.shapes.large)
                                .clickable { selectedScenarioId = sc.id }
                                .testTag("scenario_card_${sc.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sc.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = color,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sc.completionDateLabel,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (sc.monthsToGoal != null && sc.monthsToGoal > 0) {
                                        "${sc.monthsToGoal} meses • ${FormatUtils.formatBrlWhole(sc.monthlyStartCents)}/mês"
                                    } else {
                                        sc.subtitle
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Juros: +${FormatUtils.formatBrlCompact(sc.interestEarnedAtGoalCents)}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Principal vs Compound Interest Card
        item {
            PrincipalVsInterestCard(
                scenario = activeScenario,
                monthsSaved = suite.monthsSavedByInterest,
                daysSaved = suite.daysSavedByInterest
            )
        }

        // 6. Reverse Goal Calculator ("Engenharia Reversa")
        item {
            ReverseGoalCalculatorCard(
                reverseTargets = suite.reverseTargets,
                selectedIdx = selectedReverseIdx,
                onSelectIdx = { selectedReverseIdx = it },
                onApplyRequired = { monthlyCents ->
                    onParamsChange(params.copy(monthlyContributionCents = monthlyCents.coerceIn(5_000L, 500_000L)))
                }
            )
        }

        // 7. Passive Income & Skipped Months Penalty
        item {
            PassiveIncomeAndRiskCard(suite = suite)
        }

        // 8. Possibilities Heatmap Matrix
        item {
            ScenarioDateMatrixCard(
                suite = suite,
                onApplyCell = { amt, yieldPct ->
                    onParamsChange(
                        params.copy(
                            monthlyContributionCents = amt,
                            annualYieldPercent = yieldPct
                        )
                    )
                }
            )
        }

        // 9. Milestones Timeline
        item {
            FutureMilestonesTimelineCard(milestones = suite.milestones)
        }

        // 10. AI Agent Strategic Report CTA & Output
        item {
            AiStrategicAnalysisSection(
                reportState = reportState,
                isOnline = isOnline,
                onAnalyze = onAnalyzeWithAi,
                onAskAgentFollowUp = {
                    onAskAgentAboutScenario(
                        "Explique em detalhes o cenário ${activeScenario.title} (meta em ${activeScenario.completionDateLabel}) e como posso acelerar ainda mais."
                    )
                }
            )
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun QuickPillMetric(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SimulationControlsCard(
    params: SimulationParams,
    onParamsChange: (SimulationParams) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = CyanTertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Laboratório de Variáveis",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            // Monthly deposit slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Investimento mensal", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text(
                        text = FormatUtils.formatBrlWhole(params.monthlyContributionCents),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldBright
                    )
                }
                Slider(
                    value = (params.monthlyContributionCents / 100f).coerceIn(50f, 3000f),
                    onValueChange = { reais ->
                        val snapped = ((reais / 25f).roundToLong() * 25L).coerceIn(50L, 3000L)
                        onParamsChange(params.copy(monthlyContributionCents = snapped * 100L))
                    },
                    valueRange = 50f..3000f,
                    colors = SliderDefaults.colors(
                        thumbColor = EmeraldBright,
                        activeTrackColor = EmeraldPrimary,
                        inactiveTrackColor = ObsidianSurfaceVariant
                    ),
                    modifier = Modifier.testTag("sim_monthly_slider")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(200L, 400L, 600L, 850L, 1200L).forEach { reais ->
                        val selected = params.monthlyContributionCents == reais * 100L
                        FilterChip(
                            selected = selected,
                            onClick = { onParamsChange(params.copy(monthlyContributionCents = reais * 100L)) },
                            label = { Text("R$ $reais", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldBright,
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = EmeraldPrimary
                            )
                        )
                    }
                }
            }

            // Annual Yield slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Rentabilidade anual estimada", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text(
                        text = MentorSimulationEngine.formatYield(params.annualYieldPercent),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                }
                Slider(
                    value = params.annualYieldPercent.toFloat().coerceIn(0f, 18f),
                    onValueChange = { y ->
                        val rounded = (y * 2f).roundToLong() / 2.0
                        onParamsChange(params.copy(annualYieldPercent = rounded))
                    },
                    valueRange = 0f..18f,
                    colors = SliderDefaults.colors(
                        thumbColor = GoldBright,
                        activeTrackColor = GoldSecondary,
                        inactiveTrackColor = ObsidianSurfaceVariant
                    ),
                    modifier = Modifier.testTag("sim_yield_slider")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0.0 to "Parado 0%",
                        10.5 to "Selic 10,5%",
                        12.0 to "Moderado 12%",
                        14.5 to "Arrojado 14,5%"
                    ).forEach { (rate, label) ->
                        val selected = kotlin.math.abs(params.annualYieldPercent - rate) < 0.26
                        FilterChip(
                            selected = selected,
                            onClick = { onParamsChange(params.copy(annualYieldPercent = rate)) },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldSecondary.copy(alpha = 0.2f),
                                selectedLabelColor = GoldBright,
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = GoldSecondary
                            )
                        )
                    }
                }
            }

            // Bonus / 13th Salary & One-time boost
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Investimento extra de Dezembro (13º / Bônus)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0L, 500L, 1000L, 1500L, 2500L).forEach { reais ->
                        val selected = params.annualBonusCents == reais * 100L
                        FilterChip(
                            selected = selected,
                            onClick = { onParamsChange(params.copy(annualBonusCents = reais * 100L)) },
                            label = {
                                Text(
                                    if (reais == 0L) "Sem 13º" else "+R$ $reais",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanTertiary.copy(alpha = 0.2f),
                                selectedLabelColor = CyanTertiary,
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = CyanTertiary
                            )
                        )
                    }
                }
            }

            // Lump-sum boost today
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Investimento extra pontual hoje",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0L, 300L, 500L, 1000L, 2000L).forEach { reais ->
                        val selected = params.oneTimeBoostCents == reais * 100L
                        FilterChip(
                            selected = selected,
                            onClick = { onParamsChange(params.copy(oneTimeBoostCents = reais * 100L)) },
                            label = {
                                Text(
                                    if (reais == 0L) "R$ 0" else "+R$ $reais",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CategoryAcoes.copy(alpha = 0.2f),
                                selectedLabelColor = CategoryAcoes,
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = CategoryAcoes
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReverseGoalCalculatorCard(
    reverseTargets: List<ReverseTargetResult>,
    selectedIdx: Int,
    onSelectIdx: (Int) -> Unit,
    onApplyRequired: (Long) -> Unit
) {
    val active = reverseTargets.getOrNull(selectedIdx) ?: reverseTargets.first()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Engenharia Reversa da Meta",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Escolha em quanto tempo quer bater a meta e veja o valor exato",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reverseTargets.forEachIndexed { idx, item ->
                    val selected = idx == selectedIdx
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectIdx(idx) },
                        label = { Text("${item.targetMonths} meses") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldBright,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = EmeraldPrimary
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Para bater em ${active.targetDateLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = if (active.isAlreadyReached) {
                                "Meta já atingida!"
                            } else {
                                "${FormatUtils.formatBrl(active.requiredMonthlyCents)}/mês"
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = EmeraldBright
                        )
                        if (!active.isAlreadyReached) {
                            Text(
                                text = "Equivale a ${FormatUtils.formatBrl(active.equivalentDailyCents)} por dia",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldBright
                            )
                        }
                    }

                    if (!active.isAlreadyReached) {
                        Button(
                            onClick = { onApplyRequired(active.requiredMonthlyCents) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("apply_reverse_target_button")
                        ) {
                            Text("Simular", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiStrategicAnalysisSection(
    reportState: AiReportUiState,
    isOnline: Boolean,
    onAnalyze: () -> Unit,
    onAskAgentFollowUp: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CyanTertiary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = CyanTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Diagnóstico do Agente IA",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Envia todos os 6 cenários reais para a IA recomendar a melhor rota",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onAnalyze,
                enabled = reportState !is AiReportUiState.Loading,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanTertiary,
                    contentColor = ObsidianSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("analyze_simulations_ai_button")
            ) {
                if (reportState is AiReportUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = ObsidianSurface,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analisando cenários...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isOnline) "Analisar Simulações com Agente IA" else "Offline (conecte para análise IA)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            when (reportState) {
                is AiReportUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is AiReportUiState.Success -> {
                    AiAgentReportCard(
                        report = reportState.report,
                        onAskFollowUp = onAskAgentFollowUp
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun AiAgentReportCard(
    report: AiAgentReport,
    onAskFollowUp: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldPrimary.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = report.estimatedBoost.ifBlank { "RECOMENDAÇÃO DO AGENTE" },
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright
                )
                Text(
                    text = report.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = report.verdict,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary.copy(alpha = 0.9f)
                )
            }
        }

        ReportInsightTile(
            icon = Icons.Filled.Bolt,
            tint = GoldBright,
            label = "MELHOR ROTA: ${report.bestScenarioName.uppercase()}",
            body = report.bestScenarioReason
        )
        ReportInsightTile(
            icon = Icons.Filled.Lightbulb,
            tint = CyanTertiary,
            label = "OPORTUNIDADE OCULTA",
            body = report.hiddenOpportunity
        )
        if (report.riskAlert.isNotBlank()) {
            ReportInsightTile(
                icon = Icons.Filled.WarningAmber,
                tint = CoralError,
                label = "PONTO DE ATENÇÃO",
                body = report.riskAlert
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "AÇÕES TÁTICAS DA SEMANA",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright
                )
                report.tacticalTips.forEachIndexed { idx, tip ->
                    Text(
                        text = "${idx + 1}. $tip",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        }

        Button(
            onClick = onAskFollowUp,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianSurfaceVariant,
                contentColor = CyanTertiary
            ),
            border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Conversar sobre este plano no Agente IA")
        }
    }
}

@Composable
private fun ReportInsightTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    label: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = tint)
                Text(text = body, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
    }
}
