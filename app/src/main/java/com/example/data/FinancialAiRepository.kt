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

data class AiAgentReport(
    val headline: String,
    val verdict: String,
    val bestScenarioName: String,
    val bestScenarioReason: String,
    val hiddenOpportunity: String,
    val weeklyMission: String,
    val riskAlert: String,
    val estimatedBoost: String,
    val tacticalTips: List<String>
)

data class MentorChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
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

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Manchete estratégica curta e impactante em português (até 75 caracteres)"),
            "verdict" to Schema.string(description = "Diagnóstico direto sobre os cenários simulados (2 a 3 frases)"),
            "bestScenarioName" to Schema.string(description = "Nome exato do melhor cenário recomendado"),
            "bestScenarioReason" to Schema.string(description = "Por que este cenário é o equilíbrio ideal (1 a 2 frases)"),
            "hiddenOpportunity" to Schema.string(description = "Alavanca pouco óbvia para antecipar a data (ex: 13º, investimento diário, juros compostos)"),
            "weeklyMission" to Schema.string(description = "Uma missão prática para os próximos 7 dias"),
            "riskAlert" to Schema.string(description = "Ponto de atenção ou risco que pode atrasar a data projetada"),
            "estimatedBoost" to Schema.string(description = "Ex: 'Antecipa em 4 meses' ou '+R$ 1.250 em juros'"),
            "tacticalTips" to Schema.array(
                items = Schema.string(),
                description = "Lista com exatamente 3 ações táticas curtas e acionáveis"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel, schema: Schema = adviceSchema, maxTokens: Int = 4096) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = maxTokens
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun buildChatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "Você é o Agente Mentor Financeiro do aplicativo Meta 10K — um estrategista brasileiro didático, criativo, encorajador e realista. " +
                "Seu papel é ajudar o investidor a atingir suas metas financeiras (ex: primeiros R$ 5.000 e depois R$ 10.000) com base em dados reais e simulações matemáticas. " +
                "Nunca dê promessas irreais de retorno garantido ou recomendação de compra de ativo específico de alto risco. " +
                "Foque em constância, juros compostos, reserva de emergência, diversificação gradual, 13º salário e hábitos práticos em reais (R$). " +
                "Responda sempre em português do Brasil."
        )
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW, adviceSchema, 4096),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL, adviceSchema, 4096),
            systemInstruction = systemPrompt
        )
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW, reportSchema, 6144),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL, reportSchema, 6144),
            systemInstruction = systemPrompt
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildChatConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildChatConfig(ThinkingLevel.MINIMAL),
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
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
            appendLine("- Total já investido: $totalStr ($contributionsCount investimentos registrados)")
            appendLine("- Meta Fase 1: $phaseOneStr | Meta Total (Fase 1 + 2027): $totalTargetStr")
            appendLine("- Situação atual: $phaseStatus | Falta para 100%: $remainingStr")
            appendLine("- Meta de investimento mensal planejada: $monthlyStr")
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

        val jsonString = runWithFallback(primaryModel, fallbackModel) { model ->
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
            actionStep = json.optString("actionStep", "Separe seu próximo investimento logo ao receber.").take(400),
            estimatedImpact = json.optString("estimatedImpact", "Acelera sua meta 2027").take(120),
            focusTopic = focusTopic
        )
    }

    suspend fun analyzeSimulationsWithAi(
        investorName: String,
        investorProfile: InvestorProfile,
        enabledCategories: List<AssetCategory>,
        simulationContextSummary: String
    ): AiAgentReport {
        val prompt = buildString {
            appendLine("Analise as simulações futuras reais deste investidor e entregue um relatório estratégico do Agente Mentor IA.")
            if (investorName.isNotBlank()) {
                appendLine("Nome do investidor: ${investorName.trim()}")
            }
            appendLine("Perfil de risco: ${investorProfile.displayName} (${investorProfile.description})")
            appendLine("Ativos preferidos: ${enabledCategories.joinToString(", ") { it.displayName }}")
            appendLine()
            appendLine("DADOS REAIS DO SIMULADOR:")
            appendLine(simulationContextSummary)
            appendLine()
            appendLine("Entregue insights concretos citando datas projetadas e valores em R$, com criatividade e foco prático.")
        }

        val jsonString = runWithFallback(primaryReportModel, fallbackReportModel) { model ->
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
            throw IllegalStateException("O agente IA retornou uma análise vazia. Tente novamente.")
        }

        val json = JSONObject(jsonString)
        val tipsArr = json.optJSONArray("tacticalTips")
        val tips = if (tipsArr != null) {
            (0 until tipsArr.length()).mapNotNull { idx ->
                tipsArr.optString(idx).trim().takeIf { it.isNotEmpty() }
            }.take(3)
        } else {
            emptyList()
        }

        return AiAgentReport(
            headline = json.optString("headline", "Estratégia para acelerar sua meta").take(120),
            verdict = json.optString("verdict", "").ifBlank {
                throw IllegalStateException("Relatório incompleto do agente.")
            }.take(800),
            bestScenarioName = json.optString("bestScenarioName", "Seu Plano").take(80),
            bestScenarioReason = json.optString("bestScenarioReason", "").take(400),
            hiddenOpportunity = json.optString("hiddenOpportunity", "").take(400),
            weeklyMission = json.optString("weeklyMission", "").take(300),
            riskAlert = json.optString("riskAlert", "").take(300),
            estimatedBoost = json.optString("estimatedBoost", "").take(100),
            tacticalTips = tips.ifEmpty { listOf("Automatize seu investimento mensal no início do mês.") }
        )
    }

    suspend fun chatWithMentorAgent(
        history: List<MentorChatMessage>,
        userMessage: String,
        simulationContextSummary: String,
        onPartialReply: (String) -> Unit
    ): String {
        val sdkHistory = history.takeLast(10).map { msg ->
            content(role = if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }
        val enrichedPrompt = buildString {
            appendLine("[Contexto atual do investidor e simulador — use se relevante, sem repetir tudo literalmente]")
            appendLine(simulationContextSummary)
            appendLine()
            appendLine("Pergunta do investidor: $userMessage")
            appendLine("(Responda de forma direta, humana, prática e concisa em português, usando números e datas reais do contexto acima.)")
        }

        val reply = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialReply(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (reply.isBlank()) {
            throw IllegalStateException("O agente não retornou resposta. Tente novamente.")
        }
        return reply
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
