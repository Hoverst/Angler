package com.example.angler.ui.map

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.angler.data.WaterPlace
import com.example.angler.data.WaterPlacesRepository
import com.example.angler.data.WaterSearchFailure
import com.example.angler.data.WaterSearchOutcome
import com.google.android.gms.maps.model.LatLngBounds
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapCameraState(
    val latitude: Double = MapConfig.INITIAL_LATITUDE,
    val longitude: Double = MapConfig.INITIAL_LONGITUDE,
    val zoom: Float = MapConfig.INITIAL_ZOOM,
    val bearing: Float = 0f,
    val tilt: Float = 0f
)

enum class MapSearchMessage {
    NothingFound,
    NetworkError,
    QuotaError,
    ForbiddenError,
    SearchError,
    MapNotReady
}

data class MapSearchState(
    val isSearching: Boolean = false,
    val places: List<WaterPlace> = emptyList(),
    val selectedPlaceId: String? = null,
    val message: MapSearchMessage? = null
)

class MapViewModel : ViewModel() {
    var cameraState: MapCameraState = MapCameraState()
        private set

    /** Prevents prompting for location again on every tab switch / rotation. */
    var locationPermissionRequested: Boolean = false

    private val _searchState = MutableStateFlow(MapSearchState())
    val searchState: StateFlow<MapSearchState> = _searchState.asStateFlow()

    fun updateCamera(state: MapCameraState) {
        cameraState = state
    }

    fun search(context: Context, bounds: LatLngBounds?) {
        if (_searchState.value.isSearching) return
        if (bounds == null) {
            _searchState.value = _searchState.value.copy(message = MapSearchMessage.MapNotReady)
            return
        }

        val languageCode = Locale.getDefault().language.ifBlank { "uk" }
        val cacheKey = WaterPlacesRepository.cacheKey(bounds, languageCode)
        WaterPlacesRepository.cached(cacheKey)?.let { cached ->
            _searchState.value = MapSearchState(
                places = cached,
                message = if (cached.isEmpty()) MapSearchMessage.NothingFound else null
            )
            return
        }

        // Disable the button immediately so repeated taps cannot start a second request.
        _searchState.value = MapSearchState(isSearching = true)

        viewModelScope.launch {
            val outcome = WaterPlacesRepository.findWaterPlaces(
                context.applicationContext,
                bounds,
                languageCode
            )
            _searchState.value = when (outcome) {
                is WaterSearchOutcome.Success -> MapSearchState(
                    places = outcome.places,
                    message = if (outcome.places.isEmpty()) {
                        MapSearchMessage.NothingFound
                    } else {
                        null
                    }
                )

                is WaterSearchOutcome.Failure -> MapSearchState(
                    message = outcome.kind.toMessage()
                )
            }
        }
    }

    fun selectPlace(placeId: String?) {
        _searchState.value = _searchState.value.copy(selectedPlaceId = placeId)
    }

    fun dismissMessage() {
        _searchState.value = _searchState.value.copy(message = null)
    }

    private fun WaterSearchFailure.toMessage(): MapSearchMessage = when (this) {
        WaterSearchFailure.Network -> MapSearchMessage.NetworkError
        WaterSearchFailure.Quota -> MapSearchMessage.QuotaError
        WaterSearchFailure.Forbidden -> MapSearchMessage.ForbiddenError
        else -> MapSearchMessage.SearchError
    }
}
