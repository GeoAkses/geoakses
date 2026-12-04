package com.geoakses.app.ui.screen.map

import android.Manifest
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geoakses.app.data.model.Stop
import com.geoakses.app.ui.viewmodel.MapViewModel
import com.geoakses.app.util.Constants
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.location.LocationServices
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

private object MapModa {
    const val ALL = "SEMUA"
    const val BUS = "BUS"
    const val ANGKOT = "ANGKOT"
    const val KERETA_API = "KERETA_API"
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(
    onStopClick: (String) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val mapReference = remember { mutableStateOf<MapView?>(null) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var selectedMode by remember { mutableStateOf(MapModa.ALL) }

    val locationPermission = rememberMultiplePermissionsState(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    )
    val hasLocationPermission = locationPermission.permissions.any { it.status.isGranted }

    fun loadDeviceLocation() {
        try {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        locationError = null
                        viewModel.updateUserLocation(location.latitude, location.longitude)
                    } else {
                        locationError = "Lokasi belum tersedia. Pastikan GPS aktif lalu coba lagi."
                    }
                }
                .addOnFailureListener {
                    locationError = "Lokasi perangkat tidak dapat dibaca. Coba lagi."
                }
        } catch (_: SecurityException) {
            locationError = "Izin lokasi belum diberikan."
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) loadDeviceLocation()
    }

    LaunchedEffect(uiState.userLatitude, uiState.userLongitude) {
        val latitude = uiState.userLatitude
        val longitude = uiState.userLongitude
        if (latitude != null && longitude != null) {
            mapReference.value?.controller?.setZoom(15.5)
            mapReference.value?.controller?.setCenter(GeoPoint(latitude, longitude))
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapReference.value?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapReference.value?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(Constants.DEFAULT_MAP_ZOOM)
                    controller.setCenter(GeoPoint(Constants.BANDUNG_LATITUDE, Constants.BANDUNG_LONGITUDE))
                    val inverseMatrix = ColorMatrix(
                        floatArrayOf(
                            -0.88f, 0f, 0f, 0f, 235f,
                            0f, -0.88f, 0f, 0f, 238f,
                            0f, 0f, -0.82f, 0f, 245f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(inverseMatrix))
                    overlays.add(CopyrightOverlay(ctx))
                }.also { mapReference.value = it }
            },
            update = { mapView ->
                mapView.overlays.clear()
                val selectedRoute = uiState.routes.firstOrNull { it.id == uiState.selectedRouteId }

                uiState.stops.filter { stop ->
                    val modeMatches = when (selectedMode) {
                        MapModa.KERETA_API -> stop.id.startsWith("STN-") || stop.corridorsServed.contains("KAI", ignoreCase = true)
                        MapModa.BUS -> stop.corridorsServed.contains("TMB", ignoreCase = true) || stop.corridorsServed.contains("MJT", ignoreCase = true)
                        MapModa.ANGKOT -> stop.corridorsServed.contains("Angkot", ignoreCase = true)
                        else -> true
                    }
                    val routeMatches = selectedRoute == null ||
                        stop.corridorsServed.contains(selectedRoute.code, ignoreCase = true) ||
                        stop.name.contains(selectedRoute.origin, ignoreCase = true) ||
                        stop.name.contains(selectedRoute.destination, ignoreCase = true)
                    stop.isActive && stop.latitude in -90.0..90.0 && stop.longitude in -180.0..180.0 && modeMatches && routeMatches
                }.forEach { stop ->
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(stop.latitude, stop.longitude)
                        title = stop.name
                        snippet = stop.corridorsServed
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            viewModel.selectStop(stop)
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                val latitude = uiState.userLatitude
                val longitude = uiState.userLongitude
                if (latitude != null && longitude != null) {
                    mapView.overlays.add(Marker(mapView).apply {
                        position = GeoPoint(latitude, longitude)
                        title = "Lokasi Anda"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    })
                }
                mapView.overlays.add(CopyrightOverlay(mapView.context))
                mapView.invalidate()
            },
            onRelease = { mapView ->
                mapView.onPause()
                mapView.onDetach()
                if (mapReference.value === mapView) mapReference.value = null
            },
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                            }
                        }
                        Column {
                            Text("Peta Transportasi Bandung", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Bus (TMB & MJT), Angkot & Stasiun KA Antarkota", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val modes = listOf(
                        MapModa.ALL to "Semua",
                        MapModa.BUS to "Bus",
                        MapModa.ANGKOT to "Angkot",
                        MapModa.KERETA_API to "Kereta Api"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(modes) { (modeId, label) ->
                            FilterChip(
                                selected = selectedMode == modeId,
                                onClick = {
                                    selectedMode = modeId
                                    viewModel.selectStop(null)
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }

        locationError?.let { message ->
            Text(
                message,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp, start = 20.dp, end = 20.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall
            )
        }

        IconButton(
            onClick = {
                if (hasLocationPermission) loadDeviceLocation() else locationPermission.launchMultiplePermissionRequest()
            },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp).size(52.dp)
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "Ke lokasi saya", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        uiState.selectedStop?.let { stop ->
            StopInfoCard(
                stop = stop,
                onDismiss = { viewModel.selectStop(null) },
                onDetails = { onStopClick(stop.id) },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 80.dp)
            )
        }
    }
}

@Composable
private fun StopInfoCard(
    stop: Stop,
    onDismiss: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup")
                }
            }
            if (stop.address.isNotBlank()) {
                Text(stop.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (stop.corridorsServed.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text("Layanan: ${stop.corridorsServed}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = onDetails) { Text("Detail halte / stasiun") }
        }
    }
}