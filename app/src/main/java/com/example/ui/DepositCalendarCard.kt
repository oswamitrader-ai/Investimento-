package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.data.currentMonthKey
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar

private enum class CalendarMode(val label: String) {
    PROGRESSIVE_141("1 a 141"),
    MONTHLY_FLEX("Mensal Flexível")
}

private enum class DepositStatusFilter(val label: String) {
    ALL("Todos"),
    PENDING("Pendentes"),
    DONE("Feitos")
}

private data class DepositBucket(
    val start: Int,
    val end: Int
)

private data class MonthlySlotState(
    val monthKey: String,
    val label: String,
    val investedCents: Long,
    val targetCents: Long,
    val remainingCents: Long,
    val isCurrent: Boolean,
    val isPast: Boolean,
    val isSkippedExplicit: Boolean,
    val isMissed: Boolean,
    val isInvested: Boolean,
    val isPartial: Boolean,
    val isCompleted: Boolean
)

private data class MonthlyFlexiblePlan(
    val slots: List<MonthlySlotState>,
    val baselineMonthlyCents: Long,
    val currentMonthQuotaCents: Long,
    val currentMonthInvestedCents: Long,
    val currentMonthRemainingCents: Long,
    val isCurrentMonthPartial: Boolean,
    val isCurrentMonthCompleted: Boolean,
    val dynamicSuggestedCents: Long,
    val remainingTargetCents: Long,
    val activeRemainingMonths: Int,
    val missedMonthsCount: Int,
    val investedMonthsCount: Int,
    val currentMonthKeyValue: String
)

private const val TARGET_DEPOSIT_MAX = 141
private const val MONTHS_IN_PLAN = 12

@Composable
fun DepositCalendarCard(
    metrics: DashboardMetrics,
    onToggleProgressiveDeposit: (Int) -> Unit,
    onAddMonthlyDeposit: (String, Long) -> Unit,
    onRemoveMonthlyDeposit: (String) -> Unit,
    onToggleSkipMonth: (String) -> Unit,
    onResetMonthlyPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMode by rememberSaveable { mutableStateOf(CalendarMode.PROGRESSIVE_141) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("deposit_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                Text(
                    text = "Calendário de Depósitos",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }

            // Mode selector chips: 52 Semanas vs Mensal Flexível
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalendarMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMode = mode },
                        leadingIcon = {
                            Icon(
                                imageVector = if (mode == CalendarMode.PROGRESSIVE_141) {
                                    Icons.Filled.DateRange
                                } else {
                                    Icons.Filled.TrendingUp
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = mode.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldBright,
                            selectedLeadingIconColor = EmeraldBright,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary,
                            iconColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = EmeraldPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("calendar_mode_${mode.name.lowercase()}")
                    )
                }
            }

            when (selectedMode) {
                CalendarMode.PROGRESSIVE_141 -> {
                    Progressive141CalendarContent(
                        metrics = metrics,
                        onToggleDeposit = onToggleProgressiveDeposit
                    )
                }
                CalendarMode.MONTHLY_FLEX -> {
                    MonthlyFlexibleCalendarContent(
                        metrics = metrics,
                        onAddMonthlyDeposit = onAddMonthlyDeposit,
                        onRemoveMonthlyDeposit = onRemoveMonthlyDeposit,
                        onToggleSkipMonth = onToggleSkipMonth,
                        onResetMonthlyPlan = onResetMonthlyPlan
                    )
                }
            }
        }
    }
}

