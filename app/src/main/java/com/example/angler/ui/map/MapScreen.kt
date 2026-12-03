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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.data.curated.CuratedSpot
import com.example.angler.data.curated.curatedSpotTextRes
import com.example.angler.ui.theme.Background
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel()
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val state by viewModel.searchState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var mapLoaded by remember { mutableStateOf(false) }
    val boundsPaddingPx = with(LocalDensity.current) { MAP_BOUNDS_PADDING.roundToPx() }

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

    LaunchedEffect(state.snackbar) {
        val snackbar = state.snackbar ?: return@LaunchedEffect
        val text = when (snackbar) {
            MapSnackbar.FetchFailed -> resources.getString(R.string.map_fetch_failed)
            is MapSnackbar.NotLocated -> resources.getString(
                R.string.map_spots_not_found,
                snackbar.titles.joinToString(", ")
            )
        }
        snackbarHostState.showSnackbar(text)
        viewModel.dismissSnackbar()
    }

    val markers = state.spots

    LaunchedEffect(state.fitMarkersSignal, mapLoaded, markers) {
        if (state.fitMarkersSignal > 0L && mapLoaded && markers.isNotEmpty()) {
            val builder = LatLngBounds.builder()
            markers.forEach { spot ->
                builder.include(LatLng(spot.latitude, spot.longitude))
            }
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(builder.build(), boundsPaddingPx)
            )
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Background)) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            contentDescription = stringResource(R.string.tab_map),
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
            onMapLoaded = { mapLoaded = true },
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
            // GoogleMaps content is composed only after the map (and the Maps SDK's
            // BitmapDescriptorFactory) has been initialized, so creating the marker
            // icon here cannot fail with "IBitmapDescriptorFactory is not initialized".
            val waterMarkerIcon = remember {
                BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            }
            markers.forEach { spot ->
                key(spot.key) {
                    val title = curatedSpotTextRes(spot.key)
                        ?.let { stringResource(it.title) }
                        ?: spot.key
                    Marker(
                        state = rememberUpdatedMarkerState(
                            position = LatLng(spot.latitude, spot.longitude)
                        ),
                        icon = waterMarkerIcon,
                        title = title,
                        contentDescription = title,
                        onClick = {
                            viewModel.selectSpot(spot.key)
                            true
                        }
                    )
                }
            }
        }

        Button(
            onClick = { viewModel.refresh() },
            enabled = !state.isLoading,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = stringResource(
                    if (state.isLoading) {
                        R.string.map_loading_water_bodies
                    } else {
                        R.string.map_show_water_bodies
                    }
                )
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )

        val selectedSpot: CuratedSpot? = state.selectedSpotKey?.let { key ->
            state.spots.firstOrNull { it.key == key }
        }
        selectedSpot?.let { spot ->
            WaterPlaceSheet(
                spot = spot,
                onDismiss = { viewModel.selectSpot(null) }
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

private val MAP_BOUNDS_PADDING = 100.dp
