package com.example.britstolconnect.bins.ui.centres

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import com.example.britstolconnect.bins.centres.BristolRecyclingCentres
import com.example.britstolconnect.bins.reports.GeoPoint
import org.osmdroid.util.GeoPoint as MapPoint

@Composable
fun CentresRoute(viewModel: CentresViewModel = viewModel(factory = CentresViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CentresScreen(uiState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CentresScreen(uiState: CentresUiState, modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("Recycling centres", fontWeight = FontWeight.SemiBold) }) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            // The map stays put at the top; the list scrolls underneath it (so dragging the map doesn't scroll the page).
            CentresMap(
                home = uiState.home,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            )
            Text(
                "Map data © OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { BookingNotice(onBook = { uriHandler.openUri(BristolRecyclingCentres.BOOKING_URL) }) }
                items(uiState.centres, key = { it.centre.name }) { row ->
                    CentreCard(
                        row = row,
                        onDirections = {
                            uriHandler.openUri(
                                "https://www.google.com/maps/dir/?api=1&destination=${row.centre.latitude},${row.centre.longitude}"
                            )
                        },
                        onBook = { uriHandler.openUri(BristolRecyclingCentres.BOOKING_URL) },
                        onCall = { uriHandler.openUri("tel:${BristolRecyclingCentres.PHONE.replace(" ", "")}") }
                    )
                }
            }
        }
    }
}

/** An OpenStreetMap map (via osmdroid – free, no API key) with a pin for each centre and for home. */
@Composable
private fun CentresMap(home: GeoPoint?, modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) {
        // Android Studio previews can't draw real maps, so show a placeholder there.
        Box(modifier, contentAlignment = Alignment.Center) { Text("Map") }
        return
    }

    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    DisposableEffect(mapView) {
        onDispose { mapView.onDetach() } // release tiles and threads when the screen closes
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.removeAll { it is Marker }
            BristolRecyclingCentres.all.forEach { centre ->
                map.overlays.add(Marker(map).apply {
                    position = MapPoint(centre.latitude, centre.longitude)
                    title = "${centre.name} recycling centre"
                    snippet = centre.address
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
            }
            home?.let {
                map.overlays.add(Marker(map).apply {
                    position = MapPoint(it.latitude, it.longitude)
                    title = "Your home"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                })
            }
            map.invalidate()
        }
    )
}

private fun createMapView(context: Context): MapView {
    // OpenStreetMap asks every app to identify itself.
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        userAgentValue = context.packageName
    }
    return MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(11.5)
        controller.setCenter(MapPoint(51.468, -2.615)) // middle of Bristol, all three centres in view
    }
}

@Composable
private fun BookingNotice(onBook: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Filled.Info, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Book before you go", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    "You need a time slot to visit, and ID showing a Bristol address. Only Bristol residents can use these centres.",
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = onBook, contentPadding = PaddingValues(0.dp)) { Text("Book a visit") }
            }
        }
    }
}

@Composable
private fun CentreCard(row: CentreRow, onDirections: () -> Unit, onBook: () -> Unit, onCall: () -> Unit) {
    val statusColour = if (row.isOpen) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(row.centre.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                row.distanceText?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
            }
            Text(row.centre.address, style = MaterialTheme.typography.bodySmall)
            AssistChip(
                onClick = {},
                label = { Text(row.statusText, fontWeight = FontWeight.SemiBold) },
                colors = AssistChipDefaults.assistChipColors(labelColor = statusColour)
            )
            Text(row.openDaysText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onDirections) { Text("Directions") }
                OutlinedButton(onClick = onBook) { Text("Book") }
                TextButton(onClick = onCall) { Text("Call") }
            }
        }
    }
}
