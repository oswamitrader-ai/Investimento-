package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class GeneratedFinancialAdvice(
    val title: String,
    val summary: String,
    val actionStep: String,
    val estimatedImpact: String,
    val focusTopic: String
)

class FinancialAiRepository {
    private val adviceSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Título motivador e objetivo em português (até 80 caracteres)"),
            "summary" to Schema.string(description = "Análise personalizada e prática em português considerando o patrimônio e meta 2027 (2 a 3 frases)"),
            "actionStep" to Schema.string(description = "Um passo concreto e imediato que o usuário pode executar ainda esta semana"),
            "estimatedImpact" to Schema.string(description = "Impacto estimado curto, ex: '+R$ 5.000 em 11 meses' ou 'Antecipa a Fase 2 em 2 meses'")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = adviceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "Você é um mentor financeiro brasileiro didático, encorajador e realista. " +
                "Seu papel é ajudar o usuário a atingir primeiro R$ 5.000 investidos e depois mais R$ 5.000 ao longo de 2027 (totalizando R$ 10.000). " +
                "Nunca dê promessas irreais de retorno garantido ou recomendação de compra de ativo específico de alto risco. " +
                "Foque em constância, reserva de emergência, Tesouro Selic, CDBs de liquidez diária, diversificação gradual e hábitos práticos em reais (R$). " +
                "Responda sempre em português do Brasil."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generatePersonalizedTip(
        investorName: String,
        totalInvestedCents: Long,
        phaseOneTargetCents: Long,
        phaseTwoTargetCents: Long,
        monthlyGoalCents: Long,
        investorProfile: InvestorProfile,
        enabledCategories: List<AssetCategory>,
        topCategory: AssetCategory?,
        contributionsCount: Int,
        focusTopic: String,
        customQuestion: String
    ): GeneratedFinancialAdvice {
        val totalStr = FormatUtils.formatBrl(totalInvestedCents)
        val phaseOneStr = FormatUtils.formatBrl(phaseOneTargetCents)
        val totalTargetStr = FormatUtils.formatBrl(phaseOneTargetCents + phaseTwoTargetCents)
        val monthlyStr = FormatUtils.formatBrl(monthlyGoalCents)
        val remainingCents = ((phaseOneTargetCents + phaseTwoTargetCents) - totalInvestedCents).coerceAtLeast(0L)
        val remainingStr = FormatUtils.formatBrl(remainingCents)
        val phaseStatus = if (totalInvestedCents < phaseOneTargetCents) {
            "Ainda na Fase 1 (faltam ${FormatUtils.formatBrl(phaseOneTargetCents - totalInvestedCents)} para os primeiros R$ 5 mil)"
        } else {
            "Fase 1 concluída! Agora avançando na Fase 2 (meta 2027)"
        }

        val prompt = buildString {
            appendLine("Contexto financeiro atual do usuário:")
            if (investorName.isNotBlank()) {
                appendLine("- Nome do investidor: ${investorName.trim()}")
            }
            appendLine("- Total já investido: $totalStr ($contributionsCount aportes registrados)")
            appendLine("- Meta Fase 1: $phaseOneStr | Meta Total (Fase 1 + 2027): $totalTargetStr")
            appendLine("- Situação atual: $phaseStatus | Falta para 100%: $remainingStr")
            appendLine("- Meta de aporte mensal planejada: $monthlyStr")
            appendLine("- Perfil de investidor: ${investorProfile.displayName} (${investorProfile.description})")
            appendLine("- Tipos de investimento selecionados pelo usuário: ${enabledCategories.joinToString(", ") { it.displayName }}")
            appendLine("- Categoria mais usada até agora: ${topCategory?.displayName ?: "Ainda não iniciou"}")
            appendLine("- Tema escolhido pelo usuário: $focusTopic")
            if (customQuestion.isNotBlank()) {
                appendLine("- Dúvida ou objetivo específico do usuário: ${customQuestion.trim()}")
            }
            appendLine()
            appendLine("Gere UMA dica financeira altamente personalizada, motivadora e acionável para este momento exato.")
        }

        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("O mentor IA retornou uma resposta vazia. Tente novamente.")
        }

        val json = JSONObject(jsonString)
        return GeneratedFinancialAdvice(
            title = json.optString("title", "Consistência rumo aos R$ 10 mil").take(120),
            summary = json.optString("summary", "").ifBlank {
                throw IllegalStateException("Resposta incompleta do modelo.")
            }.take(800),
            actionStep = json.optString("actionStep", "Separe seu próximo aporte logo ao receber.").take(400),
            estimatedImpact = json.optString("estimatedImpact", "Acelera sua meta 2027").take(120),
            focusTopic = focusTopic
        )
    }

    private companion object {
        const val TAG = "FinancialAiRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
