package com.geoakses.app.ui.screen.home

import android.Manifest
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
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
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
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
                        mapReference.value?.controller?.animateTo(
                            GeoPoint(location.latitude, location.longitude)
                        )
                        mapReference.value?.controller?.setZoom(15.0)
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

    val visibleStops = remember(uiState.nearbyStops, selectedModa) {
        when (selectedModa) {
            ModaTransportasi.KERETA_API -> uiState.nearbyStops.filter {
                it.id.startsWith("STN-") || it.corridorsServed.contains("KAI", ignoreCase = true)
            }
            ModaTransportasi.BUS -> uiState.nearbyStops.filter {
                it.corridorsServed.contains("TMB", ignoreCase = true) ||
                    it.corridorsServed.contains("MJT", ignoreCase = true)
            }
            ModaTransportasi.ANGKOT -> uiState.nearbyStops.filter {
                it.corridorsServed.contains("Angkot", ignoreCase = true)
            }
            ModaTransportasi.SEMUA -> uiState.nearbyStops
        }
    }

    val drawerMenuItems = listOf(
        DrawerMenuItem("home", "Peta Utama", Icons.Outlined.DirectionsCar, activeDrawerItem == "home") {
            activeDrawerItem = "home"
            selectedModa = ModaTransportasi.SEMUA
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("bus", "Bus Kota (TMB & MJT)", Icons.Outlined.DirectionsBus, activeDrawerItem == "bus") {
            activeDrawerItem = "bus"
            selectedModa = ModaTransportasi.BUS
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("angkot", "Angkot Bandung", Icons.Outlined.AirportShuttle, activeDrawerItem == "angkot") {
            activeDrawerItem = "angkot"
            selectedModa = ModaTransportasi.ANGKOT
            scope.launch { drawerState.close() }
        },
        DrawerMenuItem("train", "Kereta Api Antarkota", Icons.Outlined.Public, activeDrawerItem == "train") {
            activeDrawerItem = "train"
            selectedModa = ModaTransportasi.KERETA_API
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
                        controller.setZoom(Constants.DEFAULT_MAP_ZOOM)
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
                                val isSelected = selectedModa == mode
                                val cardBg = if (isSelected) InDriveSelectedMode else Color.Transparent
                                Column(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(cardBg)
                                        .clickable {
                                            selectedModa = mode
                                            selectedStop = null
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

                        Spacer(Modifier.height(10.dp))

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
                                    InDriveRouteRow(
                                        route = route,
                                        onClick = { onRouteClick(route.id) }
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
    onClick: () -> Unit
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(InDriveDarkCard),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = InDriveTextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = route.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = InDriveTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${route.code} · ${route.origin} → ${route.destination}",
                style = MaterialTheme.typography.bodySmall,
                color = InDriveTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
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