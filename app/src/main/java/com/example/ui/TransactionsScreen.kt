package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Pix
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Contribution
import com.example.data.FormatUtils
import com.example.data.GoalPhase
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TransactionOrigin(
    val label: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector
) {
    MP_PIX("MP • Pix", "MP • Pix", EmeraldBright, Icons.Filled.Pix),
    MP_ONLINE("MP • Online", "Pago via MP", EmeraldBright, Icons.Filled.Verified),
    CALENDAR_141("Calendário 1–141", "1–141", GoldBright, Icons.Filled.CalendarMonth),
    MONTHLY_PLAN("Plano Mensal", "Mensal", CyanTertiary, Icons.Filled.CalendarMonth),
    MANUAL("Manual", "Manual", CyanTertiary, Icons.Filled.AccountBalanceWallet)
}

private enum class TransactionSort(val label: String) {
    NEWEST("Mais recentes"),
    OLDEST("Mais antigos"),
    HIGHEST("Maior valor"),
    LOWEST("Menor valor")
}

private data class ParsedTransaction(
    val contribution: Contribution,
    val origin: TransactionOrigin,
    val isMercadoPago: Boolean,
    val paymentId: String?,
    val monthKey: String,
    val dateTimeText: String
)

private val paymentIdRegex = Regex("""#(\d{4,30})""")

private fun parseTransaction(item: Contribution): ParsedTransaction {
    val note = item.note
    val isMp = note.contains("Pago via MP", ignoreCase = true)
    val isPix = isMp && note.contains("Pix", ignoreCase = true)
    val is141 = Regex("""Dep[oó]sito\s+#\d+\s+do\s+calend[aá]rio""", RegexOption.IGNORE_CASE).containsMatchIn(note)
    val isMonthly = (note.contains("Aporte mensal", ignoreCase = true) || note.contains("Investimento mensal", ignoreCase = true))

    val origin = when {
        isPix -> TransactionOrigin.MP_PIX
        isMp -> TransactionOrigin.MP_ONLINE
        is141 -> TransactionOrigin.CALENDAR_141
        isMonthly -> TransactionOrigin.MONTHLY_PLAN
        else -> TransactionOrigin.MANUAL
    }
    val paymentId = if (isMp) paymentIdRegex.find(note)?.groupValues?.getOrNull(1) else null
    val mk = item.monthKey.ifBlank {
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(item.investedDateMillis))
    }
    val dt = SimpleDateFormat("dd/MM/yyyy • HH:mm", Locale.forLanguageTag("pt-BR"))
        .format(Date(item.investedDateMillis))

    return ParsedTransaction(
        contribution = item,
        origin = origin,
        isMercadoPago = isMp,
        paymentId = paymentId,
        monthKey = mk,
        dateTimeText = dt
    )
}

private fun shareTransactionsCsv(context: Context, items: List<ParsedTransaction>) {
    val header = "data_hora;valor_brl;categoria;fase;origem;id_pagamento;observacao"
    val rows = items.map { tx ->
        val c = tx.contribution
        val valStr = String.format(Locale.forLanguageTag("pt-BR"), "%.2f", c.amountCents / 100.0)
        val cat = c.safeCategory().displayName.replace("\"", "\"\"")
        val phase = if (c.safePhase() == GoalPhase.META_2027) "F2+" else "F1"
        val note = c.note.replace("\"", "\"\"")
        val pid = tx.paymentId.orEmpty()
        "${tx.dateTimeText};$valStr;\"$cat\";$phase;${tx.origin.label};$pid;\"$note\""
    }
    val csv = "\uFEFF" + (listOf(header) + rows).joinToString("\r\n")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "Extrato de Transações - Meta 10K")
        putExtra(Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(Intent.createChooser(intent, "Exportar extrato CSV"))
}

