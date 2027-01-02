package com.example.ui

import android.Manifest
import android.app.Activity
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import com.example.security.AppLockHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.AssetCategory
import com.example.data.FormatUtils
import com.example.data.InvestorProfile
import com.example.data.UserGoalProfile
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.CoralError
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    profile: UserGoalProfile,
    isLocalTestMode: Boolean,
    userEmail: String?,
    onSaveInvestorSettings: (
        investorName: String,
        payerEmail: String,
        investorProfile: InvestorProfile,
        defaultCategory: AssetCategory,
        enabledCategories: List<AssetCategory>,
        customAssetTypes: List<String>,
        hideBalances: Boolean,
        dailyReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        feedbackMessage: String?
    ) -> Unit,
    onGoogleConnected: () -> Unit,
    onSignOut: () -> Unit,
    onExitApp: () -> Unit,
    onShowFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isConnectingGoogle by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var profileSavedRecently by remember { mutableStateOf(false) }

    var investorName by remember(profile.investorName) {
        mutableStateOf(profile.investorName)
    }
    var payerEmail by remember(profile.payerEmail, userEmail) {
        mutableStateOf(profile.payerEmail.ifBlank { userEmail.orEmpty() })
    }
    var selectedProfile by remember(profile.investorProfile) {
        mutableStateOf(profile.safeInvestorProfile())
    }
    var enabledCategories by remember(profile.enabledCategories) {
        mutableStateOf(profile.safeEnabledCategories())
    }
    var defaultCategory by remember(profile.defaultCategory, profile.enabledCategories) {
        mutableStateOf(profile.safeDefaultCategory())
    }
    var customAssetTypes by remember(profile.customAssetTypes) {
        mutableStateOf(profile.customAssetTypes)
    }
    var newCustomAssetText by remember { mutableStateOf("") }
    var hideBalances by remember(profile.hideBalances) {
        mutableStateOf(profile.hideBalances)
    }
    var reminderEnabled by remember(profile.dailyReminderEnabled) {
        mutableStateOf(profile.dailyReminderEnabled)
    }
    var reminderHour by remember(profile.reminderHour) {
        mutableIntStateOf(profile.reminderHour.toInt().coerceIn(0, 23))
    }
    var reminderMinute by remember(profile.reminderMinute) {
        mutableIntStateOf(profile.reminderMinute.toInt().coerceIn(0, 59))
    }
    var pendingTestAfterGrant by remember { mutableStateOf(false) }

    fun persistSettings(
        name: String = investorName,
        email: String = payerEmail,
        invProfile: InvestorProfile = selectedProfile,
        defCat: AssetCategory = defaultCategory,
        enabledCats: List<AssetCategory> = enabledCategories,
        customAssets: List<String> = customAssetTypes,
        hide: Boolean = hideBalances,
        remEnabled: Boolean = reminderEnabled,
        remHour: Int = reminderHour,
        remMinute: Int = reminderMinute,
        feedback: String? = null
    ) {
        onSaveInvestorSettings(
            name,
            email,
            invProfile,
            defCat,
            enabledCats,
            customAssets,
            hide,
            remEnabled,
            remHour,
            remMinute,
            feedback
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DailyReminderScheduler.scheduleDailyReminder(context, reminderEnabled, reminderHour, reminderMinute)
            persistSettings(remEnabled = reminderEnabled)
            if (pendingTestAfterGrant) {
                pendingTestAfterGrant = false
                DailyReminderScheduler.showMotivationalNotification(context, isTest = true)
                onShowFeedback("Notificação de teste enviada!")
            } else {
                onShowFeedback("Permissão concedida! Lembretes diários ativados.")
            }
        } else {
            pendingTestAfterGrant = false
            reminderEnabled = false
            persistSettings(remEnabled = false)
            onShowFeedback("Permissão de notificações negada pelo sistema.")
        }
    }

    fun addCustomAsset() {
        val trimmed = newCustomAssetText.trim().take(40)
        if (trimmed.isEmpty()) return
        if (customAssetTypes.any { it.equals(trimmed, ignoreCase = true) }) {
            onShowFeedback("Esse ativo já está na sua lista.")
            return
        }
        if (customAssetTypes.size >= 20) {
            onShowFeedback("Limite de 20 ativos personalizados atingido.")
            return
        }
        val updated = customAssetTypes + trimmed
        customAssetTypes = updated
        newCustomAssetText = ""
        persistSettings(customAssets = updated, feedback = "\"$trimmed\" adicionado!")
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Investor Profile & Name Section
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
                    val initials = investorName.trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercaseChar().toString() }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.16f))
                                .border(1.5.dp, EmeraldBright.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (initials.isNotEmpty()) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldBright
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = "Avatar do investidor",
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (investorName.isNotBlank()) {
                                    "Olá, ${investorName.trim()}"
                                } else {
                                    "Perfil do Investidor"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isLocalTestMode) {
                                    "Armazenamento local ativo"
                                } else {
                                    userEmail ?: "Sincronizado com Google"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedTextField(
                        value = investorName,
                        onValueChange = { if (it.length <= 60) investorName = it },
                        label = { Text("Seu nome") },
                        placeholder = { Text("Como gostaria de ser chamado?") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                persistSettings(
                                    name = investorName,
                                    feedback = "Nome e perfil salvos!"
                                )
                            }
                        ),
                        colors = settingsTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_investor_name_input")
                    )

                    OutlinedTextField(
                        value = payerEmail,
                        onValueChange = { if (it.length <= 120) payerEmail = it },
                        label = { Text("E-mail do pagador (Pix / Mercado Pago)") },
                        placeholder = { Text("voce@exemplo.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                persistSettings(
                                    name = investorName,
                                    email = payerEmail,
                                    feedback = "Nome e e-mail salvos!"
                                )
                            }
                        ),
                        supportingText = {
                            Text(
                                text = "Usado automaticamente ao gerar cobranças Pix no checkout.",
                                color = TextMuted
                            )
                        },
                        colors = settingsTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_payer_email_input")
                    )

                    Text(
                        text = "Perfil de investidor (utilizado na Análise & Projeção)",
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
                                onClick = {
                                    selectedProfile = prof
                                    persistSettings(
                                        invProfile = prof,
                                        feedback = "Perfil ${prof.displayName} selecionado!"
                                    )
                                },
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
                                    .testTag("settings_profile_${prof.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = selectedProfile.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    val saveBtnColor by animateColorAsState(
                        targetValue = if (profileSavedRecently) EmeraldBright else EmeraldPrimary,
                        label = "save_profile_btn_color"
                    )

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            persistSettings(
                                name = investorName,
                                email = payerEmail,
                                invProfile = selectedProfile,
                                feedback = "Perfil salvo com sucesso!"
                            )
                            profileSavedRecently = true
                            scope.launch {
                                delay(2800)
                                profileSavedRecently = false
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = saveBtnColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_save_profile_button")
                    ) {
                        AnimatedContent(
                            targetState = profileSavedRecently,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "save_profile_btn_content"
                        ) { saved ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (saved) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (saved) "Perfil salvo!" else "Salvar perfil",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = profileSavedRecently,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_profile_saved_feedback")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Alterações salvas com sucesso!",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Investment Types Section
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
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Tipos de Investimento",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = "Selecione os tipos de ativos que você utiliza. Eles aparecerão na tela de registro de investimentos:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssetCategory.entries.forEach { category ->
                            val isEnabled = category in enabledCategories
                            val catColor = categoryColor(category)
                            FilterChip(
                                selected = isEnabled,
                                onClick = {
                                    if (isEnabled && enabledCategories.size <= 1) {
                                        onShowFeedback("Mantenha pelo menos 1 tipo de investimento ativo.")
                                    } else {
                                        val updatedEnabled = if (isEnabled) {
                                            enabledCategories.filterNot { it == category }
                                        } else {
                                            enabledCategories + category
                                        }
                                        val updatedDefault = if (defaultCategory in updatedEnabled) {
                                            defaultCategory
                                        } else {
                                            updatedEnabled.first()
                                        }
                                        enabledCategories = updatedEnabled
                                        defaultCategory = updatedDefault
                                        persistSettings(
                                            defCat = updatedDefault,
                                            enabledCats = updatedEnabled,
                                            feedback = if (isEnabled) {
                                                "${category.displayName} ocultado dos novos investimentos."
                                            } else {
                                                "${category.displayName} ativado!"
                                            }
                                        )
                                    }
                                },
                                leadingIcon = {
                                    if (isEnabled) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = catColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(catColor.copy(alpha = 0.55f))
                                        )
                                    }
                                },
                                label = { Text(category.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = catColor.copy(alpha = 0.16f),
                                    selectedLabelColor = TextPrimary,
                                    containerColor = ObsidianSurfaceVariant,
                                    labelColor = TextMuted
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isEnabled,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = catColor.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_category_${category.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Tipo padrão para Investimento Rápido e Calendário",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        enabledCategories.forEach { category ->
                            val isDefault = defaultCategory == category
                            val catColor = categoryColor(category)
                            FilterChip(
                                selected = isDefault,
                                onClick = {
                                    defaultCategory = category
                                    persistSettings(
                                        defCat = category,
                                        feedback = "Padrão alterado para ${category.displayName}."
                                    )
                                },
                                label = { Text(category.shortName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = EmeraldBright,
                                    containerColor = ObsidianSurfaceVariant,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isDefault,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = catColor
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_default_cat_${category.name.lowercase()}")
                            )
                        }
                    }

                    // Custom asset tags
                    Text(
                        text = "Ativos favoritos / personalizados (opcional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCustomAssetText,
                            onValueChange = { if (it.length <= 40) newCustomAssetText = it },
                            label = { Text("Ex: Bitcoin, Tesouro IPCA+, MXRF11") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { addCustomAsset() }),
                            colors = settingsTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_custom_asset_input")
                        )
                        Button(
                            onClick = { addCustomAsset() },
                            enabled = newCustomAssetText.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanTertiary.copy(alpha = 0.2f),
                                contentColor = CyanTertiary
                            ),
                            border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("settings_add_custom_asset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Adicionar ativo personalizado",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (customAssetTypes.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customAssetTypes.forEachIndexed { idx, label ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        val updated = customAssetTypes.filterNot { it == label }
                                        customAssetTypes = updated
                                        persistSettings(
                                            customAssets = updated,
                                            feedback = "\"$label\" removido."
                                        )
                                    },
                                    label = { Text(label) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remover $label",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = InputChipDefaults.inputChipColors(
                                        selectedContainerColor = GoldSecondary.copy(alpha = 0.14f),
                                        selectedLabelColor = GoldBright,
                                        selectedTrailingIconColor = GoldBright
                                    ),
                                    border = InputChipDefaults.inputChipBorder(
                                        enabled = true,
                                        selected = true,
                                        selectedBorderColor = GoldSecondary.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_custom_asset_chip_$idx")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Basic Preferences & Daily Reminders
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Preferências Básicas",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    // Privacy Mode toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = CyanTertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Modo Privacidade",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Ocultar valores em reais no painel e gráficos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = hideBalances,
                            onCheckedChange = { enabled ->
                                hideBalances = enabled
                                persistSettings(
                                    hide = enabled,
                                    feedback = if (enabled) {
                                        "Modo privacidade ativado."
                                    } else {
                                        "Valores visíveis novamente."
                                    }
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("settings_hide_balances_switch")
                        )
                    }

                    // Daily Reminders toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Notificações Diárias",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Lembrete diário para manter seus investimentos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !DailyReminderScheduler.hasNotificationPermission(context)
                                ) {
                                    reminderEnabled = true
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    reminderEnabled = enabled
                                    persistSettings(
                                        remEnabled = enabled,
                                        feedback = if (enabled) {
                                            "Lembrete diário ativado."
                                        } else {
                                            "Lembrete diário desativado."
                                        }
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("settings_daily_reminder_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        reminderHour = h
                                        reminderMinute = m
                                        persistSettings(
                                            remHour = h,
                                            remMinute = m,
                                            feedback = "Horário atualizado para ${FormatUtils.formatTime(h, m)}."
                                        )
                                    },
                                    reminderHour,
                                    reminderMinute,
                                    true
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_pick_reminder_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Horário: ${FormatUtils.formatTime(reminderHour, reminderMinute)}",
                                fontFamily = JetBrainsMonoFamily,
                                color = TextPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !DailyReminderScheduler.hasNotificationPermission(context)
                                ) {
                                    pendingTestAfterGrant = true
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    DailyReminderScheduler.showMotivationalNotification(context, isTest = true)
                                    onShowFeedback("Notificação de prévia enviada!")
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_test_notification_button")
                        ) {
                            Text("Testar", color = GoldBright)
                        }
                    }
                }
            }
        }

        // 4. Account, Cloud Sync & Exit App Section
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isLocalTestMode) Icons.Filled.CloudSync else Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (isLocalTestMode) CyanTertiary else EmeraldBright
                        )
                        Column {
                            Text(
                                text = if (isLocalTestMode) "Conta e Sincronização" else "Conta Google sincronizada",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = if (isLocalTestMode) {
                                    "Dados salvos neste aparelho (conecte o Google para backup em nuvem)"
                                } else {
                                    userEmail ?: "Sincronização ativa na nuvem"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    if (isLocalTestMode) {
                        OutlinedButton(
                            onClick = {
                                isConnectingGoogle = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isConnectingGoogle = false
                                        onGoogleConnected()
                                    },
                                    onAuthError = { msg ->
                                        isConnectingGoogle = false
                                        onShowFeedback(msg)
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isConnectingGoogle = false }
                                )
                            },
                            enabled = !isConnectingGoogle,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_connect_google_button")
                        ) {
                            if (isConnectingGoogle) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = CyanTertiary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Conectando...", color = CyanTertiary)
                            } else {
                                Text("Conectar Google (Sincronizar Nuvem)", color = CyanTertiary)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLocalTestMode) "Voltar à tela inicial" else "Sair da conta Google",
                            color = TextPrimary
                        )
                    }

                    Button(
                        onClick = { showExitConfirmDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralError.copy(alpha = 0.14f),
                            contentColor = CoralError
                        ),
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_exit_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sair do aplicativo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 5. Security, Governance & Legal Info Section
        item {
            var biometricEnabled by remember { mutableStateOf(AppLockHelper.isLockEnabled(context)) }
            var legalDialogType by remember { mutableStateOf<String?>(null) } // "privacy" | "terms"
            val activity = context as? Activity
            val credentialLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    AppLockHelper.setLockEnabled(context, true)
                    biometricEnabled = true
                    onShowFeedback("Bloqueio por biometria/PIN ativado.")
                } else {
                    onShowFeedback("Ativação cancelada.")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = GoldBright
                        )
                        Column {
                            Text(
                                text = "Segurança e Governança",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Proteção do aplicativo e informações legais",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fingerprint,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Bloqueio por Biometria / PIN",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Exige validação ao abrir o aplicativo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    AppLockHelper.setLockEnabled(context, false)
                                    biometricEnabled = false
                                    onShowFeedback("Bloqueio do aplicativo desativado.")
                                } else {
                                    if (!AppLockHelper.canAuthenticate(context)) {
                                        onShowFeedback("Configure uma senha ou biometria nas configurações do Android primeiro.")
                                    } else if (activity != null) {
                                        AppLockHelper.authenticate(
                                            activity = activity,
                                            title = "Ativar bloqueio Meta 10K",
                                            subtitle = "Confirme sua identidade para ativar a proteção",
                                            onSuccess = {
                                                AppLockHelper.setLockEnabled(context, true)
                                                biometricEnabled = true
                                                onShowFeedback("Bloqueio por biometria/PIN ativado.")
                                            },
                                            onError = { msg ->
                                                if (msg.isNotBlank()) onShowFeedback(msg)
                                            },
                                            onFallbackToCredential = {
                                                val intent = AppLockHelper.createDeviceCredentialIntent(
                                                    context = context,
                                                    title = "Ativar bloqueio Meta 10K",
                                                    subtitle = "Confirme seu PIN, padrão ou senha"
                                                )
                                                if (intent != null) {
                                                    credentialLauncher.launch(intent)
                                                } else {
                                                    onShowFeedback("Nenhum bloqueio configurado no aparelho.")
                                                }
                                            }
                                        )
                                    }
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = EmeraldPrimary
                            ),
                            modifier = Modifier.testTag("settings_biometric_lock_switch")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aviso Legal: as projeções, simulações e análises apresentadas neste aplicativo têm caráter exclusivamente informativo e educacional, não constituindo recomendação de investimento, consultoria financeira ou oferta de valores mobiliários.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { legalDialogType = "privacy" },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_privacy_policy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Policy,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Privacidade", color = TextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { legalDialogType = "terms" },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_terms_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Termos", color = TextPrimary, maxLines = 1)
                        }
                    }
                }
            }

            legalDialogType?.let { type ->
                AlertDialog(
                    onDismissRequest = { legalDialogType = null },
                    containerColor = ObsidianSurface,
                    shape = RoundedCornerShape(10.dp),
                    title = {
                        Text(
                            text = if (type == "privacy") "Política de Privacidade" else "Termos de Uso",
                            color = TextPrimary
                        )
                    },
                    text = {
                        Text(
                            text = if (type == "privacy") {
                                "Seus registros patrimoniais permanecem vinculados exclusivamente à sua conta Google ou localmente neste dispositivo. Não comercializamos nem compartilhamos dados pessoais com terceiros. Pagamentos via Pix, Cartão ou Boleto são processados diretamente pelo Mercado Pago sob criptografia. Você pode ocultar valores, exportar ou excluir seus dados a qualquer momento."
                            } else {
                                "O Meta 10K é uma ferramenta pessoal de organização e acompanhamento patrimonial. Cálculos de juros compostos, datas estimadas e diagnósticos automáticos dependem dos parâmetros informados pelo usuário e não garantem rentabilidade futura. Decisões financeiras são de responsabilidade exclusiva do investidor."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { legalDialogType = null },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text("Entendido")
                        }
                    }
                )
            }
        }

        item {
            Text(
                text = "Meta 10K · Versão 1.0 · Private Wealth",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(76.dp))
        }
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Sair do aplicativo?") },
            text = {
                Text("Seus investimentos, metas e preferências já estão salvos com segurança.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirmDialog = false
                        onExitApp()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError,
                        contentColor = ObsidianSurface
                    ),
                    modifier = Modifier.testTag("settings_confirm_exit_app_button")
                ) {
                    Text("Sair do app")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun settingsTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = ObsidianOutline,
    focusedLabelColor = EmeraldBright,
    unfocusedLabelColor = TextSecondary
)
