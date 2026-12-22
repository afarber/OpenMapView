/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.compose.draggablemarkers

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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import de.afarber.openmapview.BitmapDescriptorFactory
import de.afarber.openmapview.CameraUpdateFactory
import de.afarber.openmapview.LatLng
import de.afarber.openmapview.LatLngBounds
import de.afarber.openmapview.compose.Marker
import de.afarber.openmapview.compose.MarkerState
import de.afarber.openmapview.compose.OpenMap
import de.afarber.openmapview.compose.Polyline
import de.afarber.openmapview.compose.rememberCameraPositionState

private val START = LatLng(51.4783, 7.2231)
private val DESTINATION = LatLng(51.4452, 7.2622)

// Room around the route at start, for the markers and the cards
private val FIT_PADDING = 72.dp

// A marker of the route, with a state that follows the drags
private class Stop(
    val id: Int,
    val title: String,
    val hue: Float,
    position: LatLng,
) {
    val state = MarkerState(position)
}

// Saves the route over a rotation, each marker as a list of simple values
private val RouteSaver =
    listSaver<MutableList<Stop>, List<Any>>(
        save = { route -> route.map { listOf(it.id, it.title, it.hue, it.state.position.latitude, it.state.position.longitude) } },
        restore = { saved ->
            saved.map { Stop(it[0] as Int, it[1] as String, it[2] as Float, LatLng(it[3] as Double, it[4] as Double)) }.toMutableStateList()
        },
    )

private fun LatLng.format() = "%.5f, %.5f".format(latitude, longitude)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars, with readable status bar icons
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                DraggableMarkersScreen()
            }
        }
    }
}

@Composable
fun DraggableMarkersScreen() {
    // Start with the whole route on the screen, whatever its size, with room for the markers.
    // Runs once: after a rotation the camera is restored instead.
    val fitPadding = with(LocalDensity.current) { FIT_PADDING.roundToPx() }
    val cameraPositionState =
        rememberCameraPositionState {
            move(CameraUpdateFactory.newLatLngBounds(LatLngBounds.builder().include(START).include(DESTINATION).build(), fitPadding))
        }
    // The route from the start over the stops to the destination
    // rememberSaveable keeps the markers where they were dragged to over a rotation
    val route = rememberSaveable(saver = RouteSaver) { mutableStateListOf() }
    var nextId by rememberSaveable { mutableIntStateOf(0) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var lastDraggedId by rememberSaveable { mutableIntStateOf(-1) }
    val lastDragged = route.firstOrNull { it.id == lastDraggedId }

    // Inserts a stop before the destination, halfway from the previous point
    fun addStop() {
        val previous = route[route.size - 2].state.position
        val next = route.last().state.position
        val middle = LatLng((previous.latitude + next.latitude) / 2, (previous.longitude + next.longitude) / 2)
        val title = "Stop ${route.size - 1}"
        route.add(route.size - 1, Stop(nextId++, title, BitmapDescriptorFactory.HUE_ORANGE, middle))
        message = "$title added"
    }

    fun reset() {
        route.clear()
        route.add(Stop(nextId++, "Start", BitmapDescriptorFactory.HUE_GREEN, START))
        route.add(Stop(nextId++, "Destination", BitmapDescriptorFactory.HUE_RED, DESTINATION))
        addStop()
        message = "Drag a marker to change the route"
        lastDraggedId = -1
    }

    if (route.isEmpty()) reset()

    // The marker being dragged, if any: isDragging is true from drag start to drag end
    val dragging = route.firstOrNull { it.state.isDragging }
    LaunchedEffect(dragging) {
        if (dragging != null) {
            lastDraggedId = dragging.id
            message = null
        }
    }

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
        ) {
            // Reads the marker positions, so the route follows the dragged marker
            Polyline(points = route.map { it.state.position }, strokeColor = Color(0xFF1E88E5), strokeWidth = 8f)
            route.forEach { stop ->
                key(stop.id) {
                    Marker(
                        state = stop.state,
                        title = stop.title,
                        draggable = true,
                        icon = BitmapDescriptorFactory.defaultMarker(stop.hue),
                    )
                }
            }
        }

        Controls(
            portrait,
            Modifier.padding(16.dp).onSizeChanged { controlsBottom = with(density) { it.height.toDp() } + 16.dp },
        ) {
            // The last drag event
            val status =
                when {
                    dragging != null -> "Dragging ${dragging.title}: ${dragging.state.position.format()}"
                    message != null -> message.orEmpty()
                    else -> lastDragged?.let { "Dropped ${it.title} at ${it.state.position.format()}" }.orEmpty()
                }
            Card {
                Text(status, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.titleMedium)
            }

            Column(
                modifier = if (portrait) Modifier.fillMaxWidth() else Modifier.width(200.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { addStop() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Add stop")
                }
                FilledTonalButton(onClick = { reset() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Reset")
                }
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