@Composable
private fun Progressive141CalendarContent(
    metrics: DashboardMetrics,
    onToggleDeposit: (Int) -> Unit
) {
    val maxNumber = TARGET_DEPOSIT_MAX
    val completedSet = remember(metrics.profile.completedDeposits) {
        metrics.profile.completedDeposits
            .map { it.toInt() }
            .filter { it in 1..maxNumber }
            .toSet()
    }

    val totalTargetReais = remember {
        (maxNumber.toLong() * (maxNumber.toLong() + 1L)) / 2L
    }
    val completedSumReais = remember(completedSet) {
        completedSet.sumOf { it.toLong() }
    }
    val progressFraction = remember(completedSumReais, totalTargetReais) {
        (completedSumReais.toFloat() / totalTargetReais.toFloat()).coerceIn(0f, 1f)
    }

    val phase1Count = remember(completedSet) { completedSet.count { it <= 100 } }
    val phase2Total = maxNumber - 100
    val phase2Count = remember(completedSet) { completedSet.count { it > 100 } }

    val nextSuggested = remember(completedSet) {
        (1..maxNumber).firstOrNull { it !in completedSet }
    }

    val buckets = remember {
        val list = mutableListOf<DepositBucket>()
        var s = 1
        while (s <= maxNumber) {
            val e = (s + 29).coerceAtMost(maxNumber)
            list.add(DepositBucket(s, e))
            s = e + 1
        }
        list
    }

    var statusFilter by rememberSaveable { mutableStateOf(DepositStatusFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val nextBucketIndex = remember(nextSuggested, buckets) {
        if (nextSuggested != null) {
            buckets.indexOfFirst { nextSuggested in it.start..it.end }.coerceAtLeast(0)
        } else {
            0
        }
    }

    var selectedBucketIndex by rememberSaveable {
        mutableIntStateOf(nextBucketIndex)
    }
    val safeBucketIndex = selectedBucketIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    val activeBucket = buckets[safeBucketIndex]
    val isFilteringAcrossAll = searchQuery.isNotBlank() || statusFilter != DepositStatusFilter.ALL
    val filteredNumbers = remember(activeBucket, completedSet, statusFilter, searchQuery, isFilteringAcrossAll) {
        val base = if (isFilteringAcrossAll) (1..maxNumber).toList() else (activeBucket.start..activeBucket.end).toList()
        base.filter { num ->
            val matchesStatus = when (statusFilter) {
                DepositStatusFilter.ALL -> true
                DepositStatusFilter.PENDING -> num !in completedSet
                DepositStatusFilter.DONE -> num in completedSet
            }
            val matchesQuery = searchQuery.isBlank() || num.toString().contains(searchQuery)
            matchesStatus && matchesQuery
        }
    }

    Text(
        text = "Cada número de 1 a 141 é um depósito em reais (1 + 2 + 3... = R$ 10.011). Ao marcar um valor, ele soma automaticamente aos seus investimentos.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )

    // Progress summary box
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${completedSet.size} / $maxNumber depósitos",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = TextPrimary
                )
                Text(
                    text = "${FormatUtils.formatBrlWhole(completedSumReais * 100L)} / ${FormatUtils.formatBrlWhole(totalTargetReais * 100L)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    color = EmeraldBright
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = if (completedSumReais >= 5_000L) GoldBright else EmeraldPrimary,
                trackColor = ObsidianSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Fase 1 (1–100): $phase1Count/100",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBright
                )
                Text(
                    text = "Fase 2 (101–$maxNumber): $phase2Count/$phase2Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright
                )
            }
        }
    }

    if (nextSuggested != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val afterNext = (1..maxNumber).firstOrNull { it != nextSuggested && it !in completedSet }
                    onToggleDeposit(nextSuggested)
                    if (afterNext != null && !isFilteringAcrossAll) {
                        val targetBucket = buckets.indexOfFirst { afterNext in it.start..it.end }
                        if (targetBucket >= 0) selectedBucketIndex = targetBucket
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (nextSuggested <= 100) EmeraldPrimary else GoldSecondary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("deposit_next_suggested_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Marcar próximo depósito: R$ $nextSuggested",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isFilteringAcrossAll && nextBucketIndex != safeBucketIndex) {
                OutlinedButton(
                    onClick = { selectedBucketIndex = nextBucketIndex },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (nextSuggested <= 100) EmeraldPrimary else GoldSecondary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deposit_jump_next_button")
                ) {
                    Text(
                        text = "Ver",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (nextSuggested <= 100) EmeraldBright else GoldBright
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = EmeraldContainer,
            border = BorderStroke(1.dp, EmeraldPrimary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Parabéns! Todos os $maxNumber depósitos foram concluídos.",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldBright,
                modifier = Modifier.padding(14.dp)
            )
        }
    }

    // Status filter chips (Todos / Pendentes / Feitos)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DepositStatusFilter.entries.forEach { filter ->
            val selected = statusFilter == filter
            val count = when (filter) {
                DepositStatusFilter.ALL -> maxNumber
                DepositStatusFilter.PENDING -> maxNumber - completedSet.size
                DepositStatusFilter.DONE -> completedSet.size
            }
            FilterChip(
                selected = selected,
                onClick = { statusFilter = filter },
                label = {
                    Text(
                        text = "${filter.label} ($count)",
                        maxLines = 1
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = if (filter == DepositStatusFilter.PENDING) {
                        GoldSecondary.copy(alpha = 0.22f)
                    } else {
                        EmeraldPrimary.copy(alpha = 0.2f)
                    },
                    selectedLabelColor = if (filter == DepositStatusFilter.PENDING) GoldBright else EmeraldBright,
                    containerColor = ObsidianSurfaceVariant,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = ObsidianOutline,
                    selectedBorderColor = if (filter == DepositStatusFilter.PENDING) GoldSecondary else EmeraldPrimary
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("deposit_filter_${filter.name.lowercase()}")
            )
        }
    }

    // Numeric search input
    OutlinedTextField(
        value = searchQuery,
        onValueChange = { raw ->
            searchQuery = raw.filter { it.isDigit() }.take(3)
        },
        placeholder = { Text("Buscar valor (ex: 42)", color = TextMuted) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Buscar depósito",
                tint = TextSecondary
            )
        },
        trailingIcon = {
            if (searchQuery.isNotBlank()) {
                IconButton(
                    onClick = { searchQuery = "" },
                    modifier = Modifier.testTag("deposit_search_clear")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Limpar busca",
                        tint = TextSecondary
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmeraldPrimary,
            unfocusedBorderColor = ObsidianOutline,
            focusedContainerColor = ObsidianSurfaceVariant,
            unfocusedContainerColor = ObsidianSurfaceVariant,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = EmeraldBright
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_search_input")
    )

    // Range bucket selector (shown when browsing the full 1-141 sequence)
    if (!isFilteringAcrossAll) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            buckets.forEachIndexed { index, bucket ->
                val selected = index == safeBucketIndex
                val doneInBucket = (bucket.start..bucket.end).count { it in completedSet }
                val totalInBucket = bucket.end - bucket.start + 1
                FilterChip(
                    selected = selected,
                    onClick = { selectedBucketIndex = index },
                    label = {
                        Text(
                            text = "${bucket.start}–${bucket.end} ($doneInBucket/$totalInBucket)",
                            fontFamily = JetBrainsMonoFamily
                        )
                    },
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
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("deposit_bucket_${bucket.start}_${bucket.end}")
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (filteredNumbers.size == 1) {
                    "Mostrando 1 depósito"
                } else {
                    "Mostrando ${filteredNumbers.size} depósitos"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            TextButton(
                onClick = {
                    statusFilter = DepositStatusFilter.ALL
                    searchQuery = ""
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("deposit_reset_filters_button")
            ) {
                Text("Limpar filtros", color = EmeraldBright)
            }
        }
    }

    // 5-column grid of deposit numbers
    if (filteredNumbers.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianSurfaceVariant,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Nenhum depósito encontrado",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "Tente outro valor ou limpe os filtros ativos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    } else {
        val rows = remember(filteredNumbers) {
            filteredNumbers.chunked(5)
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEach { rowValues ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowValues.forEach { number ->
                        DepositNumberCell(
                            number = number,
                            isChecked = number in completedSet,
                            isPhaseOne = number <= 100,
                            isNextSuggested = number == nextSuggested,
                            onClick = { onToggleDeposit(number) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(5 - rowValues.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DepositNumberCell(
    number: Int,
    isChecked: Boolean,
    isPhaseOne: Boolean,
    isNextSuggested: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        isChecked && isPhaseOne -> EmeraldContainer
        isChecked -> GoldContainer
        isNextSuggested && isPhaseOne -> EmeraldPrimary.copy(alpha = 0.14f)
        isNextSuggested -> GoldSecondary.copy(alpha = 0.14f)
        else -> ObsidianSurfaceVariant
    }
    val borderColor = when {
        isChecked && isPhaseOne -> EmeraldPrimary
        isChecked -> GoldSecondary
        isNextSuggested && isPhaseOne -> EmeraldBright
        isNextSuggested -> GoldBright
        else -> ObsidianOutline
    }
    val textColor = when {
        isChecked && isPhaseOne -> EmeraldBright
        isChecked -> GoldBright
        isNextSuggested && isPhaseOne -> EmeraldBright
        isNextSuggested -> GoldBright
        else -> TextPrimary
    }
    val statusDescription = when {
        isChecked -> "Depósito de $number reais concluído, toque para desmarcar"
        isNextSuggested -> "Próximo depósito sugerido de $number reais, toque para marcar"
        else -> "Depósito de $number reais pendente, toque para marcar"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(if (isNextSuggested && !isChecked) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = statusDescription }
            .clickable(role = Role.Checkbox, onClick = onClick)
            .testTag("deposit_cell_$number")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .background(containerColor)
                .padding(horizontal = 4.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = textColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = "$number",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (isChecked || isNextSuggested) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp,
                        color = textColor,
                        maxLines = 1
                    )
                }
                Text(
                    text = if (isNextSuggested && !isChecked) "Próx." else "R$",
                    fontSize = 9.sp,
                    fontWeight = if (isNextSuggested && !isChecked) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isNextSuggested && !isChecked -> textColor
                        isChecked -> textColor.copy(alpha = 0.85f)
                        else -> TextMuted
                    },
                    lineHeight = 10.sp
                )
            }
        }
    }
}

@Composable
private fun MonthlyFlexibleCalendarContent(
    metrics: DashboardMetrics,
    onAddMonthlyDeposit: (monthKey: String, amountCents: Long) -> Unit,
    onRemoveMonthlyDeposit: (monthKey: String) -> Unit,
    onToggleSkipMonth: (monthKey: String) -> Unit,
    onResetMonthlyPlan: () -> Unit
) {
    val plan = remember(
        metrics.profile.totalTargetCents,
        metrics.totalInvestedCents,
        metrics.contributions,
        metrics.profile.monthlyPlanStartKey,
        metrics.profile.skippedMonths
    ) {
        computeMonthlyFlexiblePlan(metrics)
    }

    var selectedSlot by remember { mutableStateOf<MonthlySlotState?>(null) }

    Text(
        text = "Plano mensal flexível para atingir ${FormatUtils.formatBrlWhole(metrics.profile.totalTargetCents)}. Se algum mês ficar sem aporte, a sugestão dos próximos meses aumenta automaticamente.",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary
    )

    // Dynamic suggestion banner
    val isAdjustedUp = plan.remainingTargetCents > 0L && plan.dynamicSuggestedCents > plan.baselineMonthlyCents
    val isAhead = plan.remainingTargetCents > 0L && plan.dynamicSuggestedCents < plan.baselineMonthlyCents
    val bannerBg = when {
        plan.remainingTargetCents == 0L -> EmeraldContainer
        plan.isCurrentMonthPartial || isAdjustedUp -> GoldContainer.copy(alpha = 0.7f)
        isAhead -> CyanContainer.copy(alpha = 0.7f)
        else -> ObsidianSurfaceVariant
    }
    val bannerBorder = when {
        plan.remainingTargetCents == 0L -> EmeraldPrimary
        plan.isCurrentMonthPartial || isAdjustedUp -> GoldSecondary
        isAhead -> CyanTertiary
        else -> ObsidianOutline
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bannerBg,
        border = BorderStroke(1.dp, bannerBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_flexible_suggestion_banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            plan.remainingTargetCents == 0L -> "Meta alcançada!"
                            plan.isCurrentMonthPartial ->
                                "Falta para completar ${FormatUtils.formatMonthLabel(plan.currentMonthKeyValue)}"
                            plan.isCurrentMonthCompleted ->
                                "${FormatUtils.formatMonthLabel(plan.currentMonthKeyValue)} concluído! Próximos meses"
                            else -> "Sugestão flexível atual"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = when {
                            plan.remainingTargetCents == 0L -> FormatUtils.formatBrl(metrics.totalInvestedCents)
                            plan.isCurrentMonthPartial -> FormatUtils.formatBrl(plan.currentMonthRemainingCents)
                            else -> "${FormatUtils.formatBrl(plan.dynamicSuggestedCents)} / mês"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = when {
                            plan.remainingTargetCents == 0L -> EmeraldBright
                            plan.isCurrentMonthPartial || isAdjustedUp -> GoldBright
                            else -> EmeraldBright
                        },
                        modifier = Modifier.testTag("monthly_suggestion_amount_text")
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurface.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = if (plan.isCurrentMonthPartial) {
                            "Meta mês: ${FormatUtils.formatBrlWhole(plan.currentMonthQuotaCents)}"
                        } else {
                            "Base: ${FormatUtils.formatBrlWhole(plan.baselineMonthlyCents)}"
                        },
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (plan.isCurrentMonthPartial && plan.currentMonthQuotaCents > 0L) {
                val monthRatio = (plan.currentMonthInvestedCents.toFloat() / plan.currentMonthQuotaCents.toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { monthRatio },
                    color = GoldBright,
                    trackColor = ObsidianSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = "Você já investiu ${FormatUtils.formatBrl(plan.currentMonthInvestedCents)} de ${FormatUtils.formatBrl(plan.currentMonthQuotaCents)} neste mês. Complete para manter o ritmo de ${FormatUtils.formatBrl(plan.dynamicSuggestedCents)}/mês.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright
                )
            } else if (isAdjustedUp && plan.missedMonthsCount > 0) {
                val delta = plan.dynamicSuggestedCents - plan.baselineMonthlyCents
                Text(
                    text = "+${FormatUtils.formatBrl(delta)}/mês para compensar ${plan.missedMonthsCount} ${if (plan.missedMonthsCount == 1) "mês sem aporte" else "meses sem aporte"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright
                )
            } else if (isAhead) {
                Text(
                    text = "Ritmo adiantado! Sua sugestão mensal reduziu em relação à base.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanTertiary
                )
            } else if (plan.remainingTargetCents > 0L) {
                Text(
                    text = "Faltam ${FormatUtils.formatBrl(plan.remainingTargetCents)} distribuídos em ${plan.activeRemainingMonths} ${if (plan.activeRemainingMonths == 1) "mês ativo" else "meses ativos"}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }

    // Current month quick actions
    val currentSlot = plan.slots.firstOrNull { it.isCurrent }
    if (currentSlot != null && plan.isCurrentMonthPartial && plan.remainingTargetCents > 0L) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    onAddMonthlyDeposit(currentSlot.monthKey, plan.currentMonthRemainingCents)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldSecondary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("monthly_complete_current_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Completar (+ ${FormatUtils.formatBrlWhole(plan.currentMonthRemainingCents)})",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = { onRemoveMonthlyDeposit(currentSlot.monthKey) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CoralError.copy(alpha = 0.6f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("monthly_unmark_current_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.EventBusy,
                    contentDescription = null,
                    tint = CoralError,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Desmarcar",
                    color = CoralError,
                    maxLines = 1
                )
            }
        }
    } else if (currentSlot != null && currentSlot.isInvested) {
        OutlinedButton(
            onClick = { onRemoveMonthlyDeposit(currentSlot.monthKey) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("monthly_unmark_current_button")
        ) {
            Icon(
                imageVector = Icons.Filled.EventBusy,
                contentDescription = null,
                tint = CoralError,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Desmarcar ${currentSlot.label} (${FormatUtils.formatBrlWhole(currentSlot.investedCents)})",
                color = CoralError,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    } else if (plan.remainingTargetCents > 0L && currentSlot != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val amountToInvest = if (currentSlot.targetCents > 0L) {
                        currentSlot.targetCents
                    } else {
                        plan.dynamicSuggestedCents
                    }
                    onAddMonthlyDeposit(currentSlot.monthKey, amountToInvest)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("monthly_deposit_current_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Aportar ${FormatUtils.formatBrlWhole(plan.currentMonthQuotaCents.coerceAtLeast(plan.dynamicSuggestedCents))}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = { onToggleSkipMonth(currentSlot.monthKey) },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (currentSlot.isSkippedExplicit) EmeraldPrimary else GoldSecondary.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("monthly_skip_current_button")
            ) {
                Icon(
                    imageVector = if (currentSlot.isSkippedExplicit) Icons.Filled.Refresh else Icons.Filled.EventBusy,
                    contentDescription = null,
                    tint = if (currentSlot.isSkippedExplicit) EmeraldBright else GoldBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (currentSlot.isSkippedExplicit) "Reativar" else "Pular mês",
                    color = if (currentSlot.isSkippedExplicit) EmeraldBright else GoldBright,
                    maxLines = 1
                )
            }
        }
    } else if (plan.remainingTargetCents > 0L && plan.activeRemainingMonths == 0) {
        OutlinedButton(
            onClick = onResetMonthlyPlan,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("reset_monthly_plan_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                tint = CyanTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Iniciar novo ciclo de 12 meses a partir deste mês", color = CyanTertiary)
        }
    }

    // 3x4 grid of the 12 months
    val monthRows = remember(plan.slots) { plan.slots.chunked(3) }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        monthRows.forEach { rowSlots ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowSlots.forEach { slot ->
                    MonthlyCalendarCell(
                        slot = slot,
                        onClick = { selectedSlot = slot },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowSlots.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    Text(
        text = "Toque em qualquer mês para registrar aporte ou marcar como mês sem aporte.",
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted
    )

    val dialogSlot = selectedSlot
    if (dialogSlot != null) {
        val suggestedForDialog = when {
            dialogSlot.isPartial && dialogSlot.remainingCents > 0L -> dialogSlot.remainingCents
            dialogSlot.targetCents > 0L -> dialogSlot.targetCents
            else -> plan.dynamicSuggestedCents
        }.coerceAtLeast(100L)

        AlertDialog(
            onDismissRequest = { selectedSlot = null },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = "Mês ${dialogSlot.label}",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = when {
                            dialogSlot.isPartial ->
                                "Você já investiu ${FormatUtils.formatBrl(dialogSlot.investedCents)} neste mês. Faltam ${FormatUtils.formatBrl(dialogSlot.remainingCents)} para completar a meta mensal de ${FormatUtils.formatBrl(dialogSlot.targetCents)}."
                            dialogSlot.isInvested ->
                                "Você já investiu ${FormatUtils.formatBrl(dialogSlot.investedCents)} neste mês."
                            dialogSlot.isMissed ->
                                "Este mês está marcado sem aporte. O valor restante foi redistribuído para os meses seguintes."
                            else ->
                                "Sugestão ajustada para este mês: ${FormatUtils.formatBrl(suggestedForDialog)}."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (plan.remainingTargetCents > 0L) {
                        Button(
                            onClick = {
                                onAddMonthlyDeposit(dialogSlot.monthKey, suggestedForDialog)
                                selectedSlot = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (dialogSlot.isPartial) GoldSecondary else EmeraldPrimary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dialog_month_deposit_button")
                        ) {
                            Text(
                                text = when {
                                    dialogSlot.isPartial ->
                                        "Completar mês (+ ${FormatUtils.formatBrl(suggestedForDialog)})"
                                    dialogSlot.isInvested ->
                                        "Adicionar mais ${FormatUtils.formatBrl(suggestedForDialog)}"
                                    else ->
                                        "Registrar ${FormatUtils.formatBrl(suggestedForDialog)}"
                                }
                            )
                        }
                    }
                    if (dialogSlot.isInvested) {
                        OutlinedButton(
                            onClick = {
                                onRemoveMonthlyDeposit(dialogSlot.monthKey)
                                selectedSlot = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CoralError.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dialog_month_unmark_button")
                        ) {
                            Text(
                                text = "Desmarcar depósito (${FormatUtils.formatBrl(dialogSlot.investedCents)})",
                                color = CoralError
                            )
                        }
                    }
                    if (!dialogSlot.isInvested && !dialogSlot.isPast) {
                        OutlinedButton(
                            onClick = {
                                onToggleSkipMonth(dialogSlot.monthKey)
                                selectedSlot = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (dialogSlot.isSkippedExplicit) EmeraldPrimary else CoralError.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dialog_month_skip_button")
                        ) {
                            Text(
                                text = if (dialogSlot.isSkippedExplicit) {
                                    "Reativar mês no planejamento"
                                } else {
                                    "Marcar mês sem aporte"
                                },
                                color = if (dialogSlot.isSkippedExplicit) EmeraldBright else CoralError
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedSlot = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Fechar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MonthlyCalendarCell(
    slot: MonthlySlotState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        slot.isCompleted -> EmeraldContainer
        slot.isPartial -> GoldContainer.copy(alpha = 0.65f)
        slot.isMissed -> CoralContainer.copy(alpha = 0.45f)
        slot.isCurrent -> GoldContainer.copy(alpha = 0.4f)
        else -> ObsidianSurfaceVariant
    }
    val borderColor = when {
        slot.isCompleted -> EmeraldPrimary
        slot.isPartial -> GoldBright
        slot.isMissed -> CoralError.copy(alpha = 0.6f)
        slot.isCurrent -> GoldSecondary
        else -> ObsidianOutline
    }
    val primaryTextColor = when {
        slot.isCompleted -> EmeraldBright
        slot.isPartial -> GoldBright
        slot.isMissed -> CoralError
        slot.isCurrent -> GoldBright
        else -> TextPrimary
    }
    val valueLabel = when {
        slot.isInvested -> FormatUtils.formatBrlCompact(slot.investedCents)
        slot.isMissed -> "Sem aporte"
        slot.targetCents > 0L -> FormatUtils.formatBrlCompact(slot.targetCents)
        else -> "Meta OK"
    }
    val statusCaption = when {
        slot.isPartial -> "Falta ${FormatUtils.formatBrlCompact(slot.remainingCents)}"
        slot.isCompleted -> "Aportado"
        slot.isMissed -> "Recalculado"
        slot.isCurrent -> "Mês atual"
        else -> "Sugerido"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("month_cell_${slot.monthKey}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slot.label,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (slot.isCurrent) GoldBright else TextSecondary,
                    maxLines = 1
                )
                if (slot.isCompleted) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Aportado",
                        tint = EmeraldBright,
                        modifier = Modifier.size(12.dp)
                    )
                } else if (slot.isMissed) {
                    Icon(
                        imageVector = Icons.Filled.EventBusy,
                        contentDescription = "Sem aporte",
                        tint = CoralError,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Text(
                text = valueLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = if (slot.isMissed) 11.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = primaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = statusCaption,
                fontSize = 10.sp,
                color = if (slot.isPartial) GoldBright else TextMuted,
                maxLines = 1
            )
        }
    }
}

private fun computeMonthlyFlexiblePlan(metrics: DashboardMetrics): MonthlyFlexiblePlan {
    val totalTargetCents = metrics.profile.totalTargetCents.coerceAtLeast(100_00L)
    val nowKey = currentMonthKey()
    val contributionsByMonth = metrics.contributions
        .groupBy { it.monthKey }
        .mapValues { (_, list) -> list.sumOf { it.amountCents } }

    val configuredStart = metrics.profile.monthlyPlanStartKey
        .takeIf { Regex("^[0-9]{4}-[0-9]{2}$").matches(it) }
        ?: nowKey
    val earliestContrib = contributionsByMonth.keys.minOrNull()
    val earliestCandidate = if (earliestContrib != null && earliestContrib < configuredStart) {
        val monthsDiff = monthsBetween(earliestContrib, nowKey)
        if (monthsDiff in 0..11) earliestContrib else configuredStart
    } else {
        configuredStart
    }

    // Ensure the 12-month window includes nowKey if time moved past 12 months
    val startKey = if (monthsBetween(earliestCandidate, nowKey) >= MONTHS_IN_PLAN) {
        shiftMonthKey(nowKey, -(MONTHS_IN_PLAN - 1))
    } else {
        earliestCandidate
    }

    val planKeys = List(MONTHS_IN_PLAN) { offset -> shiftMonthKey(startKey, offset) }
    val skippedSet = metrics.profile.skippedMonths.toSet()

    val remainingTargetCents = (totalTargetCents - metrics.totalInvestedCents).coerceAtLeast(0L)
    val baselineMonthlyCents = totalTargetCents / MONTHS_IN_PLAN

    val currentActualCents = contributionsByMonth[nowKey] ?: 0L
    val isCurrentSkipped = (nowKey in skippedSet) && currentActualCents == 0L

    var futureActiveUninvestedCount = 0
    var missedCount = 0
    var investedCount = 0

    planKeys.forEach { key ->
        val actual = contributionsByMonth[key] ?: 0L
        val isPast = key < nowKey
        val isSkippedExplicit = (key in skippedSet) && actual == 0L
        val isMissed = (isPast && actual == 0L) || isSkippedExplicit
        val isInvested = actual > 0L

        if (isInvested) investedCount += 1
        if (isMissed) missedCount += 1
        if (key > nowKey && !isMissed && !isInvested) {
            futureActiveUninvestedCount += 1
        }
    }

    // Remaining balance BEFORE counting this month's partial contributions (includes past & any future already invested)
    val investedExcludingCurrentCents = (metrics.totalInvestedCents - currentActualCents).coerceAtLeast(0L)
    val remainingAtMonthStartCents = (totalTargetCents - investedExcludingCurrentCents).coerceAtLeast(0L)
    val slotsIncludingCurrent = (if (!isCurrentSkipped) 1 else 0) + futureActiveUninvestedCount

    val currentMonthQuotaCents = when {
        remainingTargetCents <= 0L -> 0L
        isCurrentSkipped -> 0L
        slotsIncludingCurrent > 0 -> (remainingAtMonthStartCents + slotsIncludingCurrent - 1) / slotsIncludingCurrent
        else -> remainingAtMonthStartCents
    }

    val currentMonthRemainingCents = if (currentMonthQuotaCents > currentActualCents) {
        (currentMonthQuotaCents - currentActualCents).coerceAtMost(remainingTargetCents)
    } else {
        0L
    }

    val isCurrentMonthPartial = !isCurrentSkipped &&
        currentActualCents > 0L &&
        currentMonthRemainingCents > 0L &&
        remainingTargetCents > 0L
    val isCurrentMonthCompleted = !isCurrentSkipped &&
        currentActualCents > 0L &&
        currentMonthRemainingCents == 0L

    val futureTargetPoolCents = if (isCurrentSkipped || isCurrentMonthCompleted) {
        remainingTargetCents
    } else {
        (remainingTargetCents - currentMonthRemainingCents).coerceAtLeast(0L)
    }

    val dynamicSuggestedCents = when {
        remainingTargetCents <= 0L -> 0L
        isCurrentMonthPartial || isCurrentMonthCompleted || isCurrentSkipped -> {
            if (futureActiveUninvestedCount > 0) {
                (futureTargetPoolCents + futureActiveUninvestedCount - 1) / futureActiveUninvestedCount
            } else {
                currentMonthRemainingCents.coerceAtLeast(remainingTargetCents)
            }
        }
        else -> currentMonthQuotaCents
    }

    val activeRemainingMonthsCount = when {
        remainingTargetCents <= 0L -> 0
        !isCurrentSkipped && !isCurrentMonthCompleted -> 1 + futureActiveUninvestedCount
        else -> futureActiveUninvestedCount
    }

    val slots = planKeys.map { key ->
        val actual = contributionsByMonth[key] ?: 0L
        val isPast = key < nowKey
        val isCurrent = key == nowKey
        val isSkippedExplicit = (key in skippedSet) && actual == 0L
        val isMissed = (isPast && actual == 0L) || isSkippedExplicit
        val isInvested = actual > 0L

        val slotTarget = when {
            remainingTargetCents <= 0L -> 0L
            isCurrent && !isSkippedExplicit -> currentMonthQuotaCents
            key > nowKey && !isMissed && !isInvested -> dynamicSuggestedCents
            else -> 0L
        }
        val slotRemaining = if (isCurrent && !isSkippedExplicit) {
            currentMonthRemainingCents
        } else {
            (slotTarget - actual).coerceAtLeast(0L)
        }
        val slotPartial = isCurrent && isCurrentMonthPartial
        val slotCompleted = isInvested && !slotPartial

        MonthlySlotState(
            monthKey = key,
            label = FormatUtils.formatMonthLabel(key),
            investedCents = actual,
            targetCents = slotTarget,
            remainingCents = slotRemaining,
            isCurrent = isCurrent,
            isPast = isPast,
            isSkippedExplicit = isSkippedExplicit,
            isMissed = isMissed,
            isInvested = isInvested,
            isPartial = slotPartial,
            isCompleted = slotCompleted
        )
    }

    return MonthlyFlexiblePlan(
        slots = slots,
        baselineMonthlyCents = baselineMonthlyCents,
        currentMonthQuotaCents = currentMonthQuotaCents,
        currentMonthInvestedCents = currentActualCents,
        currentMonthRemainingCents = currentMonthRemainingCents,
        isCurrentMonthPartial = isCurrentMonthPartial,
        isCurrentMonthCompleted = isCurrentMonthCompleted,
        dynamicSuggestedCents = dynamicSuggestedCents,
        remainingTargetCents = remainingTargetCents,
        activeRemainingMonths = activeRemainingMonthsCount,
        missedMonthsCount = missedCount,
        investedMonthsCount = investedCount,
        currentMonthKeyValue = nowKey
    )
}

private fun shiftMonthKey(monthKey: String, offsetMonths: Int): String {
    val parts = monthKey.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 2) {
        val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month)
        cal.set(Calendar.DAY_OF_MONTH, 15)
    }
    cal.add(Calendar.MONTH, offsetMonths)
    return currentMonthKey(cal.timeInMillis)
}

private fun monthsBetween(startKey: String, endKey: String): Int {
    val s = startKey.split("-")
    val e = endKey.split("-")
    if (s.size != 2 || e.size != 2) return 0
    val sy = s[0].toIntOrNull() ?: return 0
    val sm = s[1].toIntOrNull() ?: return 0
    val ey = e[0].toIntOrNull() ?: return 0
    val em = e[1].toIntOrNull() ?: return 0
    return (ey - sy) * 12 + (em - sm)
}
