/*
 * Copyright (c) 2025 Alexander Farber
 * SPDX-License-Identifier: MIT
 *
 * This file is part of the OpenMapView project (https://github.com/afarber/OpenMapView)
 */

package de.afarber.openmapview

import android.app.Activity
import android.os.Bundle
import android.os.Parcel
import android.os.Parcelable
import android.util.SparseArray
import android.view.View
import androidx.core.os.BundleCompat
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/**
 * Checks that a map view with an id keeps its camera position when its Activity is
 * created again, e.g. after a rotation.
 */
@RunWith(RobolectricTestRunner::class)
class SavedCameraStateTest {
    private val bochum = CameraPosition(LatLng(51.4818, 7.2162), 13f)
    private val dortmund = CameraPosition(LatLng(51.5136, 7.4653), 15.5f, 90f)

    private lateinit var activity: Activity

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    }

    // A map as an Activity creates it: with an id and the start camera
    private fun newMapView(id: Int = 42): OpenMapView =
        OpenMapView(activity).apply {
            this.id = id
            moveCamera(CameraUpdateFactory.newCameraPosition(bochum))
        }

    private fun savedState(mapView: OpenMapView): SparseArray<Parcelable> =
        SparseArray<Parcelable>().also { mapView.saveHierarchyState(it) }

    @Test
    fun testRecreatedView_RestoresCameraPosition() {
        val mapView = newMapView()
        mapView.moveCamera(CameraUpdateFactory.newCameraPosition(dortmund))
        val state = savedState(mapView)

        val recreated = newMapView()
        recreated.restoreHierarchyState(state)

        assertEquals(dortmund, recreated.getCameraPosition())
    }

    @Test
    fun testRecreatedView_RestoresCameraPositionAfterProcessDeath() {
        val mapView = newMapView()
        mapView.moveCamera(CameraUpdateFactory.newCameraPosition(dortmund))
        val state = savedState(mapView)

        // Written to a parcel and read back, as the system does it for a killed process
        val parcel = Parcel.obtain()
        parcel.writeBundle(Bundle().apply { putSparseParcelableArray("views", state) })
        parcel.setDataPosition(0)
        val bundle = parcel.readBundle(javaClass.classLoader)!!
        parcel.recycle()
        val restored = BundleCompat.getSparseParcelableArray(bundle, "views", Parcelable::class.java)!!
        val recreated = newMapView()
        recreated.restoreHierarchyState(restored)

        assertEquals(dortmund, recreated.getCameraPosition())
    }

    @Test
    fun testViewWithoutId_KeepsItsStartCamera() {
        val mapView = newMapView()
        mapView.moveCamera(CameraUpdateFactory.newCameraPosition(dortmund))
        val state = savedState(mapView)

        val recreated = newMapView(id = View.NO_ID)
        recreated.restoreHierarchyState(state)

        assertEquals(bochum, recreated.getCameraPosition())
    }

    @Test
    fun testSaveDisabled_KeepsItsStartCamera() {
        val mapView = newMapView()
        mapView.isSaveEnabled = false
        mapView.moveCamera(CameraUpdateFactory.newCameraPosition(dortmund))
        val state = savedState(mapView)

        val recreated = newMapView()
        recreated.restoreHierarchyState(state)

        assertEquals(bochum, recreated.getCameraPosition())
    }
}
