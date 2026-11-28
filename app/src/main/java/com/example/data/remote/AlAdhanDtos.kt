package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AlAdhanResponse(
    val code: Int = 0,
    val status: String = "",
    val data: AlAdhanDataDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanDataDto(
    val timings: AlAdhanTimingsDto? = null,
    val date: AlAdhanDateDto? = null,
    val meta: AlAdhanMetaDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanTimingsDto(
    @Json(name = "Fajr") val fajr: String = "",
    @Json(name = "Sunrise") val sunrise: String = "",
    @Json(name = "Dhuhr") val dhuhr: String = "",
    @Json(name = "Asr") val asr: String = "",
    @Json(name = "Maghrib") val maghrib: String = "",
    @Json(name = "Isha") val isha: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanDateDto(
    val readable: String = "",
    val hijri: AlAdhanHijriDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriDto(
    val day: String = "",
    val year: String = "",
    val month: AlAdhanHijriMonthDto? = null,
    val weekday: AlAdhanWeekdayDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanHijriMonthDto(
    val en: String = "",
    val ar: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanWeekdayDto(
    val en: String = ""
)

@JsonClass(generateAdapter = true)
data class AlAdhanMetaDto(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "",
    val method: AlAdhanMethodDto? = null
)

@JsonClass(generateAdapter = true)
data class AlAdhanMethodDto(
    val id: Int = 0,
    val name: String = ""
)
