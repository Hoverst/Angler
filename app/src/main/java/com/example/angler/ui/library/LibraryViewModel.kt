package com.example.angler.ui.library

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.angler.auth.AuthRepository
import com.example.angler.data.Catch
import com.example.angler.data.CatchRepository
import com.example.angler.data.LIBRARY_LOAD_LIMIT
import com.example.angler.data.LibraryFilter
import com.example.angler.data.LibraryStats
import com.example.angler.data.SpeciesChip
import com.example.angler.data.applyFilter
import com.example.angler.data.libraryStats
import com.example.angler.data.resolveFilter
import com.example.angler.data.speciesChips
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class LibraryUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val allCatches: List<Catch> = emptyList(),
    val stats: LibraryStats = LibraryStats(count = 0, bestWeightKg = null),
    val chips: List<SpeciesChip> = emptyList(),
    val selectedFilter: LibraryFilter = LibraryFilter.Recent,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false,
    val visibleCatches: List<Catch> = emptyList(),
    val countIsCapped: Boolean = false,
    val statsCountIsCapped: Boolean = false
)

private data class LibraryControls(
    val selectedFilter: LibraryFilter = LibraryFilter.Recent,
    val searchQuery: String = "",
    val isSearchOpen: Boolean = false
)

/** `catches == null` means the first emission has not arrived yet. */
private data class CatchSnapshot(
    val catches: List<Catch>? = null,
    val loadError: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    authRepository: AuthRepository = AuthRepository(),
    private val catchRepository: CatchRepository = CatchRepository()
) : ViewModel() {

    private val controls = MutableStateFlow(LibraryControls())

    private val snapshots: Flow<CatchSnapshot> = authRepository.authState
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(CatchSnapshot(catches = emptyList()))
            } else {
                catchRepository.observeAll(user.uid)
                    .map<List<Catch>, CatchSnapshot> { CatchSnapshot(catches = it) }
                    .onStart { emit(CatchSnapshot()) }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        // Never log user data: only the error code or class is safe.
                        val code = (error as? FirebaseFirestoreException)?.code?.name
                        Log.w(TAG, "Library listener failed: ${code ?: error.javaClass.simpleName}")
                        emit(CatchSnapshot(catches = emptyList(), loadError = true))
                    }
            }
        }
        .onStart { emit(CatchSnapshot()) }

    val uiState: StateFlow<LibraryUiState> = combine(snapshots, controls) { snapshot, control ->
        snapshot.toUiState(control)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun onFilterSelected(filter: LibraryFilter) {
        controls.update { it.copy(selectedFilter = filter) }
    }

    fun onSearchQueryChange(query: String) {
        controls.update { it.copy(searchQuery = query) }
    }

    fun onSearchOpen() {
        controls.update { it.copy(isSearchOpen = true) }
    }

    fun onSearchClose() {
        controls.update { it.copy(isSearchOpen = false, searchQuery = "") }
    }

    /** Returns the library controls to their initial state for the next user. */
    fun resetSession() {
        controls.value = LibraryControls()
    }

    private fun CatchSnapshot.toUiState(control: LibraryControls): LibraryUiState {
        val loaded = catches
        if (loaded == null) {
            return LibraryUiState(
                isLoading = true,
                selectedFilter = control.selectedFilter,
                searchQuery = control.searchQuery,
                isSearchOpen = control.isSearchOpen
            )
        }

        if (loadError) {
            return LibraryUiState(
                isLoading = false,
                loadError = true,
                selectedFilter = control.selectedFilter,
                searchQuery = control.searchQuery,
                isSearchOpen = control.isSearchOpen
            )
        }

        val chips = speciesChips(loaded)
        val selected = resolveFilter(control.selectedFilter, chips)
        val visible = applyFilter(loaded, selected, control.searchQuery)

        return LibraryUiState(
            isLoading = false,
            loadError = false,
            allCatches = loaded,
            stats = libraryStats(loaded),
            chips = chips,
            selectedFilter = selected,
            searchQuery = control.searchQuery,
            isSearchOpen = control.isSearchOpen,
            visibleCatches = visible,
            countIsCapped = visible.size >= LIBRARY_LOAD_LIMIT,
            statsCountIsCapped = loaded.size >= LIBRARY_LOAD_LIMIT
        )
    }

    private companion object {
        const val TAG = "LibraryViewModel"
    }
}
