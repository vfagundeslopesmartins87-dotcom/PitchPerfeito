package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class Pitch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val audience: String = "Criadores",
    val format: String = "Reels 45s",
    val durationLabel: String = "45s",
    val durationSeconds: Long = 45L,
    val tone: String = "Direto e prático",
    val problemAnswer: String = "",
    val offerAnswer: String = "",
    val hookText: String = "",
    val bodyText: String = "",
    val ctaText: String = "",
    val extraHooks: List<String> = emptyList(),
    val whatsappMessage: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(120),
        "audience" to audience.takeIf { it in ALLOWED_AUDIENCES }.orEmpty().ifEmpty { "Criadores" },
        "format" to format.trim().take(40).ifEmpty { "Reels 45s" },
        "durationLabel" to durationLabel.trim().take(20).ifEmpty { "45s" },
        "durationSeconds" to durationSeconds.coerceIn(10L, 300L),
        "tone" to tone.trim().take(40).ifEmpty { "Direto e prático" },
        "problemAnswer" to problemAnswer.trim().take(600),
        "offerAnswer" to offerAnswer.trim().take(400),
        "hookText" to hookText.trim().take(600),
        "bodyText" to bodyText.trim().take(2500),
        "ctaText" to ctaText.trim().take(600),
        "extraHooks" to extraHooks.take(10),
        "whatsappMessage" to whatsappMessage.trim().take(1500),
        "favorite" to favorite,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        const val MIN_DURATION_SECONDS = 10L
        const val MAX_DURATION_SECONDS = 300L
        val ALLOWED_AUDIENCES = listOf("Criadores", "Vendedores", "Startups")
        val FILTER_OPTIONS = listOf("Todos") + ALLOWED_AUDIENCES
        val DEFAULT_FORMATS = listOf("Reels 45s", "Reels 30s", "Áudio WhatsApp", "Pitch 60s")
        val DEFAULT_TONES = listOf("Direto e prático", "Provocador", "Consultivo", "Empático")
    }
}

enum class PitchSortColumn {
    TITLE,
    CATEGORY,
    DURATION,
    UPDATED_AT,
}

fun filterAndSortPitches(
    pitches: List<Pitch>,
    searchQuery: String,
    selectedCategory: String,
    favoritesOnly: Boolean,
    sortColumn: PitchSortColumn,
    sortAscending: Boolean,
): List<Pitch> {
    val query = searchQuery.trim().lowercase()
    val matched = pitches.filter { pitch ->
        val categoryOk = selectedCategory == "Todos" || pitch.audience == selectedCategory
        val favOk = !favoritesOnly || pitch.favorite
        val searchOk = query.isEmpty() ||
            pitch.title.lowercase().contains(query) ||
            pitch.audience.lowercase().contains(query) ||
            pitch.format.lowercase().contains(query) ||
            pitch.tone.lowercase().contains(query) ||
            pitch.hookText.lowercase().contains(query) ||
            pitch.bodyText.lowercase().contains(query) ||
            pitch.ctaText.lowercase().contains(query)
        categoryOk && favOk && searchOk
    }

    val sorted = when (sortColumn) {
        PitchSortColumn.TITLE -> matched.sortedBy { it.title.lowercase() }
        PitchSortColumn.CATEGORY -> matched.sortedBy { it.audience.lowercase() }
        PitchSortColumn.DURATION -> matched.sortedBy { it.durationSeconds }
        PitchSortColumn.UPDATED_AT -> matched.sortedBy {
            (it.updatedAt ?: it.createdAt)?.seconds ?: 0L
        }
    }
    return if (sortAscending) sorted else sorted.reversed()
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planTier: String = PLAN_FREE,
    val billingCycle: String = BILLING_MONTHLY,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val hasProAccess: Boolean
        get() = planTier == PLAN_PRO_TRIAL

    companion object {
        const val PLAN_FREE = "free"
        const val PLAN_PRO_TRIAL = "pro_trial"
        const val BILLING_MONTHLY = "monthly"
        const val BILLING_ANNUAL = "annual"
    }
}

data class PitchTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val audience: String,
    val format: String,
    val durationSeconds: Long,
    val tone: String,
    val problemPrefill: String,
    val offerPrefill: String,
)

data class PitchDraftRequest(
    val audience: String = "Criadores",
    val format: String = "Reels 45s",
    val durationSeconds: Long = 45L,
    val problemAnswer: String = "",
    val offerAnswer: String = "",
    val tone: String = "Direto e prático",
    val framework: String = "Padrão 3 blocos",
)

val DefaultPitchTemplates = listOf(
    PitchTemplate(
        id = "reels_sem_vender",
        title = "Reels de venda sem parecer vendedor",
        subtitle = "Gancho de curiosidade + prova + CTA",
        audience = "Criadores",
        format = "Reels 45s",
        durationSeconds = 45L,
        tone = "Direto e prático",
        problemPrefill = "Ajudo criadores e consultores a transformar conhecimento em vídeos curtos que vendem todos os dias",
        offerPrefill = "Mentoria Destrava com roteiro guiado em 15 minutos por dia e guia gratuito no direct",
    ),
    PitchTemplate(
        id = "followup_whatsapp",
        title = "Follow-up no WhatsApp",
        subtitle = "Mensagem curta para destravar orçamento",
        audience = "Vendedores",
        format = "Áudio WhatsApp",
        durationSeconds = 30L,
        tone = "Consultivo",
        problemPrefill = "Ajudo clínicas e prestadores de serviço a recuperar orçamentos parados sem parecer insistente",
        offerPrefill = "Diagnóstico rápido de 10 minutos com plano de ação pronto",
    ),
    PitchTemplate(
        id = "elevator_startup",
        title = "Pitch de elevador em 60s",
        subtitle = "Problema claro + solução + tração",
        audience = "Startups",
        format = "Pitch 60s",
        durationSeconds = 60L,
        tone = "Provocador",
        problemPrefill = "Pequenas empresas perdem até 40% dos leads por demorar horas para responder no WhatsApp",
        offerPrefill = "Automação de pré-atendimento com resposta em 12 segundos integrada ao CRM",
    ),
)
