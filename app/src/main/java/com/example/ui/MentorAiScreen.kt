package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FinancialTipRecord
import com.example.data.FormatUtils
import com.example.data.UiState
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class MentorSubTab(
    val label: String,
    val icon: ImageVector
) {
    SIMULATOR("Simulador", Icons.Filled.ShowChart),
    AGENT("Agente IA", Icons.Filled.Forum),
    TIPS("Dicas", Icons.Filled.AutoAwesome)
}

@Composable
fun MentorAiScreen(
    metrics: DashboardMetrics,
    aiState: AiTipUiState,
    aiReportState: AiReportUiState,
    chatState: MentorChatUiState,
    tipsState: UiState<List<FinancialTipRecord>>,
    isOnline: Boolean,
    onGenerateTip: (focusTopic: String, customQuestion: String) -> Unit,
    onAnalyzeSimulations: (simulationSummary: String) -> Unit,
    onSendChatMessage: (question: String, simulationSummary: String) -> Unit,
    onClearChat: () -> Unit,
    onToggleBookmark: (tipId: String, bookmarked: Boolean) -> Unit,
    onDeleteTip: (tipId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSubTab by rememberSaveable { mutableStateOf(MentorSubTab.SIMULATOR) }

    // Shared real-time simulation parameters synced across Simulator, AI Report & Agent Chat
    val defaultMonthly = remember(metrics.profile.monthlyGoalCents) {
        metrics.profile.monthlyGoalCents.coerceIn(10_000L, 300_000L)
    }
    var monthlyContributionCents by rememberSaveable(defaultMonthly) { mutableLongStateOf(defaultMonthly) }
    var annualYieldPercent by rememberSaveable { mutableDoubleStateOf(10.5) }
    var annualBonusCents by rememberSaveable { mutableLongStateOf(0L) }
    var oneTimeBoostCents by rememberSaveable { mutableLongStateOf(0L) }

    val params = remember(monthlyContributionCents, annualYieldPercent, annualBonusCents, oneTimeBoostCents) {
        SimulationParams(
            monthlyContributionCents = monthlyContributionCents,
            annualYieldPercent = annualYieldPercent,
            annualBonusCents = annualBonusCents,
            oneTimeBoostCents = oneTimeBoostCents
        )
    }

    val suite = remember(
        metrics.totalInvestedCents,
        metrics.profile.phaseOneTargetCents,
        metrics.profile.totalTargetCents,
        metrics.averageMonthlyCents,
        metrics.profile.monthlyGoalCents,
        params
    ) {
        MentorSimulationEngine.buildSuite(
            currentBalanceCents = metrics.totalInvestedCents,
            phaseOneTargetCents = metrics.profile.phaseOneTargetCents,
            totalTargetCents = metrics.profile.totalTargetCents,
            averageMonthlyCents = metrics.averageMonthlyCents,
            monthlyGoalCents = metrics.profile.monthlyGoalCents,
            params = params
        )
    }

    val simulationSummary = remember(suite, metrics) {
        buildSimulationContextSummary(metrics, suite)
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Mode Switcher Bar
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, ObsidianOutline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MentorSubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    val activeColor = when (tab) {
                        MentorSubTab.SIMULATOR -> EmeraldBright
                        MentorSubTab.AGENT -> CyanTertiary
                        MentorSubTab.TIPS -> GoldBright
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) activeColor.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, activeColor.copy(alpha = 0.45f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeSubTab = tab }
                            .testTag("mentor_subtab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) activeColor else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) TextPrimary else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "mentor_subtab_transition",
            modifier = Modifier.weight(1f)
        ) { target ->
            when (target) {
                MentorSubTab.SIMULATOR -> {
                    MentorSimulatorTab(
                        metrics = metrics,
                        params = params,
                        suite = suite,
                        reportState = aiReportState,
                        isOnline = isOnline,
                        onParamsChange = { next ->
                            monthlyContributionCents = next.monthlyContributionCents
                            annualYieldPercent = next.annualYieldPercent
                            annualBonusCents = next.annualBonusCents
                            oneTimeBoostCents = next.oneTimeBoostCents
                        },
                        onAnalyzeWithAi = { onAnalyzeSimulations(simulationSummary) },
                        onAskAgentAboutScenario = { question ->
                            activeSubTab = MentorSubTab.AGENT
                            onSendChatMessage(question, simulationSummary)
                        }
                    )
                }
                MentorSubTab.AGENT -> {
                    MentorAgentChatTab(
                        chatState = chatState,
                        suite = suite,
                        investorName = metrics.profile.investorName,
                        isOnline = isOnline,
                        onSendMessage = { msg -> onSendChatMessage(msg, simulationSummary) },
                        onClearChat = onClearChat
                    )
                }
                MentorSubTab.TIPS -> {
                    MentorTipsTab(
                        aiState = aiState,
                        tipsState = tipsState,
                        isOnline = isOnline,
                        onGenerateTip = onGenerateTip,
                        onToggleBookmark = onToggleBookmark,
                        onDeleteTip = onDeleteTip
                    )
                }
            }
        }
    }
}

private fun buildSimulationContextSummary(
    metrics: DashboardMetrics,
    suite: SimulationSuite
): String = buildString {
    appendLine("Patrimônio atual: ${FormatUtils.formatBrl(metrics.totalInvestedCents)}")
    appendLine("Meta 1º Marco: ${FormatUtils.formatBrl(metrics.profile.phaseOneTargetCents)} | Meta Total: ${FormatUtils.formatBrl(metrics.profile.totalTargetCents)}")
    appendLine("Média mensal real registrada: ${FormatUtils.formatBrl(metrics.averageMonthlyCents)} (${metrics.distinctActiveMonths} meses ativos)")
    appendLine("Parâmetros do simulador: investimento ${FormatUtils.formatBrl(suite.params.monthlyContributionCents)}/mês, rentabilidade ${MentorSimulationEngine.formatYield(suite.params.annualYieldPercent)}, bônus 13º dez ${FormatUtils.formatBrl(suite.params.annualBonusCents)}, extra hoje ${FormatUtils.formatBrl(suite.params.oneTimeBoostCents)}")
    appendLine("Cenários calculados:")
    suite.allScenarios.forEach { sc ->
        appendLine("- ${sc.title}: bate a meta em ${sc.completionDateLabel} (${sc.monthsToGoal ?: ">180"} meses) | Juros acumulados: ${FormatUtils.formatBrl(sc.interestEarnedAtGoalCents)} | Pós-meta +12m: ${FormatUtils.formatBrl(sc.postGoal12mBalanceCents)}")
    }
    appendLine("Renda passiva estimada ao bater a meta: ${FormatUtils.formatBrl(suite.extraPassiveAtGoalMonthlyCents)}/mês")
    appendLine("Economia com juros compostos vs 0%: ${suite.monthsSavedByInterest} meses (${suite.daysSavedByInterest} dias)")
    appendLine("Penalidade se pular 2 meses/ano: +${suite.skippedImpactMonths} meses (nova data ${suite.skippedPenaltyDateLabel})")
}

@Composable
private fun MentorTipsTab(
    aiState: AiTipUiState,
    tipsState: UiState<List<FinancialTipRecord>>,
    isOnline: Boolean,
    onGenerateTip: (focusTopic: String, customQuestion: String) -> Unit,
    onToggleBookmark: (tipId: String, bookmarked: Boolean) -> Unit,
    onDeleteTip: (tipId: String) -> Unit
) {
    val topics = listOf(
        "Acelerar primeiros 5 mil",
        "Plano +5 mil em 2027",
        "Onde investir com segurança",
        "Manter constância mensal",
        "Cortar gastos invisíveis"
    )
    var selectedTopic by rememberSaveable { mutableStateOf(topics.first()) }
    var customQuestion by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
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
                                .background(GoldSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Gerador de Dicas Rápidas",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Dicas salvas automaticamente para consulta offline",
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
                        topics.forEach { topic ->
                            val selected = selectedTopic == topic
                            FilterChip(
                                selected = selected,
                                onClick = { selectedTopic = topic },
                                label = { Text(topic, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanTertiary.copy(alpha = 0.18f),
                                    selectedLabelColor = CyanTertiary,
                                    containerColor = ObsidianSurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = CyanTertiary.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customQuestion,
                        onValueChange = { if (it.length <= 160) customQuestion = it },
                        label = { Text("Dúvida ou situação atual (opcional)") },
                        placeholder = { Text("Ex: Consigo guardar R$ 300 por mês, como dividir?") },
                        singleLine = false,
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanTertiary,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedLabelColor = CyanTertiary,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mentor_question_input")
                    )

                    Button(
                        onClick = { onGenerateTip(selectedTopic, customQuestion) },
                        enabled = aiState !is AiTipUiState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("generate_ai_tip_button")
                    ) {
                        if (aiState is AiTipUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Analisando sua carteira...", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOnline) "Gerar Dica Personalizada" else "Sem conexão (Modo Offline)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (aiState is AiTipUiState.Error) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (aiState is AiTipUiState.Success) {
            item {
                val advice = aiState.advice
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = EmeraldPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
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
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "NOVA DICA SALVA PARA CONSULTA OFFLINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                        Text(
                            text = advice.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = advice.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary.copy(alpha = 0.9f)
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ObsidianSurfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("PRÓXIMO PASSO", style = MaterialTheme.typography.labelSmall, color = GoldBright)
                                Text(advice.actionStep, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                Text("Impacto: ${advice.estimatedImpact}", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Dicas & Relatórios Salvos",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }

        when (tipsState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tipsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val sortedTips = tipsState.data.sortedByDescending { it.bookmarked }
                if (sortedTips.isEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Gere sua primeira dica acima ou peça uma análise na aba Simulador. Todas ficam salvas automaticamente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(sortedTips, key = { it.id.ifBlank { it.title } }) { tip ->
                        SavedTipCard(
                            tip = tip,
                            onToggleBookmark = { onToggleBookmark(tip.id, !tip.bookmarked) },
                            onDelete = { onDeleteTip(tip.id) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(76.dp)) }
    }
}

@Composable
private fun SavedTipCard(
    tip: FinancialTipRecord,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (tip.bookmarked) GoldSecondary.copy(alpha = 0.5f) else ObsidianOutlineSubtle
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CyanTertiary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = tip.focusTopic,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanTertiary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row {
                    IconButton(onClick = onToggleBookmark) {
                        Icon(
                            imageVector = if (tip.bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = if (tip.bookmarked) "Remover favorito" else "Favoritar dica",
                            tint = if (tip.bookmarked) GoldBright else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Excluir dica",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(text = tip.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = tip.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Surface(
                shape = MaterialTheme.shapes.small,
                color = ObsidianSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Ação: ${tip.actionStep}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    Text("Impacto: ${tip.estimatedImpact}", style = MaterialTheme.typography.labelSmall, color = EmeraldBright)
                }
            }
        }
    }
}
