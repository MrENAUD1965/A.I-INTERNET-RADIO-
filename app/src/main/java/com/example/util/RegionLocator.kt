package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private const val TAG = "RegionLocator"

data class DetectedRegion(
    val countryCode: String,
    val countryName: String,
    val cityHint: String = "",
    val fromGps: Boolean = false
)

object RegionLocator {

    fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getLocaleFallbackRegion(): DetectedRegion {
        val locale = Locale.getDefault()
        val code = locale.country.takeIf { it.length == 2 }?.uppercase() ?: "US"
        val display = try {
            Locale("", code).getDisplayCountry(Locale.ENGLISH).ifBlank { code }
        } catch (_: Exception) {
            "United States"
        }
        return DetectedRegion(countryCode = code, countryName = display, fromGps = false)
    }

    @SuppressLint("MissingPermission")
    suspend fun detectRegion(context: Context): DetectedRegion = withContext(Dispatchers.IO) {
        if (!hasCoarseLocationPermission(context)) {
            return@withContext getLocaleFallbackRegion()
        }
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val location = locationManager?.let { lm ->
                lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                    ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            }
            if (location != null && Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.ENGLISH)
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                }
                if (address != null && !address.countryCode.isNullOrBlank()) {
                    val code = address.countryCode.uppercase()
                    val name = address.countryName ?: Locale("", code).getDisplayCountry(Locale.ENGLISH)
                    val city = address.locality ?: address.adminArea.orEmpty()
                    return@withContext DetectedRegion(
                        countryCode = code,
                        countryName = name.ifBlank { code },
                        cityHint = city,
                        fromGps = true
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Coarse location lookup failed; using locale fallback", e)
        }
        getLocaleFallbackRegion()
    }
}
