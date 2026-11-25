package com.example.angler.ui.home

import androidx.lifecycle.ViewModel
import com.example.angler.data.FakeData
import com.example.angler.data.HomeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FakeData.homeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
}
