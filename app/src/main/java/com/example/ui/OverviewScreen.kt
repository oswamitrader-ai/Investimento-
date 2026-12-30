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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    onOpenTransactionsTab: () -> Unit = {},
    onToggleProgressiveDeposit: (Int) -> Unit,
    onAddMonthlyDeposit: (String, Long) -> Unit,
    onRemoveMonthlyDeposit: (String) -> Unit,
    onToggleSkipMonth: (String) -> Unit,
    onResetMonthlyPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val suggestedPhase = if (metrics.totalInvestedCents < metrics.profile.phaseOneTargetCents) {
        GoalPhase.BASE_5K
    } else {
        GoalPhase.META_2027
    }
    var historyQuery by rememberSaveable { mutableStateOf("") }
    var historyFilter by rememberSaveable { mutableStateOf("ALL") } // ALL | MP | <AssetCategory.name>

    val presentCategories = remember(metrics.contributions) {
        metrics.contributions.map { it.safeCategory() }.distinct()
    }
    val mpCount = remember(metrics.contributions) {
        metrics.contributions.count { it.note.contains("Pago via MP", ignoreCase = true) }
    }
    val filteredContributions = remember(metrics.contributions, historyQuery, historyFilter) {
        val q = historyQuery.trim().lowercase()
        metrics.contributions.filter { item ->
            val matchesFilter = when (historyFilter) {
                "ALL" -> true
                "MP" -> item.note.contains("Pago via MP", ignoreCase = true)
                else -> item.safeCategory().name == historyFilter
            }
            if (!matchesFilter) return@filter false
            if (q.isEmpty()) return@filter true
            val formattedVal = FormatUtils.formatBrl(item.amountCents).lowercase()
            val plainVal = (item.amountCents / 100L).toString()
            item.note.lowercase().contains(q) ||
                item.safeCategory().displayName.lowercase().contains(q) ||
                formattedVal.contains(q) ||
                plainVal.contains(q) ||
                FormatUtils.formatDateShort(item.investedDateMillis).lowercase().contains(q)
        }
    }
    val filteredTotalCents = remember(filteredContributions) {
        filteredContributions.sumOf { it.amountCents }
    }
    val hasActiveHistoryFilter = historyQuery.isNotBlank() || historyFilter != "ALL"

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
                    label = "Investido este mês",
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
                onToggleProgressiveDeposit = { number ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleProgressiveDeposit(number)
                },
                onAddMonthlyDeposit = { monthKey, amountCents ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAddMonthlyDeposit(monthKey, amountCents)
                },
                onRemoveMonthlyDeposit = onRemoveMonthlyDeposit,
                onToggleSkipMonth = onToggleSkipMonth,
                onResetMonthlyPlan = onResetMonthlyPlan
            )
        }

        // Quick Add Investimento Row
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
                                text = "Investimento Rápido",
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
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onQuickAdd(cents)
                                },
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Histórico de Investimentos",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${metrics.contributions.size} ${if (metrics.contributions.size == 1) "registro" else "registros"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    TextButton(
                        onClick = onOpenTransactionsTab,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("overview_open_transactions_button")
                    ) {
                        Text("Ver todas", color = EmeraldBright, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (metrics.contributions.isNotEmpty()) {
                    OutlinedTextField(
                        value = historyQuery,
                        onValueChange = { historyQuery = it.take(40) },
                        placeholder = { Text("Buscar por valor, ativo ou nota...", color = TextMuted) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar investimento",
                                tint = TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (historyQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { historyQuery = "" },
                                    modifier = Modifier.testTag("history_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Limpar busca do histórico",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = EmeraldBright
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = historyFilter == "ALL",
                            onClick = { historyFilter = "ALL" },
                            label = { Text("Todos (${metrics.contributions.size})", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                selectedLabelColor = EmeraldBright,
                                containerColor = ObsidianSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = historyFilter == "ALL",
                                borderColor = ObsidianOutline,
                                selectedBorderColor = EmeraldPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("history_filter_all")
                        )
                        if (mpCount > 0) {
                            FilterChip(
                                selected = historyFilter == "MP",
                                onClick = { historyFilter = "MP" },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text("Pago via MP ($mpCount)", maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = EmeraldBright,
                                    selectedLeadingIconColor = EmeraldBright,
                                    containerColor = ObsidianSurface,
                                    labelColor = TextSecondary,
                                    iconColor = EmeraldBright
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = historyFilter == "MP",
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = EmeraldPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_filter_mp")
                            )
                        }
                        presentCategories.forEach { cat ->
                            val selected = historyFilter == cat.name
                            FilterChip(
                                selected = selected,
                                onClick = { historyFilter = cat.name },
                                label = { Text(cat.shortName, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = categoryColor(cat).copy(alpha = 0.22f),
                                    selectedLabelColor = categoryColor(cat),
                                    containerColor = ObsidianSurface,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = categoryColor(cat)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_filter_${cat.name.lowercase()}")
                            )
                        }
                    }

                    if (hasActiveHistoryFilter) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filteredContributions.size} ${if (filteredContributions.size == 1) "item" else "itens"} • Total ${if (metrics.profile.hideBalances) "R$ •••••" else FormatUtils.formatBrl(filteredTotalCents)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = EmeraldBright
                            )
                            TextButton(
                                onClick = {
                                    historyQuery = ""
                                    historyFilter = "ALL"
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("history_reset_filters_button")
                            ) {
                                Text("Limpar filtros", color = EmeraldBright)
                            }
                        }
                    }
                }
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
                            text = "Use os botões de Investimento Rápido ou o botão + para registrar seu primeiro investimento — funciona mesmo offline!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else if (filteredContributions.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Nenhum investimento encontrado",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tente outro termo de busca ou limpe os filtros ativos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(
                items = filteredContributions,
                key = { it.id.ifBlank { "${it.investedDateMillis}_${it.amountCents}" } }
            ) { item ->
                ContributionRowCard(
                    contribution = item,
                    hideBalances = metrics.profile.hideBalances,
                    showPendingSync = !syncStatus.isOnline && syncStatus.hasPendingWrites,
                    onEdit = { onEditContribution(item) },
                    onDelete = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDeleteContribution(item)
                    }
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
                            text = if (phase == GoalPhase.META_2027) "F2+" else "F1",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (phase == GoalPhase.META_2027) GoldBright else EmeraldBright,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (contribution.note.contains("Pago via MP", ignoreCase = true)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = EmeraldPrimary.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Pago via Mercado Pago",
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Pago via MP",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = EmeraldBright
                                )
                            }
                        }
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
                    contentDescription = "Editar investimento",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Excluir investimento",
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
