/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview.examples.views.circles;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.os.BundleCompat;
import com.google.android.material.slider.Slider;
import de.afarber.openmapview.CameraUpdateFactory;
import de.afarber.openmapview.Circle;
import de.afarber.openmapview.CircleOptions;
import de.afarber.openmapview.LatLng;
import de.afarber.openmapview.OpenMapView;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private static final int[] COLORS = {0xFF1E88E5, 0xFF43A047, 0xFFF4511E, 0xFF8E24AA, 0xFFFDD835};
    private static final String STATE_NAMES = "names";
    private static final String STATE_CENTERS = "centers";
    private static final String STATE_RADII = "radii";
    private static final String STATE_SELECTED = "selected";

    private OpenMapView mapView;
    private TextView status;
    private Slider slider;
    private final List<Circle> circles = new ArrayList<>();
    private Circle selected;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Draw behind the system bars, with readable status bar icons
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        mapView = findViewById(R.id.map_view);
        status = findViewById(R.id.status);
        slider = findViewById(R.id.slider_radius);
        mapView.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(51.4660, 7.2380), 11.9f));

        // On a phone in portrait the panel is stacked below the status card, see layout-port.
        // There the map padding keeps the map content below both.
        View controls = findViewById(R.id.controls);
        if (controls != null) {
            controls.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                    mapView.setMapPadding(0, bottom, 0, 0));
        }

        if (savedInstanceState == null) {
            // Radii are in meters, so a circle keeps its size on the ground at any zoom
            addCircle("Main Station", new LatLng(51.4783, 7.2231), 500f);
            addCircle("Mining Museum", new LatLng(51.4892, 7.2174), 1000f);
            addCircle("Ruhr University", new LatLng(51.4452, 7.2622), 2000f);
            status.setText(R.string.hint);
        } else {
            restoreCircles(savedInstanceState);
        }

        // Only clickable circles report taps; the topmost one wins where circles overlap
        mapView.setOnCircleClickListener(this::select);

        // The circles are live: setRadius() redraws the map while the slider moves
        slider.addOnChangeListener((s, value, fromUser) -> {
            if (fromUser && selected != null) {
                selected.setRadius(value);
                showSelection();
            }
        });

        findViewById(R.id.button_add).setOnClickListener(
                v -> select(addCircle("Circle " + (circles.size() + 1), mapView.getCameraPosition().target, 800f)));
        findViewById(R.id.button_clear).setOnClickListener(v -> {
            mapView.clearCircles();
            circles.clear();
            selected = null;
            slider.setEnabled(false);
            status.setText(R.string.cleared);
        });
    }

    // The map does not keep its shapes over a rotation, so the app saves what it needs to add them again
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> names = new ArrayList<>();
        ArrayList<LatLng> centers = new ArrayList<>();
        float[] radii = new float[circles.size()];
        for (Circle circle : circles) {
            radii[names.size()] = circle.getRadius();
            names.add((String) circle.getTag());
            centers.add(circle.getCenter());
        }
        outState.putStringArrayList(STATE_NAMES, names);
        outState.putParcelableArrayList(STATE_CENTERS, centers);
        outState.putFloatArray(STATE_RADII, radii);
        outState.putInt(STATE_SELECTED, circles.indexOf(selected));
    }

    private void restoreCircles(Bundle state) {
        List<String> names = state.getStringArrayList(STATE_NAMES);
        List<LatLng> centers = BundleCompat.getParcelableArrayList(state, STATE_CENTERS, LatLng.class);
        float[] radii = state.getFloatArray(STATE_RADII);
        if (names == null || centers == null || radii == null) {
            return;
        }
        for (int i = 0; i < names.size(); i++) {
            addCircle(names.get(i), centers.get(i), radii[i]);
        }
        int index = state.getInt(STATE_SELECTED, -1);
        if (index >= 0) {
            select(circles.get(index));
        } else {
            // The status text restored itself (android:freezesText)
            slider.setEnabled(false);
        }
    }

    private Circle addCircle(String name, LatLng center, float radius) {
        int color = COLORS[circles.size() % COLORS.length];
        Circle circle = mapView.addCircle(new CircleOptions()
                .center(center)
                .radius(radius)
                .strokeColor(color)
                .strokeWidth(4f)
                // The same color, mostly transparent
                .fillColor((color & 0x00FFFFFF) | 0x30000000)
                .clickable(true)
                .tag(name));
        circles.add(circle);
        return circle;
    }

    private void select(Circle circle) {
        if (selected != null) {
            selected.setStrokeWidth(4f);
            selected.setZIndex(0f);
        }
        selected = circle;
        // The selected circle gets a wide outline and is drawn on top
        circle.setStrokeWidth(12f);
        circle.setZIndex(1f);
        slider.setEnabled(true);
        slider.setValue(Math.max(100f, Math.min(3000f, Math.round(circle.getRadius() / 100f) * 100f)));
        showSelection();
    }

    private void showSelection() {
        float radius = selected.getRadius();
        String text = radius < 1000 ? String.format(Locale.ROOT, "%.0f m", radius) : String.format(Locale.ROOT, "%.1f km", radius / 1000);
        status.setText(getString(R.string.selected, selected.getTag(), text));
    }
}
