package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed class LocationCaptureResult {
    data class Success(val latitude: Double, val longitude: Double) : LocationCaptureResult()
    data object GpsDisabled : LocationCaptureResult()
    data object PermissionRequired : LocationCaptureResult()
    data class Unavailable(val reason: String) : LocationCaptureResult()
}

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    suspend fun captureCurrentLocationOnce(context: Context): LocationCaptureResult {
        if (!hasLocationPermission(context)) {
            return LocationCaptureResult.PermissionRequired
        }
        if (!isLocationEnabled(context)) {
            return LocationCaptureResult.GpsDisabled
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        if (cont.isActive) {
                            cont.resume(LocationCaptureResult.Success(location.latitude, location.longitude))
                        }
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { lastLoc ->
                                if (cont.isActive) {
                                    if (lastLoc != null) {
                                        cont.resume(LocationCaptureResult.Success(lastLoc.latitude, lastLoc.longitude))
                                    } else {
                                        cont.resume(
                                            LocationCaptureResult.Unavailable(
                                                "GPS signal unavailable indoors or offline. You can enter coordinates or address manually."
                                            )
                                        )
                                    }
                                }
                            }
                            .addOnFailureListener { e ->
                                if (cont.isActive) {
                                    cont.resume(
                                        LocationCaptureResult.Unavailable(
                                            e.localizedMessage ?: "Unable to obtain GPS fix."
                                        )
                                    )
                                }
                            }
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) {
                        cont.resume(
                            LocationCaptureResult.Unavailable(
                                e.localizedMessage ?: "Location service unavailable. Enter address manually."
                            )
                        )
                    }
                }
        }
    }

    fun openLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openCoordinatesInMaps(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
        val encodedLabel = Uri.encode(label)
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        return launchExternalView(context, geoUri)
    }

    fun openAddressInMaps(context: Context, address: String, city: String): Boolean {
        val query = Uri.encode("$address, $city".trim(' ', ','))
        val geoUri = Uri.parse("geo:0,0?q=$query")
        return launchExternalView(context, geoUri)
    }

    fun openPhoneDialer(context: Context, phoneNumber: String): Boolean {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return false
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}"))
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openSafeWebsite(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        val normalized = if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            trimmed
        } else if (trimmed.contains(".")) {
            "https://$trimmed"
        } else {
            return false
        }
        val uri = Uri.parse(normalized)
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false
        return launchExternalView(context, uri)
    }

    private fun launchExternalView(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
