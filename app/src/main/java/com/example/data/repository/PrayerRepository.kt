package com.example.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlAdhanDataDto
import com.example.model.PrayerTimeEntry
import com.example.model.PrayerTimesData
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class PrayerRepository(
    private val context: Context,
    private val api: AlAdhanApiService
) {
    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    suspend fun fetchPrayerTimesForCurrentLocation(
        methodId: Int,
        schoolId: Int
    ): Result<PrayerTimesData> = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) {
            return@withContext Result.failure(SecurityException("Location permission not granted"))
        }

        val location = getCurrentOrLastLocation()
            ?: return@withContext Result.failure(
                IllegalStateException("Could not acquire GPS/network location. Try entering your city manually.")
            )

        try {
            val cityLabel = reverseGeocodeCity(location.latitude, location.longitude)
            val response = api.getTimingsByCoordinates(
                latitude = location.latitude,
                longitude = location.longitude,
                method = methodId,
                school = schoolId
            )
            val data = response.data
                ?: return@withContext Result.failure(IllegalStateException("Empty prayer timings returned"))

            Result.success(mapToPrayerTimesData(data, cityLabel))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchPrayerTimesByCity(
        city: String,
        country: String,
        methodId: Int,
        schoolId: Int
    ): Result<PrayerTimesData> = withContext(Dispatchers.IO) {
        try {
            val response = api.getTimingsByCity(
                city = city.trim(),
                country = country.trim().ifBlank { "India" },
                method = methodId,
                school = schoolId
            )
            val data = response.data
                ?: return@withContext Result.failure(IllegalStateException("City prayer times not found"))

            val label = if (country.isBlank()) city.trim() else "${city.trim()}, ${country.trim()}"
            Result.success(mapToPrayerTimesData(data, label))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentOrLastLocation(): Location? {
        if (!hasLocationPermission()) return null

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val freshLocation = withTimeoutOrNull(6000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc -> cont.resume(loc) }
                    .addOnFailureListener { cont.resume(null) }
            }
        }
        if (freshLocation != null) return freshLocation

        val lastFused = withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.lastLocation
                    .addOnSuccessListener { loc -> cont.resume(loc) }
                    .addOnFailureListener { cont.resume(null) }
            }
        }
        if (lastFused != null) return lastFused

        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            val providers = lm?.getProviders(true).orEmpty()
            providers.firstNotNullOfOrNull { provider ->
                lm?.getLastKnownLocation(provider)
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun reverseGeocodeCity(lat: Double, lng: Double): String {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(2500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lng, 1) { list ->
                            cont.resume(list)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1)
            }
            val addr = addresses?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
            val country = addr?.countryName
            when {
                !city.isNullOrBlank() && !country.isNullOrBlank() -> "$city, $country"
                !city.isNullOrBlank() -> city
                !country.isNullOrBlank() -> country
                else -> String.format(Locale.US, "%.2f°, %.2f°", lat, lng)
            }
        } catch (_: Exception) {
            String.format(Locale.US, "%.2f°, %.2f°", lat, lng)
        }
    }

    private fun mapToPrayerTimesData(data: AlAdhanDataDto, locationLabel: String): PrayerTimesData {
        val timings = data.timings
        val lat = data.meta?.latitude ?: 0.0
        val lng = data.meta?.longitude ?: 0.0
        val tzId = data.meta?.timezone?.takeIf { it.isNotBlank() } ?: TimeZone.getDefault().id
        val tz = TimeZone.getTimeZone(tzId)

        val hijri = data.date?.hijri
        val hijriStr = if (hijri != null) {
            "${hijri.day} ${hijri.month?.en.orEmpty()} ${hijri.year} AH"
        } else {
            ""
        }

        val rawSlots = listOf(
            PrayerSlot("Fajr", "الفجر", "फ़ज्र", cleanTime(timings?.fajr)),
            PrayerSlot("Sunrise", "الشروق", "तुलू-ए-आफ़ताब", cleanTime(timings?.sunrise)),
            PrayerSlot("Dhuhr", "الظهر", "ज़ुहर", cleanTime(timings?.dhuhr)),
            PrayerSlot("Asr", "العصر", "अस्र", cleanTime(timings?.asr)),
            PrayerSlot("Maghrib", "المغرب", "मग़रिब", cleanTime(timings?.maghrib)),
            PrayerSlot("Isha", "العشاء", "इशा", cleanTime(timings?.isha))
        )

        val nowMs = System.currentTimeMillis()
        var nextIndex = -1
        var nextTargetMs = 0L

        for ((idx, slot) in rawSlots.withIndex()) {
            val epoch = parseTodayEpoch(slot.time24, tz)
            if (epoch > nowMs && nextIndex == -1) {
                nextIndex = idx
                nextTargetMs = epoch
            }
        }

        val entries = rawSlots.mapIndexed { idx, slot ->
            val passed = nextIndex == -1 || idx < nextIndex
            PrayerTimeEntry(
                name = slot.name,
                arabicName = slot.arabicName,
                hindiName = slot.hindiName,
                time24 = slot.time24,
                timeFormatted = format12Hour(slot.time24),
                isNext = idx == nextIndex,
                isPassed = passed && idx != nextIndex
            )
        }

        val finalNextName: String
        val finalNextFormatted: String
        val finalTargetMs: Long

        if (nextIndex != -1) {
            finalNextName = rawSlots[nextIndex].name
            finalNextFormatted = format12Hour(rawSlots[nextIndex].time24)
            finalTargetMs = nextTargetMs
        } else {
            // All today's prayers have passed; next is tomorrow's Fajr
            finalNextName = "Fajr (Tomorrow)"
            finalNextFormatted = format12Hour(rawSlots.first().time24)
            finalTargetMs = parseTomorrowEpoch(rawSlots.first().time24, tz)
        }

        val qiblaDeg = calculateQiblaBearing(lat, lng)
        return PrayerTimesData(
            locationLabel = locationLabel,
            latitude = lat,
            longitude = lng,
            hijriDate = hijriStr,
            gregorianDate = data.date?.readable.orEmpty(),
            timezone = tzId,
            methodName = data.meta?.method?.name.orEmpty(),
            qiblaDegrees = qiblaDeg,
            qiblaCardinal = degreesToCardinal(qiblaDeg),
            prayers = entries,
            nextPrayerName = finalNextName,
            nextPrayerTimeFormatted = finalNextFormatted,
            nextPrayerTargetEpochMs = finalTargetMs
        )
    }

    private fun cleanTime(raw: String?): String {
        if (raw.isNullOrBlank()) return "00:00"
        return raw.substringBefore(" ").trim().take(5)
    }

    private fun format12Hour(time24: String): String {
        return try {
            val inFmt = SimpleDateFormat("HH:mm", Locale.US)
            val outFmt = SimpleDateFormat("hh:mm a", Locale.US)
            val date = inFmt.parse(time24) ?: return time24
            outFmt.format(date)
        } catch (_: Exception) {
            time24
        }
    }

    private fun parseTodayEpoch(time24: String, tz: TimeZone): Long {
        val parts = time24.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return Calendar.getInstance(tz).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun parseTomorrowEpoch(time24: String, tz: TimeZone): Long {
        val parts = time24.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return Calendar.getInstance(tz).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun calculateQiblaBearing(latDeg: Double, lngDeg: Double): Double {
        val lat1 = Math.toRadians(latDeg)
        val lon1 = Math.toRadians(lngDeg)
        val lat2 = Math.toRadians(21.422487)
        val lon2 = Math.toRadians(39.826206)
        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    private fun degreesToCardinal(deg: Double): String {
        val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg + 22.5) % 360.0) / 45.0).toInt()
        return dirs[idx.coerceIn(0, 7)]
    }

    private data class PrayerSlot(
        val name: String,
        val arabicName: String,
        val hindiName: String,
        val time24: String
    )
}
