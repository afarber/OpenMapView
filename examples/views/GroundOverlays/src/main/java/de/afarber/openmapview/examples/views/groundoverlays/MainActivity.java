/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.views.groundoverlays;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.slider.Slider;
import de.afarber.openmapview.BitmapDescriptorFactory;
import de.afarber.openmapview.CameraUpdateFactory;
import de.afarber.openmapview.GroundOverlay;
import de.afarber.openmapview.GroundOverlayOptions;
import de.afarber.openmapview.LatLng;
import de.afarber.openmapview.LatLngBounds;
import de.afarber.openmapview.OpenMapView;

public class MainActivity extends AppCompatActivity {
    private static final float FESTIVAL_WIDTH = 1000f;
    private static final LatLngBounds CAMPUS_BOUNDS = new LatLngBounds(new LatLng(51.4400, 7.2540), new LatLng(51.4500, 7.2730));
    // The area of both plans: the campus, extended to the far corner of the festival plan
    private static final LatLngBounds BOTH_PLANS = CAMPUS_BOUNDS.including(new LatLng(51.4880, 7.2230));
    private static final String STATE_VALUES = "values";
    private static final String STATE_SELECTED = "selected";

    private OpenMapView mapView;
    private TextView selectionText;
    private TextView valuesText;
    private Slider bearingSlider;
    private Slider transparencySlider;
    private GroundOverlay festival;
    private GroundOverlay campus;
    private GroundOverlay selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Draw behind the system bars, with readable status bar icons
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mapView = findViewById(R.id.map_view);
        selectionText = findViewById(R.id.selection);
        valuesText = findViewById(R.id.values);
        bearingSlider = findViewById(R.id.slider_bearing);
        transparencySlider = findViewById(R.id.slider_transparency);
        if (savedInstanceState == null) {
            // Start with both plans on the screen, whatever its size.
            // After a rotation the map restores its camera instead.
            int padding = Math.round(48 * getResources().getDisplayMetrics().density);
            mapView.moveCamera(CameraUpdateFactory.newLatLngBounds(BOTH_PLANS, padding));
        }

        // On a phone in portrait the panel is stacked below the status card, see layout-port.
        // There the map padding keeps the map content below both.
        View controls = findViewById(R.id.controls);
        if (controls != null) {
            controls.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    mapView.setMapPadding(0, bottom, 0, 0));
        }

        // Placed by position: the image is 1 km wide at the Stadtpark, its height follows the image
        festival = mapView.addGroundOverlay(new GroundOverlayOptions()
                .image(BitmapDescriptorFactory.fromResource(R.drawable.plan_festival))
                .position(new LatLng(51.4840, 7.2310), FESTIVAL_WIDTH)
                .clickable(true));

        // Placed by bounds: the image is stretched over the area of the campus
        campus = mapView.addGroundOverlay(new GroundOverlayOptions()
                .image(BitmapDescriptorFactory.fromResource(R.drawable.plan_campus))
                .positionFromBounds(CAMPUS_BOUNDS)
                .clickable(true));

        // Only clickable overlays report taps
        mapView.setOnGroundOverlayClickListener(this::select);

        // The overlays are live: their setters redraw the map while the sliders move
        bearingSlider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser && selected != null) {
                selected.setBearing(value);
                showSelection();
            }
        });
        transparencySlider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser && selected != null) {
                selected.setTransparency(value);
                showSelection();
            }
        });
        selectionText.setText(R.string.hint);

        // After a rotation: turn and fade the plans as before, and select the same one
        float[] values = savedInstanceState == null ? null : savedInstanceState.getFloatArray(STATE_VALUES);
        if (values != null) {
            festival.setBearing(values[0]);
            festival.setTransparency(values[1]);
            campus.setBearing(values[2]);
            campus.setTransparency(values[3]);
            int index = savedInstanceState.getInt(STATE_SELECTED);
            if (index > 0) {
                select(index == 1 ? festival : campus);
            }
        }
    }

    // The map does not keep its overlays over a rotation, so the app saves what the sliders changed
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putFloatArray(STATE_VALUES, new float[] {
            festival.getBearing(), festival.getTransparency(), campus.getBearing(), campus.getTransparency(),
        });
        outState.putInt(STATE_SELECTED, selected == null ? 0 : selected == festival ? 1 : 2);
    }

    private void select(GroundOverlay overlay) {
        selected = overlay;
        bearingSlider.setEnabled(true);
        transparencySlider.setEnabled(true);
        bearingSlider.setValue(Math.round(overlay.getBearing()));
        transparencySlider.setValue(Math.min(0.9f, overlay.getTransparency()));
        showSelection();
    }

    private void showSelection() {
        selectionText.setText(selected == festival
                ? getString(R.string.festival, Math.round(FESTIVAL_WIDTH))
                : getString(R.string.campus));
        valuesText.setText(getString(R.string.values,
                Math.round(selected.getBearing()), Math.round(selected.getTransparency() * 100)));
    }
}
