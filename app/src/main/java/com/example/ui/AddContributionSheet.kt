package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AssetCategory
import com.example.data.Contribution
import com.example.data.GoalPhase
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddContributionSheet(
    editing: Contribution?,
    defaultPhase: GoalPhase,
    enabledCategories: List<AssetCategory> = AssetCategory.entries.toList(),
    defaultCategory: AssetCategory = AssetCategory.TESOURO_SELIC,
    customAssetTypes: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (
        amountCents: Long,
        category: AssetCategory,
        phase: GoalPhase,
        note: String,
        investedDateMillis: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableCategories = remember(enabledCategories, editing) {
        (enabledCategories + listOfNotNull(editing?.safeCategory()))
            .distinct()
            .ifEmpty { AssetCategory.entries.toList() }
    }

    var amountText by remember(editing) {
        mutableStateOf(
            if (editing != null) {
                val reais = editing.amountCents / 100.0
                if (editing.amountCents % 100L == 0L) (editing.amountCents / 100L).toString()
                else String.format(java.util.Locale.US, "%.2f", reais).replace(".", ",")
            } else {
                ""
            }
        )
    }
    var selectedCategory by remember(editing, defaultCategory) {
        mutableStateOf(editing?.safeCategory() ?: defaultCategory)
    }
    var selectedPhase by remember(editing, defaultPhase) {
        mutableStateOf(editing?.safePhase() ?: defaultPhase)
    }
    var note by remember(editing) { mutableStateOf(editing?.note.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing != null) "Editar Investimento" else "Registrar Novo Investimento",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it == ',' || it == '.' }
                    if (filtered.length <= 10) {
                        amountText = filtered
                        errorMsg = null
                    }
                },
                label = { Text("Valor investido (R$)") },
                placeholder = { Text("Ex: 250,00") },
                prefix = { Text("R$ ", fontFamily = JetBrainsMonoFamily) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedLabelColor = EmeraldBright,
                    unfocusedLabelColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contribution_amount_input")
            )

            // Quick amount chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("50", "100", "250", "500", "1000").forEach { preset ->
                    FilterChip(
                        selected = amountText == preset,
                        onClick = {
                            amountText = preset
                            errorMsg = null
                        },
                        label = {
                            Text(
                                text = "R$ $preset",
                                fontFamily = JetBrainsMonoFamily
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = EmeraldBright,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = BorderStroke(1.dp, ObsidianOutline)
                    )
                }
            }

            // Phase selector
            Text(
                text = "Fase da meta",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoalPhase.entries.forEach { phase ->
                    val selected = selectedPhase == phase
                    val accent = if (phase == GoalPhase.META_2027) GoldBright else EmeraldBright
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPhase = phase },
                        label = { Text(phase.badgeText) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.16f),
                            selectedLabelColor = accent,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = accent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category selector
            Text(
                text = "Onde você investiu?",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableCategories.forEach { cat ->
                    val selected = selectedCategory == cat
                    val color = categoryColor(cat)
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.shortName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = color.copy(alpha = 0.18f),
                            selectedLabelColor = color,
                            containerColor = ObsidianSurfaceVariant,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianOutline,
                            selectedBorderColor = color
                        )
                    )
                }
            }

            if (customAssetTypes.isNotEmpty()) {
                Text(
                    text = "Seus ativos salvos",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    customAssetTypes.forEach { customAsset ->
                        val selected = note.equals(customAsset, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                note = if (selected) "" else customAsset
                            },
                            label = { Text(customAsset) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldSecondary.copy(alpha = 0.18f),
                                selectedLabelColor = GoldBright,
                                containerColor = ObsidianSurfaceVariant,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = ObsidianOutline,
                                selectedBorderColor = GoldSecondary
                            )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 120) note = it },
                label = { Text("Observação (opcional)") },
                placeholder = { Text("Ex: Bônus do mês, dividendos reinvestidos...") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedLabelColor = EmeraldBright,
                    unfocusedLabelColor = TextSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contribution_note_input")
            )

            if (errorMsg != null) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val cents = parseBrlToCents(amountText)
                    if (cents == null || cents <= 0L || cents > 1_000_000_000L) {
                        errorMsg = "Informe um valor válido maior que R$ 0,00."
                    } else {
                        onConfirm(
                            cents,
                            selectedCategory,
                            selectedPhase,
                            note,
                            editing?.investedDateMillis ?: System.currentTimeMillis()
                        )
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
                    .testTag("save_contribution_button")
            ) {
                Text(
                    text = if (editing != null) "Salvar Alterações" else "Confirmar Investimento",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun parseBrlToCents(raw: String): Long? {
    val clean = raw.trim().replace(" ", "")
    if (clean.isEmpty()) return null
    val normalized = if (',' in clean && '.' in clean) {
        clean.replace(".", "").replace(',', '.')
    } else {
        clean.replace(',', '.')
    }
    val value = normalized.toDoubleOrNull() ?: return null
    return kotlin.math.round(value * 100.0).toLong()
}
