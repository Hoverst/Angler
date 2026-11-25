package com.example.angler.ui.map

import androidx.lifecycle.ViewModel

data class MapCameraState(
    val latitude: Double = MapConfig.INITIAL_LATITUDE,
    val longitude: Double = MapConfig.INITIAL_LONGITUDE,
    val zoom: Double = MapConfig.INITIAL_ZOOM,
    val bearing: Double = 0.0,
    val tilt: Double = 0.0
)

class MapViewModel : ViewModel() {
    var cameraState: MapCameraState = MapCameraState()
        private set

    fun updateCamera(state: MapCameraState) {
        cameraState = state
    }
}
