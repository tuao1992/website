package com.weldrite.app.data.remote

import android.content.Context
import com.weldrite.app.BuildConfig
import com.weldrite.app.core.Config
import com.weldrite.content.ContentJson
import com.weldrite.content.store.StoreApi
import com.weldrite.content.store.StoreCategory
import com.weldrite.content.store.StoreProduct
import okhttp3.Cache
import okhttp3.CertificatePinner
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

/** The read-only WooCommerce Store API on weldrite.in. */
interface StoreService {
    @GET(StoreApi.PRODUCTS_PATH)
    suspend fun products(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int = StoreApi.PAGE_SIZE,
    ): List<StoreProduct>

    @GET(StoreApi.CATEGORIES_PATH)
    suspend fun categories(@Query("per_page") perPage: Int = StoreApi.PAGE_SIZE): List<StoreCategory>
}

object NetworkModule {

    /** One client for the API, images and brochure downloads: shared pool, cache and policy. */
    fun okHttpClient(context: Context): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(Config.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(Config.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .cache(Cache(File(context.cacheDir, "http"), Config.HTTP_CACHE_BYTES))
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
        }
        .apply {
            certificatePinner(Config.CERTIFICATE_PINNING_ENABLED, Config.PINNED_HOST, Config.CERTIFICATE_PINS)
                ?.let(::certificatePinner)
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }
        .build()

    /** Builds the pinner when pinning is switched on and pins are configured. */
    fun certificatePinner(enabled: Boolean, host: String, pins: List<String>): CertificatePinner? {
        if (!enabled || pins.isEmpty()) return null
        return CertificatePinner.Builder().apply { pins.forEach { add(host, it) } }.build()
    }

    fun storeService(client: OkHttpClient, baseUrl: String = Config.API_BASE_URL): StoreService = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(ContentJson.default.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(StoreService::class.java)

    private val USER_AGENT = "WeldriteApp/${BuildConfig.VERSION_NAME} (Android)"
}
