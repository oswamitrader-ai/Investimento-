package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FormatUtils
import com.example.data.GoalPhaseConfig
import com.example.data.InvestorProfile
import com.example.data.UserGoalProfile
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
import java.util.UUID
import kotlin.math.roundToLong

private data class EditableGoalPhase(
    val id: String,
    val title: String,
    val amountText: String
)

private const val MAX_GOAL_PHASES = 10

@Composable
fun GoalsAndSettingsScreen(
    profile: UserGoalProfile,
    onSaveGoals: (
        goalPhases: List<GoalPhaseConfig>,
        targetYear: Long,
        monthlyGoalCents: Long,
        dailyReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        investorProfile: InvestorProfile
    ) -> Unit,
    onOpenSettingsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initialPhases = remember(profile.goalPhases, profile.phaseOneTargetCents, profile.phaseTwoTargetCents) {
        profile.safeGoalPhases().map { p ->
            EditableGoalPhase(
                id = p.id,
                title = p.title,
                amountText = (p.targetCents / 100L).toString()
            )
        }
    }
    var phases by remember(initialPhases) { mutableStateOf(initialPhases) }
    var monthlyGoalText by remember(profile.monthlyGoalCents) {
        mutableStateOf((profile.monthlyGoalCents / 100L).toString())
    }
    var targetYearText by remember(profile.targetYear) {
        mutableStateOf(profile.targetYear.toString())
    }
    var selectedProfile by remember(profile.investorProfile) {
        mutableStateOf(profile.safeInvestorProfile())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val totalTargetReais = remember(phases) {
        phases.sumOf { it.amountText.toLongOrNull() ?: 0L }
    }
    val monthlyReaisPreview = monthlyGoalText.toLongOrNull() ?: 0L
    val monthlyCentsPreview = monthlyReaisPreview * 100L
    val weeklyCentsPreview = if (monthlyCentsPreview > 0L) {
        ((monthlyCentsPreview * 12.0) / 52.0).roundToLong()
    } else {
        0L
    }
    val dailyCentsPreview = if (monthlyCentsPreview > 0L) {
        (monthlyCentsPreview / 30.0).roundToLong()
    } else {
        0L
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dynamic Phases Section ("Metas Visuais")
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Metas Visuais",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EmeraldPrimary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (phases.size == 1) "1 fase" else "${phases.size} fases",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = EmeraldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Crie e personalize quantas fases quiser para acompanhar sua jornada de investimentos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    // Combined target summary bar
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Meta total somada",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Text(
                                text = FormatUtils.formatBrlWhole(totalTargetReais * 100L),
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = GoldBright,
                                modifier = Modifier.testTag("total_phases_target_text")
                            )
                        }
                    }

                    // Dynamic Phase Rows
                    phases.forEachIndexed { index, phaseItem ->
                        val accentColor = when (index % 3) {
                            0 -> EmeraldBright
                            1 -> GoldBright
                            else -> CyanTertiary
                        }
                        EditablePhaseCard(
                            index = index,
                            phase = phaseItem,
                            accentColor = accentColor,
                            canDelete = phases.size > 1,
                            onTitleChange = { newTitle ->
                                phases = phases.toMutableList().also { list ->
                                    list[index] = phaseItem.copy(title = newTitle.take(50))
                                }
                            },
                            onAmountChange = { newAmount ->
                                phases = phases.toMutableList().also { list ->
                                    list[index] = phaseItem.copy(amountText = newAmount.filter(Char::isDigit).take(7))
                                }
                            },
                            onDelete = {
                                if (phases.size > 1) {
                                    phases = phases.filterIndexed { i, _ -> i != index }
                                }
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (phases.size < MAX_GOAL_PHASES) {
                                val nextIndex = phases.size + 1
                                val defaultTitle = "Fase $nextIndex"
                                val newItem = EditableGoalPhase(
                                    id = "phase_${UUID.randomUUID().toString().take(8)}",
                                    title = defaultTitle,
                                    amountText = "5000"
                                )
                                phases = phases + newItem
                            }
                        },
                        enabled = phases.size < MAX_GOAL_PHASES,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (phases.size < MAX_GOAL_PHASES) EmeraldPrimary.copy(alpha = 0.65f) else ObsidianOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_phase_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = if (phases.size < MAX_GOAL_PHASES) EmeraldBright else TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (phases.size < MAX_GOAL_PHASES) {
                                "Adicionar nova fase"
                            } else {
                                "Limite de $MAX_GOAL_PHASES fases atingido"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (phases.size < MAX_GOAL_PHASES) EmeraldBright else TextMuted
                        )
                    }
                }
            }
        }

        // Monthly Goal + Live Weekly & Daily Breakdown Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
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
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Ritmo de Investimentos",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = monthlyGoalText,
                            onValueChange = { monthlyGoalText = it.filter(Char::isDigit).take(6) },
                            label = { Text("Meta mensal (R$)") },
                            prefix = { Text("R$ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = textFieldColors(),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("monthly_goal_input")
                        )

                        OutlinedTextField(
                            value = targetYearText,
                            onValueChange = { targetYearText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Ano alvo") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = textFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("target_year_input")
                        )
                    }

                    // Breakdown Card: Weekly & Daily goals
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weekly_daily_goals_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "METAS SEMANAL E DIÁRIA",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanTertiary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GoalCadenceTile(
                                    icon = Icons.Filled.DateRange,
                                    label = "Meta semanal",
                                    value = if (weeklyCentsPreview > 0L) FormatUtils.formatBrl(weeklyCentsPreview) else "—",
                                    caption = "~4,3 semanas/mês",
                                    accent = EmeraldBright,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("weekly_goal_tile")
                                )
                                GoalCadenceTile(
                                    icon = Icons.Filled.Today,
                                    label = "Meta diária",
                                    value = if (dailyCentsPreview > 0L) FormatUtils.formatBrl(dailyCentsPreview) else "—",
                                    caption = "Base: 30 dias/mês",
                                    accent = GoldBright,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("daily_goal_tile")
                                )
                            }
                            Text(
                                text = "Calculado automaticamente a partir da sua meta mensal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    Text(
                        text = "Perfil para dicas da IA",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InvestorProfile.entries.forEach { prof ->
                            val selected = selectedProfile == prof
                            FilterChip(
                                selected = selected,
                                onClick = { selectedProfile = prof },
                                label = {
                                    Text(
                                        text = prof.displayName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(
                        text = selectedProfile.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        if (validationError != null) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val monthlyReais = monthlyGoalText.toLongOrNull() ?: 0L
                    val parsedYear = targetYearText.toLongOrNull() ?: 0L
                    val parsedPhases = phases.mapIndexed { idx, p ->
                        val reais = p.amountText.toLongOrNull() ?: 0L
                        GoalPhaseConfig(
                            id = p.id.ifBlank { "phase_${idx + 1}" },
                            title = p.title.trim().ifBlank { "Fase ${idx + 1}" }.take(50),
                            targetCents = reais * 100L
                        )
                    }
                    val firstInvalidIdx = parsedPhases.indexOfFirst { it.targetCents < 10_000L }

                    when {
                        parsedPhases.isEmpty() -> {
                            validationError = "Adicione pelo menos uma fase."
                        }
                        firstInvalidIdx >= 0 -> {
                            validationError = "A Fase ${firstInvalidIdx + 1} deve ter valor mínimo de R$ 100."
                        }
                        monthlyReais < 1L -> {
                            validationError = "A meta mensal deve ser de pelo menos R$ 1."
                        }
                        parsedYear !in 2026L..2050L -> {
                            validationError = "Informe um ano alvo entre 2026 e 2050."
                        }
                        else -> {
                            validationError = null
                            onSaveGoals(
                                parsedPhases,
                                parsedYear,
                                monthlyReais * 100L,
                                profile.dailyReminderEnabled,
                                profile.reminderHour.toInt().coerceIn(0, 23),
                                profile.reminderMinute.toInt().coerceIn(0, 59),
                                selectedProfile
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_goals_button")
            ) {
                Text(
                    text = "Salvar Metas",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Shortcut card to Settings
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClick = onOpenSettingsTab)
                    .testTag("goals_open_settings_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = CyanTertiary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Configurações do Investidor",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Defina seu nome, tipos de investimento, notificações e conta",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Ir para Configurações",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(76.dp))
        }
    }
}

@Composable
private fun EditablePhaseCard(
    index: Int,
    phase: EditableGoalPhase,
    accentColor: Color,
    canDelete: Boolean,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("phase_card_${index + 1}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "F${index + 1}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = accentColor
                        )
                    }
                    Text(
                        text = "Fase ${index + 1}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_phase_${index + 1}_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remover fase ${index + 1}",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = phase.title,
                    onValueChange = onTitleChange,
                    label = { Text("Nome da fase") },
                    singleLine = true,
                    colors = textFieldColors(),
                    modifier = Modifier
                        .weight(1.35f)
                        .testTag("phase_title_input_${index + 1}")
                )

                OutlinedTextField(
                    value = phase.amountText,
                    onValueChange = onAmountChange,
                    label = { Text("Valor (R$)") },
                    prefix = { Text("R$ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = textFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("phase_amount_input_${index + 1}")
                )
            }
        }
    }
}

@Composable
private fun GoalCadenceTile(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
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
                fontSize = 17.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = EmeraldBright,
    unfocusedLabelColor = TextSecondary
)
