package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.UUID

enum class CheckoutPaymentMethod(val label: String, val subtitle: String) {
    PIX("Pix", "QR Code e Copia e Cola com aprovação rápida"),
    CARD("Cartão", "Crédito ou débito no checkout seguro Mercado Pago"),
    BOLETO("Boleto", "Boleto bancário gerado no checkout seguro Mercado Pago")
}

enum class MercadoPagoConfigMode(val displayLabel: String) {
    BACKEND_PROXY("Conectado via servidor seguro"),
    DIRECT_PROTOTYPE("Conectado via token direto (protótipo)"),
    NOT_CONFIGURED("Aguardando configuração das chaves")
}

data class PendingContributionDraft(
    val amountCents: Long,
    val category: AssetCategory,
    val phase: GoalPhase,
    val note: String,
    val investedDateMillis: Long,
    val progressiveDepositNumber: Int? = null,
    val monthlyPlanKey: String? = null
)

data class PixPaymentResult(
    val paymentId: String,
    val status: String,
    val statusDetail: String,
    val qrCode: String,
    val qrCodeBase64: String,
    val ticketUrl: String,
    val expiresAt: String
) {
    val isApproved: Boolean get() = status.equals("approved", ignoreCase = true)
    val isRejected: Boolean
        get() = status.equals("rejected", ignoreCase = true) ||
            status.equals("cancelled", ignoreCase = true)
}

data class CheckoutProResult(
    val preferenceId: String,
    val initPoint: String,
    val sandboxInitPoint: String
) {
    fun preferredCheckoutUrl(useSandbox: Boolean = false): String {
        val primary = if (useSandbox) sandboxInitPoint else initPoint
        val fallback = if (useSandbox) initPoint else sandboxInitPoint
        return primary.ifBlank { fallback }
    }
}

data class PaymentStatusResult(
    val paymentId: String,
    val status: String,
    val statusDetail: String
) {
    val isApproved: Boolean get() = status.equals("approved", ignoreCase = true)
    val isRejected: Boolean
        get() = status.equals("rejected", ignoreCase = true) ||
            status.equals("cancelled", ignoreCase = true)
}

class MercadoPagoRepository {

    private val rawAccessToken: String
        get() = sanitizeConfigValue(BuildConfig.MERCADO_PAGO_ACCESS_TOKEN)

    private val rawBackendUrl: String
        get() = sanitizeConfigValue(BuildConfig.MERCADO_PAGO_BACKEND_URL)
            .trimEnd('/')

    private val rawPublicKey: String
        get() = sanitizeConfigValue(BuildConfig.MERCADO_PAGO_PUBLIC_KEY)

    val configMode: MercadoPagoConfigMode
        get() = when {
            isValidHttpsUrl(rawBackendUrl) -> MercadoPagoConfigMode.BACKEND_PROXY
            rawAccessToken.isNotBlank() -> MercadoPagoConfigMode.DIRECT_PROTOTYPE
            else -> MercadoPagoConfigMode.NOT_CONFIGURED
        }

    val isSandboxToken: Boolean
        get() = rawAccessToken.startsWith("TEST-", ignoreCase = true) ||
            rawPublicKey.startsWith("TEST-", ignoreCase = true)

    suspend fun createPixPayment(
        draft: PendingContributionDraft,
        payerEmail: String,
        investorName: String
    ): Result<PixPaymentResult> = withContext(Dispatchers.IO) {
        try {
            require(draft.amountCents in 100L..1_000_000_000L) {
                "O valor mínimo para depósito via Pix é R$ 1,00."
            }
            val cleanEmail = payerEmail.trim()
            require(isValidEmail(cleanEmail)) {
                "Informe um e-mail válido para gerar o Pix."
            }

            val transactionAmount = draft.amountCents / 100.0
            val description = buildDescription(draft)
            val externalRef = "meta10k_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"

            val json = when (configMode) {
                MercadoPagoConfigMode.BACKEND_PROXY -> {
                    val body = JSONObject().apply {
                        put("amountCents", draft.amountCents)
                        put("description", description)
                        put("payerEmail", cleanEmail)
                        put("payerName", investorName.trim().take(60))
                        put("externalReference", externalRef)
                    }
                    executeRequest(
                        url = "$rawBackendUrl/mercadopago/pix",
                        method = "POST",
                        body = body.toString(),
                        headers = mapOf("Content-Type" to "application/json")
                    )
                }
                MercadoPagoConfigMode.DIRECT_PROTOTYPE -> {
                    val body = JSONObject().apply {
                        put("transaction_amount", transactionAmount)
                        put("description", description)
                        put("payment_method_id", "pix")
                        put("external_reference", externalRef)
                        put(
                            "payer",
                            JSONObject().apply {
                                put("email", cleanEmail)
                                if (investorName.isNotBlank()) {
                                    put("first_name", investorName.trim().take(40))
                                }
                            }
                        )
                    }
                    executeRequest(
                        url = "$MP_API_BASE/v1/payments",
                        method = "POST",
                        body = body.toString(),
                        headers = mapOf(
                            "Content-Type" to "application/json",
                            "Authorization" to "Bearer $rawAccessToken",
                            "X-Idempotency-Key" to UUID.randomUUID().toString()
                        )
                    )
                }
                MercadoPagoConfigMode.NOT_CONFIGURED -> {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Mercado Pago ainda não configurado. Adicione MERCADO_PAGO_BACKEND_URL ou MERCADO_PAGO_ACCESS_TOKEN no painel Secrets do AI Studio."
                        )
                    )
                }
            }

