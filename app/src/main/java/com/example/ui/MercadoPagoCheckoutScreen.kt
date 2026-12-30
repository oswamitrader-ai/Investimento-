package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pix
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CheckoutPaymentMethod
import com.example.data.CheckoutProResult
import com.example.data.FormatUtils
import com.example.data.MercadoPagoConfigMode
import com.example.data.MercadoPagoRepository
import com.example.data.PendingContributionDraft
import com.example.data.PixPaymentResult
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
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed interface CheckoutPhaseState {
    data object Idle : CheckoutPhaseState
    data object Creating : CheckoutPhaseState
    data class PixReady(
        val payment: PixPaymentResult,
        val checkingStatus: Boolean = false
    ) : CheckoutPhaseState
    data class CheckoutProReady(
        val preference: CheckoutProResult,
        val checkingStatus: Boolean = false
    ) : CheckoutPhaseState
    data class Approved(val paymentId: String, val methodLabel: String) : CheckoutPhaseState
    data class Error(val message: String) : CheckoutPhaseState
}

@Composable
fun MercadoPagoCheckoutScreen(
    draft: PendingContributionDraft,
    configMode: MercadoPagoConfigMode,
    isSandbox: Boolean,
    defaultEmail: String,
    checkoutState: CheckoutPhaseState,
    onGeneratePix: (payerEmail: String) -> Unit,
    onGenerateCheckoutPro: (payerEmail: String) -> Unit,
    onCheckPaymentStatus: (paymentId: String, methodLabel: String) -> Unit,
    onRegisterManually: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedMethod by remember { mutableStateOf(CheckoutPaymentMethod.CHECKOUT_PRO) }
    var payerEmail by remember(defaultEmail) { mutableStateOf(defaultEmail.trim()) }
    var manualPaymentId by remember { mutableStateOf("") }

    BackHandler(onBack = onBack)

    // Haptic celebration feedback on approval
    LaunchedEffect(checkoutState is CheckoutPhaseState.Approved) {
        if (checkoutState is CheckoutPhaseState.Approved) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    // Track Pix expiration countdown (API 24+ safe)
    val activePix = (checkoutState as? CheckoutPhaseState.PixReady)?.payment
    val expiryMillis = remember(activePix?.expiresAt) {
        activePix?.expiresAt?.let { parseIso8601Millis(it) }
    }
    var remainingSeconds by remember(activePix?.paymentId, expiryMillis) {
        val initial = if (expiryMillis != null) {
            ((expiryMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        } else {
            -1L
        }
        mutableStateOf(initial)
    }
    val isPixExpired = expiryMillis != null && remainingSeconds == 0L

    LaunchedEffect(activePix?.paymentId, expiryMillis) {
        if (activePix == null || expiryMillis == null) return@LaunchedEffect
        while (true) {
            val left = ((expiryMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSeconds = left
            if (left <= 0L) break
            delay(1_000L)
        }
    }

    // Auto-poll Pix status while waiting for payment approval and not expired
    LaunchedEffect(activePix?.paymentId, activePix?.status, isPixExpired) {
        if (activePix != null && !activePix.isApproved && !activePix.isRejected && !isPixExpired) {
            while (true) {
                delay(8_000L)
                onCheckPaymentStatus(activePix.paymentId, "Pix")
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("checkout_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Voltar",
                        tint = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finalizar Aporte",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "Checkout integrado Mercado Pago",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Conexão protegida",
                    tint = EmeraldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Approved Celebration State
        if (checkoutState is CheckoutPhaseState.Approved) {
            item {
                ApprovedCard(
                    draft = draft,
                    paymentId = checkoutState.paymentId,
                    methodLabel = checkoutState.methodLabel,
                    onDone = onBack
                )
            }
            return@LazyColumn
        }

        // Summary Card
        item {
            ContributionSummaryCard(draft = draft)
        }

        // Mercado Pago Connection Status Banner
        item {
            MercadoPagoStatusBanner(
                configMode = configMode,
                isSandbox = isSandbox
            )
        }

        // Payment Method Selector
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
                            text = "Forma de Depósito",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CheckoutPaymentMethod.entries.forEach { method ->
                            val selected = selectedMethod == method
                            val accent = if (method == CheckoutPaymentMethod.PIX) EmeraldBright else CyanTertiary
                            FilterChip(
                                selected = selected,
                                onClick = { selectedMethod = method },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (method == CheckoutPaymentMethod.PIX) {
                                            Icons.Filled.Pix
                                        } else {
                                            Icons.Filled.CreditCard
                                        },
                                        contentDescription = null,
                                        tint = if (selected) accent else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (method == CheckoutPaymentMethod.PIX) "Pix" else "Checkout Pro",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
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
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("checkout_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = selectedMethod.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = payerEmail,
                        onValueChange = { payerEmail = it.take(120) },
                        label = {
                            Text(
                                if (selectedMethod == CheckoutPaymentMethod.PIX) {
                                    "E-mail do pagador (obrigatório para Pix)"
                                } else {
                                    "E-mail do pagador (opcional)"
                                }
                            )
                        },
                        placeholder = { Text("voce@exemplo.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanTertiary,
                            unfocusedBorderColor = ObsidianOutline,
                            focusedLabelColor = CyanTertiary,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_payer_email_input")
                    )

                    Button(
                        onClick = {
                            if (selectedMethod == CheckoutPaymentMethod.PIX) {
                                onGeneratePix(payerEmail)
                            } else {
                                onGenerateCheckoutPro(payerEmail)
                            }
                        },
                        enabled = configMode != MercadoPagoConfigMode.NOT_CONFIGURED &&
                            checkoutState !is CheckoutPhaseState.Creating,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedMethod == CheckoutPaymentMethod.PIX) {
                                EmeraldPrimary
                            } else {
                                CyanTertiary
                            },
                            contentColor = ObsidianBg,
                            disabledContainerColor = ObsidianSurfaceVariant,
                            disabledContentColor = TextMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("checkout_generate_button")
                    ) {
                        if (checkoutState is CheckoutPhaseState.Creating) {
                            CircularProgressIndicator(
                                color = TextPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text("Conectando ao Mercado Pago...")
                        } else {
                            Icon(
                                imageVector = if (selectedMethod == CheckoutPaymentMethod.PIX) {
                                    Icons.Filled.Pix
                                } else {
                                    Icons.AutoMirrored.Filled.OpenInNew
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (selectedMethod == CheckoutPaymentMethod.PIX) {
                                    "Gerar QR Code Pix"
                                } else {
                                    "Gerar Checkout Pro"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Result Module
        item {
            AnimatedVisibility(visible = checkoutState is CheckoutPhaseState.Error) {
                if (checkoutState is CheckoutPhaseState.Error) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = CoralContainer,
                        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = checkoutState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }
                }
            }
        }

        if (checkoutState is CheckoutPhaseState.PixReady) {
            item {
                PixPaymentModule(
                    payment = checkoutState.payment,
                    checkingStatus = checkoutState.checkingStatus,
                    remainingSeconds = remainingSeconds,
                    isExpired = isPixExpired,
                    onCopyCode = { code ->
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Pix Copia e Cola", code))
                        onShowMessage("Código Pix copiado!")
                    },
                    onOpenTicket = { url ->
                        openSafeUrl(context, url, onShowMessage)
                    },
                    onVerifyNow = {
                        onCheckPaymentStatus(checkoutState.payment.paymentId, "Pix")
                    },
                    onRegeneratePix = {
                        onGeneratePix(payerEmail)
                    }
                )
            }
        }

        if (checkoutState is CheckoutPhaseState.CheckoutProReady) {
            item {
                CheckoutProModule(
                    preference = checkoutState.preference,
                    useSandbox = isSandbox,
                    checkingStatus = checkoutState.checkingStatus,
                    manualPaymentId = manualPaymentId,
                    onManualPaymentIdChange = { manualPaymentId = it.filter(Char::isDigit).take(30) },
                    onOpenCheckout = { url ->
                        openSafeUrl(context, url, onShowMessage)
                    },
                    onVerifyPaymentId = {
                        if (manualPaymentId.isBlank()) {
                            onShowMessage("Informe o número do pagamento exibido pelo Mercado Pago.")
                        } else {
                            onCheckPaymentStatus(manualPaymentId, "Pagamento Online")
                        }
                    }
                )
            }
        }

        // Honest Manual Fallback (if user already invested externally or keys are not configured yet)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianOutlineSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Já investiu direto na sua corretora?",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Você também pode apenas registrar este valor no seu painel sem gerar cobrança no Mercado Pago.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedButton(
                        onClick = onRegisterManually,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("checkout_register_manual_button")
                    ) {
                        Text(
                            text = "Registrar aporte manualmente",
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun ContributionSummaryCard(draft: PendingContributionDraft) {
    val catColor = categoryColor(draft.category)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "RESUMO DO APORTE",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = FormatUtils.formatBrl(draft.amountCents),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = EmeraldBright
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = catColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = draft.category.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = catColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianSurfaceVariant
                ) {
                    Text(
                        text = draft.phase.badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (draft.note.isNotBlank()) {
                Text(
                    text = draft.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun MercadoPagoStatusBanner(
    configMode: MercadoPagoConfigMode,
    isSandbox: Boolean
) {
    val (bg, border, accent, message) = when (configMode) {
        MercadoPagoConfigMode.BACKEND_PROXY -> Quad(
            EmeraldContainer.copy(alpha = 0.55f),
            EmeraldPrimary.copy(alpha = 0.45f),
            EmeraldBright,
            "Conexão segura via servidor proxy configurada. Suas credenciais ficam fora do aplicativo."
        )
        MercadoPagoConfigMode.DIRECT_PROTOTYPE -> Quad(
            GoldContainer.copy(alpha = 0.55f),
            GoldSecondary.copy(alpha = 0.45f),
            GoldBright,
            if (isSandbox) {
                "Modo protótipo (credencial de teste Mercado Pago). Para produção, configure MERCADO_PAGO_BACKEND_URL."
            } else {
                "Conectado diretamente em modo protótipo. Para produção, prefira MERCADO_PAGO_BACKEND_URL."
            }
        )
        MercadoPagoConfigMode.NOT_CONFIGURED -> Quad(
            CyanContainer.copy(alpha = 0.55f),
            CyanTertiary.copy(alpha = 0.45f),
            CyanTertiary,
            "Para ativar cobranças reais, adicione MERCADO_PAGO_BACKEND_URL (recomendado) ou MERCADO_PAGO_ACCESS_TOKEN no painel Secrets do AI Studio."
        )
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mercadopago_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = configMode.displayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PixPaymentModule(
    payment: PixPaymentResult,
    checkingStatus: Boolean,
    remainingSeconds: Long,
    isExpired: Boolean,
    onCopyCode: (String) -> Unit,
    onOpenTicket: (String) -> Unit,
    onVerifyNow: () -> Unit,
    onRegeneratePix: () -> Unit
) {
    val qrBitmap = remember(payment.qrCodeBase64) { decodeBase64Bitmap(payment.qrCodeBase64) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (isExpired || payment.isRejected) CoralError.copy(alpha = 0.55f) else EmeraldPrimary.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pix_payment_module")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                        imageVector = if (isExpired || payment.isRejected) Icons.Filled.ErrorOutline else Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = if (isExpired || payment.isRejected) CoralError else GoldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            isExpired -> "Pix expirado"
                            payment.isRejected -> "Pagamento recusado"
                            payment.isApproved -> "Pagamento aprovado"
                            else -> "Aguardando pagamento Pix"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isExpired || payment.isRejected) CoralError else GoldBright
                    )
                }
                if (remainingSeconds >= 0L && !payment.isApproved && !payment.isRejected) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isExpired || remainingSeconds <= 60L) CoralContainer else GoldContainer.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = if (isExpired) "00:00" else "Expira em ${formatCountdown(remainingSeconds)}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isExpired || remainingSeconds <= 60L) CoralError else GoldBright,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("pix_countdown_badge")
                        )
                    }
                } else {
                    Text(
                        text = "#${payment.paymentId.takeLast(8)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }

            if (isExpired) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = CoralContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "O tempo limite deste QR Code acabou. Gere um novo código Pix para concluir seu aporte com segurança.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralError,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Button(
                    onClick = onRegeneratePix,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("regenerate_pix_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Gerar novo Pix", fontWeight = FontWeight.Bold)
                }
            } else {
                if (qrBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR Code Pix Mercado Pago",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                if (payment.qrCode.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = payment.qrCode,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Button(
                        onClick = { onCopyCode(payment.qrCode) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("copy_pix_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Copiar código Pix", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onVerifyNow,
                    enabled = !checkingStatus,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("verify_pix_button")
                ) {
                    if (checkingStatus) {
                        CircularProgressIndicator(
                            color = CyanTertiary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = CyanTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Verificar", color = CyanTertiary)
                }

                if (payment.ticketUrl.isNotBlank()) {
                    TextButton(
                        onClick = { onOpenTicket(payment.ticketUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Comprovante")
                    }
                }
            }

            Text(
                text = "A verificação também roda automaticamente a cada 8 segundos. Assim que aprovado, o aporte é registrado no seu painel.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CheckoutProModule(
    preference: CheckoutProResult,
    useSandbox: Boolean,
    checkingStatus: Boolean,
    manualPaymentId: String,
    onManualPaymentIdChange: (String) -> Unit,
    onOpenCheckout: (String) -> Unit,
    onVerifyPaymentId: () -> Unit
) {
    val checkoutUrl = preference.preferredCheckoutUrl(useSandbox)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, CyanTertiary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("checkout_pro_module")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Checkout Mercado Pago Pronto",
                style = MaterialTheme.typography.titleMedium,
                color = CyanTertiary
            )
            Text(
                text = "Preferência #${preference.preferenceId.takeLast(10)} criada. Abra o ambiente oficial do Mercado Pago para concluir com cartão, saldo ou boleto.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Button(
                onClick = { onOpenCheckout(checkoutUrl) },
                enabled = checkoutUrl.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanTertiary,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_mercadopago_checkout_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Abrir Checkout Mercado Pago", fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = manualPaymentId,
                onValueChange = onManualPaymentIdChange,
                label = { Text("ID do pagamento aprovado (opcional)") },
                placeholder = { Text("Ex: 1234567890") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = ObsidianOutline,
                    focusedLabelColor = EmeraldBright,
                    unfocusedLabelColor = TextSecondary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = onVerifyPaymentId,
                enabled = !checkingStatus,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("verify_checkout_pro_payment_button")
            ) {
                if (checkingStatus) {
                    CircularProgressIndicator(
                        color = EmeraldBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text("Confirmar pagamento por ID", color = EmeraldBright)
            }
        }
    }
}

@Composable
private fun ApprovedCard(
    draft: PendingContributionDraft,
    paymentId: String,
    methodLabel: String,
    onDone: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = EmeraldContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("checkout_approved_card")
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Pagamento aprovado",
                    tint = EmeraldBright,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text(
                text = "Aporte Confirmado!",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = FormatUtils.formatBrl(draft.amountCents),
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = EmeraldBright
            )
            Text(
                text = "Pagamento aprovado via Mercado Pago ($methodLabel) • #$paymentId. O valor já foi somado às suas metas!",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("checkout_done_button")
            ) {
                Text("Voltar para o Painel", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

private fun decodeBase64Bitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return try {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun formatCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun parseIso8601Millis(raw: String): Long? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed
        .replace(Regex("\\.\\d+(?=Z|[+-]\\d{2}:?\\d{2}$)"), "")
        .replace(Regex("Z$"), "+0000")
        .replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        sdf.parse(normalized)?.time
    } catch (_: Exception) {
        null
    }
}

private fun openSafeUrl(
    context: Context,
    rawUrl: String,
    onShowMessage: (String) -> Unit
) {
    if (!MercadoPagoRepository.isValidHttpsUrl(rawUrl)) {
        onShowMessage("Link de pagamento inválido.")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onShowMessage("Não foi possível abrir o navegador.")
    }
}
