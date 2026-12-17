package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AssetCategory
import com.example.data.Contribution
import com.example.data.FormatUtils
import com.example.data.GoalPhase
import com.example.data.SyncStatus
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

@Composable
fun OverviewScreen(
    metrics: DashboardMetrics,
    syncStatus: SyncStatus,
    onQuickAdd: (Long) -> Unit,
    onOpenAddSheet: () -> Unit,
    onEditContribution: (Contribution) -> Unit,
    onDeleteContribution: (Contribution) -> Unit,
    onOpenMentorTab: () -> Unit,
    onToggleProgressiveDeposit: (Int) -> Unit,
    onAddMonthlyDeposit: (String, Long) -> Unit,
    onRemoveMonthlyDeposit: (String) -> Unit,
    onToggleSkipMonth: (String) -> Unit,
    onResetMonthlyPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestedPhase = if (metrics.totalInvestedCents < metrics.profile.phaseOneTargetCents) {
        GoalPhase.BASE_5K
    } else {
        GoalPhase.META_2027
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            DualMilestoneArcHero(metrics = metrics)
        }

        // Monthly KPI & 2027 Pace row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val hideBalances = metrics.profile.hideBalances
                MetricStatCard(
                    icon = Icons.Filled.CalendarMonth,
                    iconTint = EmeraldBright,
                    label = "Aportado este mês",
                    value = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.currentMonthCents),
                    subtitle = "Meta: ${FormatUtils.formatBrlWhole(metrics.profile.monthlyGoalCents)}",
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    iconTint = GoldBright,
                    label = "Previsão ${metrics.profile.targetYear}",
                    value = when (val m = metrics.estimatedMonthsRemaining) {
                        null -> "Defina ritmo"
                        0 -> "Concluída!"
                        1 -> "1 mês"
                        else -> "$m meses"
                    },
                    subtitle = "${metrics.distinctActiveMonths} ${if (metrics.distinctActiveMonths == 1) "mês ativo" else "meses ativos"}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Visual milestones strip
        item {
            MilestoneBadgesStrip(
                totalInvestedCents = metrics.totalInvestedCents,
                totalTargetCents = metrics.profile.totalTargetCents
            )
        }

        // Deposit Calendar (1..141 & Flexible Monthly)
        item {
            DepositCalendarCard(
                metrics = metrics,
                onToggleProgressiveDeposit = onToggleProgressiveDeposit,
                onAddMonthlyDeposit = onAddMonthlyDeposit,
                onRemoveMonthlyDeposit = onRemoveMonthlyDeposit,
                onToggleSkipMonth = onToggleSkipMonth,
                onResetMonthlyPlan = onResetMonthlyPlan
            )
        }

        // Quick Add Aporte Row
        item {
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Aporte Rápido",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "${suggestedPhase.badgeText} • ${metrics.profile.safeDefaultCategory().shortName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAddSheet,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("open_custom_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Personalizar", color = EmeraldBright)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val presets = listOf(
                            5_000L to "+ R$ 50",
                            10_000L to "+ R$ 100",
                            25_000L to "+ R$ 250",
                            50_000L to "+ R$ 500"
                        )
                        presets.forEach { (cents, label) ->
                            Button(
                                onClick = { onQuickAdd(cents) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianSurfaceVariant,
                                    contentColor = EmeraldBright
                                ),
                                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("quick_add_${cents / 100}")
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mentor IA quick CTA card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = CyanTertiary.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onOpenMentorTab)
                    .testTag("overview_mentor_cta")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CyanTertiary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Receber dica personalizada para sua meta",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Analise seu ritmo rumo aos R$ 5 mil e 2027 com IA",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Recent Contributions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Histórico de Aportes",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${metrics.contributions.size} ${if (metrics.contributions.size == 1) "registro" else "registros"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        if (metrics.contributions.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = EmeraldBright,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Comece sua jornada hoje",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Use os botões de Aporte Rápido ou o botão + para registrar seu primeiro investimento — funciona mesmo offline!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = metrics.contributions,
                key = { it.id.ifBlank { "${it.investedDateMillis}_${it.amountCents}" } }
            ) { item ->
                ContributionRowCard(
                    contribution = item,
                    hideBalances = metrics.profile.hideBalances,
                    showPendingSync = !syncStatus.isOnline && syncStatus.hasPendingWrites,
                    onEdit = { onEditContribution(item) },
                    onDelete = { onDeleteContribution(item) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(76.dp))
        }
    }
}

@Composable
private fun MetricStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ContributionRowCard(
    contribution: Contribution,
    hideBalances: Boolean,
    showPendingSync: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = contribution.safeCategory()
    val phase = contribution.safePhase()
    val catColor = categoryColor(category)

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(catColor)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(contribution.amountCents),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EmeraldBright
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (phase == GoalPhase.META_2027) {
                            GoldSecondary.copy(alpha = 0.16f)
                        } else {
                            EmeraldPrimary.copy(alpha = 0.16f)
                        }
                    ) {
                        Text(
                            text = if (phase == GoalPhase.META_2027) "2027" else "5K",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (phase == GoalPhase.META_2027) GoldBright else EmeraldBright,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (showPendingSync) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = "Aguardando sincronização",
                            tint = GoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = "${category.displayName} • ${FormatUtils.formatDateShort(contribution.investedDateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contribution.note.isNotBlank()) {
                    Text(
                        text = contribution.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Editar aporte",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Excluir aporte",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun SyncStatusPill(
    syncStatus: SyncStatus,
    isLocalTestMode: Boolean = false
) {
    val (icon, text, color) = when {
        isLocalTestMode -> Triple(
            Icons.Filled.CloudOff,
            "Modo Teste",
            CyanTertiary
        )
        !syncStatus.isOnline -> Triple(
            Icons.Filled.CloudOff,
            "Offline",
            GoldBright
        )
        syncStatus.hasPendingWrites -> Triple(
            Icons.Filled.Schedule,
            "Sincronizando",
            CyanTertiary
        )
        else -> Triple(
            Icons.Filled.CloudDone,
            "Nuvem OK",
            EmeraldBright
        )
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}