            Result.success(parsePixResponse(json))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(cleanErrorMessage(e)))
        }
    }

    suspend fun createCheckoutPreference(
        draft: PendingContributionDraft,
        payerEmail: String
    ): Result<CheckoutProResult> = withContext(Dispatchers.IO) {
        try {
            require(draft.amountCents in 100L..1_000_000_000L) {
                "O valor mínimo para pagamento online é R$ 1,00."
            }
            val cleanEmail = payerEmail.trim()
            val transactionAmount = draft.amountCents / 100.0
            val description = buildDescription(draft)
            val externalRef = "meta10k_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"

            val json = when (configMode) {
                MercadoPagoConfigMode.BACKEND_PROXY -> {
                    val body = JSONObject().apply {
                        put("amountCents", draft.amountCents)
                        put("description", description)
                        if (isValidEmail(cleanEmail)) put("payerEmail", cleanEmail)
                        put("externalReference", externalRef)
                        put("backUrl", CHECKOUT_RETURN_DEEP_LINK)
                    }
                    executeRequest(
                        url = "$rawBackendUrl/mercadopago/preference",
                        method = "POST",
                        body = body.toString(),
                        headers = mapOf("Content-Type" to "application/json")
                    )
                }
                MercadoPagoConfigMode.DIRECT_PROTOTYPE -> {
                    val item = JSONObject().apply {
                        put("id", draft.category.name)
                        put("title", description)
                        put("quantity", 1)
                        put("currency_id", "BRL")
                        put("unit_price", transactionAmount)
                    }
                    val backUrls = JSONObject().apply {
                        put("success", CHECKOUT_RETURN_DEEP_LINK)
                        put("failure", CHECKOUT_RETURN_DEEP_LINK)
                        put("pending", CHECKOUT_RETURN_DEEP_LINK)
                    }
                    val body = JSONObject().apply {
                        put("items", JSONArray().put(item))
                        put("external_reference", externalRef)
                        put("statement_descriptor", "META10K")
                        put("back_urls", backUrls)
                        put("auto_return", "approved")
                        if (isValidEmail(cleanEmail)) {
                            put("payer", JSONObject().put("email", cleanEmail))
                        }
                    }
                    executeRequest(
                        url = "$MP_API_BASE/checkout/preferences",
                        method = "POST",
                        body = body.toString(),
                        headers = mapOf(
                            "Content-Type" to "application/json",
                            "Authorization" to "Bearer $rawAccessToken",
                            "X-Idempotency-Key" to UUID.randomUUID().toString()
                        )
                    )
                }
                MercadoPagoConfigMode.NOT_CONFIGURED -> {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "Mercado Pago ainda não configurado. Adicione MERCADO_PAGO_BACKEND_URL ou MERCADO_PAGO_ACCESS_TOKEN no painel Secrets do AI Studio."
                        )
                    )
                }
            }

            val prefId = json.optString("preferenceId").ifBlank { json.optString("id") }
            val initPoint = json.optString("initPoint").ifBlank { json.optString("init_point") }
            val sandboxPoint = json.optString("sandboxInitPoint")
                .ifBlank { json.optString("sandbox_init_point") }

            val safeInit = initPoint.takeIf { isAllowedMercadoPagoCheckoutUrl(it) }.orEmpty()
            val safeSandbox = sandboxPoint.takeIf { isAllowedMercadoPagoCheckoutUrl(it) }.orEmpty()

            if (safeInit.isBlank() && safeSandbox.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Resposta do Mercado Pago não trouxe um link de checkout válido.")
                )
            }

            Result.success(
                CheckoutProResult(
                    preferenceId = prefId,
                    initPoint = safeInit,
                    sandboxInitPoint = safeSandbox
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(cleanErrorMessage(e)))
        }
    }

    suspend fun fetchPaymentStatus(paymentId: String): Result<PaymentStatusResult> =
        withContext(Dispatchers.IO) {
            try {
                val safeId = paymentId.trim()
                require(Regex("^[0-9]{1,30}$").matches(safeId)) {
                    "ID de pagamento inválido."
                }

                val json = when (configMode) {
                    MercadoPagoConfigMode.BACKEND_PROXY -> {
                        executeRequest(
                            url = "$rawBackendUrl/mercadopago/status?paymentId=$safeId",
                            method = "GET",
                            body = null,
                            headers = emptyMap()
                        )
                    }
                    MercadoPagoConfigMode.DIRECT_PROTOTYPE -> {
                        executeRequest(
                            url = "$MP_API_BASE/v1/payments/$safeId",
                            method = "GET",
                            body = null,
                            headers = mapOf("Authorization" to "Bearer $rawAccessToken")
                        )
                    }
                    MercadoPagoConfigMode.NOT_CONFIGURED -> {
                        return@withContext Result.failure(
                            IllegalStateException("Mercado Pago ainda não configurado.")
                        )
                    }
                }

                Result.success(
                    PaymentStatusResult(
                        paymentId = json.optString("paymentId").ifBlank { json.optString("id", safeId) },
                        status = json.optString("status", "pending"),
                        statusDetail = json.optString("statusDetail").ifBlank { json.optString("status_detail") }
                    )
                )
            } catch (e: Exception) {
                Result.failure(IllegalStateException(cleanErrorMessage(e)))
            }
        }

    private fun parsePixResponse(json: JSONObject): PixPaymentResult {
        // Supports both proxy normalized format and raw Mercado Pago /v1/payments response
        val poi = json.optJSONObject("point_of_interaction")
        val txData = poi?.optJSONObject("transaction_data")

        val paymentId = json.optString("paymentId").ifBlank { json.optString("id") }
        val status = json.optString("status", "pending")
        val statusDetail = json.optString("statusDetail").ifBlank { json.optString("status_detail") }
        val qrCode = json.optString("qrCode").ifBlank { txData?.optString("qr_code").orEmpty() }
        val qrCodeBase64 = json.optString("qrCodeBase64")
            .ifBlank { txData?.optString("qr_code_base64").orEmpty() }
        val rawTicket = json.optString("ticketUrl").ifBlank { txData?.optString("ticket_url").orEmpty() }
        val ticketUrl = rawTicket.takeIf { isValidHttpsUrl(it) }.orEmpty()
        val expiresAt = json.optString("expiresAt").ifBlank { json.optString("date_of_expiration") }

        require(paymentId.isNotBlank()) { "Não foi possível obter o ID da cobrança Pix." }
        return PixPaymentResult(
            paymentId = paymentId,
            status = status,
            statusDetail = statusDetail,
            qrCode = qrCode,
            qrCodeBase64 = qrCodeBase64,
            ticketUrl = ticketUrl,
            expiresAt = expiresAt
        )
    }

    private fun executeRequest(
        url: String,
        method: String,
        body: String?,
        headers: Map<String, String>
    ): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            useCaches = false
            doInput = true
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
            if (body != null) {
                doOutput = true
            }
        }
        try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(body)
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let {
                BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                val parsedMsg = try {
                    val errJson = JSONObject(text)
                    errJson.optString("message")
                        .ifBlank { errJson.optString("error") }
                } catch (_: Exception) {
                    ""
                }
                throw IllegalStateException(
                    parsedMsg.ifBlank { "Erro HTTP $code ao conectar com o Mercado Pago." }
                )
            }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun buildDescription(draft: PendingContributionDraft): String {
        val base = "Investimento Meta 10K - ${draft.category.shortName}"
        return if (draft.note.isNotBlank()) {
            "$base (${draft.note.trim()})".take(80)
        } else {
            base.take(80)
        }
    }

    private fun cleanErrorMessage(e: Exception): String {
        val msg = e.localizedMessage?.trim().orEmpty()
        return if (msg.isNotBlank()) msg.take(180) else "Falha ao comunicar com o Mercado Pago."
    }

    companion object {
        private const val MP_API_BASE = "https://api.mercadopago.com"
        const val CHECKOUT_RETURN_DEEP_LINK = "meta10k://checkout/retorno"

        fun sanitizeConfigValue(raw: String?): String {
            val v = raw?.trim().orEmpty()
            return if (v.isEmpty() || v.contains("_DEFAULT_VALUE", ignoreCase = true)) "" else v
        }

        fun isValidEmail(email: String): Boolean =
            Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim())

        fun isValidHttpsUrl(url: String): Boolean = try {
            val uri = URI(url)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }

        fun isAllowedMercadoPagoCheckoutUrl(url: String): Boolean = try {
            val uri = URI(url)
            val host = uri.host?.lowercase().orEmpty()
            uri.scheme.equals("https", ignoreCase = true) && (
                host == "mercadopago.com" ||
                    host == "mercadopago.com.br" ||
                    host.endsWith(".mercadopago.com") ||
                    host.endsWith(".mercadopago.com.br")
                )
        } catch (_: Exception) {
            false
        }
    }
}
