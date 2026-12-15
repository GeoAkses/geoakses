package com.geoakses.app.ui.screen.home

import android.Manifest
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.geoakses.app.data.model.Route
import com.geoakses.app.data.model.Stop
import com.geoakses.app.ui.viewmodel.HomeViewModel
import com.geoakses.app.util.Constants
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.NumberFormat
import java.util.Locale

private val InDriveDarkBg = Color(0xFF16181C)
private val InDriveDarkSurface = Color(0xFF1C1E23)
private val InDriveDarkCard = Color(0xFF262930)
private val InDriveDarkDivider = Color(0xFF343842)
private val InDriveSelectedMode = Color(0xFF283068)
private val InDriveSelectedDrawer = Color(0xFF2A2D34)
private val InDriveLime = Color(0xFFC1F11D)
private val InDriveOnLime = Color(0xFF121417)
private val InDriveTextPrimary = Color(0xFFF5F6F8)
private val InDriveTextSecondary = Color(0xFF9CA3AF)
private val InDriveStarGold = Color(0xFFF59E0B)
private val InDriveAvatarBlue = Color(0xFF3B82F6)

private enum class ModaTransportasi(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accentColor: Color
) {
    SEMUA("SEMUA", "Semua", Icons.Filled.Commute, InDriveLime),
    BUS("BUS", "Bus", Icons.Filled.DirectionsBus, Color(0xFF22C55E)),
    ANGKOT("ANGKOT", "Angkot", Icons.Filled.AirportShuttle, Color(0xFF38BDF8)),
    KERETA_API("KERETA_API", "Kereta Api", Icons.Filled.Train, Color(0xFFF59E0B))
}

