package com.example.angler.ui.catches

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.angler.R
import com.example.angler.data.CatchDefaults
import com.example.angler.data.CatchDraft
import com.example.angler.data.CatchRepository
import com.example.angler.data.CatchValidator
import com.example.angler.data.GpsStub
import com.example.angler.data.SaveResult
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CatchField {
    WEIGHT,
    LENGTH,
    SPECIES
}

data class AddCatchUiState(
    val pendingPhotoPath: String? = null,
    val weightText: String = "",
    val lengthText: String = "",
    val speciesText: String = "",
    val fieldErrors: Map<CatchField, Int> = emptyMap(),
    val isSaving: Boolean = false
)

sealed interface AddCatchEvent {
    data object NavigateHome : AddCatchEvent
    data class ShowMessage(@param:StringRes val messageRes: Int) : AddCatchEvent
}

class AddCatchViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CatchRepository()
    private val pendingDir = File(application.cacheDir, PENDING_DIRECTORY)

    private val _uiState = MutableStateFlow(AddCatchUiState())
    val uiState: StateFlow<AddCatchUiState> = _uiState.asStateFlow()

    private val _events = Channel<AddCatchEvent>(Channel.BUFFERED)
    val events: Flow<AddCatchEvent> = _events.receiveAsFlow()

    private val editedFields = mutableSetOf<CatchField>()
    private var submitAttempted = false

    fun onPhotoCaptured(path: String) {
        _uiState.update { it.copy(pendingPhotoPath = path) }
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

    fun onRetake() {
        val path = _uiState.value.pendingPhotoPath
        _uiState.update { it.copy(pendingPhotoPath = null) }
        deletePhoto(path)
    }

    fun onDiscard() {
        val path = _uiState.value.pendingPhotoPath
        reset()
        deletePhoto(path)
    }

    /** Clears typed data and removes any pending camera files from the previous session. */
    fun resetSession() {
        reset()
        viewModelScope.launch(Dispatchers.IO) {
            pendingDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }
    }

    fun confirm(userId: String) {
        val current = _uiState.value
        if (current.isSaving || current.pendingPhotoPath == null) return

        submitAttempted = true
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _uiState.value = current.copy(fieldErrors = errors)
            return
        }

        val weight = CatchValidator.parseNumber(current.weightText) ?: return
        val length = current.lengthText
            .takeIf(String::isNotBlank)
            ?.let(CatchValidator::parseNumber)

        _uiState.update { it.copy(isSaving = true, fieldErrors = emptyMap()) }
        viewModelScope.launch {
            try {
                val result = repository.saveCatch(
                    uid = userId,
                    pendingPhotoPath = current.pendingPhotoPath,
                    draft = CatchDraft(
                        species = current.speciesText.trim(),
                        weightKg = CatchValidator.round2(weight),
                        lengthCm = length?.let(CatchValidator::round2),
                        latitude = GpsStub.LATITUDE,
                        longitude = GpsStub.LONGITUDE,
                        placeName = CatchDefaults.PLACE_NAME,
                        caughtAtMillis = System.currentTimeMillis()
                    )
                )
                when (result) {
                    SaveResult.Success -> {
                        deletePhoto(current.pendingPhotoPath)
                        reset()
                        _events.send(AddCatchEvent.NavigateHome)
                    }

                    is SaveResult.Error -> {
                        _uiState.update { it.copy(isSaving = false) }
                        _events.send(AddCatchEvent.ShowMessage(result.messageRes))
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(AddCatchEvent.ShowMessage(R.string.catch_save_failed))
            }
        }
    }

    private fun updateField(transform: (AddCatchUiState) -> AddCatchUiState) {
        _uiState.update { state ->
            val updated = transform(state)
            updated.copy(fieldErrors = visibleErrors(updated))
        }
    }

    private fun visibleErrors(state: AddCatchUiState): Map<CatchField, Int> =
        validate(state).filterKeys { submitAttempted || it in editedFields }

    private fun validate(state: AddCatchUiState): Map<CatchField, Int> = buildMap {
        CatchValidator.weightError(state.weightText)?.let { put(CatchField.WEIGHT, it) }
        CatchValidator.lengthError(state.lengthText)?.let { put(CatchField.LENGTH, it) }
        CatchValidator.speciesError(state.speciesText)?.let { put(CatchField.SPECIES, it) }
    }

    private fun reset() {
        _uiState.value = AddCatchUiState()
        editedFields.clear()
        submitAttempted = false
    }

    private fun deletePhoto(path: String?) {
        if (path == null) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { File(path).delete() }
        }
    }

    private companion object {
        const val PENDING_DIRECTORY = "pending"
    }
}
