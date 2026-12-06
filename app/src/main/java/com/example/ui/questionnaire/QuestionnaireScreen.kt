package com.example.ui.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PitchDraftRequest
import com.example.ui.AiActionState
import com.example.ui.theme.MonoMetricsStyle

private val Audiences = listOf("Criadores", "Vendedores", "Startups")
private val Formats = listOf(
    "Reels 45s" to 45L,
    "Reels 30s" to 30L,
    "Áudio WhatsApp" to 30L,
    "Pitch 60s" to 60L,
)
private val ProblemSuggestions = listOf(
    "Sem gastar com anúncios",
    "Em 15 min por dia",
    "Para iniciantes",
)
private val OfferSuggestions = listOf(
    "Guia gratuito no direct",
    "Diagnóstico de 10 min",
    "Demonstração ao vivo",
)
private val Tones = listOf("Direto e prático", "Provocador", "Consultivo", "Empático")
private val Frameworks = listOf(
    "Padrão 3 blocos" to false,
    "AIDA (Atenção, Interesse, Desejo, Ação)" to true,
    "PAS (Problema, Agitação, Solução)" to true,
    "Storytelling" to true,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionnaireScreen(
    draft: PitchDraftRequest,
    aiActionState: AiActionState,
    isPro: Boolean,
    savedPitchCount: Int,
    onUpdateDraft: ((PitchDraftRequest) -> PitchDraftRequest) -> Unit,
    onClearAiError: () -> Unit,
    onGeneratePitch: () -> Unit,
    onActivateProTrial: () -> Unit,
    onOpenPlans: () -> Unit,
    onBack: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(if (draft.problemAnswer.isNotBlank()) 2 else 1) }
    var showFreeLimitDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (step > 1) {
            step -= 1
        } else {
            onBack()
        }
    }

    val canAdvance = when (step) {
        1 -> draft.audience.isNotBlank() && draft.format.isNotBlank()
        2 -> draft.problemAnswer.trim().length >= 6
        3 -> draft.offerAnswer.trim().length >= 4
        else -> draft.tone.isNotBlank()
    }

    val isGenerating = aiActionState is AiActionState.Generating

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        IconButton(
                            onClick = {
                                if (step > 1) step -= 1 else onBack()
                            },
                            enabled = !isGenerating,
                            modifier = Modifier.size(40.dp).testTag("questionnaire_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Text(
                        text = "Passo $step de 4",
                        style = MonoMetricsStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(modifier = Modifier.size(40.dp))
                }

                LinearProgressIndicator(
                    progress = { step / 4f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.imePadding(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = {
                            onClearAiError()
                            if (step < 4) {
                                step += 1
                            } else {
                                if (!isPro && savedPitchCount >= 3) {
                                    showFreeLimitDialog = true
                                } else {
                                    onGeneratePitch()
                                }
                            }
                        },
                        enabled = canAdvance && !isGenerating,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .widthIn(max = 552.dp)
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("questionnaire_next_or_generate_button"),
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = (aiActionState as AiActionState.Generating).message,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            if (step == 4) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (step < 4) "Continuar" else "Gerar pitch agora",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (step < 4) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                if (step > 1) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isGenerating) { step = 1 },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "${draft.audience} • ${draft.format}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = "Editar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                if (aiActionState is AiActionState.Error) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Text(
                            text = aiActionState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                AnimatedContent(targetState = step, label = "questionnaire_step") { currentStep ->
                    when (currentStep) {
                        1 -> StepOneAudienceFormat(
                            draft = draft,
                            onUpdateDraft = onUpdateDraft,
                        )
                        2 -> StepTwoProblem(
                            draft = draft,
                            onUpdateDraft = onUpdateDraft,
                        )
                        3 -> StepThreeOffer(
                            draft = draft,
                            onUpdateDraft = onUpdateDraft,
                        )
                        else -> StepFourToneAndStructure(
                            draft = draft,
                            isPro = isPro,
                            onUpdateDraft = onUpdateDraft,
                            onOpenPlans = onOpenPlans,
                        )
                    }
                }
            }
        }
    }

    if (showFreeLimitDialog) {
        AlertDialog(
            onDismissRequest = { showFreeLimitDialog = false },
            title = {
                Text(
                    text = "Limite do plano gratuito",
                    style = MaterialTheme.typography.headlineLarge,
                )
            },
            text = {
                Text(
                    text = "Você já salvou $savedPitchCount pitches no plano gratuito (limite de 3). Ative o teste Pro gratuito para criar pitches ilimitados com estruturas AIDA, PAS e Storytelling.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFreeLimitDialog = false
                        onActivateProTrial()
                        onGeneratePitch()
                    },
                    shape = CircleShape,
                ) {
                    Text("Ativar Pro grátis")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFreeLimitDialog = false }) {
                    Text("Agora não")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepOneAudienceFormat(
    draft: PitchDraftRequest,
    onUpdateDraft: ((PitchDraftRequest) -> PitchDraftRequest) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Para quem você vai falar?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Escolha seu perfil e o formato ideal para ajustar ritmo, gancho e duração.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Seu perfil",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Audiences.forEach { audience ->
                    SelectablePill(
                        label = audience,
                        selected = draft.audience == audience,
                        onClick = { onUpdateDraft { it.copy(audience = audience) } },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Formato e tempo",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Formats.forEach { (formatLabel, duration) ->
                    SelectablePill(
                        label = formatLabel,
                        selected = draft.format == formatLabel,
                        onClick = {
                            onUpdateDraft {
                                it.copy(format = formatLabel, durationSeconds = duration)
                            }
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepTwoProblem(
    draft: PitchDraftRequest,
    onUpdateDraft: ((PitchDraftRequest) -> PitchDraftRequest) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Qual problema você resolve e para quem?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "A IA usa isso para criar um gancho específico que chama atenção nos 3 primeiros segundos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Sua resposta",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = draft.problemAnswer,
                onValueChange = { value ->
                    if (value.length <= 600) {
                        onUpdateDraft { it.copy(problemAnswer = value) }
                    }
                },
                placeholder = {
                    Text("Ex: Ajudo dentistas a lotar a agenda com anúncios simples no Instagram, sem depender de indicação.")
                },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("problem_answer_input"),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Sugestões rápidas para completar",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProblemSuggestions.forEach { suggestion ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val updated = if (draft.problemAnswer.isBlank()) {
                                    suggestion
                                } else {
                                    "${draft.problemAnswer.trim()} (${suggestion.lowercase()})"
                                }
                                onUpdateDraft { it.copy(problemAnswer = updated.take(600)) }
                            }
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = "+ $suggestion",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepThreeOffer(
    draft: PitchDraftRequest,
    onUpdateDraft: ((PitchDraftRequest) -> PitchDraftRequest) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "O que você oferece e qual próximo passo?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Explique sua solução ou diferencial em uma frase e o que a pessoa deve fazer no final.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Sua oferta e CTA",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = draft.offerAnswer,
                onValueChange = { value ->
                    if (value.length <= 400) {
                        onUpdateDraft { it.copy(offerAnswer = value) }
                    }
                },
                placeholder = {
                    Text("Ex: Mentoria em 3 passos com acompanhamento diário. Quero que comentem PITCH para receber o guia.")
                },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offer_answer_input"),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Ideias de chamada para ação",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OfferSuggestions.forEach { suggestion ->
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                val updated = if (draft.offerAnswer.isBlank()) {
                                    suggestion
                                } else {
                                    "${draft.offerAnswer.trim()} — $suggestion"
                                }
                                onUpdateDraft { it.copy(offerAnswer = updated.take(400)) }
                            }
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = "+ $suggestion",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepFourToneAndStructure(
    draft: PitchDraftRequest,
    isPro: Boolean,
    onUpdateDraft: ((PitchDraftRequest) -> PitchDraftRequest) -> Unit,
    onOpenPlans: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Como você quer soar na hora de falar?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Escolha o tom da fala e a estrutura narrativa do roteiro.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Tom da fala",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Tones.forEach { tone ->
                    SelectablePill(
                        label = tone,
                        selected = draft.tone == tone,
                        onClick = { onUpdateDraft { it.copy(tone = tone) } },
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Estrutura do roteiro",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Frameworks.forEach { (frameworkName, requiresPro) ->
                    val locked = requiresPro && !isPro
                    val selected = draft.framework == frameworkName
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (locked) {
                                    onOpenPlans()
                                } else {
                                    onUpdateDraft { it.copy(framework = frameworkName) }
                                }
                            }
                            .minimumInteractiveComponentSize(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = frameworkName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (locked) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Recurso Pro",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Pro",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}
