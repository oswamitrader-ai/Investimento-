package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssetCategory
import com.example.data.FormatUtils
import com.example.ui.theme.CategoryAcoes
import com.example.ui.theme.CategoryCaixinha
import com.example.ui.theme.CategoryCdb
import com.example.ui.theme.CategoryCripto
import com.example.ui.theme.CategoryFiis
import com.example.ui.theme.CategoryLciLca
import com.example.ui.theme.CategoryOutros
import com.example.ui.theme.CategoryTesouro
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

fun categoryColor(category: AssetCategory): Color = when (category) {
    AssetCategory.TESOURO_SELIC -> CategoryTesouro
    AssetCategory.CDB_RENDA_FIXA -> CategoryCdb
    AssetCategory.LCI_LCA -> CategoryLciLca
    AssetCategory.FIIS -> CategoryFiis
    AssetCategory.ACOES -> CategoryAcoes
    AssetCategory.CRIPTO -> CategoryCripto
    AssetCategory.CAIXINHA -> CategoryCaixinha
    AssetCategory.OUTROS -> CategoryOutros
}

@Composable
fun DualMilestoneArcHero(
    metrics: DashboardMetrics,
    modifier: Modifier = Modifier
) {
    val animP1 by animateFloatAsState(
        targetValue = metrics.phaseOneProgress,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "p1_arc"
    )
    val animP2 by animateFloatAsState(
        targetValue = metrics.phaseTwoProgress,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "p2_arc"
    )

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            EmeraldPrimary.copy(alpha = 0.14f),
                            ObsidianSurface
                        ),
                        radius = 700f
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PATRIMÔNIO ACUMULADO",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    val phases = metrics.profile.safeGoalPhases()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (metrics.phaseOneProgress >= 1f) {
                            GoldSecondary.copy(alpha = 0.18f)
                        } else {
                            EmeraldPrimary.copy(alpha = 0.18f)
                        }
                    ) {
                        val badgeLabel = if (metrics.phaseOneProgress >= 1f) {
                            if (phases.size > 2) "FASE 2+ • ${phases.size} ETAPAS"
                            else if (phases.size == 2) "FASE 2 • META ${metrics.profile.targetYear}"
                            else "META CONCLUÍDA"
                        } else {
                            "FASE 1 • ${FormatUtils.formatBrlCompact(metrics.profile.phaseOneTargetCents)}"
                        }
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (metrics.phaseOneProgress >= 1f) GoldBright else EmeraldBright,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(216.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val outerStroke = 16.dp.toPx()
                        val innerStroke = 12.dp.toPx()
                        val outerPad = outerStroke / 2f + 4.dp.toPx()
                        val innerPad = outerPad + outerStroke + 10.dp.toPx()

                        // Outer track: Phase 1 (Primeiros R$ 5 mil)
                        drawArc(
                            color = ObsidianSurfaceHigh,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(outerPad, outerPad),
                            size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )

                        if (animP1 > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(EmeraldPrimary, EmeraldBright, EmeraldPrimary)
                                ),
                                startAngle = 140f,
                                sweepAngle = 260f * animP1,
                                useCenter = false,
                                topLeft = Offset(outerPad, outerPad),
                                size = Size(size.width - outerPad * 2, size.height - outerPad * 2),
                                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                            )
                        }

                        // Inner track: Phase 2 (+R$ 5 mil em 2027)
                        drawArc(
                            color = ObsidianSurfaceHigh,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(innerPad, innerPad),
                            size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                        )

                        if (animP2 > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(GoldSecondary, GoldBright, GoldSecondary)
                                ),
                                startAngle = 140f,
                                sweepAngle = 260f * animP2,
                                useCenter = false,
                                topLeft = Offset(innerPad, innerPad),
                                size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                            )
                        }
                    }

                    val hideBalances = metrics.profile.hideBalances
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.totalInvestedCents),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "de ${FormatUtils.formatBrlWhole(metrics.profile.totalTargetCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${(metrics.overallProgress * 100).toInt()}% concluído",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBright
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Phase 1 and Phase 2 mini progress bars
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hideBalances = metrics.profile.hideBalances
                    val phases = metrics.profile.safeGoalPhases()
                    val firstPhaseTarget = phases.first().targetCents
                    val restTarget = phases.drop(1).sumOf { it.targetCents }
                    PhaseMiniCard(
                        title = "1º Marco • ${FormatUtils.formatBrlCompact(firstPhaseTarget)}",
                        currentText = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.phaseOneInvestedCents),
                        progress = animP1,
                        accent = EmeraldBright,
                        modifier = Modifier.weight(1f)
                    )
                    if (restTarget > 0L) {
                        val restTitle = if (phases.size > 2) {
                            "2º+ (${phases.size - 1}) • ${FormatUtils.formatBrlCompact(restTarget)}"
                        } else {
                            "2º Marco • ${FormatUtils.formatBrlCompact(restTarget)}"
                        }
                        PhaseMiniCard(
                            title = restTitle,
                            currentText = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.phaseTwoInvestedCents),
                            progress = animP2,
                            accent = GoldBright,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseMiniCard(
    title: String,
    currentText: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = currentText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TextPrimary,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(ObsidianSurfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent)
                )
            }
        }
    }
}

