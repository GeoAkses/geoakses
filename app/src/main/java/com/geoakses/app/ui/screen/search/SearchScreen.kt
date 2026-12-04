package com.geoakses.app.ui.screen.search

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.geoakses.app.data.model.Route
import com.geoakses.app.data.model.Stop
import com.geoakses.app.ui.component.GeoAksesCategoryChip
import com.geoakses.app.ui.component.GeoAksesEmptyState
import com.geoakses.app.ui.component.GeoAksesErrorState
import com.geoakses.app.ui.component.GeoAksesLoadingState
import com.geoakses.app.ui.component.GeoAksesSearchBar
import com.geoakses.app.ui.component.GeoAksesTopBar
import com.geoakses.app.ui.viewmodel.SearchViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onRouteClick: (String) -> Unit,
    onStopClick: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var category by remember { mutableStateOf("Semua") }
    val query = uiState.query.trim()

    val routes = uiState.routes.filter { route ->
        val isTrain = route.id.startsWith("KAI", true) || route.operator.contains("KAI", true)
        val isAngkot = route.id.startsWith("ANG", true) || route.operator.contains("Angkot", true)
        val isBus = !isTrain && !isAngkot

        val matchesCat = when (category) {
            "Bus" -> isBus
            "Angkot" -> isAngkot
            "Kereta Api" -> isTrain
            "Halte & Stasiun" -> false
            else -> true
        }
        matchesCat && (query.isBlank() || listOf(
            route.code, route.name, route.origin, route.destination, route.operator, route.description
        ).any { value -> value.contains(query, ignoreCase = true) })
    }

    val stops = uiState.stops.filter { stop ->
        val matchesCat = category == "Semua" || category == "Halte & Stasiun" ||
            (category == "Kereta Api" && stop.id.startsWith("STN-"))
        matchesCat && (query.isBlank() || listOf(stop.name, stop.address, stop.corridorsServed)
            .any { value -> value.contains(query, ignoreCase = true) })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GeoAksesTopBar(title = "Mau pergi kemana hari ini?", onBack = onBack)
        GeoAksesSearchBar(
            value = uiState.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = "Ketik tujuan: Dago, Leuwipanjang, Gambir, Surabaya...",
            modifier = Modifier.padding(horizontal = 16.dp),
            onClear = { viewModel.onQueryChange("") }
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("Semua", "Bus", "Angkot", "Kereta Api", "Halte & Stasiun")) { item ->
                GeoAksesCategoryChip(label = item, selected = category == item, onClick = { category = item })
            }
        }

        when {
            uiState.isLoading -> GeoAksesLoadingState(modifier = Modifier.weight(1f))
            query.isNotBlank() && routes.isEmpty() && stops.isEmpty() && uiState.error != null -> GeoAksesErrorState(
                title = "Pencarian belum berhasil",
                description = "Periksa koneksi Anda lalu coba kembali.",
                onRetry = viewModel::loadData,
                modifier = Modifier.padding(16.dp)
            )
            routes.isEmpty() && stops.isEmpty() -> GeoAksesEmptyState(
                title = "Tidak ada hasil ditemukan",
                description = "Coba kata kunci tujuan seperti Dago, Leuwipanjang, Cicaheum, atau Stasiun Bandung.",
                modifier = Modifier.padding(16.dp)
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (routes.isNotEmpty()) {
                    item {
                        Text(
                            "Rekomendasi Rute & Tarif",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(routes, key = { "route:${it.id}" }) { route ->
                        SearchRouteCard(route = route, onClick = { onRouteClick(route.id) })
                    }
                }
                if (stops.isNotEmpty()) {
                    item {
                        Text(
                            "Halte & Stasiun",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(stops, key = { "stop:${it.id}" }) { stop ->
                        SearchStopCard(stop = stop, onClick = { onStopClick(stop.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchRouteCard(route: Route, onClick: () -> Unit) {
    val isTrain = route.id.startsWith("KAI", true) || route.operator.contains("KAI", true)
    val isAngkot = route.id.startsWith("ANG", true) || route.operator.contains("Angkot", true)

    val icon = when {
        isTrain -> Icons.Filled.Train
        isAngkot -> Icons.Filled.AirportShuttle
        else -> Icons.Filled.DirectionsBus
    }
    val fareLabel = when {
        route.fare > 0 -> NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(route.fare).replace(",00", "")
        isTrain -> "Access by KAI"
        isAngkot -> "Tarif Perwal"
        else -> "Cek operator"
    }

    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${route.code} · ${route.operator}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(route.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${route.origin} → ${route.destination}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = fareLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SearchStopCard(stop: Stop, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Halte / Stasiun", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(stop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (stop.address.isNotBlank()) {
                    Text(stop.address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}