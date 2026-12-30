package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.GoldBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChartsScreen(
    metrics: DashboardMetrics,
    modifier: Modifier = Modifier
) {
    val remainingTotalCents = (metrics.profile.totalTargetCents - metrics.totalInvestedCents).coerceAtLeast(0L)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Projection Banner
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Insights,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Projeção Rumo a ${metrics.profile.targetYear}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    val hideBalances = metrics.profile.hideBalances
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Média mensal real",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.averageMonthlyCents),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = EmeraldBright
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Falta para ${FormatUtils.formatBrlCompact(metrics.profile.totalTargetCents)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(remainingTotalCents),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = GoldBright
                            )
                        }
                    }

                    val etaText = when (val months = metrics.estimatedMonthsRemaining) {
                        null -> "Registre investimentos para calcular a estimativa de conclusão."
                        0 -> "Parabéns! Você já atingiu 100% da meta combinada!"
                        else -> "Mantendo esse ritmo, você alcança ${FormatUtils.formatBrlWhole(metrics.profile.totalTargetCents)} em aproximadamente $months ${if (months == 1) "mês" else "meses"}."
                    }
                    Text(
                        text = etaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            CumulativeGrowthLineChart(
                points = metrics.monthlyBars,
                phaseOneTargetCents = metrics.profile.phaseOneTargetCents,
                totalTargetCents = metrics.profile.totalTargetCents
            )
        }

        item {
            MonthlyContributionBarChart(
                points = metrics.monthlyBars,
                monthlyGoalCents = metrics.profile.monthlyGoalCents,
                hideBalances = metrics.profile.hideBalances
            )
        }

        item {
            CategoryAllocationDonutChart(
                slices = metrics.categorySlices,
                totalInvestedCents = metrics.totalInvestedCents
            )
        }

        item {
            Spacer(modifier = Modifier.height(76.dp))
        }
    }
}