private data class DrawerMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    onRouteClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    onViewAllRoutes: () -> Unit,
    onViewAllStops: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenFares: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapReference = remember { mutableStateOf<MapView?>(null) }

    var selectedModa by remember { mutableStateOf(ModaTransportasi.SEMUA) }
    var destinationQuery by remember { mutableStateOf("") }
    var selectedStop by remember { mutableStateOf<Stop?>(null) }
    var activeDrawerItem by remember { mutableStateOf("home") }

    val locationPermission = rememberMultiplePermissionsState(
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    )
    val hasLocationPermission = locationPermission.permissions.any { it.status.isGranted }

    fun requestDeviceLocation() {
        if (!hasLocationPermission) {
            locationPermission.launchMultiplePermissionRequest()
            return
        }
        try {
            LocationServices.getFusedLocationProviderClient(context).lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.onLocationUpdated(location.latitude, location.longitude)
                        if (uiState.selectedRouteId == null) {
                            mapReference.value?.controller?.animateTo(
                                GeoPoint(location.latitude, location.longitude)
                            )
                            mapReference.value?.controller?.setZoom(14.5)
                        }
                    } else {
                        viewModel.onLocationUnavailable()
                    }
                }
                .addOnFailureListener { viewModel.onLocationUnavailable() }
        } catch (_: SecurityException) {
            viewModel.onLocationUnavailable()
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) requestDeviceLocation()
    }

    // Otomatis arahkan & zoom kamera peta ke rute yang sedang diklik/difokuskan
    LaunchedEffect(uiState.selectedRouteId, uiState.routePolylines) {
        val routeId = uiState.selectedRouteId ?: return@LaunchedEffect
        val points = uiState.routePolylines[routeId] ?: return@LaunchedEffect
        val mapView = mapReference.value ?: return@LaunchedEffect
        if (points.size >= 2) {
            val rawBox = BoundingBox.fromGeoPoints(points)
            val latSpan = maxOf(rawBox.latitudeSpan, 0.012)
            val lonSpan = maxOf(rawBox.longitudeSpan, 0.012)
            // Geser batas selatan ke bawah karena bottom sheet menutupi 54% layar bawah
            val adjustedBox = BoundingBox(
                rawBox.latNorth + latSpan * 0.18,
                rawBox.lonEast + lonSpan * 0.15,
                rawBox.latSouth - latSpan * 1.25,
                rawBox.lonWest - lonSpan * 0.15
            )
            mapView.post {
                runCatching {
                    mapView.zoomToBoundingBox(adjustedBox, true, 60)
                }
            }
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

    val recommendedRoutes = remember(uiState.routes, uiState.nearbyStops, selectedModa, destinationQuery) {
        val query = destinationQuery.trim()
        val matchingStopCodes = if (query.isBlank()) {
            emptyList()
        } else {
            uiState.nearbyStops
                .filter {
                    it.name.contains(query, ignoreCase = true) ||
                        it.address.contains(query, ignoreCase = true)
                }
                .map { it.corridorsServed }
        }

        uiState.routes.filter { route ->
            val moda = detectRouteModa(route)
            val matchesModa = selectedModa == ModaTransportasi.SEMUA || moda == selectedModa
            val matchesQuery = query.isBlank() ||
                route.name.contains(query, ignoreCase = true) ||
                route.code.contains(query, ignoreCase = true) ||
                route.origin.contains(query, ignoreCase = true) ||
                route.destination.contains(query, ignoreCase = true) ||
                route.operator.contains(query, ignoreCase = true) ||
                route.description.contains(query, ignoreCase = true) ||
                matchingStopCodes.any { served -> served.contains(route.code, ignoreCase = true) }

            matchesModa && matchesQuery
        }
    }

    val focusedRoute = remember(uiState.routes, uiState.selectedRouteId) {
        uiState.routes.firstOrNull { it.id == uiState.selectedRouteId }
    }

    val visibleStops = remember(uiState.stops, uiState.nearbyStops, selectedModa, focusedRoute) {
        if (focusedRoute != null) {
            uiState.stops.filter { stop ->
                stop.isActive && (
                    stop.corridorsServed.contains(focusedRoute.code, ignoreCase = true) ||
                        stop.name.contains(focusedRoute.origin, ignoreCase = true) ||
                        stop.name.contains(focusedRoute.destination, ignoreCase = true)
                    )
            }
        } else {
            val baseStops = uiState.nearbyStops.ifEmpty { uiState.stops }
            when (selectedModa) {
                ModaTransportasi.KERETA_API -> baseStops.filter {
                    it.id.startsWith("STN-") || it.corridorsServed.contains("KAI", ignoreCase = true)
                }
                ModaTransportasi.BUS -> baseStops.filter {
                    it.corridorsServed.contains("TMB", ignoreCase = true) ||
                        it.corridorsServed.contains("MJT", ignoreCase = true)
                }
                ModaTransportasi.ANGKOT -> baseStops.filter {
                    it.corridorsServed.contains("Angkot", ignoreCase = true)
                }
                ModaTransportasi.SEMUA -> baseStops
            }
        }
    }

    val drawerMenuItems = listOf(
        DrawerMenuItem("home", "Peta Utama", Icons.Outlined.DirectionsCar, activeDrawerItem == "home") {
            activeDrawerItem = "home"
            selectedModa = ModaTransportasi.SEMUA
            viewModel.clearRouteSelection()
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("bus", "Bus Kota (TMB & MJT)", Icons.Outlined.DirectionsBus, activeDrawerItem == "bus") {
            activeDrawerItem = "bus"
            selectedModa = ModaTransportasi.BUS
            viewModel.clearRouteSelection()
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("angkot", "Angkot Bandung", Icons.Outlined.AirportShuttle, activeDrawerItem == "angkot") {
            activeDrawerItem = "angkot"
            selectedModa = ModaTransportasi.ANGKOT
            viewModel.clearRouteSelection()
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("train", "Kereta Api Antarkota", Icons.Outlined.Public, activeDrawerItem == "train") {
            activeDrawerItem = "train"
            selectedModa = ModaTransportasi.KERETA_API
            viewModel.clearRouteSelection()
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("stops", "Halte & Stasiun", Icons.Outlined.Place, activeDrawerItem == "stops") {
            scope.launch { drawerState.close() }
            onViewAllStops()
        },
        DrawerMenuItem("favorites", "Rute & Halte Favorit", Icons.Outlined.FavoriteBorder, activeDrawerItem == "favorites") {
            scope.launch { drawerState.close() }
            onOpenFavorites()
        },
        DrawerMenuItem("fares", "Informasi Tarif", Icons.Outlined.Payments, activeDrawerItem == "fares") {
            scope.launch { drawerState.close() }
            onOpenFares()
        },
        DrawerMenuItem("settings", "Pengaturan", Icons.Outlined.Settings, activeDrawerItem == "settings") {
            scope.launch { drawerState.close() }
            onOpenProfile()
        }
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(305.dp),
                drawerContainerColor = InDriveDarkSurface,
                drawerShape = RoundedCornerShape(topEnd = 0.dp, bottomEnd = 0.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch { drawerState.close() }
                                onOpenProfile()
                            }
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(InDriveAvatarBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profil Pengguna",
                                tint = Color(0xFF101827),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wargi Bandung",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InDriveTextPrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                repeat(5) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = InDriveStarGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Bandung Raya",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InDriveTextSecondary
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Buka Profil",
                            tint = InDriveTextPrimary
                        )
                    }

                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(drawerMenuItems) { item ->
                            val rowBg = if (item.selected) InDriveSelectedDrawer else Color.Transparent
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .clickable(onClick = item.onClick)
                                    .padding(horizontal = 20.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = InDriveTextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(18.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InDriveTextPrimary,
                                    fontWeight = if (item.selected) FontWeight.Medium else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = {
                                scope.launch { drawerState.close() }
                                onViewAllRoutes()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = InDriveLime,
                                contentColor = InDriveOnLime
                            )
                        ) {
                            Text(
                                text = "Lihat Semua Rute",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InDriveOnLime
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(32.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenMap()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Map,
                                    contentDescription = "Peta Layar Penuh",
                                    tint = InDriveTextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenFares()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = "Daftar Tarif",
                                    tint = InDriveTextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onOpenSearch()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = "Pencarian Lengkap",
                                    tint = InDriveTextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(InDriveDarkBg)
        ) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(12.8)
                        controller.setCenter(
                            GeoPoint(Constants.BANDUNG_LATITUDE, Constants.BANDUNG_LONGITUDE)
                        )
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

                    // 1. GAMBAR GARIS RUTE (MENGIKUTI KELOKAN JALAN BANDUNG)
                    val routesToDraw = if (focusedRoute != null) {
                        listOf(focusedRoute)
                    } else {
                        recommendedRoutes
                    }

                    routesToDraw.forEach { route ->
                        val geoPoints = uiState.routePolylines[route.id].orEmpty()
                        if (geoPoints.size >= 2) {
                            val isFocused = focusedRoute?.id == route.id
                            val routeColor = viewModel.getRouteColor(route)

                            // Layer 1: Garis tepi gelap agar setiap jalur terpisah tegas saat bertumpuk
                            val casingLine = Polyline(mapView).apply {
                                setPoints(geoPoints)
                                outlinePaint.color = android.graphics.Color.argb(
                                    if (isFocused) 245 else 190,
                                    15, 23, 42
                                )
                                outlinePaint.strokeWidth = if (isFocused) 16f else 9.5f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                                outlinePaint.isAntiAlias = true
                            }

                            // Layer 2: Garis utama berwarna sesuai rute/koridor
                            val mainLine = Polyline(mapView).apply {
                                setPoints(geoPoints)
                                title = "${route.code} · ${route.name}"
                                snippet = "${route.origin} → ${route.destination}"
                                outlinePaint.color = routeColor
                                outlinePaint.strokeWidth = if (isFocused) 10.5f else 5.5f
                                outlinePaint.strokeCap = Paint.Cap.ROUND
                                outlinePaint.strokeJoin = Paint.Join.ROUND
                                outlinePaint.isAntiAlias = true
                                outlinePaint.alpha = if (isFocused) 255 else 215

                                setOnClickListener { _, _, _ ->
                                    selectedStop = null
                                    if (isFocused) {
                                        viewModel.clearRouteSelection()
                                    } else {
                                        viewModel.selectRoute(route.id)
                                    }
                                    true
                                }
                            }

                            mapView.overlays.add(casingLine)
                            mapView.overlays.add(mainLine)

                            // Jika rute sedang difokuskan, tampilkan titik Awal & Akhir rute
                            if (isFocused) {
                                mapView.overlays.add(
                                    Marker(mapView).apply {
                                        position = geoPoints.first()
                                        title = "Awal: ${route.origin}"
                                        snippet = route.code
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    }
                                )
                                mapView.overlays.add(
                                    Marker(mapView).apply {
                                        position = geoPoints.last()
                                        title = "Tujuan: ${route.destination}"
                                        snippet = route.code
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    }
                                )
                            }
                        }
                    }

                    // 2. MARKER HALTE / STASIUN
                    visibleStops.forEach { stop ->
                        val marker = Marker(mapView).apply {
                            position = GeoPoint(stop.latitude, stop.longitude)
                            title = stop.name
                            snippet = stop.corridorsServed
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            setOnMarkerClickListener { _, _ ->
                                selectedStop = stop
                                true
                            }
                        }
                        mapView.overlays.add(marker)
                    }

                    // 3. MARKER LOKASI PENGGUNA
                    val userLat = uiState.latitude
                    val userLon = uiState.longitude
                    if (userLat != null && userLon != null) {
                        mapView.overlays.add(
                            Marker(mapView).apply {
                                position = GeoPoint(userLat, userLon)
                                title = "Titik Penjemputan Anda"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            }
                        )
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { scope.launch { drawerState.open() } },
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = InDriveDarkSurface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Buka Menu",
                            tint = InDriveTextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    onClick = { requestDeviceLocation() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = InDriveDarkSurface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Titik penjemputan",
                                style = MaterialTheme.typography.labelSmall,
                                color = InDriveTextSecondary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = uiState.locationLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InDriveTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Perbarui Lokasi",
                            tint = InDriveTextPrimary
                        )
                    }
                }
            }

            selectedStop?.let { stop ->
                Surface(
                    onClick = { onStopClick(stop.id) },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .offset(y = (-75).dp),
                    shape = RoundedCornerShape(16.dp),
                    color = InDriveDarkSurface,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Place, contentDescription = null, tint = InDriveLime)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stop.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InDriveTextPrimary
                            )
                            Text(
                                text = stop.corridorsServed,
                                style = MaterialTheme.typography.bodySmall,
                                color = InDriveTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { selectedStop = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Tutup",
                                tint = InDriveTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Surface(
                        onClick = { requestDeviceLocation() },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp),
                        shape = CircleShape,
                        color = InDriveDarkSurface.copy(alpha = 0.96f),
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = "Lokasi Saya",
                                tint = InDriveTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.54f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    color = InDriveDarkSurface,
                    shadowElevation = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(InDriveDarkDivider)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModaTransportasi.entries.forEach { mode ->
                                val isSelected = selectedModa == mode && focusedRoute == null
                                val cardBg = if (isSelected) InDriveSelectedMode else Color.Transparent
                                Column(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBg)
                                        .clickable {
                                            selectedModa = mode
                                            selectedStop = null
                                            viewModel.clearRouteSelection()
                                            if (mode == ModaTransportasi.SEMUA) {
                                                mapReference.value?.controller?.animateTo(
                                                    GeoPoint(Constants.BANDUNG_LATITUDE, Constants.BANDUNG_LONGITUDE)
                                                )
                                                mapReference.value?.controller?.setZoom(12.8)
                                            }
                                            activeDrawerItem = when (mode) {
                                                ModaTransportasi.BUS -> "bus"
                                                ModaTransportasi.ANGKOT -> "angkot"
                                                ModaTransportasi.KERETA_API -> "train"
                                                ModaTransportasi.SEMUA -> "home"
                                            }
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(mode.accentColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = mode.icon,
                                            contentDescription = mode.label,
                                            tint = mode.accentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = InDriveTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Banner indikator ketika sedang fokus pada 1 rute
                        focusedRoute?.let { activeRoute ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = InDriveSelectedMode.copy(alpha = 0.75f),
                                border = BorderStroke(1.dp, InDriveLime.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(viewModel.getRouteColor(activeRoute)))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Fokus Jalur: ${activeRoute.code}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InDriveLime,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeRoute.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InDriveTextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    TextButton(
                                        onClick = { onRouteClick(activeRoute.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Detail",
                                            color = InDriveLime,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.clearRouteSelection() },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Tampilkan Semua Garis",
                                            tint = InDriveTextPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        OutlinedTextField(
                            value = destinationQuery,
                            onValueChange = { destinationQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            placeholder = {
                                Text(
                                    text = "Mau pergi kemana hari ini?",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = InDriveTextPrimary.copy(alpha = 0.85f)
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "Cari Tujuan",
                                    tint = InDriveTextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            },
                            trailingIcon = {
                                if (destinationQuery.isNotEmpty()) {
                                    IconButton(onClick = { destinationQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Hapus Pencarian",
                                            tint = InDriveTextSecondary
                                        )
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = InDriveDarkCard,
                                unfocusedContainerColor = InDriveDarkCard,
                                focusedBorderColor = InDriveLime,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = InDriveTextPrimary,
                                unfocusedTextColor = InDriveTextPrimary,
                                cursorColor = InDriveLime
                            )
                        )

                        Spacer(Modifier.height(8.dp))

                        if (destinationQuery.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rekomendasi transportasi ke \"$destinationQuery\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InDriveLime,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${recommendedRoutes.size} rute",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InDriveTextSecondary
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            if (recommendedRoutes.isEmpty()) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Rute tujuan tidak ditemukan",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InDriveTextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Coba ketik tujuan seperti Dago, Leuwipanjang, Cicaheum, Ledeng, Gambir, atau Surabaya.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InDriveTextSecondary
                                        )
                                    }
                                }
                            } else {
                                items(recommendedRoutes, key = Route::id) { route ->
                                    val isFocused = uiState.selectedRouteId == route.id
                                    InDriveRouteRow(
                                        route = route,
                                        isFocused = isFocused,
                                        routeColor = Color(viewModel.getRouteColor(route)),
                                        onClick = {
                                            selectedStop = null
                                            if (isFocused) {
                                                viewModel.clearRouteSelection()
                                            } else {
                                                viewModel.selectRoute(route.id)
                                            }
                                        },
                                        onDetailClick = { onRouteClick(route.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InDriveRouteRow(
    route: Route,
    isFocused: Boolean,
    routeColor: Color,
    onClick: () -> Unit,
    onDetailClick: () -> Unit
) {
    val moda = detectRouteModa(route)
    val leadingIcon = when (moda) {
        ModaTransportasi.KERETA_API -> Icons.Outlined.Train
        ModaTransportasi.ANGKOT -> Icons.Outlined.AirportShuttle
        else -> Icons.Outlined.DirectionsBus
    }

    val (fareTitle, fareSubtitle) = when {
        route.fare > 0 -> formatRupiahCompact(route.fare) to "Tarif resmi"
        moda == ModaTransportasi.KERETA_API -> "Access by KAI" to "Cek kelas kursi"
        moda == ModaTransportasi.ANGKOT -> "Tarif Perwal" to "Sesuai jarak"
        else -> "Cek operator" to route.operator
    }

    val rowBackground = if (isFocused) InDriveDarkCard else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = if (isFocused) 10.dp else 0.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (isFocused) routeColor.copy(alpha = 0.22f) else InDriveDarkCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = if (isFocused) routeColor else InDriveTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(routeColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = route.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFocused) InDriveLime else InDriveTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${route.code} · ${route.origin} → ${route.destination}",
                style = MaterialTheme.typography.bodySmall,
                color = InDriveTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = fareTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (route.fare > 0) InDriveLime else InDriveTextPrimary
            )
            Text(
                text = fareSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InDriveTextSecondary
            )
        }
        IconButton(
            onClick = onDetailClick,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detail Rute",
                tint = InDriveTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun detectRouteModa(route: Route): ModaTransportasi {
    return when {
        route.id.startsWith("KAI", ignoreCase = true) ||
            route.code.contains("KA ", ignoreCase = true) ||
            route.operator.contains("KAI", ignoreCase = true) -> ModaTransportasi.KERETA_API
        route.id.startsWith("ANG", ignoreCase = true) ||
            route.code.contains("Angkot", ignoreCase = true) ||
            route.operator.contains("Angkot", ignoreCase = true) -> ModaTransportasi.ANGKOT
        else -> ModaTransportasi.BUS
    }
}

private fun formatRupiahCompact(value: Int): String =
    NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(value).replace(",00", "")