@Composable
fun MilestoneBadgesStrip(
    totalInvestedCents: Long,
    totalTargetCents: Long,
    modifier: Modifier = Modifier
) {
    val milestones = listOf(
        100_000L to "R$ 1K",
        250_000L to "R$ 2,5K",
        500_000L to "R$ 5K",
        750_000L to "R$ 7,5K",
        totalTargetCents.coerceAtLeast(1_000_000L) to FormatUtils.formatBrlCompact(totalTargetCents.coerceAtLeast(1_000_000L))
    )

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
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
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Marcos Visuais da Jornada",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                milestones.forEach { (threshold, label) ->
                    val unlocked = totalInvestedCents >= threshold
                    val isGold = threshold > 500_000L
                    val color = when {
                        unlocked && isGold -> GoldBright
                        unlocked -> EmeraldBright
                        else -> TextMuted
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) color.copy(alpha = 0.18f) else ObsidianSurfaceVariant
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (unlocked) color else ObsidianOutline,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                                contentDescription = "$label ${if (unlocked) "conquistado" else "pendente"}",
                                tint = color,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                            color = if (unlocked) TextPrimary else TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CumulativeGrowthLineChart(
    points: List<MonthlyBarPoint>,
    phaseOneTargetCents: Long,
    totalTargetCents: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Evolução Acumulada",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Crescimento em direção às metas de 5K e 10K",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (points.isEmpty() || points.all { it.cumulativeCents == 0L }) {
                EmptyChartHint("Registre seu primeiro aporte para ver a curva de evolução.")
            } else {
                val maxChartCents = maxOf(
                    totalTargetCents,
                    points.maxOfOrNull { it.cumulativeCents } ?: 0L,
                    100_000L
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .padding(top = 8.dp, bottom = 4.dp)
                ) {
                    val leftPad = 8.dp.toPx()
                    val rightPad = 8.dp.toPx()
                    val topPad = 10.dp.toPx()
                    val bottomPad = 10.dp.toPx()
                    val chartW = size.width - leftPad - rightPad
                    val chartH = size.height - topPad - bottomPad

                    fun yFor(cents: Long): Float {
                        val ratio = (cents.toFloat() / maxChartCents.toFloat()).coerceIn(0f, 1f)
                        return topPad + chartH * (1f - ratio)
                    }

                    // Reference dashed lines for Phase 1 (5k) and Total Target (10k)
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                    val y5k = yFor(phaseOneTargetCents)
                    drawLine(
                        color = EmeraldPrimary.copy(alpha = 0.45f),
                        start = Offset(leftPad, y5k),
                        end = Offset(leftPad + chartW, y5k),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect
                    )
                    val y10k = yFor(totalTargetCents)
                    drawLine(
                        color = GoldSecondary.copy(alpha = 0.55f),
                        start = Offset(leftPad, y10k),
                        end = Offset(leftPad + chartW, y10k),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = dashEffect
                    )

                    val stepX = if (points.size > 1) chartW / (points.size - 1) else chartW
                    val offsets = points.mapIndexed { idx, pt ->
                        val x = if (points.size == 1) leftPad + chartW / 2f else leftPad + idx * stepX
                        Offset(x, yFor(pt.cumulativeCents))
                    }

                    if (offsets.size >= 2) {
                        val linePath = Path().apply {
                            moveTo(offsets.first().x, offsets.first().y)
                            for (i in 1 until offsets.size) {
                                val prev = offsets[i - 1]
                                val curr = offsets[i]
                                val midX = (prev.x + curr.x) / 2f
                                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                            }
                        }

                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(offsets.last().x, topPad + chartH)
                            lineTo(offsets.first().x, topPad + chartH)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.34f),
                                    Color.Transparent
                                ),
                                startY = topPad,
                                endY = topPad + chartH
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = EmeraldBright,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    offsets.forEach { pt ->
                        drawCircle(
                            color = ObsidianSurface,
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = EmeraldBright,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                    }
                }

                // Month labels row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val visibleLabels = if (points.size <= 6) points else listOf(
                        points.first(),
                        points[points.size / 2],
                        points.last()
                    )
                    visibleLabels.forEach { pt ->
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                // Legend
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(EmeraldBright, "Meta 1: ${FormatUtils.formatBrlCompact(phaseOneTargetCents)}")
                    LegendDot(GoldBright, "Meta Total: ${FormatUtils.formatBrlCompact(totalTargetCents)}")
                }
            }
        }
    }
}

