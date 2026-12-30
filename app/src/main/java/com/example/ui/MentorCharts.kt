package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun scenarioColor(tone: ScenarioTone): Color = when (tone) {
    ScenarioTone.EMERALD -> EmeraldBright
    ScenarioTone.GOLD -> GoldBright
    ScenarioTone.CYAN -> CyanTertiary
    ScenarioTone.CORAL -> CoralError
    ScenarioTone.VIOLET -> CategoryAcoes
    ScenarioTone.MUTED -> TextMuted
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiScenarioTrajectoryChart(
    suite: SimulationSuite,
    selectedScenarioId: String,
    onSelectScenario: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val plottedScenarios = listOfNotNull(
        suite.allScenarios.firstOrNull { it.id == "turbo" },
        suite.allScenarios.firstOrNull { it.id == "custom" },
        suite.allScenarios.firstOrNull { it.id == "snowball" },
        suite.allScenarios.firstOrNull { it.id == "current_pace" },
        suite.allScenarios.firstOrNull { it.id == "zero_yield" }
    )

    val maxMonths = (plottedScenarios.maxOfOrNull { it.points.lastOrNull()?.monthIndex ?: 12 } ?: 24)
        .coerceIn(12, 48)
    val maxBalance = maxOf(
        suite.totalTargetCents * 1.15f,
        plottedScenarios.maxOfOrNull { sc ->
            sc.points.filter { it.monthIndex <= maxMonths }.maxOfOrNull { it.balanceCents } ?: 0L
        }?.toFloat() ?: 0f,
        100_000f
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Filled.ShowChart,
                    contentDescription = null,
                    tint = EmeraldBright,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Corrida de Cenários Futuros",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Toque em uma curva para destacar sua trajetória até a meta",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(top = 6.dp, bottom = 2.dp)
            ) {
                val leftPad = 6.dp.toPx()
                val rightPad = 10.dp.toPx()
                val topPad = 12.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val w = size.width - leftPad - rightPad
                val h = size.height - topPad - bottomPad

                fun xFor(month: Int): Float =
                    leftPad + (month.toFloat() / maxMonths.toFloat()).coerceIn(0f, 1f) * w

                fun yFor(cents: Long): Float =
                    topPad + h * (1f - (cents.toFloat() / maxBalance).coerceIn(0f, 1f))

                // Subtle horizontal grid
                val gridSteps = listOf(0.25f, 0.5f, 0.75f)
                gridSteps.forEach { frac ->
                    val gy = topPad + h * (1f - frac)
                    drawLine(
                        color = ObsidianOutlineSubtle,
                        start = Offset(leftPad, gy),
                        end = Offset(leftPad + w, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Dashed goal reference lines
                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                val p1Y = yFor(suite.phaseOneTargetCents)
                drawLine(
                    color = EmeraldPrimary.copy(alpha = 0.45f),
                    start = Offset(leftPad, p1Y),
                    end = Offset(leftPad + w, p1Y),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = dash
                )
                val goalY = yFor(suite.totalTargetCents)
                drawLine(
                    color = GoldBright.copy(alpha = 0.7f),
                    start = Offset(leftPad, goalY),
                    end = Offset(leftPad + w, goalY),
                    strokeWidth = 1.8.dp.toPx(),
                    pathEffect = dash
                )

                // Draw curves (non-selected first, selected on top)
                val ordered = plottedScenarios.sortedBy { it.id == selectedScenarioId }
                ordered.forEach { scenario ->
                    val isSelected = scenario.id == selectedScenarioId
                    val baseColor = scenarioColor(scenario.tone)
                    val color = if (isSelected) baseColor else baseColor.copy(alpha = 0.32f)
                    val strokeW = if (isSelected) 3.2.dp.toPx() else 1.8.dp.toPx()
                    val visiblePts = scenario.points.filter { it.monthIndex <= maxMonths }
                    if (visiblePts.size >= 2) {
                        val path = Path().apply {
                            moveTo(xFor(visiblePts.first().monthIndex), yFor(visiblePts.first().balanceCents))
                            for (i in 1 until visiblePts.size) {
                                lineTo(xFor(visiblePts[i].monthIndex), yFor(visiblePts[i].balanceCents))
                            }
                        }

                        if (isSelected) {
                            val fill = Path().apply {
                                addPath(path)
                                lineTo(xFor(visiblePts.last().monthIndex), topPad + h)
                                lineTo(xFor(visiblePts.first().monthIndex), topPad + h)
                                close()
                            }
                            drawPath(
                                path = fill,
                                brush = Brush.verticalGradient(
                                    colors = listOf(baseColor.copy(alpha = 0.22f), Color.Transparent),
                                    startY = topPad,
                                    endY = topPad + h
                                )
                            )
                        }

                        val effect = if (scenario.id == "zero_yield") {
                            PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                        } else null

                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round, pathEffect = effect)
                        )

                        // Mark exact goal crossing dot
                        val hitMonth = scenario.monthsToGoal
                        if (hitMonth != null && hitMonth in 1..maxMonths) {
                            val cx = xFor(hitMonth)
                            val cy = goalY
                            drawCircle(
                                color = ObsidianSurface,
                                radius = if (isSelected) 6.5.dp.toPx() else 4.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                color = color,
                                radius = if (isSelected) 4.2.dp.toPx() else 2.5.dp.toPx(),
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }
            }

            // Axis labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Hoje", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    MentorSimulationEngine.formatFutureDate(maxMonths / 2),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    MentorSimulationEngine.formatFutureDate(maxMonths),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Interactive legend chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                plottedScenarios.forEach { sc ->
                    val isSelected = sc.id == selectedScenarioId
                    val color = scenarioColor(sc.tone)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) color.copy(alpha = 0.16f) else ObsidianSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) color.copy(alpha = 0.7f) else ObsidianOutline
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onSelectScenario(sc.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = "${sc.title} • ${sc.completionDateLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TextPrimary else TextSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PrincipalVsInterestCard(
    scenario: FutureScenario,
    monthsSaved: Int,
    daysSaved: Int,
    modifier: Modifier = Modifier
) {
    val total = (scenario.totalDepositedAtGoalCents + scenario.interestEarnedAtGoalCents).coerceAtLeast(1L)
    val interestFraction = (scenario.interestEarnedAtGoalCents.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val principalFraction = (1f - interestFraction).coerceIn(0f, 1f)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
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
                    imageVector = Icons.Filled.Savings,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "O Poder dos Juros Compostos",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Composição estimada ao bater a meta (${scenario.title})",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Stacked horizontal bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ObsidianSurfaceHigh)
            ) {
                if (principalFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(principalFraction.coerceAtLeast(0.01f))
                            .height(14.dp)
                            .background(EmeraldPrimary)
                    )
                }
                if (interestFraction > 0.005f) {
                    Box(
                        modifier = Modifier
                            .weight(interestFraction.coerceAtLeast(0.01f))
                            .height(14.dp)
                            .background(GoldBright)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Saiu do seu bolso (${(principalFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBright
                    )
                    Text(
                        text = FormatUtils.formatBrl(scenario.totalDepositedAtGoalCents),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Juros gerados (${(interestFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright
                    )
                    Text(
                        text = "+ ${FormatUtils.formatBrl(scenario.interestEarnedAtGoalCents)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = GoldBright
                    )
                }
            }

            if (monthsSaved > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldSecondary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Investir em vez de deixar parado economiza ~$monthsSaved ${if (monthsSaved == 1) "mês" else "meses"} ($daysSaved dias antes da meta)!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PassiveIncomeAndRiskCard(
    suite: SimulationSuite,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Renda Passiva Estimada",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanTertiary
                )
                Text(
                    text = "${FormatUtils.formatBrl(suite.extraPassiveAtGoalMonthlyCents)}/mês",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Quando atingir ${FormatUtils.formatBrlCompact(suite.totalTargetCents)} (${MentorSimulationEngine.formatYield(suite.params.annualYieldPercent)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = ObsidianSurface,
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.35f)),
            modifier = Modifier.weight(1f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = CoralError,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Se pular 2 meses/ano",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralError
                    )
                }
                Text(
                    text = if (suite.skippedImpactMonths > 0) {
                        "+${suite.skippedImpactMonths} ${if (suite.skippedImpactMonths == 1) "mês" else "meses"}"
                    } else {
                        "Sem atraso"
                    },
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Nova data: ${suite.skippedPenaltyDateLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun ScenarioDateMatrixCard(
    suite: SimulationSuite,
    onApplyCell: (monthlyCents: Long, annualYieldPercent: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.GridView,
                    contentDescription = null,
                    tint = CategoryAcoes,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Matriz de Possibilidades",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Toque em qualquer célula para carregar esse cenário",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Investimento",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(0.9f)
                )
                suite.matrixYields.forEach { yieldPct ->
                    Text(
                        text = when (yieldPct) {
                            0.0 -> "0% a.a."
                            else -> "${yieldPct.toString().replace('.', ',')}%"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (yieldPct == 0.0) TextMuted else CyanTertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            suite.matrixCells.forEachIndexed { rowIdx, rowCells ->
                val monthlyAmt = suite.matrixAmountsCents[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = FormatUtils.formatBrlWhole(monthlyAmt),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(0.9f)
                    )
                    rowCells.forEach { cell ->
                        val isActive = cell.monthlyCents == suite.params.monthlyContributionCents &&
                            kotlin.math.abs(cell.annualYieldPercent - suite.params.annualYieldPercent) < 0.3
                        val isFast = (cell.monthsToGoal ?: 999) <= 12
                        val cellAccent = when {
                            isActive -> EmeraldBright
                            isFast -> GoldBright
                            (cell.monthsToGoal ?: 999) <= 24 -> CyanTertiary
                            else -> TextSecondary
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isActive) {
                                EmeraldPrimary.copy(alpha = 0.24f)
                            } else if (isFast) {
                                GoldSecondary.copy(alpha = 0.12f)
                            } else {
                                ObsidianSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isActive) EmeraldBright else ObsidianOutlineSubtle
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onApplyCell(cell.monthlyCents, cell.annualYieldPercent) }
                                .testTag("matrix_cell_${monthlyAmt / 100}_${cell.annualYieldPercent.toInt()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cell.dateLabel,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = cellAccent,
                                    maxLines = 1
                                )
                                if (cell.monthsToGoal != null && cell.monthsToGoal > 0) {
                                    Text(
                                        text = "${cell.monthsToGoal}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = TextMuted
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

@Composable
fun FutureMilestonesTimelineCard(
    milestones: List<MilestoneProjection>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Linha do Tempo de Conquistas",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Datas estimadas para cada marco do seu patrimônio",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            milestones.forEachIndexed { idx, milestone ->
                val accent = when {
                    milestone.reachedNow -> EmeraldBright
                    milestone.highlight -> GoldBright
                    else -> CyanTertiary
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.2.dp, accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (milestone.reachedNow) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (idx < milestones.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(18.dp)
                                    .background(ObsidianOutline)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = milestone.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (milestone.highlight) FontWeight.Bold else FontWeight.Medium,
                            color = TextPrimary
                        )
                        Text(
                            text = FormatUtils.formatBrlWhole(milestone.targetCents),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = if (milestone.monthsAway != null && milestone.monthsAway > 0) {
                                "${milestone.dateLabel} (${milestone.monthsAway}m)"
                            } else {
                                milestone.dateLabel
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
