package com.example.angler.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.angler.auth.AuthRepository
import com.example.angler.data.Catch
import com.example.angler.data.CatchRepository
import com.example.angler.data.FakeData
import com.example.angler.data.HomeUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    userId: String,
    repository: CatchRepository,
    authRepository: AuthRepository = AuthRepository()
) : ViewModel() {
    private val initialState = FakeData.homeUiState()

    val uiState: StateFlow<HomeUiState> = authRepository.authState
        .flatMapLatest { user ->
            if (user == null || user.uid != userId) {
                flowOf(emptyList<Catch>())
            } else {
                repository.observeRecent(userId, RECENT_LIMIT)
            }
        }
        .map<List<Catch>, HomeUiState> { catches ->
            initialState.copy(recentCatches = catches)
        }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(initialState.copy(recentCatches = emptyList(), loadError = true))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = initialState
        )

    companion object {
        private const val RECENT_LIMIT = 4

        fun factory(
            userId: String,
            repository: CatchRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(HomeViewModel::class.java))
                return HomeViewModel(userId, repository) as T
            }
        }
    }
}
