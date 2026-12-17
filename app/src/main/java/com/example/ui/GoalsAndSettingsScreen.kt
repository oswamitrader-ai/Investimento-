package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InvestorProfile
import com.example.data.UserGoalProfile
import com.example.ui.theme.CyanTertiary
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GoalsAndSettingsScreen(
    profile: UserGoalProfile,
    onSaveGoals: (
        phaseOneTargetCents: Long,
        phaseTwoTargetCents: Long,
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
    var phaseOneText by remember(profile.phaseOneTargetCents) {
        mutableStateOf((profile.phaseOneTargetCents / 100L).toString())
    }
    var phaseTwoText by remember(profile.phaseTwoTargetCents) {
        mutableStateOf((profile.phaseTwoTargetCents / 100L).toString())
    }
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Goals Section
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

                    OutlinedTextField(
                        value = phaseOneText,
                        onValueChange = { phaseOneText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Fase 1: Primeiros investimentos (R$)") },
                        prefix = { Text("R$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = textFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase_one_input")
                    )

                    OutlinedTextField(
                        value = phaseTwoText,
                        onValueChange = { phaseTwoText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Fase 2: Adicional em $targetYearText (R$)") },
                        prefix = { Text("R$ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = textFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("phase_two_input")
                    )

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
                    val p1Reais = phaseOneText.toLongOrNull() ?: 0L
                    val p2Reais = phaseTwoText.toLongOrNull() ?: -1L
                    val monthlyReais = monthlyGoalText.toLongOrNull() ?: 0L
                    val parsedYear = targetYearText.toLongOrNull() ?: 0L

                    when {
                        p1Reais < 100L -> {
                            validationError = "A meta da Fase 1 deve ser de pelo menos R$ 100."
                        }
                        p2Reais < 0L -> {
                            validationError = "Informe um valor válido para a meta da Fase 2."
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
                                p1Reais * 100L,
                                p2Reais * 100L,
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
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = EmeraldBright,
    unfocusedLabelColor = TextSecondary
)
