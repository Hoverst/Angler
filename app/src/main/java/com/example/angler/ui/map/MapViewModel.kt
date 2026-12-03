package com.example.angler.ui.map

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.angler.data.CuratedRefreshResult
import com.example.angler.data.WaterPlacesRepository
import com.example.angler.data.curated.CuratedSpot
import com.example.angler.data.curated.curatedSpotTextRes
import com.example.angler.localization.AppLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MapCameraState(
    val latitude: Double = MapConfig.INITIAL_LATITUDE,
    val longitude: Double = MapConfig.INITIAL_LONGITUDE,
    val zoom: Float = MapConfig.INITIAL_ZOOM,
    val bearing: Float = 0f,
    val tilt: Float = 0f
)

sealed interface MapSnackbar {
    data object FetchFailed : MapSnackbar
    data class NotLocated(val titles: List<String>) : MapSnackbar
}

data class MapSearchState(
    val spots: List<CuratedSpot> = emptyList(),
    val selectedSpotKey: String? = null,
    val isLoading: Boolean = false,
    val snackbar: MapSnackbar? = null,
    /** Incremented after a successful manual refresh to ask the map to fit its markers. */
    val fitMarkersSignal: Long = 0L
)

class MapViewModel(application: Application) : AndroidViewModel(application) {
    var cameraState: MapCameraState = MapCameraState()
        private set

    /** Prevents prompting for location again on every tab switch / rotation. */
    var locationPermissionRequested: Boolean = false

    private val _searchState = MutableStateFlow(MapSearchState())
    val searchState: StateFlow<MapSearchState> = _searchState.asStateFlow()

    init {
        viewModelScope.launch {
            WaterPlacesRepository.observeSpots(application).collect { spots ->
                val markers = spots.filter { it.isLocated }
                _searchState.update { current ->
                    current.copy(
                        spots = markers,
                        selectedSpotKey = current.selectedSpotKey?.takeIf { key ->
                            markers.any { it.key == key }
                        }
                    )
                }
            }
        }
    }

    fun updateCamera(state: MapCameraState) {
        cameraState = state
    }

    /** Fetches Google data for the five curated spots; ignored while a refresh is running. */
    fun refresh() {
        if (_searchState.value.isLoading) return
        _searchState.update { it.copy(isLoading = true, snackbar = null) }

        viewModelScope.launch {
            val result = WaterPlacesRepository.refreshCurated(
                getApplication(),
                AppLocale.LANGUAGE_CODE
            )
            _searchState.update { current ->
                when (result) {
                    is CuratedRefreshResult.Success -> current.copy(
                        isLoading = false,
                        fitMarkersSignal = current.fitMarkersSignal + 1,
                        snackbar = result.notLocatedKeys
                            .mapNotNull { key -> curatedSpotTextRes(key) }
                            .map { getApplication<Application>().getString(it.title) }
                            .takeIf { it.isNotEmpty() }
                            ?.let(MapSnackbar::NotLocated)
                    )

                    CuratedRefreshResult.Failure -> current.copy(
                        isLoading = false,
                        snackbar = MapSnackbar.FetchFailed
                    )
                }
            }
        }
    }

    fun selectSpot(key: String?) {
        _searchState.update { it.copy(selectedSpotKey = key) }
    }

    fun dismissSnackbar() {
        _searchState.update { it.copy(snackbar = null) }
    }
}
