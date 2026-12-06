package com.example.data

import android.util.Log
import com.example.model.Pitch
import com.example.model.PitchDraftRequest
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

class PitchAiRepository {

    private val pitchSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Título curto e memorável do pitch em até 50 caracteres"),
            "durationSeconds" to Schema.integer(description = "Duração estimada da fala em segundos (entre 20 e 90)"),
            "hookText" to Schema.string(description = "Gancho inicial de 0 a 3 segundos que prende atenção imediata"),
            "bodyText" to Schema.string(description = "Desenvolvimento direto do problema, método/oferta e prova"),
            "ctaText" to Schema.string(description = "Chamada para ação clara e prática no final"),
            "extraHooks" to Schema.array(
                items = Schema.string(),
                description = "Lista com variações de ganchos virais no formato 'Tipo • Texto do gancho'"
            ),
            "whatsappMessage" to Schema.string(description = "Versão curta, humana e pronta para copiar e enviar no WhatsApp"),
        )
    )

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = pitchSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            """
            Você é o diretor criativo do PitchPerfeito, especialista em roteiros de pitch em Português do Brasil.
            Seu tom é direto, prático, humano e persuasivo — sem jargões corporativos nem clichês robóticos de IA.
            Regras:
            - Escreva sempre em Português do Brasil natural e falado (fácil de ler em teleprompter).
            - O gancho (hookText) deve prender atenção nos primeiros 3 segundos com contraste, curiosidade ou dor real.
            - O desenvolvimento (bodyText) deve ser fluido, concreto e respeitar a duração alvo.
            - A chamada para ação (ctaText) deve pedir um próximo passo simples e específico.
            - A mensagem de WhatsApp (whatsappMessage) deve soar como uma pessoa real mandando mensagem direta, sem parecer spam.
            - Em extraHooks, entregue variações curtas usando o formato "Tipo • Texto do gancho" (ex: "Contraste • ...").
            """.trimIndent()
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generatePitch(
        userId: String,
        request: PitchDraftRequest,
        isPro: Boolean,
    ): Pitch {
        val hookCount = if (isPro) 8 else 3
        val frameworkInstruction = if (isPro) request.framework else "Padrão 3 blocos"

        val prompt = """
            Crie um pitch completo para o seguinte contexto:
            - Público/perfil do criador: ${request.audience}
            - Formato e duração alvo: ${request.format} (${request.durationSeconds} segundos)
            - Estrutura narrativa: $frameworkInstruction
            - Tom da fala: ${request.tone}
            - Problema que resolve e para quem: ${request.problemAnswer}
            - Oferta, diferencial e objetivo do CTA: ${request.offerAnswer}
            - Quantidade de ganchos extras em extraHooks: exatamente $hookCount itens.
        """.trimIndent()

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
            throw IllegalStateException("A IA retornou uma resposta vazia. Tente novamente.")
        }

        val json = JSONObject(jsonString)
        val durationSec = json.optLong("durationSeconds", request.durationSeconds).coerceIn(15L, 180L)
        val hooksArray = json.optJSONArray("extraHooks")
        val parsedHooks = buildList {
            if (hooksArray != null) {
                for (i in 0 until minOf(hooksArray.length(), 10)) {
                    val item = hooksArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        return Pitch(
            userId = userId,
            title = json.getString("title").trim().take(120),
            audience = request.audience,
            format = request.format,
            durationLabel = "${durationSec}s",
            durationSeconds = durationSec,
            tone = request.tone,
            problemAnswer = request.problemAnswer.trim().take(600),
            offerAnswer = request.offerAnswer.trim().take(400),
            hookText = json.getString("hookText").trim().take(600),
            bodyText = json.getString("bodyText").trim().take(2500),
            ctaText = json.getString("ctaText").trim().take(600),
            extraHooks = parsedHooks,
            whatsappMessage = json.getString("whatsappMessage").trim().take(1500),
            favorite = false,
        )
    }

    suspend fun regeneratePitch(
        existing: Pitch,
        isPro: Boolean,
    ): Pitch {
        val hookCount = if (isPro) 8 else 3
        val prompt = """
            Reescreva este pitch com um novo ângulo criativo e ganchos inéditos, mantendo o mesmo negócio:
            - Título atual: ${existing.title}
            - Perfil: ${existing.audience}
            - Formato: ${existing.format} (${existing.durationSeconds} segundos)
            - Tom: ${existing.tone}
            - Problema e público: ${existing.problemAnswer}
            - Oferta e objetivo: ${existing.offerAnswer}
            - Gancho anterior (evite repetir igual): ${existing.hookText}
            - Quantidade de ganchos extras em extraHooks: exatamente $hookCount itens.
        """.trimIndent()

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
            throw IllegalStateException("A IA retornou uma resposta vazia ao regenerar.")
        }

        val json = JSONObject(jsonString)
        val durationSec = json.optLong("durationSeconds", existing.durationSeconds).coerceIn(15L, 180L)
        val hooksArray = json.optJSONArray("extraHooks")
        val parsedHooks = buildList {
            if (hooksArray != null) {
                for (i in 0 until minOf(hooksArray.length(), 10)) {
                    val item = hooksArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }

        return existing.copy(
            title = json.getString("title").trim().take(120),
            durationLabel = "${durationSec}s",
            durationSeconds = durationSec,
            hookText = json.getString("hookText").trim().take(600),
            bodyText = json.getString("bodyText").trim().take(2500),
            ctaText = json.getString("ctaText").trim().take(600),
            extraHooks = parsedHooks,
            whatsappMessage = json.getString("whatsappMessage").trim().take(1500),
        )
    }

    private companion object {
        const val TAG = "PitchAiRepo"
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
            "deadline exceeded",
        )
    }
}
