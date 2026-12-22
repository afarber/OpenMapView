/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.compose.clicks

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import de.afarber.openmapview.BitmapDescriptorFactory
import de.afarber.openmapview.CameraPosition
import de.afarber.openmapview.LatLng
import de.afarber.openmapview.compose.Circle
import de.afarber.openmapview.compose.Marker
import de.afarber.openmapview.compose.OpenMap
import de.afarber.openmapview.compose.rememberCameraPositionState
import de.afarber.openmapview.compose.rememberMarkerState

private val CITY_HALL = LatLng(51.4817, 7.2165)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars, with readable status bar icons
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                ClicksScreen()
            }
        }
    }
}

private fun LatLng.format() = "%.5f, %.5f".format(latitude, longitude)

@Composable
fun ClicksScreen() {
    // A fractional zoom: taps are converted to coordinates at any zoom
    val cameraPositionState = rememberCameraPositionState { position = CameraPosition(CITY_HALL, 14.5f) }
    // LatLng is Parcelable, so the tap and the dropped markers survive rotation too
    var lastTap by rememberSaveable { mutableStateOf<LatLng?>(null) }
    var drops by rememberSaveable { mutableStateOf(listOf<LatLng>()) }
    var status by rememberSaveable { mutableStateOf("Tap the map, or long-press to drop a marker") }

    // On a phone in portrait there is no room for the panel beside the status card: it goes
    // below it, and the content padding keeps the map content below both
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val density = LocalDensity.current
    var controlsBottom by remember { mutableStateOf(0.dp) }

    // Keep the map and its controls clear of the system bars and the display cutout
    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        OpenMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            contentPadding = PaddingValues(top = if (portrait) controlsBottom else 0.dp),
            // A tap reports its coordinates
            onMapClick = {
                lastTap = it
                status = "Tap at ${it.format()}"
            },
            // A long press drops a numbered marker; tapping it opens its info window
            onMapLongClick = {
                drops = drops + it
                status = "Marker ${drops.size} at ${it.format()}"
            },
        ) {
            // A changed center moves the same circle on the map
            lastTap?.let { tap ->
                Circle(
                    center = tap,
                    radius = 80f,
                    strokeColor = Color(0xFF1E88E5),
                    strokeWidth = 4f,
                    fillColor = Color(0x401E88E5),
                )
            }
            drops.forEachIndexed { index, position ->
                key(index) {
                    Marker(
                        state = rememberMarkerState(position),
                        title = "Marker ${index + 1}",
                        snippet = position.format(),
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
                    )
                }
            }
        }

        Controls(
            portrait,
            Modifier.padding(16.dp).onSizeChanged { controlsBottom = with(density) { it.height.toDp() } + 16.dp },
        ) {
            // The last tap or long press
            Card {
                Text(status, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
            }

            FilledTonalButton(
                onClick = {
                    drops = emptyList()
                    status = "Markers removed"
                },
            ) {
                Text("Clear markers")
            }
        }
    }
}

// The status card and the panel: in the top corners of a wide screen, one below the other on a
// phone in portrait
@Composable
private fun Controls(
    portrait: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (portrait) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    } else {
        Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { content() }
    }
}
