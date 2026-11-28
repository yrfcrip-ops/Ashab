package com.example.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface AlAdhanApiService {
    @GET("timings")
    suspend fun getTimingsByCoordinates(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int
    ): AlAdhanResponse

    @GET("timingsByCity")
    suspend fun getTimingsByCity(
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int,
        @Query("school") school: Int
    ): AlAdhanResponse
}
