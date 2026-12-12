package com.llmusage.monitor.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.llmusage.monitor.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Shared OkHttp + Retrofit factory. Each provider builds its own [Retrofit]
 * instance off of this so base URLs and auth interceptors can differ, but
 * we share the timeouts / JSON parser.
 */
object HttpClient {

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
        coerceInputValues = true
    }

    /** Headers that carry provider credentials. Declared before [okHttp]: object vals initialise in order. */
    val REDACTED_HEADERS = listOf("Authorization", "x-api-key", "x-goog-api-key", "Cookie", "Set-Cookie")

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .apply { if (BuildConfig.DEBUG) addInterceptor(loggingInterceptor()) }
        .build()

    /**
     * Debug builds only: release builds never log requests, since logcat is readable via adb, shared
     * bug reports and OEM log collectors. Even in debug, auth headers are redacted.
     */
    private fun loggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            REDACTED_HEADERS.forEach { redactHeader(it) }
        }

    fun retrofit(baseUrl: String, client: OkHttpClient = okHttp): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
}
