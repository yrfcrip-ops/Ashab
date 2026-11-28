package com.example

import android.app.Application
import com.example.audio.QuranAudioPlayer
import com.example.data.local.QuranDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AlAdhanApiService
import com.example.data.remote.AlQuranApiService
import com.example.data.remote.SajdaFlagAdapter
import com.example.data.repository.PrayerRepository
import com.example.data.repository.QuranRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    private val moshi: Moshi = Moshi.Builder()
        .add(SajdaFlagAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val alQuranApi: AlQuranApiService = Retrofit.Builder()
        .baseUrl("https://api.alquran.cloud/v1/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AlQuranApiService::class.java)

    private val alAdhanApi: AlAdhanApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/v1/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AlAdhanApiService::class.java)

    private val database: QuranDatabase = QuranDatabase.getInstance(application)
    val preferences = UserPreferencesDataStore(application)
    val audioPlayer = QuranAudioPlayer()
    val quranRepository = QuranRepository(alQuranApi, database.quranDao())
    val prayerRepository = PrayerRepository(application, alAdhanApi)
}

class NoorQuranApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
