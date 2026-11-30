/*
 * CampsiteMap.kt
 * OpenStreetMap views for campsite geolocation:
 * - CampsiteLocationMap shows the owner's pin to entrants and can open a maps app.
 * - LocationPickerDialog lets an owner tap the map to set the campsite's location.
 * Uses osmdroid, so no Google Maps API key is needed.
 * AI use: Claude (Anthropic) helped write the osmdroid and Compose code.
 */
package com.example.code.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.MotionEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.code.model.GeoLocation
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

private const val PIN_ZOOM = 15.0

/** osmdroid needs a user agent (OpenStreetMap tile rules) and a cache folder before the first map. */
private fun configureOsmdroid(context: Context) {
    val config = Configuration.getInstance()
    config.load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    // OpenStreetMap asks apps to name themselves clearly in the User-Agent
    config.userAgentValue = "CampDraw/1.0 (CMPUT 301 team Symbol; ${context.packageName})"
    val base = File(context.cacheDir, "osmdroid")
    config.osmdroidBasePath = base
    config.osmdroidTileCache = File(base, "tiles")
}

/**
 * Map with one pin. When [onTap] is given, tapping the map reports the tapped point.
 */
@Composable
private fun OsmMap(
    latitude: Double,
    longitude: Double,
    pinTitle: String,
    modifier: Modifier = Modifier,
    onTap: ((Double, Double) -> Unit)? = null,
) {
    val context = LocalContext.current
    val mapView = remember {
        configureOsmdroid(context.applicationContext)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            // Required attribution for OpenStreetMap tiles
            overlays.add(CopyrightOverlay(context).apply {
                setCopyrightNotice(tileProvider.tileSource.copyrightNotice)
            })
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
            controller.setZoom(PIN_ZOOM)
            controller.setCenter(GeoPoint(latitude, longitude))
            // Let the map be dragged inside a scrolling screen
            setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_DOWN) {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                }
                false
            }
        }
    }
    val marker = remember {
        Marker(mapView).apply { setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM) }
    }
    // Last point the camera moved to (plain holder, so redraws do not trigger recomposition)
    val shownPoint = remember { doubleArrayOf(latitude, longitude) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(mapView, lifecycle) {
        mapView.overlays.add(marker)
        if (onTap != null) {
            mapView.overlays.add(0, MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    onTap(p.latitude, p.longitude)
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean = false
            }))
        }
        // Pause and resume the map with the app, not only with this screen
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            val point = GeoPoint(latitude, longitude)
            marker.position = point
            marker.title = pinTitle
            // Only move the camera when the location itself changes, not on every redraw
            if (shownPoint[0] != latitude || shownPoint[1] != longitude) {
                shownPoint[0] = latitude
                shownPoint[1] = longitude
                map.controller.animateTo(point)
            }
            map.invalidate()
        },
    )
}

/** Opens the location in the phone's maps app, or in the browser if there is none. */
fun openInMapsApp(context: Context, latitude: Double, longitude: Double, label: String) {
    val geo = Intent(Intent.ACTION_VIEW, Uri.parse(GeoLocation.geoUri(latitude, longitude, label)))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(geo)
    } catch (_: ActivityNotFoundException) {
        val web = Intent(Intent.ACTION_VIEW, Uri.parse(GeoLocation.webUrl(latitude, longitude)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(web)
        } catch (_: ActivityNotFoundException) {
            // Nothing can show a map on this device; the coordinates are still shown as text.
        }
    }
}

/**
 * Shows the campsite's location on a map for entrants, with a button to open it in a maps app.
 * Nothing is shown when the campsite has no saved location (including old (0, 0) records).
 */
@Composable
fun CampsiteLocationMap(
    name: String,
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier,
) {
    if (!GeoLocation.hasSavedLocation(latitude, longitude)) return
    val context = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OsmMap(
            latitude = latitude,
            longitude = longitude,
            pinTitle = name,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .testTag("campsiteMap")
                .semantics { contentDescription = "Map showing the location of $name" },
        )
        OutlinedButton(
            onClick = { openInMapsApp(context, latitude, longitude, name) },
            modifier = Modifier.testTag("openInMapsButton"),
        ) {
            Text("Open in Maps")
        }
    }
}

/**
 * Lets the owner tap the map to choose the campsite's location.
 *
 * @param latitude starting latitude, or null to start at the default place.
 * @param longitude starting longitude, or null to start at the default place.
 * @param onPick called with the chosen point when the owner confirms.
 * @param onDismiss called when the owner cancels.
 */
@Composable
fun LocationPickerDialog(
    latitude: Double?,
    longitude: Double?,
    onPick: (Double, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val start = if (latitude != null && longitude != null && GeoLocation.hasSavedLocation(latitude, longitude)) {
        latitude to longitude
    } else {
        GeoLocation.DEFAULT_LATITUDE to GeoLocation.DEFAULT_LONGITUDE
    }
    var picked by remember { mutableStateOf(start) }

    Dialog(onDismissRequest = onDismiss) {
        Card {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Pick campsite location", style = MaterialTheme.typography.titleLarge)
                Text("Tap the map to move the pin.")
                OsmMap(
                    latitude = picked.first,
                    longitude = picked.second,
                    pinTitle = "Campsite",
                    onTap = { lat, lng -> picked = lat to lng },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .testTag("locationPickerMap")
                        .semantics { contentDescription = "Map to choose the campsite location" },
                )
                Text(
                    "${GeoLocation.format(picked.first)}, ${GeoLocation.format(picked.second)}",
                    modifier = Modifier.testTag("pickedCoordinates"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancel") }
                    Button(
                        onClick = { onPick(picked.first, picked.second) },
                        modifier = Modifier.testTag("useLocationButton"),
                    ) {
                        Text("Use this location")
                    }
                }
            }
        }
    }
}
