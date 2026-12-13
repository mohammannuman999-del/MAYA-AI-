package com.maya.ai

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager

class LocationHelper(private val activity: Activity) {

    companion object {
        const val LOCATION_PERMISSION_REQUEST = 20
    }

    fun hasPermission(): Boolean {
        val fine = activity.checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = activity.checkSelfPermission(
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    fun requestPermission() {
        activity.requestPermissions(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST
        )
    }

    fun getLastKnownLocation(): Location? {
        if (!hasPermission()) return null

        val manager = activity.getSystemService(
            Activity.LOCATION_SERVICE
        ) as LocationManager

        val providers = manager.getProviders(true)
        var bestLocation: Location? = null

        for (provider in providers) {
            try {
                val location = manager.getLastKnownLocation(provider)
                if (location != null &&
                    (bestLocation == null ||
                    location.accuracy < bestLocation.accuracy)
                ) {
                    bestLocation = location
                }
            } catch (_: SecurityException) {
                return null
            }
        }

        return bestLocation
    }
}
