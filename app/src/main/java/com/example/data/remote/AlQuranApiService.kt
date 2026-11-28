package com.example.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path

interface AlQuranApiService {
    @GET("surah")
    suspend fun getAllSurahs(): SurahListResponse

    @GET("surah/{number}/editions/quran-uthmani,{reciter},hi.hindi,en.sahih")
    suspend fun getSurahWithEditions(
        @Path("number") surahNumber: Int,
        @Path("reciter") reciterId: String
    ): SurahEditionsResponse

    @GET("search/{keyword}/all/{edition}")
    suspend fun searchQuran(
        @Path("keyword") keyword: String,
        @Path("edition") edition: String
    ): Response<QuranSearchResponse>

    @GET("ayah/{reference}/editions/quran-uthmani,{reciter},hi.hindi,en.sahih")
    suspend fun getAyahWithEditions(
        @Path("reference") reference: String,
        @Path("reciter") reciterId: String
    ): AyahEditionsResponse

    @GET("juz/{number}/{edition}")
    suspend fun getJuzByEdition(
        @Path("number") juzNumber: Int,
        @Path("edition") edition: String
    ): JuzResponse
}
