package com.example.itjobs.di

import android.content.Context
import com.example.itjobs.data.ConnectivityNetworkMonitor
import com.example.itjobs.data.NetworkMonitor
import com.example.itjobs.data.local.AppDatabase
import com.example.itjobs.data.remote.HabrCareerApi
import com.example.itjobs.data.remote.VacancyPageParser
import com.example.itjobs.data.repository.OfflineFirstVacancyRepository
import com.example.itjobs.data.repository.VacancyRepository
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit

interface AppContainer {
    val vacancyRepository: VacancyRepository
    val networkMonitor: NetworkMonitor
}

class DefaultAppContainer(context: Context) : AppContainer {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

    // Scalars стоит первым, чтобы HTML страницы приходил строкой, а не уходил в JSON-конвертер.
    private val api: HabrCareerApi by lazy {
        Retrofit.Builder()
            .baseUrl(HabrCareerApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(HabrCareerApi::class.java)
    }

    private val database by lazy { AppDatabase.getInstance(context) }

    override val vacancyRepository: VacancyRepository by lazy {
        OfflineFirstVacancyRepository(
            api = api,
            dao = database.vacancyDao(),
            parser = VacancyPageParser(json)
        )
    }

    override val networkMonitor: NetworkMonitor by lazy {
        ConnectivityNetworkMonitor(context)
    }

    private companion object {
        const val USER_AGENT = "ItJobs-Android/1.0"
    }
}
