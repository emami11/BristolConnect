package com.example.britstolconnect.features.report.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.britstolconnect.features.report.model.Coordinates
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

private val BristolCentre = Coordinates(51.4545, -2.5879)

// OpenStreetMap's rules (https://operations.osmfoundation.org/policies/tiles/) say every app must
// send a name that identifies it, and they block apps that don't.
private const val MAP_USER_AGENT = "BristolConnect/1.0 (+https://github.com/emami11/BristolConnect)"

/**
 * The same map as osmdroid's built-in MAPNIK source, except that MAPNIK always sends the package
 * name ("com.example...") instead of our own name. It still follows OpenStreetMap's limits:
 * 2 downloads at a time, no bulk downloads and nothing downloaded in advance.
 */
private val BristolConnectTiles = XYTileSource(
    "BristolConnectOSM", // also the name of the folder where downloaded map images are kept
    0,
    19,
    256,
    ".png",
    arrayOf("https://tile.openstreetmap.org/"),
    "© OpenStreetMap contributors",
    TileSourcePolicy(
        2,
        TileSourcePolicy.FLAG_NO_BULK or
                TileSourcePolicy.FLAG_NO_PREVENTIVE or
                TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL
    )
)

/**
 * A full-screen map for choosing the exact spot. The pin stays in the middle and the user drags
 * the map underneath it, which is easier than dropping a pin accurately with a fingertip.
 */
@Composable
fun LocationPickerScreen(
    start: Coordinates?,
    onPick: (Coordinates) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context, start) }
    DisposableEffect(mapView) {
        onDispose { mapView.onDetach() } // release tiles and threads when the screen closes
    }

    BackHandler { onCancel() }

    Scaffold(
        topBar = { ReportTopBar(title = "Choose the spot", onBack = onCancel) },
        bottomBar = {
            BottomActionBar {
                Text(
                    text = "Drag the map until the pin is on the problem.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        val centre = mapView.mapCenter
                        onPick(Coordinates(centre.latitude, centre.longitude))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = ControlShape
                ) {
                    Text("Use this spot")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

            // Moved up so the tip of the pin, not its middle, marks the centre of the map.
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = "Chosen spot",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .offset(y = (-20).dp)
                    .size(48.dp)
            )

            Surface(
                modifier = Modifier.align(Alignment.BottomStart),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    text = "Map data © OpenStreetMap contributors",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun createMapView(context: Context, start: Coordinates?): MapView {
    Configuration.getInstance().apply {
        load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        userAgentValue = MAP_USER_AGENT
    }
    val centre = start ?: BristolCentre
    return MapView(context).apply {
        setTileSource(BristolConnectTiles)
        setMultiTouchControls(true)
        controller.setZoom(if (start == null) 14.0 else 18.0)
        controller.setCenter(GeoPoint(centre.latitude, centre.longitude))
    }
}