@Composable
fun MonthlyContributionBarChart(
    points: List<MonthlyBarPoint>,
    monthlyGoalCents: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Aportes por Mês",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Meta mensal: ${FormatUtils.formatBrl(monthlyGoalCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (points.isEmpty() || points.all { it.totalCents == 0L }) {
                EmptyChartHint("Seus aportes mensais aparecerão em barras comparativas aqui.")
            } else {
                val maxBarCents = maxOf(
                    monthlyGoalCents,
                    points.maxOfOrNull { it.totalCents } ?: 0L,
                    10_000L
                )

                val displayPoints = points.takeLast(6)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(top = 8.dp)
                ) {
                    val slotW = size.width / displayPoints.size.coerceAtLeast(1)
                    val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())
                    val chartH = size.height - 8.dp.toPx()

                    // Monthly goal dashed reference line
                    val goalRatio = (monthlyGoalCents.toFloat() / maxBarCents.toFloat()).coerceIn(0f, 1f)
                    val goalY = 4.dp.toPx() + chartH * (1f - goalRatio)
                    drawLine(
                        color = GoldSecondary.copy(alpha = 0.7f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )

                    displayPoints.forEachIndexed { index, pt ->
                        val ratio = (pt.totalCents.toFloat() / maxBarCents.toFloat()).coerceIn(0f, 1f)
                        val barH = (chartH * ratio).coerceAtLeast(if (pt.totalCents > 0L) 6.dp.toPx() else 2.dp.toPx())
                        val left = index * slotW + (slotW - barW) / 2f
                        val top = 4.dp.toPx() + (chartH - barH)
                        val reachedGoal = pt.totalCents >= monthlyGoalCents

                        drawRoundRect(
                            color = when {
                                pt.totalCents == 0L -> ObsidianSurfaceHigh
                                reachedGoal -> EmeraldBright
                                else -> EmeraldPrimary.copy(alpha = 0.65f)
                            },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    displayPoints.forEach { pt ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = pt.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = FormatUtils.formatBrlCompact(pt.totalCents),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = if (pt.totalCents >= monthlyGoalCents) EmeraldBright else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryAllocationDonutChart(
    slices: List<CategorySlice>,
    totalInvestedCents: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Distribuição da Carteira",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            if (slices.isEmpty() || totalInvestedCents <= 0L) {
                EmptyChartHint("Diversifique entre Tesouro Selic, CDBs, FIIs ou Ações para ver sua alocação.")
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(124.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 20.dp.toPx()
                            val pad = strokeW / 2f
                            var startAngle = -90f
                            slices.forEach { slice ->
                                val sweep = (slice.fraction * 360f).coerceAtLeast(3f)
                                drawArc(
                                    color = categoryColor(slice.category),
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - pad * 2, size.height - pad * 2),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${slices.size}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = if (slices.size == 1) "classe" else "classes",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        slices.forEach { slice ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(categoryColor(slice.category))
                                    )
                                    Text(
                                        text = slice.category.shortName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${(slice.fraction * 100).toInt()}%",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, text: String) {
    Row(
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
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun EmptyChartHint(message: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}
