package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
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
    val animOverall by animateFloatAsState(
        targetValue = metrics.overallProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "overall_progress"
    )
    val phases = metrics.profile.safeGoalPhases()
    val hideBalances = metrics.profile.hideBalances
    val remainingCents = (metrics.profile.totalTargetCents - metrics.totalInvestedCents).coerceAtLeast(0L)
    val phaseOneReached = metrics.phaseOneProgress >= 1f
    val badgeLabel = if (phaseOneReached) {
        if (phases.size > 2) "ETAPA 2+ · ${phases.size} FASES"
        else if (phases.size == 2) "ETAPA 2 · META ${metrics.profile.targetYear}"
        else "META ATINGIDA"
    } else {
        "ETAPA 1 · ${FormatUtils.formatBrlCompact(metrics.profile.phaseOneTargetCents)}"
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = ObsidianSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle institutional champagne hairline bar across top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(EmeraldPrimary, GoldSecondary, EmeraldPrimary.copy(alpha = 0.25f))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PATRIMÔNIO CONSOLIDADO",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (phaseOneReached) GoldSecondary.copy(alpha = 0.14f) else EmeraldPrimary.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (phaseOneReached) GoldSecondary.copy(alpha = 0.4f) else EmeraldPrimary.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = if (phaseOneReached) GoldBright else EmeraldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Primary consolidated balance block
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.totalInvestedCents),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 30.sp,
                        letterSpacing = (-0.8).sp,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Meta total: ${FormatUtils.formatBrlWhole(metrics.profile.totalTargetCents)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${(metrics.overallProgress * 100).toInt()}% executado",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (metrics.overallProgress >= 1f) GoldBright else EmeraldBright
                        )
                    }
                }

                // Crisp flat institutional progress bar with phase-1 marker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val p1Ratio = (metrics.profile.phaseOneTargetCents.toFloat() /
                        metrics.profile.totalTargetCents.coerceAtLeast(1L).toFloat()).coerceIn(0.05f, 0.95f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(ObsidianSurfaceHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = animOverall)
                                .height(8.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (metrics.overallProgress >= 1f) GoldSecondary else EmeraldPrimary)
                        )
                        if (phases.size > 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = p1Ratio)
                                    .height(8.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(8.dp)
                                        .background(GoldBright.copy(alpha = 0.85f))
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Etapa 1: ${FormatUtils.formatBrlCompact(metrics.profile.phaseOneTargetCents)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = if (phaseOneReached) EmeraldBright else TextMuted
                        )
                        Text(
                            text = if (hideBalances) "Saldo restante: R$ •••••"
                            else if (remainingCents == 0L) "Meta integral atingida"
                            else "Restante: ${FormatUtils.formatBrlWhole(remainingCents)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Hairline divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ObsidianOutlineSubtle)
                )

                // Individual phase allocation strip
                var cumulativeStart = 0L
                val phaseItems = phases.mapIndexed { index, phase ->
                    val target = phase.targetCents.coerceAtLeast(1L)
                    val investedInPhase = (metrics.totalInvestedCents - cumulativeStart)
                        .coerceIn(0L, target)
                    val remainingInPhase = (target - investedInPhase).coerceAtLeast(0L)
                    val progress = (investedInPhase.toFloat() / target.toFloat()).coerceIn(0f, 1f)
                    val completed = investedInPhase >= target
                    cumulativeStart += target
                    Triple(
                        phase,
                        Triple(investedInPhase, remainingInPhase, progress),
                        Triple(index, target, completed)
                    )
                }
                val completedPhasesCount = phaseItems.count { it.third.third }
                val firstIncompleteIndex = phaseItems.indexOfFirst { !it.third.third }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ETAPAS DO PATRIMÔNIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$completedPhasesCount/${phases.size} atingidas",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (completedPhasesCount == phases.size && phases.isNotEmpty()) {
                            GoldBright
                        } else {
                            TextSecondary
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    phaseItems.forEach { (phase, amounts, meta) ->
                        val (investedInPhase, remainingInPhase, progress) = amounts
                        val (index, target, completed) = meta
                        val isCurrent = index == firstIncompleteIndex
                        val accent = when {
                            completed -> EmeraldBright
                            index % 2 == 1 -> GoldBright
                            index == 0 -> EmeraldBright
                            else -> CyanTertiary
                        }
                        val statusText = when {
                            completed -> "Atingida"
                            hideBalances -> "Resta R$ •••••"
                            else -> "Resta ${FormatUtils.formatBrlWhole(remainingInPhase)}"
                        }
                        PhaseTrackCard(
                            badge = "E${index + 1}",
                            title = phase.title,
                            currentText = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(investedInPhase),
                            statusText = statusText,
                            targetText = FormatUtils.formatBrlCompact(target),
                            progress = progress,
                            completed = completed,
                            isCurrent = isCurrent,
                            accent = accent,
                            modifier = Modifier
                                .width(164.dp)
                                .testTag("phase_track_card_${index + 1}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseTrackCard(
    badge: String,
    title: String,
    currentText: String,
    statusText: String,
    targetText: String,
    progress: Float,
    completed: Boolean,
    isCurrent: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val surfaceColor = when {
        completed -> EmeraldContainer.copy(alpha = 0.28f)
        isCurrent -> accent.copy(alpha = 0.08f)
        else -> ObsidianSurfaceVariant
    }
    val borderColor = when {
        completed -> EmeraldPrimary.copy(alpha = 0.55f)
        isCurrent -> accent.copy(alpha = 0.78f)
        else -> ObsidianOutlineSubtle
    }
    val borderWidth = if (isCurrent) 1.5.dp else 1.dp

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = surfaceColor,
        border = androidx.compose.foundation.BorderStroke(borderWidth, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (isCurrent) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "Atual",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (completed) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Fase concluída",
                        tint = EmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) accent else TextSecondary
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = currentText,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    completed -> EmeraldBright
                    isCurrent -> accent
                    else -> TextMuted
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Meta: $targetText",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ObsidianSurfaceHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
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
                    text = "Marcos Patrimoniais",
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
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (unlocked) color.copy(alpha = 0.14f) else ObsidianSurfaceVariant
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (unlocked) color.copy(alpha = 0.7f) else ObsidianOutline,
                                    shape = RoundedCornerShape(8.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                                contentDescription = "$label ${if (unlocked) "atingido" else "pendente"}",
                                tint = color,
                                modifier = Modifier.size(17.dp)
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
                EmptyChartHint("Registre seu primeiro investimento para ver a curva de evolução.")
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
    hideBalances: Boolean = false,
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
                        text = "Investimentos por Mês",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Meta mensal: ${if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(monthlyGoalCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (points.isEmpty() || points.all { it.totalCents == 0L }) {
                EmptyChartHint("Seus investimentos mensais aparecerão em barras comparativas aqui.")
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
                                text = if (hideBalances) "•••" else FormatUtils.formatBrlCompact(pt.totalCents),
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
