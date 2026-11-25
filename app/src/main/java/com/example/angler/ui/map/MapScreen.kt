package com.example.angler.ui.map

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.delay

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel()
) {
    val context = LocalContext.current
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition(
            LatLng(viewModel.cameraState.latitude, viewModel.cameraState.longitude),
            viewModel.cameraState.zoom,
            viewModel.cameraState.tilt,
            viewModel.cameraState.bearing
        )
    }

    var hasLocationPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasLocationPermission = context.hasLocationPermission()
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission && !viewModel.locationPermissionRequested) {
            viewModel.locationPermissionRequested = true
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(cameraPositionState) {
        onDispose { viewModel.updateCamera(cameraPositionState.currentMapCameraState()) }
    }

    LaunchedEffect(cameraPositionState) {
        snapshotFlow { cameraPositionState.isMoving }.collect { isMoving ->
            if (!isMoving) {
                viewModel.updateCamera(cameraPositionState.currentMapCameraState())
            }
        }
    }

    LaunchedEffect(searchState.message) {
        if (searchState.message != null) {
            delay(MESSAGE_VISIBLE_MS)
            viewModel.dismissMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Background)) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            contentDescription = stringResource(R.string.tab_map),
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
            uiSettings = MapUiSettings(
                compassEnabled = false,
                mapToolbarEnabled = false,
                myLocationButtonEnabled = hasLocationPermission,
                zoomControlsEnabled = false,
                rotationGesturesEnabled = true,
                tiltGesturesEnabled = true,
                zoomGesturesEnabled = true,
                scrollGesturesEnabled = true
            )
        ) {
            // GoogleMap content is composed only after the map (and the Maps SDK's
            // BitmapDescriptorFactory) has been initialized, so creating the marker
            // icon here cannot fail with "IBitmapDescriptorFactory is not initialized".
            val waterMarkerIcon = remember {
                BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            }
            searchState.places.forEach { place ->
                Marker(
                    state = rememberUpdatedMarkerState(
                        position = LatLng(place.latitude, place.longitude)
                    ),
                    icon = waterMarkerIcon,
                    title = place.name,
                    contentDescription = place.name,
                    onClick = {
                        viewModel.selectPlace(place.id)
                        true
                    }
                )
            }
        }

        Button(
            onClick = {
                viewModel.search(
                    context = context,
                    bounds = cameraPositionState.projection?.visibleRegion?.latLngBounds
                )
            },
            enabled = !searchState.isSearching,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            if (searchState.isSearching) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = stringResource(
                    if (searchState.isSearching) {
                        R.string.map_searching
                    } else {
                        R.string.map_find_water_places
                    }
                )
            )
        }

        searchState.message?.let { message ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                color = Color.White.copy(alpha = 0.95f),
                shape = RoundedCornerShape(8.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = stringResource(message.textRes()),
                    style = AppTextStyles.mapMessage,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }

        val selectedPlace = searchState.selectedPlaceId?.let { selectedId ->
            searchState.places.firstOrNull { it.id == selectedId }
        }
        selectedPlace?.let { place ->
            WaterPlaceSheet(
                place = place,
                onDismiss = { viewModel.selectPlace(null) }
            )
        }
    }
}

private fun com.google.maps.android.compose.CameraPositionState.currentMapCameraState(): MapCameraState {
    val position = this.position
    return MapCameraState(
        latitude = position.target.latitude,
        longitude = position.target.longitude,
        zoom = position.zoom,
        bearing = position.bearing,
        tilt = position.tilt
    )
}

private fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

private fun MapSearchMessage.textRes(): Int = when (this) {
    MapSearchMessage.NothingFound -> R.string.map_nothing_found
    MapSearchMessage.NetworkError -> R.string.map_search_network_error
    MapSearchMessage.QuotaError -> R.string.map_search_quota_error
    MapSearchMessage.ForbiddenError -> R.string.map_search_forbidden_error
    MapSearchMessage.SearchError -> R.string.map_search_error
    MapSearchMessage.MapNotReady -> R.string.map_not_ready
}

private const val MESSAGE_VISIBLE_MS = 5_000L
