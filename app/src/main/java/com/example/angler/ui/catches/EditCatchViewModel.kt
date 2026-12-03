package com.example.angler.ui.catches

import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.angler.R
import com.example.angler.data.Catch
import com.example.angler.data.CatchRepository
import com.example.angler.data.CatchValidator
import com.example.angler.data.SaveResult
import com.example.angler.data.formatNumberForInput
import com.example.angler.data.hasChanges as fieldsChanged
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditCatchUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val loadError: Boolean = false,
    val original: Catch? = null,
    val weightText: String = "",
    val lengthText: String = "",
    val speciesText: String = "",
    val fieldErrors: Map<CatchField, Int> = emptyMap(),
    val isSaving: Boolean = false,
    val hasChanges: Boolean = false
)

sealed interface EditCatchEvent {
    data class ShowMessage(@param:StringRes val messageRes: Int) : EditCatchEvent
}

/**
 * Scoped to one catch destination (keyed by the id). Form values are loaded once from the
 * first non-null snapshot so later listener emissions cannot overwrite what the user typed.
 */
class EditCatchViewModel(
    private val uid: String,
    private val catchId: String,
    private val repository: CatchRepository = CatchRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditCatchUiState())
    val uiState: StateFlow<EditCatchUiState> = _uiState.asStateFlow()

    private val _events = Channel<EditCatchEvent>(Channel.BUFFERED)
    val events: Flow<EditCatchEvent> = _events.receiveAsFlow()

    private val editedFields = mutableSetOf<CatchField>()
    private var submitAttempted = false
    private var formLoaded = false

    init {
        viewModelScope.launch {
            repository.observeCatch(uid, catchId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    // Never log user data: only the error code or class is safe.
                    val code = (error as? FirebaseFirestoreException)?.code?.name
                    Log.w(TAG, "Catch listener failed: ${code ?: error.javaClass.simpleName}")
                    if (!formLoaded) {
                        _uiState.update { it.copy(isLoading = false, loadError = true) }
                    }
                }
                .collect { savedCatch ->
                    when {
                        savedCatch == null -> if (!formLoaded) {
                            _uiState.update { it.copy(isLoading = false, notFound = true) }
                        }

                        !formLoaded -> {
                            formLoaded = true
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    notFound = false,
                                    loadError = false,
                                    original = savedCatch,
                                    weightText = formatNumberForInput(savedCatch.weightKg),
                                    lengthText = savedCatch.lengthCm
                                        ?.let { length -> formatNumberForInput(length) }
                                        .orEmpty(),
                                    speciesText = savedCatch.species,
                                    hasChanges = false
                                )
                            }
                        }
                    }
                }
        }
    }

    fun onWeightChange(value: String) {
        editedFields += CatchField.WEIGHT
        updateField { it.copy(weightText = value) }
    }

    fun onLengthChange(value: String) {
        editedFields += CatchField.LENGTH
        updateField { it.copy(lengthText = value) }
    }

    fun onSpeciesChange(value: String) {
        editedFields += CatchField.SPECIES
        updateField { it.copy(speciesText = value) }
    }

    fun save() {
        val current = _uiState.value
        val original = current.original ?: return
        if (current.isSaving || !current.hasChanges) return

        submitAttempted = true
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors) }
            return
        }

        val weight = CatchValidator.parseNumber(current.weightText) ?: return
        val length = current.lengthText
            .takeIf(String::isNotBlank)
            ?.let(CatchValidator::parseNumber)
        val species = current.speciesText.trim()
        val roundedWeight = CatchValidator.round2(weight)
        val roundedLength = length?.let(CatchValidator::round2)

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                val result = repository.updateCatch(
                    uid = uid,
                    id = catchId,
                    species = species,
                    weightKg = roundedWeight,
                    lengthCm = roundedLength
                )
                when (result) {
                    SaveResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                original = original.copy(
                                    species = species,
                                    weightKg = roundedWeight,
                                    lengthCm = roundedLength
                                ),
                                fieldErrors = emptyMap(),
                                hasChanges = false
                            )
                        }
                        _events.send(EditCatchEvent.ShowMessage(R.string.catch_changes_saved))
                    }

                    is SaveResult.Error -> {
                        _uiState.update { it.copy(isSaving = false) }
                        _events.send(EditCatchEvent.ShowMessage(result.messageRes))
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(EditCatchEvent.ShowMessage(R.string.catch_update_failed))
            }
        }
    }

    private fun updateField(transform: (EditCatchUiState) -> EditCatchUiState) {
        _uiState.update { state ->
            val updated = transform(state)
            updated.copy(
                fieldErrors = visibleErrors(updated),
                hasChanges = updated.original?.let { original ->
                    fieldsChanged(
                        original = original,
                        speciesText = updated.speciesText,
                        weightText = updated.weightText,
                        lengthText = updated.lengthText
                    )
                } ?: false
            )
        }
    }

    private fun visibleErrors(state: EditCatchUiState): Map<CatchField, Int> =
        validate(state).filterKeys { submitAttempted || it in editedFields }

    private fun validate(state: EditCatchUiState): Map<CatchField, Int> = buildMap {
        CatchValidator.weightError(state.weightText)?.let { put(CatchField.WEIGHT, it) }
        CatchValidator.lengthError(state.lengthText)?.let { put(CatchField.LENGTH, it) }
        CatchValidator.speciesError(state.speciesText)?.let { put(CatchField.SPECIES, it) }
    }

    companion object {
        private const val TAG = "EditCatchViewModel"

        fun factory(uid: String, catchId: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(EditCatchViewModel::class.java))
                    return EditCatchViewModel(uid, catchId) as T
                }
            }
    }
}