@Composable
fun TransactionsScreen(
    metrics: DashboardMetrics,
    onEditContribution: (Contribution) -> Unit,
    onDeleteContribution: (Contribution) -> Unit,
    onShowFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hideBalances = metrics.profile.hideBalances

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var originFilter by rememberSaveable { mutableStateOf("ALL") } // ALL | MP | PIX | 141 | MONTHLY | MANUAL
    var categoryFilter by rememberSaveable { mutableStateOf("ALL") } // ALL | <AssetCategory.name>
    var sortMode by rememberSaveable { mutableStateOf(TransactionSort.NEWEST) }
    var selectedTx by remember { mutableStateOf<ParsedTransaction?>(null) }

    val allTransactions = remember(metrics.contributions) {
        metrics.contributions.map(::parseTransaction)
    }
    val mpCount = remember(allTransactions) { allTransactions.count { it.isMercadoPago } }
    val avgTicketCents = remember(allTransactions) {
        if (allTransactions.isEmpty()) 0L
        else allTransactions.sumOf { it.contribution.amountCents } / allTransactions.size
    }
    val presentCategories = remember(metrics.contributions) {
        metrics.contributions.map { it.safeCategory() }.distinct()
    }

    val filtered = remember(allTransactions, searchQuery, originFilter, categoryFilter, sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = allTransactions.filter { tx ->
            val c = tx.contribution
            val okOrigin = when (originFilter) {
                "ALL" -> true
                "MP" -> tx.isMercadoPago
                "PIX" -> tx.origin == TransactionOrigin.MP_PIX
                "141" -> tx.origin == TransactionOrigin.CALENDAR_141
                "MONTHLY" -> tx.origin == TransactionOrigin.MONTHLY_PLAN
                "MANUAL" -> tx.origin == TransactionOrigin.MANUAL
                else -> true
            }
            if (!okOrigin) return@filter false
            if (categoryFilter != "ALL" && c.safeCategory().name != categoryFilter) return@filter false
            if (q.isEmpty()) return@filter true

            val brl = FormatUtils.formatBrl(c.amountCents).lowercase()
            val plain = (c.amountCents / 100L).toString()
            c.note.lowercase().contains(q) ||
                c.safeCategory().displayName.lowercase().contains(q) ||
                brl.contains(q) ||
                plain.contains(q) ||
                tx.origin.label.lowercase().contains(q) ||
                tx.dateTimeText.lowercase().contains(q) ||
                (tx.paymentId?.contains(q) == true)
        }
        when (sortMode) {
            TransactionSort.NEWEST -> matched.sortedByDescending { it.contribution.investedDateMillis }
            TransactionSort.OLDEST -> matched.sortedBy { it.contribution.investedDateMillis }
            TransactionSort.HIGHEST -> matched.sortedByDescending { it.contribution.amountCents }
            TransactionSort.LOWEST -> matched.sortedBy { it.contribution.amountCents }
        }
    }

    val filteredTotalCents = remember(filtered) {
        filtered.sumOf { it.contribution.amountCents }
    }
    val hasActiveFilters = searchQuery.isNotBlank() || originFilter != "ALL" || categoryFilter != "ALL"
    val groupedByMonth = remember(filtered, sortMode) {
        if (sortMode == TransactionSort.NEWEST || sortMode == TransactionSort.OLDEST) {
            filtered.groupBy { it.monthKey }
        } else {
            emptyMap()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .testTag("transactions_screen"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Summary Hero Card
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    EmeraldPrimary.copy(alpha = 0.16f),
                                    CyanTertiary.copy(alpha = 0.06f),
                                    ObsidianSurface
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "RESUMO DO EXTRATO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldBright,
                                    letterSpacing = 0.8.sp
                                )
                            }
                            if (filtered.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = { shareTransactionsCsv(context, filtered) },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("export_transactions_csv_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.FileDownload,
                                        contentDescription = null,
                                        tint = EmeraldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("CSV", color = EmeraldBright, fontSize = 12.sp)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(metrics.totalInvestedCents),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Total acumulado em depósitos registrados",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatementMiniStat(
                                label = "Transações",
                                value = allTransactions.size.toString(),
                                color = CyanTertiary,
                                modifier = Modifier.weight(1f)
                            )
                            StatementMiniStat(
                                label = "Via MP",
                                value = mpCount.toString(),
                                color = EmeraldBright,
                                modifier = Modifier.weight(1f)
                            )
                            StatementMiniStat(
                                label = "Ticket médio",
                                value = if (hideBalances) "••••" else FormatUtils.formatBrlCompact(avgTicketCents),
                                color = GoldBright,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Search, Filters & Sort
        if (allTransactions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(50) },
                        placeholder = { Text("Buscar por valor, #ID, nota ou data...", color = TextMuted) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Buscar transação",
                                tint = TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("transaction_search_clear")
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
                            .testTag("transaction_search_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val originOptions = listOf(
                            "ALL" to "Todas (${allTransactions.size})",
                            "MP" to "Pago via MP ($mpCount)",
                            "PIX" to "Pix",
                            "141" to "1–141",
                            "MONTHLY" to "Mensal",
                            "MANUAL" to "Manual"
                        )
                        originOptions.forEach { (key, label) ->
                            val selected = originFilter == key
                            FilterChip(
                                selected = selected,
                                onClick = { originFilter = key },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = EmeraldBright,
                                    containerColor = ObsidianSurface,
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
                                    .testTag("tx_filter_${key.lowercase()}")
                            )
                        }
                    }

                    if (presentCategories.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            presentCategories.forEach { cat ->
                                val selected = categoryFilter == cat.name
                                val cColor = categoryColor(cat)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        categoryFilter = if (selected) "ALL" else cat.name
                                    },
                                    label = { Text(cat.shortName, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = cColor.copy(alpha = 0.22f),
                                        selectedLabelColor = cColor,
                                        containerColor = ObsidianSurface,
                                        labelColor = TextSecondary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = ObsidianOutline,
                                        selectedBorderColor = cColor
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tx_cat_${cat.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${filtered.size} ${if (filtered.size == 1) "transação" else "transações"} • ${if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(filteredTotalCents)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (hasActiveFilters) EmeraldBright else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (hasActiveFilters) {
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        originFilter = "ALL"
                                        categoryFilter = "ALL"
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("tx_reset_filters_button")
                                ) {
                                    Text("Limpar", color = EmeraldBright, fontSize = 12.sp)
                                }
                            }
                            TextButton(
                                onClick = {
                                    val entries = TransactionSort.entries
                                    sortMode = entries[(entries.indexOf(sortMode) + 1) % entries.size]
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tx_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = null,
                                    tint = CyanTertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(sortMode.label, color = CyanTertiary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 3. Empty states or Ledger List
        if (allTransactions.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Nenhuma transação registrada",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Todos os depósitos feitos via Mercado Pago, calendário ou investimento manual aparecerão aqui com histórico completo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else if (filtered.isEmpty()) {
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
                            text = "Nenhum resultado para esse filtro",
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
        } else if (groupedByMonth.isNotEmpty()) {
            groupedByMonth.forEach { (monthKey, monthTxs) ->
                val monthSum = monthTxs.sumOf { it.contribution.amountCents }
                item(key = "hdr_$monthKey") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = FormatUtils.formatMonthLabel(monthKey),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(monthSum),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldBright
                        )
                    }
                }
                items(
                    items = monthTxs,
                    key = { it.contribution.id.ifBlank { "${it.contribution.investedDateMillis}_${it.contribution.amountCents}" } }
                ) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        hideBalances = hideBalances,
                        onClick = { selectedTx = tx },
                        onEdit = { onEditContribution(tx.contribution) },
                        onDelete = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDeleteContribution(tx.contribution)
                        }
                    )
                }
            }
        } else {
            items(
                items = filtered,
                key = { it.contribution.id.ifBlank { "${it.contribution.investedDateMillis}_${it.contribution.amountCents}" } }
            ) { tx ->
                TransactionRowCard(
                    tx = tx,
                    hideBalances = hideBalances,
                    onClick = { selectedTx = tx },
                    onEdit = { onEditContribution(tx.contribution) },
                    onDelete = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDeleteContribution(tx.contribution)
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(76.dp))
        }
    }

    selectedTx?.let { tx ->
        TransactionDetailDialog(
            tx = tx,
            hideBalances = hideBalances,
            onDismiss = { selectedTx = null },
            onCopyId = { id ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("ID Mercado Pago", id))
                onShowFeedback("ID #$id copiado!")
            },
            onEdit = {
                selectedTx = null
                onEditContribution(tx.contribution)
            },
            onDelete = {
                selectedTx = null
                onDeleteContribution(tx.contribution)
            }
        )
    }
}

@Composable
private fun StatementMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TransactionRowCard(
    tx: ParsedTransaction,
    hideBalances: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = tx.contribution
    val cat = c.safeCategory()
    val phase = c.safePhase()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("transaction_row_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tx.origin.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tx.origin.icon,
                    contentDescription = tx.origin.label,
                    tint = tx.origin.accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (hideBalances) "R$ •••••" else "+ ${FormatUtils.formatBrl(c.amountCents)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = EmeraldBright
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = tx.origin.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, tx.origin.accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = if (tx.isMercadoPago) "Liquidado · ${tx.origin.badge}" else tx.origin.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = tx.origin.accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (phase == GoalPhase.META_2027) GoldSecondary.copy(alpha = 0.14f) else EmeraldPrimary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (phase == GoalPhase.META_2027) "E2+" else "E1",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = if (phase == GoalPhase.META_2027) GoldBright else EmeraldBright,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "${cat.displayName} • ${tx.dateTimeText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (c.note.isNotBlank() || tx.paymentId != null) {
                    Text(
                        text = c.note.ifBlank { "ID #${tx.paymentId}" },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Editar transação",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Excluir transação",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TransactionDetailDialog(
    tx: ParsedTransaction,
    hideBalances: Boolean,
    onDismiss: () -> Unit,
    onCopyId: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = tx.contribution
    val protocolSeed = c.id.ifBlank { "${c.investedDateMillis}_${c.amountCents}" }
        .replace(Regex("[^A-Za-z0-9]"), "")
        .uppercase()
        .take(8)
        .padEnd(8, '0')
    val protocolCode = "M10K-$protocolSeed"
    val statusLabel = if (tx.isMercadoPago) "LIQUIDADO · MERCADO PAGO" else "REGISTRADO MANUALMENTE"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        shape = RoundedCornerShape(10.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(GoldSecondary)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "COMPROVANTE DE OPERAÇÃO",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (tx.isMercadoPago) EmeraldPrimary.copy(alpha = 0.18f) else ObsidianSurfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (tx.isMercadoPago) EmeraldPrimary.copy(alpha = 0.45f) else ObsidianOutline
                        )
                    ) {
                        Text(
                            text = if (tx.isMercadoPago) "LIQUIDADO" else "REGISTRADO",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.isMercadoPago) EmeraldBright else TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = if (tx.isMercadoPago) EmeraldBright else GoldBright
                    )
                    Text(
                        text = if (hideBalances) "R$ •••••" else FormatUtils.formatBrl(c.amountCents),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = TextPrimary
                    )
                }
                HorizontalDivider(color = ObsidianOutline)
                DetailRow("Protocolo", protocolCode, mono = true)
                DetailRow("Data e hora", tx.dateTimeText)
                DetailRow("Origem / Liquidação", tx.origin.label)
                DetailRow("Classe do ativo", c.safeCategory().displayName)
                DetailRow("Etapa patrimonial", if (c.safePhase() == GoalPhase.META_2027) "Etapa 2+ (E2+)" else "Etapa 1 (E1)")
                if (tx.paymentId != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ID Mercado Pago", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "#${tx.paymentId}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 13.sp,
                                color = TextPrimary
                            )
                        }
                        IconButton(
                            onClick = { onCopyId(tx.paymentId) },
                            modifier = Modifier.testTag("copy_tx_payment_id")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copiar ID do pagamento",
                                tint = EmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (c.note.isNotBlank()) {
                    DetailRow("Descrição", c.note)
                }
                HorizontalDivider(color = ObsidianOutlineSubtle)
                Text(
                    text = "Registro informativo para controle patrimonial pessoal. Não substitui extrato oficial de instituição financeira.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("tx_detail_edit_button")
            ) {
                Text("Editar")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("tx_detail_delete_button")
                ) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text("Fechar", color = TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) JetBrainsMonoFamily else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = FontWeight.Medium,
            color = TextPrimary
        )
    }
}
