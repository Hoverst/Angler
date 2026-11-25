package com.example.angler.ui.map

import android.content.ComponentCallbacks
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.angler.R
import com.example.angler.ui.theme.AppTextStyles
import com.example.angler.ui.theme.Background
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember { MapView(context) }
    val mapReference = remember { mutableStateOf<MapLibreMap?>(null) }
    var isStyleLoaded by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, mapView) {
        val lifecycle = lifecycleOwner.lifecycle
        var created = false
        var destroyed = false
        var disposed = false

        fun ensureCreated() {
            if (!created) {
                mapView.onCreate(null)
                created = true
            }
        }

        fun destroy() {
            if (!destroyed) {
                destroyed = true
                mapView.onDestroy()
            }
        }

        fun saveCamera() {
            mapReference.value?.let {
                viewModel.updateCamera(it.cameraPosition.toMapCameraState())
            }
        }

        // Tracks whether the bundled style is currently in use; a load failure then
        // falls back to the remote style once instead of surfacing an error.
        var usingBundledStyle = false

        val styleLoadedListener = MapView.OnDidFinishLoadingStyleListener {
            isStyleLoaded = true
            loadError = null
            if (usingBundledStyle) {
                mapReference.value?.style?.let { WaterTextureLayers.apply(context, it) }
            }
        }
        val loadFailedListener = MapView.OnDidFailLoadingMapListener {
            val map = mapReference.value
            if (usingBundledStyle && map != null) {
                usingBundledStyle = false
                isStyleLoaded = false
                loadError = null
                map.setStyle(Style.Builder().fromUri(MapConfig.MAP_STYLE_FALLBACK_URL))
            } else {
                loadError = context.getString(R.string.map_load_error)
            }
        }
        mapView.addOnDidFinishLoadingStyleListener(styleLoadedListener)
        mapView.addOnDidFailLoadingMapListener(loadFailedListener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> ensureCreated()
                Lifecycle.Event.ON_START -> {
                    ensureCreated()
                    mapView.onStart()
                }
                Lifecycle.Event.ON_RESUME -> {
                    ensureCreated()
                    mapView.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> {
                    saveCamera()
                    mapView.onStop()
                }
                Lifecycle.Event.ON_DESTROY -> {
                    saveCamera()
                    destroy()
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)

        // Compose can enter composition after the activity has already started.
        when (lifecycle.currentState) {
            Lifecycle.State.RESUMED -> {
                ensureCreated()
                mapView.onStart()
                mapView.onResume()
            }
            Lifecycle.State.STARTED -> {
                ensureCreated()
                mapView.onStart()
            }
            else -> ensureCreated()
        }

        mapView.getMapAsync { map ->
            if (disposed) return@getMapAsync

            mapReference.value = map
            map.uiSettings.apply {
                isAttributionEnabled = false
                isCompassEnabled = false
                isRotateGesturesEnabled = true
                isTiltGesturesEnabled = true
                isZoomGesturesEnabled = true
                isScrollGesturesEnabled = true
            }
            map.cameraPosition = viewModel.cameraState.toCameraPosition()
            map.addOnCameraIdleListener {
                viewModel.updateCamera(map.cameraPosition.toMapCameraState())
            }

            val bundledStyleJson = MapConfig.loadBundledStyleJson(context)
            if (bundledStyleJson != null) {
                usingBundledStyle = true
                try {
                    map.setStyle(Style.Builder().fromJson(bundledStyleJson))
                } catch (e: Exception) {
                    // Malformed asset: use the remote style instead.
                    usingBundledStyle = false
                    map.setStyle(Style.Builder().fromUri(MapConfig.MAP_STYLE_FALLBACK_URL))
                }
            } else {
                map.setStyle(Style.Builder().fromUri(MapConfig.MAP_STYLE_FALLBACK_URL))
            }
        }

        val componentCallbacks = object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() = mapView.onLowMemory()
        }
        context.registerComponentCallbacks(componentCallbacks)

        onDispose {
            disposed = true
            if (!destroyed) saveCamera()
            mapView.removeOnDidFinishLoadingStyleListener(styleLoadedListener)
            mapView.removeOnDidFailLoadingMapListener(loadFailedListener)
            lifecycle.removeObserver(observer)
            context.unregisterComponentCallbacks(componentCallbacks)
            destroy()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Background)) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        if (!isStyleLoaded && loadError == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        loadError?.let { message ->
            Text(
                text = message,
                style = AppTextStyles.mapMessage,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color.White.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            )
        }

        Text(
            text = stringResource(R.string.map_attribution),
            style = AppTextStyles.mapAttribution,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .background(Color.White.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

private fun MapCameraState.toCameraPosition(): CameraPosition =
    CameraPosition.Builder()
        .target(LatLng(latitude, longitude))
        .zoom(zoom)
        .bearing(bearing)
        .tilt(tilt)
        .build()

private fun CameraPosition.toMapCameraState(): MapCameraState =
    MapCameraState(
        latitude = target?.latitude ?: MapConfig.INITIAL_LATITUDE,
        longitude = target?.longitude ?: MapConfig.INITIAL_LONGITUDE,
        zoom = zoom,
        bearing = bearing,
        tilt = tilt
    )
