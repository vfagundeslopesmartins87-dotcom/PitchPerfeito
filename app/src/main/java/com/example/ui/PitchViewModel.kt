package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PitchAiRepository
import com.example.data.PitchRepository
import com.example.model.Pitch
import com.example.model.PitchDraftRequest
import com.example.model.PitchTemplate
import com.example.model.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PitchListUiState {
    data object Loading : PitchListUiState
    data class Success(val pitches: List<Pitch>) : PitchListUiState
    data class Error(val message: String) : PitchListUiState
}

sealed interface AiActionState {
    data object Idle : AiActionState
    data class Generating(val message: String) : AiActionState
    data class Error(val message: String) : AiActionState
}

enum class PitchSortColumn {
    TITLE,
    CATEGORY,
    DURATION,
    UPDATED_AT,
}

class PitchViewModel(
    private val pitchRepository: PitchRepository,
    private val aiRepository: PitchAiRepository,
    val currentUserId: String,
) : ViewModel() {

    val pitchesState: StateFlow<PitchListUiState> = pitchRepository.observePitches(currentUserId)
        .map<List<Pitch>, PitchListUiState> { PitchListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing pitches", rootError)
            emit(PitchListUiState.Error(rootError.localizedMessage ?: "Não foi possível carregar seus pitches."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = PitchListUiState.Loading,
        )

    val userPreferences: StateFlow<UserPreferences> = pitchRepository.observeUserPreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserPreferences(userId = currentUserId),
        )

    private val _selectedAudienceFilter = MutableStateFlow("Todos")
    val selectedAudienceFilter: StateFlow<String> = _selectedAudienceFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _sortColumn = MutableStateFlow(PitchSortColumn.UPDATED_AT)
    val sortColumn: StateFlow<PitchSortColumn> = _sortColumn.asStateFlow()

    private val _sortAscending = MutableStateFlow(false)
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

    private val _draftRequest = MutableStateFlow(PitchDraftRequest())
    val draftRequest: StateFlow<PitchDraftRequest> = _draftRequest.asStateFlow()

    private val _aiActionState = MutableStateFlow<AiActionState>(AiActionState.Idle)
    val aiActionState: StateFlow<AiActionState> = _aiActionState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun setAudienceFilter(audience: String) {
        _selectedAudienceFilter.value = audience
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.update { !it }
    }

    fun toggleSortColumn(column: PitchSortColumn) {
        if (_sortColumn.value == column) {
            _sortAscending.update { !it }
        } else {
            _sortColumn.value = column
            _sortAscending.value = column != PitchSortColumn.UPDATED_AT
        }
    }

    fun startFreshQuestionnaire() {
        _draftRequest.value = PitchDraftRequest()
        _aiActionState.value = AiActionState.Idle
    }

    fun startFromTemplate(template: PitchTemplate) {
        _draftRequest.value = PitchDraftRequest(
            audience = template.audience,
            format = template.format,
            durationSeconds = template.durationSeconds,
            problemAnswer = template.problemPrefill,
            offerAnswer = template.offerPrefill,
            tone = template.tone,
        )
        _aiActionState.value = AiActionState.Idle
    }

    fun updateDraft(transform: (PitchDraftRequest) -> PitchDraftRequest) {
        _draftRequest.update(transform)
    }

    fun clearAiError() {
        if (_aiActionState.value is AiActionState.Error) {
            _aiActionState.value = AiActionState.Idle
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun createManualPitch(pitch: Pitch, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = pitchRepository.savePitch(
                userId = currentUserId,
                pitch = pitch.copy(userId = currentUserId),
            )
            result.onSuccess {
                _statusMessage.value = "Registro criado no banco de dados!"
            }.onFailure { error ->
                _statusMessage.value = error.localizedMessage ?: "Erro ao criar registro."
            }
            onDone(result)
        }
    }

    fun updateManualPitch(pitchId: String, updated: Pitch, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = pitchRepository.updatePitch(
                userId = currentUserId,
                pitchId = pitchId,
                updated = updated,
            )
            result.onSuccess {
                _statusMessage.value = "Registro atualizado!"
            }.onFailure { error ->
                _statusMessage.value = error.localizedMessage ?: "Erro ao atualizar registro."
            }
            onDone(result)
        }
    }

    fun generateAndSavePitch(onCreated: (String) -> Unit) {
        if (_aiActionState.value is AiActionState.Generating) return
        val draft = _draftRequest.value
        val isPro = userPreferences.value.hasProAccess

        viewModelScope.launch {
            _aiActionState.value = AiActionState.Generating("Criando gancho e roteiro com IA...")
            try {
                val generated = aiRepository.generatePitch(
                    userId = currentUserId,
                    request = draft,
                    isPro = isPro,
                )
                _aiActionState.value = AiActionState.Generating("Salvando no seu estúdio...")
                val saveResult = pitchRepository.savePitch(currentUserId, generated)
                saveResult.fold(
                    onSuccess = { newId ->
                        _aiActionState.value = AiActionState.Idle
                        onCreated(newId)
                    },
                    onFailure = { error ->
                        _aiActionState.value = AiActionState.Error(
                            error.localizedMessage ?: "Erro ao salvar o pitch no Firestore."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pitch generation timed out", e)
                _aiActionState.value = AiActionState.Error("A geração demorou mais que o esperado. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pitch generation failed", e)
                _aiActionState.value = AiActionState.Error(
                    e.localizedMessage ?: "Não foi possível gerar o pitch agora."
                )
            }
        }
    }

    fun regeneratePitch(pitch: Pitch) {
        if (_aiActionState.value is AiActionState.Generating) return
        val isPro = userPreferences.value.hasProAccess

        viewModelScope.launch {
            _aiActionState.value = AiActionState.Generating("Reescrevendo com novo ângulo...")
            try {
                val regenerated = aiRepository.regeneratePitch(existing = pitch, isPro = isPro)
                val updateResult = pitchRepository.updatePitchScript(
                    userId = currentUserId,
                    pitchId = pitch.id,
                    updated = regenerated,
                )
                updateResult.fold(
                    onSuccess = {
                        _aiActionState.value = AiActionState.Idle
                        _statusMessage.value = "Pitch atualizado com novos ganchos!"
                    },
                    onFailure = { error ->
                        _aiActionState.value = AiActionState.Error(
                            error.localizedMessage ?: "Erro ao atualizar o pitch."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Pitch regeneration timed out", e)
                _aiActionState.value = AiActionState.Error("Tempo esgotado ao regenerar. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pitch regeneration failed", e)
                _aiActionState.value = AiActionState.Error(
                    e.localizedMessage ?: "Não foi possível regenerar o pitch."
                )
            }
        }
    }

    fun toggleFavorite(pitch: Pitch) {
        viewModelScope.launch {
            val result = pitchRepository.toggleFavorite(
                userId = currentUserId,
                pitchId = pitch.id,
                favorite = !pitch.favorite,
            )
            result.onFailure { error ->
                _statusMessage.value = error.localizedMessage ?: "Erro ao atualizar favorito."
            }
        }
    }

    fun deletePitch(pitchId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            val result = pitchRepository.deletePitch(currentUserId, pitchId)
            result.fold(
                onSuccess = {
                    _statusMessage.value = "Pitch removido."
                    onDeleted()
                },
                onFailure = { error ->
                    _statusMessage.value = error.localizedMessage ?: "Erro ao excluir pitch."
                }
            )
        }
    }

    fun updatePlanPreferences(planTier: String, billingCycle: String) {
        viewModelScope.launch {
            val result = pitchRepository.updatePlanPreferences(
                userId = currentUserId,
                planTier = planTier,
                billingCycle = billingCycle,
            )
            result.fold(
                onSuccess = {
                    if (planTier == UserPreferences.PLAN_PRO_TRIAL) {
                        _statusMessage.value = "PitchPerfeito Pro ativado!"
                    }
                },
                onFailure = { error ->
                    _statusMessage.value = error.localizedMessage ?: "Erro ao atualizar plano."
                }
            )
        }
    }

    private companion object {
        const val TAG = "PitchViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
