package com.animo.data.api

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Builds the singleton [AnimoApi] — Retrofit over OkHttp, using
 * kotlinx.serialization for JSON (the project's existing serialization stack).
 */
object ApiClient {

    val api: AnimoApi by lazy { build() }

    private fun build(): AnimoApi {
        val json = Json {
            ignoreUnknownKeys = true  // tolerate the backend adding response fields
            explicitNulls = false     // omit a null device_id rather than send null
        }
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BackendConfig.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AnimoApi::class.java)
    }
}
