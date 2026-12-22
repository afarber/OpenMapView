/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.views.clicks;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.os.BundleCompat;
import de.afarber.openmapview.BitmapDescriptorFactory;
import de.afarber.openmapview.CameraUpdateFactory;
import de.afarber.openmapview.Circle;
import de.afarber.openmapview.CircleOptions;
import de.afarber.openmapview.LatLng;
import de.afarber.openmapview.Marker;
import de.afarber.openmapview.MarkerOptions;
import de.afarber.openmapview.OpenMapView;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private static final LatLng CITY_HALL = new LatLng(51.4817, 7.2165);
    private static final String STATE_TAP = "tap";
    private static final String STATE_MARKERS = "markers";

    private OpenMapView mapView;
    private TextView status;
    private Circle lastTap;
    private final List<Marker> markers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Draw behind the system bars, with readable status bar icons
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mapView = findViewById(R.id.map_view);
        status = findViewById(R.id.status);
        // A fractional zoom: taps are converted to coordinates at any zoom
        mapView.moveCamera(CameraUpdateFactory.newLatLngZoom(CITY_HALL, 14.5f));

        // On a phone in portrait the panel is stacked below the status card, see layout-port.
        // There the map padding keeps the map content below both.
        View controls = findViewById(R.id.controls);
        if (controls != null) {
            controls.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    mapView.setMapPadding(0, bottom, 0, 0));
        }
        if (savedInstanceState == null) {
            status.setText(R.string.hint);
        } else {
            // After a rotation: the tap circle and the markers come back from the saved state,
            // the status text restores itself (android:freezesText)
            LatLng tap = BundleCompat.getParcelable(savedInstanceState, STATE_TAP, LatLng.class);
            if (tap != null) {
                showTap(tap);
            }
            List<LatLng> dropped = BundleCompat.getParcelableArrayList(savedInstanceState, STATE_MARKERS, LatLng.class);
            if (dropped != null) {
                for (LatLng position : dropped) {
                    dropMarker(position);
                }
            }
        }

        // A tap reports its coordinates
        mapView.setOnMapClickListener(latLng -> {
            showTap(latLng);
            status.setText(getString(R.string.tapped, latLng.latitude, latLng.longitude));
        });

        // A long press drops a numbered marker; tapping it opens its info window
        mapView.setOnMapLongClickListener(latLng -> {
            dropMarker(latLng);
            status.setText(getString(R.string.dropped, markers.size(), latLng.latitude, latLng.longitude));
        });

        findViewById(R.id.button_clear).setOnClickListener(v -> {
            for (Marker marker : markers) {
                mapView.removeMarker(marker);
            }
            markers.clear();
            status.setText(R.string.cleared);
        });
    }

    // The map does not keep its shapes and markers over a rotation, so the app saves their positions
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (lastTap != null) {
            outState.putParcelable(STATE_TAP, lastTap.getCenter());
        }
        ArrayList<LatLng> dropped = new ArrayList<>();
        for (Marker marker : markers) {
            dropped.add(marker.getPosition());
        }
        outState.putParcelableArrayList(STATE_MARKERS, dropped);
    }

    // The circle is a live shape, moved with a setter
    private void showTap(LatLng latLng) {
        if (lastTap == null) {
            lastTap = mapView.addCircle(new CircleOptions()
                    .center(latLng)
                    .radius(80f)
                    .strokeColor(0xFF1E88E5)
                    .strokeWidth(4f)
                    .fillColor(0x401E88E5));
        } else {
            lastTap.setCenter(latLng);
        }
    }

    private void dropMarker(LatLng latLng) {
        markers.add(mapView.addMarker(new MarkerOptions()
                .position(latLng)
                .title(getString(R.string.marker_title, markers.size() + 1))
                .snippet(String.format(java.util.Locale.ROOT, "%.5f, %.5f", latLng.latitude, latLng.longitude))
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))));
    }
}
