package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.model.GpsReading
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

sealed class LocationCaptureResult {
    data class Success(val reading: GpsReading) : LocationCaptureResult()
    data object PermissionDenied : LocationCaptureResult()
    data object GpsDisabled : LocationCaptureResult()
    data class Error(val message: String) : LocationCaptureResult()
}

class LocationHelper(private val context: Context) {

    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun captureCurrentLocation(): LocationCaptureResult {
        if (!hasLocationPermission()) {
            return LocationCaptureResult.PermissionDenied
        }
        if (!isLocationEnabled()) {
            return LocationCaptureResult.GpsDisabled
        }
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        cont.resume(LocationCaptureResult.Success(location.toReading()))
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (last != null) {
                                    cont.resume(LocationCaptureResult.Success(last.toReading()))
                                } else {
                                    cont.resume(
                                        LocationCaptureResult.Error(
                                            "Unable to obtain GPS fix. Move to an open area and tap Retry GPS."
                                        )
                                    )
                                }
                            }
                            .addOnFailureListener { e ->
                                cont.resume(
                                    LocationCaptureResult.Error(
                                        e.message ?: "GPS lookup failed."
                                    )
                                )
                            }
                    }
                }
                .addOnFailureListener { e ->
                    cont.resume(
                        LocationCaptureResult.Error(
                            e.message ?: "Unable to fetch GPS location."
                        )
                    )
                }
        }
    }

    private fun Location.toReading(): GpsReading {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val ts = if (time > 0) time else System.currentTimeMillis()
        return GpsReading(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            timestampIso = sdf.format(Date(ts)),
            capturedAtMillis = ts
        )
    }
}
