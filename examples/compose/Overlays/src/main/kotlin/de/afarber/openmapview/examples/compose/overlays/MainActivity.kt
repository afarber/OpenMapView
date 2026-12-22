/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.compose.overlays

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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import de.afarber.openmapview.CameraPosition
import de.afarber.openmapview.LatLng
import de.afarber.openmapview.PredefinedTileProviders
import de.afarber.openmapview.compose.OpenMap
import de.afarber.openmapview.compose.TileOverlay
import de.afarber.openmapview.compose.rememberCameraPositionState
import kotlin.math.roundToInt

private val NAMES = listOf("Hiking trails", "Cycling routes", "Mountain bike routes")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the system bars, with readable status bar icons
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                OverlaysScreen()
            }
        }
    }
}

@Composable
fun OverlaysScreen() {
    val cameraPositionState = rememberCameraPositionState { position = CameraPosition(LatLng(51.4720, 7.2300), 13f) }
    // Each overlay draws transparent tiles of a public OpenStreetMap service over the base map.
    // Remembered, so recompositions keep the overlays and their downloaded tiles.
    val providers =
        remember {
            listOf(
                PredefinedTileProviders.waymarkedTrailsHiking(),
                PredefinedTileProviders.waymarkedTrailsCycling(),
                PredefinedTileProviders.waymarkedTrailsMtb(),
            )
        }
    // Saved as a plain list, so the switches keep their state over a rotation
    val visible =
        rememberSaveable(saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })) {
            mutableStateListOf(true, true, true)
        }
    var transparency by rememberSaveable { mutableFloatStateOf(0f) }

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
            providers.forEachIndexed { index, provider ->
                // A changed transparency or visibility updates the same overlay, which keeps
                // its tiles, so showing it again is instant
                TileOverlay(tileProvider = provider, transparency = transparency, visible = visible[index])
            }
        }

        Controls(
            portrait,
            Modifier.padding(16.dp).onSizeChanged { controlsBottom = with(density) { it.height.toDp() } + 16.dp },
        ) {
            // The visible overlays and their transparency
            Card {
                Text(
                    text = "${visible.count { it }} of 3 overlays, ${(transparency * 100).roundToInt()}% transparent",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            // One switch per overlay, and the transparency of all overlays
            Card(modifier = if (portrait) Modifier.fillMaxWidth() else Modifier.width(260.dp)) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    NAMES.forEachIndexed { index, name ->
                        Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, modifier = Modifier.weight(1f))
                            Switch(checked = visible[index], onCheckedChange = { visible[index] = it })
                        }
                    }
                    Text(
                        "Transparency",
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = transparency,
                        onValueChange = { transparency = it },
                        valueRange = 0f..0.9f,
                        steps = 8,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    // The overlay services require attribution, like the base map
                    Text(
                        "Overlays: © Waymarked Trails, © OpenStreetMap contributors",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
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
