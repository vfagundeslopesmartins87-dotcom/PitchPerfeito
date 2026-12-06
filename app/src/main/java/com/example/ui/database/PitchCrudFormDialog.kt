package com.example.ui.database

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.Pitch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PitchCrudFormDialog(
    initialPitch: Pitch?,
    onDismiss: () -> Unit,
    onSubmit: (Pitch, onComplete: (Boolean, String?) -> Unit) -> Unit,
) {
    val isEditing = initialPitch != null

    var title by remember(initialPitch) { mutableStateOf(initialPitch?.title.orEmpty()) }
    var audience by remember(initialPitch) { mutableStateOf(initialPitch?.audience ?: "Criadores") }
    var format by remember(initialPitch) { mutableStateOf(initialPitch?.format ?: "Reels 45s") }
    var durationText by remember(initialPitch) {
        mutableStateOf((initialPitch?.durationSeconds ?: 45L).toString())
    }
    var tone by remember(initialPitch) { mutableStateOf(initialPitch?.tone ?: "Direto e prático") }
    var problemAnswer by remember(initialPitch) { mutableStateOf(initialPitch?.problemAnswer.orEmpty()) }
    var offerAnswer by remember(initialPitch) { mutableStateOf(initialPitch?.offerAnswer.orEmpty()) }
    var hookText by remember(initialPitch) { mutableStateOf(initialPitch?.hookText.orEmpty()) }
    var bodyText by remember(initialPitch) { mutableStateOf(initialPitch?.bodyText.orEmpty()) }
    var ctaText by remember(initialPitch) { mutableStateOf(initialPitch?.ctaText.orEmpty()) }
    var extraHooksText by remember(initialPitch) {
        mutableStateOf(initialPitch?.extraHooks?.joinToString("\n").orEmpty())
    }
    var whatsappMessage by remember(initialPitch) { mutableStateOf(initialPitch?.whatsappMessage.orEmpty()) }
    var favorite by remember(initialPitch) { mutableStateOf(initialPitch?.favorite ?: false) }

    var validationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .imePadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Editar registro" else "Novo registro",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (isEditing) {
                                "Atualize qualquer campo do pitch no banco de dados."
                            } else {
                                "Preencha os campos para salvar um novo pitch."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        modifier = Modifier.testTag("crud_form_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Fechar formulário",
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Scrollable form body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!validationError.isNullOrBlank()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Text(
                                text = validationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    FormTextField(
                        label = "Título *",
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        placeholder = "Ex: Mentoria Destrava Conteúdo",
                        singleLine = true,
                        testTag = "crud_title_input",
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Categoria *",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Pitch.ALLOWED_AUDIENCES.forEach { item ->
                                val selected = audience == item
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = if (selected) null else BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { audience = item }
                                        .minimumInteractiveComponentSize()
                                        .testTag("crud_audience_$item"),
                                ) {
                                    Text(
                                        text = item,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FormTextField(
                            label = "Formato *",
                            value = format,
                            onValueChange = { if (it.length <= 40) format = it },
                            placeholder = "Reels 45s",
                            singleLine = true,
                            testTag = "crud_format_input",
                            modifier = Modifier.weight(1.4f),
                        )
                        FormTextField(
                            label = "Duração (s) *",
                            value = durationText,
                            onValueChange = { input ->
                                if (input.length <= 3 && input.all { it.isDigit() }) {
                                    durationText = input
                                }
                            },
                            placeholder = "45",
                            singleLine = true,
                            keyboardType = KeyboardType.Number,
                            testTag = "crud_duration_input",
                            modifier = Modifier.weight(0.9f),
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Pitch.DEFAULT_FORMATS.forEach { preset ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { format = preset },
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    FormTextField(
                        label = "Tom da fala *",
                        value = tone,
                        onValueChange = { if (it.length <= 40) tone = it },
                        placeholder = "Direto e prático",
                        singleLine = true,
                        testTag = "crud_tone_input",
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Pitch.DEFAULT_TONES.forEach { preset ->
                            Surface(
                                shape = CircleShape,
                                color = if (tone == preset) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { tone = preset },
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    FormTextField(
                        label = "Problema e público-alvo *",
                        value = problemAnswer,
                        onValueChange = { if (it.length <= 600) problemAnswer = it },
                        placeholder = "Qual dor resolve e para quem",
                        minLines = 2,
                        testTag = "crud_problem_input",
                    )

                    FormTextField(
                        label = "Oferta / diferencial *",
                        value = offerAnswer,
                        onValueChange = { if (it.length <= 400) offerAnswer = it },
                        placeholder = "Sua solução e próximo passo",
                        minLines = 2,
                        testTag = "crud_offer_input",
                    )

                    FormTextField(
                        label = "Gancho viral (0–3s) *",
                        value = hookText,
                        onValueChange = { if (it.length <= 600) hookText = it },
                        placeholder = "Frase de abertura que prende atenção",
                        minLines = 2,
                        testTag = "crud_hook_input",
                    )

                    FormTextField(
                        label = "Desenvolvimento do roteiro *",
                        value = bodyText,
                        onValueChange = { if (it.length <= 2500) bodyText = it },
                        placeholder = "Corpo principal do pitch",
                        minLines = 3,
                        testTag = "crud_body_input",
                    )

                    FormTextField(
                        label = "Chamada para ação (CTA) *",
                        value = ctaText,
                        onValueChange = { if (it.length <= 600) ctaText = it },
                        placeholder = "Ex: Comenta PITCH aqui embaixo",
                        minLines = 2,
                        testTag = "crud_cta_input",
                    )

                    FormTextField(
                        label = "Ganchos extras (opcional, 1 por linha)",
                        value = extraHooksText,
                        onValueChange = { if (it.length <= 1500) extraHooksText = it },
                        placeholder = "Ex: Contraste • Pare de postar sem estratégia",
                        minLines = 2,
                        testTag = "crud_extra_hooks_input",
                    )

                    FormTextField(
                        label = "Mensagem para WhatsApp *",
                        value = whatsappMessage,
                        onValueChange = { if (it.length <= 1500) whatsappMessage = it },
                        placeholder = "Versão direta para envio no WhatsApp",
                        minLines = 2,
                        testTag = "crud_whatsapp_input",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Marcar como favorito",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Destaca o registro nos filtros rápidos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = favorite,
                            onCheckedChange = { favorite = it },
                            modifier = Modifier.testTag("crud_favorite_switch"),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("crud_cancel_button"),
                    ) {
                        Text("Cancelar")
                    }

                    Button(
                        onClick = {
                            val parsedDuration = durationText.toLongOrNull()
                            val errorMsg = when {
                                title.isBlank() -> "Informe um título para o registro."
                                format.isBlank() -> "Informe o formato."
                                parsedDuration == null ||
                                    parsedDuration !in Pitch.MIN_DURATION_SECONDS..Pitch.MAX_DURATION_SECONDS ->
                                    "A duração deve estar entre ${Pitch.MIN_DURATION_SECONDS} e ${Pitch.MAX_DURATION_SECONDS} segundos."
                                tone.isBlank() -> "Informe o tom da fala."
                                problemAnswer.isBlank() -> "Informe o problema e público-alvo."
                                offerAnswer.isBlank() -> "Informe a oferta ou diferencial."
                                hookText.isBlank() -> "Informe o gancho inicial."
                                bodyText.isBlank() -> "Informe o desenvolvimento do roteiro."
                                ctaText.isBlank() -> "Informe a chamada para ação (CTA)."
                                whatsappMessage.isBlank() -> "Informe a mensagem para WhatsApp."
                                else -> null
                            }

                            if (errorMsg != null) {
                                validationError = errorMsg
                                return@Button
                            }

                            validationError = null
                            isSubmitting = true
                            val safeDuration = parsedDuration!!
                            val parsedExtraHooks = extraHooksText
                                .lines()
                                .map { it.trim() }
                                .filter { it.isNotEmpty() }
                                .take(10)
                            val payload = (initialPitch ?: Pitch()).copy(
                                title = title.trim(),
                                audience = audience,
                                format = format.trim(),
                                durationSeconds = safeDuration,
                                durationLabel = "${safeDuration}s",
                                tone = tone.trim(),
                                problemAnswer = problemAnswer.trim(),
                                offerAnswer = offerAnswer.trim(),
                                hookText = hookText.trim(),
                                bodyText = bodyText.trim(),
                                ctaText = ctaText.trim(),
                                extraHooks = parsedExtraHooks,
                                whatsappMessage = whatsappMessage.trim(),
                                favorite = favorite,
                            )

                            onSubmit(payload) { success, err ->
                                isSubmitting = false
                                if (success) {
                                    onDismiss()
                                } else {
                                    validationError = err ?: "Falha ao salvar registro."
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("crud_save_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isEditing) "Salvar alterações" else "Criar registro")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = if (singleLine) 1 else 5,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}
